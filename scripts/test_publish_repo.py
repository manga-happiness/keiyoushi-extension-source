import gzip
import json
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import check_signature  # noqa: E402
import publish_repo  # noqa: E402
from publish_repo import PublishError  # noqa: E402

FINGERPRINT = "ab" * 32
PACKAGE = "eu.kanade.tachiyomi.extension.all.mangahappiness"


def info(version_code: int = 106001, content_hash: str = "c" * 64) -> dict:
    return {
        "module": "all.mangahappiness",
        "theme": None,
        "packageName": PACKAGE,
        "name": "Manga Happiness",
        "versionCode": version_code,
        "versionName": f"1.6.{version_code - 106000}",
        "extensionLib": "1.6",
        "contentWarning": 2,
        "sources": [{"id": 1883543231580039803, "name": "Manga Happiness", "lang": "all", "baseUrl": "http://127.0.0.1:8080"}],
        "contentHash": content_hash,
    }


def decode(data: bytes) -> dict[int, list]:
    """A minimal protobuf reader: field number to its values (int for varints, bytes for length-delimited)."""
    fields: dict[int, list] = {}
    position = 0

    def varint() -> int:
        nonlocal position
        result = shift = 0
        while True:
            byte = data[position]
            position += 1
            result |= (byte & 0x7F) << shift
            shift += 7
            if not byte & 0x80:
                return result

    while position < len(data):
        key = varint()
        field, wire_type = key >> 3, key & 7
        if wire_type == 0:
            fields.setdefault(field, []).append(varint())
        elif wire_type == 2:
            length = varint()
            fields.setdefault(field, []).append(data[position:position + length])
            position += length
        else:
            raise AssertionError(f"unexpected wire type {wire_type}")
    return fields


class PublishRepoTest(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.root = Path(self.directory.name)
        self.store = self.root / "store"
        self.icon = self.root / "icon.png"
        self.icon.write_bytes(b"\x89PNG icon")

    def tearDown(self):
        self.directory.cleanup()

    def publish(self, build: dict, store: Path | None = None) -> None:
        publish_repo.write(build, store or self.store, "owner/repo", Path("ext.apk"), Path("ext.jar"), self.icon, FINGERPRINT)

    def test_first_version_is_published(self):
        self.assertEqual(publish_repo.plan(info(), self.store), {"action": "publish", "tag": "v1.6.1"})

    def test_push_without_a_new_version(self):
        self.publish(info())
        self.assertEqual(publish_repo.plan(info(), self.store), {"action": "none"})

    def test_new_version(self):
        self.publish(info())
        self.assertEqual(publish_repo.plan(info(106002, "d" * 64), self.store), {"action": "publish", "tag": "v1.6.2"})

    def test_code_changed_without_a_version_bump(self):
        self.publish(info())
        with self.assertRaisesRegex(PublishError, "already published with other contents"):
            publish_repo.plan(info(content_hash="d" * 64), self.store)

    def test_lower_version_fails(self):
        self.publish(info(106002))
        with self.assertRaisesRegex(PublishError, "lower than the published"):
            publish_repo.plan(info(106001), self.store)

    def test_published_version_is_never_rewritten(self):
        self.publish(info())
        with self.assertRaisesRegex(PublishError, "already in the store"):
            self.publish(info())

    def test_store_bytes_are_reproducible(self):
        other = self.root / "other"
        self.publish(info())
        self.publish(info(), other)
        for name in ("index.pb", "index.json", "release-assets.json", f"icon/{PACKAGE}.png"):
            self.assertEqual((self.store / name).read_bytes(), (other / name).read_bytes(), name)

    def test_index_pb_lists_the_extension(self):
        self.publish(info())
        index = decode(gzip.decompress((self.store / "index.pb").read_bytes()))
        self.assertEqual(index[1], [b"Manga Happiness"])
        self.assertEqual(index[2], [b"MH"])
        self.assertEqual(index[3], [FINGERPRINT.encode()])
        self.assertEqual(decode(index[4][0])[1], [b"https://github.com/owner/repo"])
        self.assertEqual(index[5], [f"https://raw.githubusercontent.com/owner/repo/repo/icon/{PACKAGE}.png".encode()])
        extension = decode(decode(index[101][0])[1][0])
        self.assertEqual(extension[1], [b"Manga Happiness"])
        self.assertEqual(extension[2], [PACKAGE.encode()])
        self.assertEqual(extension[4], [b"1.6"])
        self.assertEqual(extension[5], [106001])
        self.assertEqual(extension[6], [b"1.6.1"])
        self.assertEqual(extension[7], [2])
        resources = decode(extension[3][0])
        self.assertEqual(resources[1], [b"https://github.com/owner/repo/releases/download/v1.6.1/ext.apk"])
        self.assertEqual(resources[501], [b"https://github.com/owner/repo/releases/download/v1.6.1/ext.jar"])
        source = decode(extension[8][0])
        self.assertEqual(source[1], [1883543231580039803])
        self.assertEqual(source[2], [b"Manga Happiness"])
        self.assertEqual(source[3], [b"all"])
        self.assertEqual((self.store / f"icon/{PACKAGE}.png").read_bytes(), b"\x89PNG icon")

    def test_index_json_mirrors_the_index(self):
        self.publish(info())
        index = json.loads((self.store / "index.json").read_text(encoding="utf-8"))
        extension = index["extensionList"]["extensions"][0]
        self.assertEqual(extension["versionCode"], "106001")
        self.assertEqual(extension["contentWarning"], "CONTENT_WARNING_MIXED")
        self.assertEqual(extension["sources"][0]["id"], "1883543231580039803")
        self.assertEqual(json.loads((self.store / "release-assets.json").read_text(encoding="utf-8")), {PACKAGE: "c" * 64})

    def test_fingerprint_must_be_set(self):
        (self.root / "publish.properties").write_text("signing.sha256=\n", encoding="utf-8")
        with self.assertRaisesRegex(PublishError, "signing.sha256"):
            publish_repo.signing_fingerprint(self.root)
        (self.root / "publish.properties").write_text("signing.sha256=" + ":".join(["AB"] * 32) + "\n", encoding="utf-8")
        self.assertEqual(publish_repo.signing_fingerprint(self.root), FINGERPRINT)


class CheckSignatureTest(unittest.TestCase):
    OUTPUT = "Signer #1 certificate DN: CN=Android Debug, O=Android, C=US\nSigner #1 certificate SHA-256 digest: {digest}\n"

    def test_registered_certificate_passes(self):
        check_signature.check(self.OUTPUT.format(digest=FINGERPRINT), FINGERPRINT)

    def test_other_certificate_is_refused(self):
        with self.assertRaisesRegex(PublishError, "not by the publishing certificate"):
            check_signature.check(self.OUTPUT.format(digest="cd" * 32), FINGERPRINT)

    def test_v31_signer_lines_are_read(self):
        output = (
            f"Signer (minSdkVersion=24, maxSdkVersion=32) certificate SHA-256 digest: {FINGERPRINT}\n"
            f"Signer (minSdkVersion=33, maxSdkVersion=2147483647) certificate SHA-256 digest: {FINGERPRINT.upper()}\n"
        )
        check_signature.check(output, FINGERPRINT)

    def test_scheme_prefixed_signer_lines_are_read(self):
        check_signature.check(f"V2 Signer: certificate DN: CN=Someone\nV2 Signer: certificate SHA-256 digest: {FINGERPRINT}\n", FINGERPRINT)

    def test_output_without_signers_is_refused(self):
        with self.assertRaisesRegex(PublishError, "no signer"):
            check_signature.check("DOES NOT VERIFY\n", FINGERPRINT)


if __name__ == "__main__":
    unittest.main()
