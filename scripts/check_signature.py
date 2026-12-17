"""Refuses to publish an APK that the registered certificate did not sign.

Runs `apksigner verify --print-certs` (the command-line tool of apksig, in the Android SDK build tools) and compares
the SHA-256 digest of each signer certificate with `signing.sha256` in `publish.properties`.

Usage: python -I scripts/check_signature.py <apk> [apksigner]
"""

import os
import re
import subprocess
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from publish_repo import PublishError, signing_fingerprint  # noqa: E402

# "Signer #1 certificate ...", "V2 Signer: certificate ..." or, for the signers of a v3.1 scheme,
# "Signer (minSdkVersion=…, maxSdkVersion=…) certificate ...", depending on the build tools; source stamps are not
# signers of the APK.
DIGEST = re.compile(r"^(?:V\d+(?:\.\d+)? )?Signer\b[^\n]*? certificate SHA-256 digest: ([0-9a-fA-F:]+)\s*$", re.MULTILINE)


def signer_digests(output: str) -> list[str]:
    """The distinct signer certificate digests, in the order apksigner prints them."""
    digests = [digest.replace(":", "").lower() for digest in DIGEST.findall(output)]
    return list(dict.fromkeys(digests))


def check(output: str, expected: str) -> None:
    digests = signer_digests(output)
    if not digests:
        # Show the digest lines, which are public, to tell why nothing matched
        lines = "\n".join(line for line in output.splitlines() if "digest" in line)
        raise PublishError(f"apksigner printed no signer certificate:\n{lines}")
    if digests != [expected]:
        raise PublishError(f"the APK is signed by {', '.join(digests)}, not by the publishing certificate {expected}")


def find_apksigner() -> str:
    home = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
    if not home:
        raise PublishError("set ANDROID_HOME to find apksigner")
    name = "apksigner.bat" if os.name == "nt" else "apksigner"
    candidates = sorted(Path(home, "build-tools").glob(f"*/{name}"), key=lambda path: [int(part) for part in re.findall(r"\d+", path.parent.name)])
    if not candidates:
        raise PublishError(f"no apksigner under {home}/build-tools")
    return str(candidates[-1])


def main(argv: list[str]) -> int:
    if not argv:
        print(__doc__, file=sys.stderr)
        return 2
    apk = argv[0]
    try:
        apksigner = argv[1] if len(argv) > 1 else find_apksigner()
        expected = signing_fingerprint()
        result = subprocess.run([apksigner, "verify", "--print-certs", apk], capture_output=True, text=True, check=False)
        if result.returncode != 0:
            raise PublishError(f"apksigner could not verify {apk}: {result.stderr.strip() or result.stdout.strip()}")
        check(result.stdout, expected)
    except PublishError as failure:
        print(f"signature: {failure}", file=sys.stderr)
        return 1
    print(f"signature: {apk} is signed by the publishing certificate")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
