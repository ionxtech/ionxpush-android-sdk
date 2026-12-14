"""Build and verify an isolated Android consumer before archiving a release candidate."""
import argparse
from contextlib import contextmanager
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import time

ROOT = Path(__file__).resolve().parents[1]
ARTIFACT = "push-android-sdk"
GROUP = "in.ionxtech"
WRAPPER = ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def version_for(tag):
    version = re.search(r'^version = "([^"]+)"$', (ROOT / "build.gradle.kts").read_text(), re.M)[1]
    if not re.fullmatch(r"(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)(?:-beta[0-9]{2})?", version) or tag != "v" + version:
        raise ValueError("Release tag must equal v followed by the exact clean SDK version")
    return version


def revision():
    return subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=ROOT, text=True).strip()


def gradle(project, args, env=None):
    subprocess.run([str(WRAPPER), "--no-scan", "--no-daemon", "--max-workers=2", "-p", str(project), *args],
                   cwd=project, env=env, check=True)


def manifest(repo, version):
    folder = repo / "in/ionxtech" / ARTIFACT / version
    suffixes = (".aar", ".pom", ".module", "-sources.jar", "-javadoc.jar")
    files = [folder / (f"{ARTIFACT}-{version}" + ext) for ext in suffixes]
    return {p.relative_to(repo).as_posix(): digest(p) for p in files}


@contextmanager
def consumer_workspace():
    directory = tempfile.TemporaryDirectory(prefix="ionx-consumer-")
    try:
        yield directory.name
    finally:
        # A single-use Gradle daemon can briefly retain cache handles on Windows.
        for attempt in range(31):
            try:
                directory.cleanup()
                break
            except PermissionError as error:
                if getattr(error, "winerror", None) != 32 or attempt == 30:
                    raise
                time.sleep(1)


def consumer(repository, version, expected):
    with consumer_workspace() as tmp:
        base = Path(tmp)
        project = base / "sample"
        project.mkdir()
        for name in ("settings.gradle.kts", "build.gradle.kts", "gradle.properties"):
            shutil.copyfile(ROOT / "sample-app" / name, project / name)
        for source in ("main", "debug"):
            shutil.copytree(ROOT / "sample-app/src" / source, project / "src" / source)
        coordinate = f"{GROUP}:{ARTIFACT}:{version}"
        if f'implementation("{coordinate}")' not in (project / "build.gradle.kts").read_text():
            raise ValueError("Standalone sample dependency does not match the candidate")
        env = {k:v for k,v in os.environ.items() if not k.startswith(("ORG_GRADLE_PROJECT_", "IONXPUSH_", "CENTRAL_", "SIGNING_"))
               and k not in ("GRADLE_OPTS","JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","GRADLE_RO_DEP_CACHE")}
        env["GRADLE_USER_HOME"] = str(base / "fresh-gradle")
        gradle(project, ["--no-build-cache", f"-PsdkRepository={repository}", f"-PexpectedSdkSha256={expected}", "verifySdkAar", "assembleDebug"], env)
        cached = list((base / "fresh-gradle/caches/modules-2/files-2.1" / GROUP / ARTIFACT / version).glob("*/*.aar"))
        if len(cached) == 1:
            actual = digest(cached[0])
        elif repository != "central" and not cached:
            # Gradle may use an immutable file repository artifact in place.
            actual = digest(Path(repository) / "in/ionxtech" / ARTIFACT / version / f"{ARTIFACT}-{version}.aar")
        else:
            raise ValueError("Expected exactly one resolved Central AAR")
        if actual != expected:
            raise ValueError("Consumer AAR differs from the approved SHA-256")
        if repository == "central":
            apk, = (project / "build/outputs/apk/debug").glob("*.apk")
            subprocess.run(["adb","install","-r",str(apk)],check=True)
            output=subprocess.check_output(["adb","shell","am","start","-W","-n","com.ionxtech.push.sample/.MainActivity"],text=True)
            if "Status: ok" not in output:
                raise ValueError("Published sample launch failed")
        return {"coordinate": coordinate, "sha256": actual, "variant": "debug",
                "sdkRepository": "Maven Central" if repository == "central" else "exclusive temporary Maven directory",
                "freshGradleUserHome": True}


def candidate(tag, output, rehearsal=False):
    version = version_for(tag)
    sha = revision()
    if not rehearsal:
        tagged = subprocess.check_output(["git","rev-parse",f"refs/tags/{tag}^{{commit}}"], cwd=ROOT,text=True).strip()
        if tagged != sha or subprocess.check_output(["git","status","--porcelain"], cwd=ROOT).strip():
            raise ValueError("Release requires the clean tagged commit")
    if output.exists():
        raise ValueError("Choose a new output directory")
    with tempfile.TemporaryDirectory(prefix="ionx-candidate-") as tmp:
        repo = Path(tmp) / "maven"
        gradle(ROOT, [":testReleaseUnitTest", ":lintRelease", ":publishReleasePublicationToSdkRepository",
                      f"-PcandidateRepository={repo}"])
        hashes = manifest(repo, version)
        from inspect_bundle import check
        check(repo, version, ROOT / 'LICENSE')
        aar = next(value for name,value in hashes.items() if name.endswith(".aar"))
        evidence = consumer(str(repo), version, aar)
        output.mkdir(parents=True)
        for name in hashes:
            dest = output / "repository" / name
            dest.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(repo / name, dest)
        evidence.update(tag=tag, revision=sha, rehearsal=rehearsal, files=hashes)
        (output / "candidate.json").write_text(json.dumps(evidence, indent=2)+"\n")
        shutil.copyfile(ROOT / "docs" / "CHANGELOG.md", output / "release-notes.md")
        print(json.dumps(evidence, indent=2))


if __name__ == "__main__":
    parser=argparse.ArgumentParser()
    parser.add_argument("tag")
    parser.add_argument("output",type=Path)
    parser.add_argument("--rehearsal",action="store_true",help="Build local evidence without creating a release tag")
    args=parser.parse_args()
    candidate(args.tag,args.output.resolve(),args.rehearsal)
