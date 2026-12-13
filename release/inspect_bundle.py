"""Inspect Maven metadata, notices and nested archives without printing file contents."""
import io
from pathlib import Path
import re
import xml.etree.ElementTree as ET
import zipfile

SECRET = re.compile(rb'-----BEGIN (?:[A-Z ]*PRIVATE KEY(?: BLOCK)?)-----|"type"\s*:\s*"service_account"|ix_enroll_[0-9a-f]{64}|(?:postgres|mysql)://[^\s/:]+:[^\s/@]+@')


def inspect_archive(archive):
    for name in archive.namelist():
        if name.endswith("/"):
            continue
        base = Path(name).name.lower()
        if base in {"local.properties","google-services.json",".env"} or base.endswith((".jks",".keystore",".hprof",".p12")):
            raise ValueError("Local input in release archive")
        data = archive.read(name)
        if SECRET.search(data):
            raise ValueError("Potential credential in release archive")
        if base.endswith(".jar"):
            with zipfile.ZipFile(io.BytesIO(data)) as nested:
                inspect_archive(nested)


def check(repo, version, license_file):
    folder = repo/"in/ionxtech/push-android-sdk"/version
    prefix = folder/f"push-android-sdk-{version}"
    license_bytes = license_file.read_bytes()
    for ext in (".aar","-sources.jar","-javadoc.jar"):
        with zipfile.ZipFile(str(prefix)+ext) as archive:
            inspect_archive(archive)
            if ext==".aar":
                with zipfile.ZipFile(io.BytesIO(archive.read("classes.jar"))) as classes:
                    if classes.read("META-INF/in.ionxtech/push-android-sdk/LICENSE")!=license_bytes:
                        raise ValueError("AAR license mismatch")
            elif archive.read("META-INF/LICENSE")!=license_bytes:
                raise ValueError("Classifier license mismatch")
            if ext=="-javadoc.jar" and "legal/jquery.md" not in archive.namelist():
                raise ValueError("Missing generated Javadoc notices")
    pom=ET.parse(str(prefix)+".pom")
    fields=("name","description","url","developers/developer/name","scm/connection","scm/developerConnection","licenses/license/url")
    for field in fields:
        if not pom.findtext("/".join("{*}"+s for s in field.split("/"))):
            raise ValueError("Missing POM field "+field)
    if SECRET.search(Path(str(prefix)+".pom").read_bytes()) or SECRET.search(Path(str(prefix)+".module").read_bytes()):
        raise ValueError("Potential credential in publication metadata")
