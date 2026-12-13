"""Check the Gradle wrapper before executing it (hashes from services.gradle.org)."""
from hashlib import sha256
from pathlib import Path

root = Path(__file__).resolve().parents[1] / "gradle/wrapper"
jar = sha256((root / "gradle-wrapper.jar").read_bytes()).hexdigest()
properties = (root / "gradle-wrapper.properties").read_text().splitlines()
expected = {
    r"distributionUrl=https\://services.gradle.org/distributions/gradle-8.13-bin.zip",
    "distributionSha256Sum=20f1b1176237254a6fc204d8434196fa11a4cfb387567519c61556e8710aed78",
}
if jar != "81a82aaea5abcc8ff68b3dfcb58b3c3c429378efd98e7433460610fecd7ae45f" or not expected.issubset(properties):
    raise SystemExit("Unexpected Gradle wrapper or distribution pin")
print("Gradle 8.13 wrapper and distribution pin verified")
