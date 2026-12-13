"""Sign approved candidate bytes, validate in Central, then promote the approved deployment."""
import argparse
import base64
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile
import time
from urllib import error, parse, request
import uuid
import zipfile

from candidate import ARTIFACT, ROOT, consumer, digest, manifest, revision, version_for

API = "https://central.sonatype.com/api/v1/publisher"


class NoRedirect(request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def portal(method, path, data=None, content_type=None):
    token = os.environ["CENTRAL_TOKEN_USERNAME"] + ":" + os.environ["CENTRAL_TOKEN_PASSWORD"]
    headers = {"Authorization": "Bearer " + base64.b64encode(token.encode()).decode()}
    if content_type:
        headers["Content-Type"] = content_type
    req = request.Request(API + path, data=data, headers=headers, method=method)
    with request.build_opener(NoRedirect).open(req, timeout=60) as response:
        return response.read()


def approved(directory, tag, expected_digest):
    if digest(directory/"candidate.json") != expected_digest:
        raise ValueError("Candidate manifest digest mismatch")
    info = json.loads((directory/"candidate.json").read_text())
    version = version_for(tag)
    if info["rehearsal"] or info["revision"] != revision() or info["tag"] != tag:
        raise ValueError("Candidate revision or tag differs from approval")
    if info["files"] != manifest(directory/"repository", version):
        raise ValueError("Candidate files differ from tested bytes")
    return info


def signed_bundle(directory, info, temp):
    fingerprint = os.environ["RELEASE_KEY_FINGERPRINT"].upper()
    if not re.fullmatch("[A-F0-9]{40}|[A-F0-9]{64}",fingerprint):
        raise ValueError("Expected full release key fingerprint")
    home = temp/"keyring"
    home.mkdir(mode=0o700)
    gpg = ["gpg","--homedir",str(home),"--batch"]
    key = os.environ.pop("RELEASE_KEY_ASC")
    password = os.environ.pop("RELEASE_KEY_PASSWORD")
    subprocess.run(gpg+["--import"], input=key.encode(), check=True, stderr=subprocess.DEVNULL)
    public = subprocess.check_output(gpg+["--export",fingerprint])
    if not public:
        raise ValueError("Approved public key unavailable")
    verify_home = temp/"public"
    verify_home.mkdir(mode=0o700)
    verifier = ["gpg","--homedir",str(verify_home),"--batch"]
    subprocess.run(verifier+["--import"],input=public,check=True,stderr=subprocess.DEVNULL)
    output = temp/"bundle.zip"
    with zipfile.ZipFile(output,"w",zipfile.ZIP_DEFLATED) as archive:
        for name in sorted(info["files"]):
            path=directory/"repository"/name
            signature=temp/(path.name+".asc")
            subprocess.run(gpg+["--pinentry-mode","loopback","--passphrase-fd","0","--local-user",fingerprint,
                "--armor","--detach-sign","--output",str(signature),str(path)],input=(password+"\n").encode(),check=True)
            subprocess.run(verifier+["--verify",str(signature),str(path)],check=True)
            archive.write(path,name)
            archive.write(signature,name+".asc")
            contents=path.read_bytes()
            for algorithm in ("md5","sha1","sha256","sha512"):
                archive.writestr(name+"."+algorithm,hashlib.new(algorithm,contents).hexdigest())
    return output


def poll(deployment, states):
    deployment=str(uuid.UUID(deployment))
    for _ in range(100):
        result=json.loads(portal("POST","/status?"+parse.urlencode({"id":deployment})))
        state=result["deploymentState"]
        print("Deployment",deployment,state,flush=True)
        if state in states:
            return state
        if state=="FAILED" or state not in {"PENDING","VALIDATING","PUBLISHING","VALIDATED"}:
            raise RuntimeError("Review this deployment in the Portal")
        time.sleep(15)
    raise TimeoutError("Resume using the recorded deployment ID")


def validate(directory, info, previous):
    if previous:
        deployment=str(uuid.UUID(previous))
    else:
        if os.environ.get("GITHUB_RUN_ATTEMPT","1") != "1":
            raise ValueError("Resume an interrupted upload with its existing Portal deployment ID")
        with tempfile.TemporaryDirectory() as temp:
            bundle=signed_bundle(directory,info,Path(temp))
            boundary=uuid.uuid4().hex
            header=f'--{boundary}\r\nContent-Disposition: form-data; name="bundle"; filename="release.zip"\r\nContent-Type: application/octet-stream\r\n\r\n'
            body=header.encode()+bundle.read_bytes()+f"\r\n--{boundary}--\r\n".encode()
            params=parse.urlencode({"publishingType":"USER_MANAGED","name":info["coordinate"]+" "+info["revision"]})
            deployment=str(uuid.UUID(portal("POST","/upload?"+params,body,"multipart/form-data; boundary="+boundary).decode().strip()))
    print("Deployment",deployment,flush=True)
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"],"a") as out:
            print("Portal deployment",deployment,"for",info["revision"],file=out)
    poll(deployment,{"VALIDATED"})
    for name,expected in info["files"].items():
        body=portal("GET",f"/deployment/{deployment}/download/{name}")
        if hashlib.sha256(body).hexdigest()!=expected:
            raise ValueError("Staged bytes differ from approved candidate")
    if os.environ.get("GITHUB_OUTPUT"):
        with open(os.environ["GITHUB_OUTPUT"],"a") as out:
            print("deployment="+deployment,file=out)


def publish(deployment):
    state=poll(deployment,{"VALIDATED","PUBLISHING","PUBLISHED"})
    if state=="VALIDATED":
        portal("POST","/deployment/"+str(uuid.UUID(deployment)))
    poll(deployment,{"PUBLISHED"})


if __name__=="__main__":
    parser=argparse.ArgumentParser()
    parser.add_argument("operation",choices=["validate","publish","consume"])
    parser.add_argument("directory",type=Path)
    parser.add_argument("tag")
    parser.add_argument("manifest_sha256")
    parser.add_argument("--deployment",default="")
    args=parser.parse_args()
    info=approved(args.directory,args.tag,args.manifest_sha256)
    if args.operation=="validate":
        validate(args.directory,info,args.deployment)
    elif args.operation=="publish":
        publish(args.deployment)
    else:
        # Poll the public Maven endpoint for propagation before starting the empty-cache build.
        name=next(p for p in info["files"] if p.endswith(".aar"))
        for attempt in range(60):
            try:
                with request.urlopen("https://repo.maven.apache.org/maven2/"+name,timeout=30) as response:
                    if hashlib.sha256(response.read()).hexdigest()!=info["files"][name]:
                        raise ValueError("Published AAR checksum mismatch")
                break
            except error.HTTPError as failure:
                if failure.code!=404 or attempt==59: raise
                time.sleep(15)
        print(json.dumps(consumer("central",version_for(args.tag),info["files"][name]),indent=2))
