"""Check fail-closed release orchestration without a publishing token or signing key."""
import subprocess
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch
import candidate


class ReleaseGates(unittest.TestCase):
    def test_gradle_cache_lock_retries_only_cleanup(self):
        locked = PermissionError()
        locked.winerror = 32
        with patch("candidate.tempfile.TemporaryDirectory") as temporary, patch("candidate.time.sleep"):
            cleanup = temporary.return_value.cleanup
            cleanup.side_effect = [locked, None]
            with candidate.consumer_workspace():
                pass
            self.assertEqual(cleanup.call_count, 2)
            cleanup.side_effect = PermissionError()
            with self.assertRaises(PermissionError), candidate.consumer_workspace():
                pass

    def test_allowed_versions(self):
        for v in ("1.2.3", "0.2.0-beta01", "0.2.0-SNAPSHOT", "0.2.0-beta01-extra"):
            with patch.object(Path, "read_text", return_value=f'version = "{v}"'):
                if v in ("1.2.3", "0.2.0-beta01"):
                    self.assertEqual(candidate.version_for("v"+v),v)
                else:
                    with self.assertRaises(ValueError):
                        candidate.version_for("v"+v)

    def test_mismatched_tag_stops_before_build(self):
        with patch.object(candidate, "gradle") as build, self.assertRaises(ValueError):
            candidate.candidate("v9.9.9", Path("unused"))
        build.assert_not_called()

    def test_unit_test_failure_blocks_packaging(self):
        with tempfile.TemporaryDirectory() as temp, patch.object(candidate, "gradle") as build:
            build.side_effect = subprocess.CalledProcessError(1, "testReleaseUnitTest")
            output = Path(temp) / "candidate"
            with self.assertRaises(subprocess.CalledProcessError):
                candidate.candidate(self.tag(), output, True)
            self.assertIn(":testReleaseUnitTest", build.call_args.args[1])
            self.assertFalse(output.exists())

    def test_failed_consumer_produces_no_release(self):
        with tempfile.TemporaryDirectory() as temp, patch.object(candidate, "gradle"), \
             patch.object(candidate, "manifest", return_value={"x.aar":"unused"}), patch("inspect_bundle.check"), \
             patch.object(candidate, "consumer", side_effect=subprocess.CalledProcessError(1,"assembleDebug")):
            output = Path(temp) / "candidate"
            with self.assertRaises(subprocess.CalledProcessError):
                candidate.candidate(self.tag(), output, True)
            self.assertFalse(output.exists())

    def test_candidate_archives_documented_changelog(self):
        def package(project, args):
            repo = Path(args[-1].split("=", 1)[1])
            repo.mkdir()
            (repo / "fixture.aar").write_bytes(b"test")

        with tempfile.TemporaryDirectory() as temp, patch.object(candidate, "gradle", side_effect=package), \
             patch.object(candidate, "manifest", return_value={"fixture.aar": "test"}), patch("inspect_bundle.check"), \
             patch.object(candidate, "consumer", return_value={}):
            output = Path(temp) / "candidate"
            with patch.object(candidate, "revision", return_value="test"), patch("builtins.print"):
                candidate.candidate(self.tag(), output, True)
            self.assertEqual((candidate.ROOT / "docs" / "CHANGELOG.md").read_bytes(),
                             (output / "release-notes.md").read_bytes())

    def tag(self):
        import re
        return "v"+re.search(r'^version = "([^"]+)"$',(candidate.ROOT/"build.gradle.kts").read_text(),re.M)[1]


if __name__ == "__main__":
    unittest.main()
