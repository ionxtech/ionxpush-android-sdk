"""One Slack message per approval, final outcome or failed job."""
import json
import os
import re
import sys
import time
import urllib.request
from urllib.error import HTTPError, URLError


def message(stage, status, ref, link):
    label = ref if re.fullmatch(r"v[0-9.]+(?:-beta[0-9]+)?|main", ref) else "SDK"
    if status == "failure":
        title = f"{stage} failed"
        action = "Check the failed step before retrying."
        if stage in ("Validation", "Publication"):
            action = "Check the existing Portal deployment before retrying."
        elif stage == "Install check":
            title = "Published ? install check failed"
            action = "Check Central propagation and the AAR digest before announcing."
        icon = ":x:"
    elif status != "success":
        return None
    elif stage == "Candidate":
        icon, title = ":hourglass_flowing_sand:", "Tests passed ? candidate ready"
        action = "Review the candidate and approve validation."
    elif stage == "Validation":
        icon, title = ":hourglass_flowing_sand:", "Central validated"
        action = "Review the deployment and approve public release."
    elif stage == "Install check":
        icon, title = ":white_check_mark:", "Published and verified"
        action = f"`in.ionxtech:push-android-sdk:{label.removeprefix('v')}`"
    else:
        return None
    return f"{icon} *ionXpush Android {label}* ? {title}\n{action}  <{link}|View run>"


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


if __name__ == "__main__":
    link = f"https://github.com/{os.environ['GITHUB_REPOSITORY']}/actions/runs/{os.environ['GITHUB_RUN_ID']}"
    text = message(sys.argv[1], os.environ["JOB_STATUS"], os.environ["GITHUB_REF_NAME"], link)
    if text:
        send(os.environ["SLACK_WEBHOOK_URL"].strip(), text)
