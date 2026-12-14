import unittest
from unittest.mock import patch
from slack_alerts import message, send


class Alerts(unittest.TestCase):
    def test_quiet(self):
        for stage in ("Build", "Android API 33", "Publication"):
            self.assertIsNone(message(stage, "success", "main", "url"))
        self.assertIsNone(message("Candidate", "cancelled", "main", "url"))

    def test_milestones(self):
        for stage, expected in (("Candidate", "approve validation"), ("Validation", "approve public"),
                                ("Install check", "push-android-sdk:0.2.0-beta01")):
            self.assertIn(expected, message(stage, "success", "v0.2.0-beta01", "url"))

    def test_failures(self):
        self.assertIn("existing Portal", message("Publication", "failure", "main", "url"))
        self.assertIn("Published", message("Install check", "failure", "main", "url"))

    def test_webhook_ack(self):
        with patch("urllib.request.urlopen") as post:
            post.return_value.__enter__.return_value.read.return_value = b"ok"
            send("https://hooks.slack.com/services/TEST/TEST/TEST", "test")
            post.assert_called_once()


if __name__ == "__main__":
    unittest.main()
