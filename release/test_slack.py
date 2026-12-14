import os
import unittest
from unittest.mock import patch

from slack_alerts import report, send


class Alerts(unittest.TestCase):
    def setUp(self):
        self.run_info = dict(name="SDK release", id=123, run_number=11,
                             head_sha="abcdef123", head_branch="v0.2.0-beta01", status="in_progress")
        self.job = dict(name="candidate", id=10, status="in_progress",
                        steps=[dict(number=1, name="Run python3 release/candidate.py PRIVATE",
                                    status="completed", conclusion="success")])
        self.seen = {}

    def message(self):
        with patch.dict(os.environ, GITHUB_REPOSITORY="org/sdk"):
            return report(self.run_info, [self.job], self.seen)

    def test_changes_only_and_no_raw_commands(self):
        text = self.message()
        self.assertIn("isolated consumer", text)
        self.assertNotIn("PRIVATE", text)
        self.assertIsNone(self.message())
        self.job.update(status="completed", conclusion="failure")
        self.assertIn("Inspect failed", self.message())

    def test_approval_stages(self):
        self.run_info.update(status="waiting")
        self.assertIn("central-validation", self.message())
        self.job.update(name="validate", conclusion="success")
        self.assertIn("central-publication", self.message())

    def test_candidate_only(self):
        self.run_info.update(status="completed", conclusion="success")
        self.job.update(conclusion="success")
        self.assertIn("Candidate only", self.message())

    def test_webhook_ack(self):
        with patch("urllib.request.urlopen") as post:
            post.return_value.__enter__.return_value.read.return_value = b"ok"
            send("https://hooks.slack.com/services/TEST/TEST/TEST", "test")
            post.assert_called_once()


if __name__ == "__main__":
    unittest.main()
