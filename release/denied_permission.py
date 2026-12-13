"""Run the real revoked-permission fixture on an isolated, already booted CI emulator."""
from pathlib import Path
import subprocess

def adb(*args):
    return subprocess.check_output(["adb", *args], text=True)

if __name__ == "__main__":
    sdk = int(adb("shell", "getprop", "ro.build.version.sdk").strip())
    if sdk >= 33:
        app = "com.ionxtech.push.sample"
        apks = Path("sample-app/build/outputs/apk")
        for folder in ("debug", "androidTest/debug"):
            apk, = (apks/folder).glob("*.apk")
            adb("install","-r","-t",str(apk))
        adb("shell","pm","revoke",app,"android.permission.POST_NOTIFICATIONS")
        report = adb("shell","am","instrument","-w","-e","requireDenied","true","-e","class",
                     "com.ionxtech.push.DeviceFixtureTest#blockedPermissionSuppressesFixtureDisplay",
                     app+".test/androidx.test.runner.AndroidJUnitRunner")
        print(report)
        if "OK (1 test)" not in report:
            raise SystemExit("Denied-permission fixture failed")
