"""Read only SDK workflow metadata. Never send command lines, logs or artifacts."""
import json
import os
import re
import subprocess
import time
import urllib.request
from urllib.error import HTTPError, URLError

STAGES = {
    "build": ("Build and tests", "Run Android API 23, 33 and 36 checks on trusted builds."),
    "candidate": ("Maven candidate", "Review checksums and the isolated consumer build."),
    "validate": ("Central validation", "Review the validated deployment before approving central-publication."),
    "publish": ("Central publication", "Verify propagation, AAR checksum and sample launch."),
    "public-consumer": ("Published SDK smoke test", "Confirm the release notes and installation guide."),
}
STEPS = [
    ("wrapper-validation", "Wrapper integrity"), ("setup-java", "JDK 21"),
    ("sdkmanager", "Android toolchain"), ("check_wrapper.py", "Wrapper pins"),
    ("test_gates.py", "Release gate tests"), ("lintRelease", "Lint, unit tests, AAR and sample"),
    ("emulator access", "Emulator setup"), ("emulator-runner", "Device checks and R8"),
    ("candidate.py", "Maven packaging and isolated consumer"), ("sha256sum", "Manifest hash"),
    ("upload-artifact", "Archive evidence"), ("download-artifact", "Download candidate"),
    ("portal.py validate", "Sign, upload and verify staged files"),
    ("portal.py publish", "Promote approved deployment"),
    ("checkout", "Checkout"), ("Set up job", "Runner setup"), ("Complete job", "Runner cleanup"),
]


def stage(job):
    name = job["name"].split(" / ")[-1]
    device = re.fullmatch(r"devices \((23|33|36)\)", name)
    if device:
        return "Android API " + device[1], "Finish the device matrix before proceeding."
    return STAGES.get(name, ("SDK job", "Review the run in GitHub."))


def step_label(job, step):
    name = step["name"]
    if name.startswith("Post "):
        return "Cleanup " + str(step["number"])
    if job["name"] == "public-consumer" and "emulator-runner" in name:
        return "Central resolution and launch"
    return next((label for key, label in STEPS if key in name), "Step " + str(step["number"]))


def result(item):
    return item.get("conclusion") or item["status"]


def report(run, jobs, seen, final=False):
    lines = []
    todo = []
    release = run["name"] == "SDK release"
    tag = run.get("head_branch") or ""
    ref = tag if re.fullmatch(r"v[0-9.]+(?:-beta[0-9]+)?|main", tag) else "build"
    title = f"*ionXpush Android · {run['name']} · {ref}*  `{run['head_sha'][:7]}`"
    if seen.get("run") != result(run):
        lines.append("Run " + result(run))
        seen["run"] = result(run)
    for job in jobs:
        name, after = stage(job)
        status = result(job)
        details = []
        for s in job.get("steps", []):
            key = (job["id"], s["number"])
            state = result(s)
            if state not in ("queued", "pending") and seen.get(key) != state:
                details.append(step_label(job, s) + " " + state)
                seen[key] = state
        if seen.get(job["id"]) == status and not details:
            continue
        seen[job["id"]] = status
        if final and status == "success":
            details = []
        lines.append(f"*{name}* — {status}" + ("\n" + " · ".join(details) if details else ""))
        if status == "success":
            todo.append(after)
    if not lines:
        return None
    if any(result(j) in ("failure", "timed_out", "cancelled") for j in jobs) or (
            run["status"] == "completed" and result(run) != "success"):
        next_step = "Inspect failed or cancelled jobs. Check Portal status before retrying an upload."
    elif run["status"] == "completed":
        passed = {j["name"] for j in jobs if result(j) == "success"}
        if "public-consumer" in passed:
            next_step = "Published and verified. Share the dependency and release notes."
        elif "publish" in passed:
            next_step = "Verify the published dependency from Maven Central."
        elif release and "candidate" in passed:
            next_step = "Candidate only. Review the manifest and check for a queued validation run before dispatching."
        elif release:
            next_step = "Check tag eligibility. No candidate was produced."
        else:
            next_step = "Review the checks and release readiness. No deployment requested."
    elif run["status"] == "waiting" or any(result(j) == "waiting" for j in jobs):
        approved = any(j["name"] == "validate" and result(j) == "success" for j in jobs)
        next_step = ("Review central-publication. Approval makes this release public." if approved else
                     "Review central-validation. Approval signs and uploads for validation only.")
    elif any(j["name"] == "candidate" and result(j) == "in_progress" for j in jobs):
        next_step = "Wait for the isolated consumer and review the candidate checksums."
    elif todo:
        next_step = todo[-1]
    else:
        next_step = "Follow the active steps in GitHub."
    link = f"https://github.com/{os.environ['GITHUB_REPOSITORY']}/actions/runs/{run['id']}"
    return title + "\n" + "\n".join(lines) + f"\n*Next* — {next_step}\n<{link}|Open run #{run['run_number']}>"


def send(url, message):
    if not re.fullmatch(r"https://hooks\.slack\.com/services/[A-Za-z0-9_/-]+", url):
        raise SystemExit("Check SLACK_WEBHOOK_URL configuration")
    data = json.dumps(dict(text=message, unfurl_links=False, unfurl_media=False)).encode()
    for attempt in range(3):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, data, {"Content-Type":"application/json"}), timeout=15) as r:
                if r.read().strip() != b"ok":
                    raise SystemExit("Slack did not acknowledge delivery")
                return
        except HTTPError as error:
            if error.code != 429 or attempt == 2:
                raise SystemExit(f"Slack returned HTTP {error.code}") from None
            time.sleep(int(error.headers.get("Retry-After", "5")))
        except (URLError, TimeoutError):
            raise SystemExit("Slack connection failed") from None


def main():
    url = os.environ.pop("SLACK_WEBHOOK_URL").strip()
    run_id = int(os.environ["RUN_ID"])
    base = f"repos/{os.environ['GITHUB_REPOSITORY']}/actions/runs/{run_id}"
    def get(path):
        return json.loads(subprocess.check_output(["gh", "api", base + path]))
    seen = {}
    event = os.environ.get("EVENT")
    for _ in range(340):
        run = get("")
        if run["path"] not in (".github/workflows/checks.yml", ".github/workflows/release.yml"):
            raise SystemExit("Expected an SDK workflow")
        complete = run["status"] == "completed"
        if event == "in_progress" and complete:
            return
        jobs = get("/jobs?per_page=100")["jobs"]
        message = report(run, jobs, seen, final=event == "completed")
        if message:
            send(url, message)
        if complete or event == "completed":
            return
        time.sleep(20)


if __name__ == "__main__":
    main()
