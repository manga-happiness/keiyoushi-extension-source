import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import provenance  # noqa: E402

REVISION = "f8f1cfa97451f0920ede37d9c9e092fc859abe65"
OTHER = "0" * 40


def header(path: str, revision: str = REVISION) -> str:
    return (
        "// SPDX-License-Identifier: Apache-2.0\n"
        f"// Adapted from Keiyoushi extensions-source, {path}, {revision}; Keiyoushi/Tachiyomi contributors.\n"
        "// Changes: none, copied as is.\n"
    )


class ProvenanceTest(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.root = Path(self.directory.name)
        (self.root / "upstream.properties").write_text(f"keiyoushi.revision={REVISION}\n", encoding="utf-8")
        self.write("core/src/A.kt", header("core/src/A.kt") + "package a\n")

    def tearDown(self):
        self.directory.cleanup()

    def write(self, relative: str, text: str) -> None:
        file = self.root / relative
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_text(text, encoding="utf-8")

    def test_tree_with_headers_passes(self):
        self.assertEqual(provenance.check(self.root), [])

    def test_other_revision_fails(self):
        self.write("core/src/B.kt", header("core/src/B.kt", OTHER) + "package b\n")
        self.assertEqual(provenance.check(self.root), [f"core/src/B.kt: cites revision {OTHER}, not {REVISION}"])

    def test_missing_header_fails(self):
        self.write("stub/src/C.kt", "package c\n")
        self.assertEqual(provenance.check(self.root), ["stub/src/C.kt: no SPDX-License-Identifier: Apache-2.0 header"])

    def test_wrong_upstream_path_fails(self):
        self.write("core/src/D.kt", header("core/src/Other.kt") + "package d\n")
        self.assertIn("core/src/D.kt: the header names core/src/Other.kt as its upstream path", provenance.check(self.root))

    def test_header_wrapped_by_a_formatter_passes(self):
        path = "stub/src/main/java/androidx/preference/Preference.java"
        wrapped = header(path).replace(f"{path}, ", f"{path},\n// ")
        self.write(path, wrapped + "package androidx.preference;\n")
        self.assertEqual(provenance.check(self.root), [])

    def test_generated_build_directories_are_skipped(self):
        self.write("core/build/generated/E.kt", "package e\n")
        self.assertEqual(provenance.check(self.root), [])

    def test_binary_listed_in_reuse_passes(self):
        (self.root / "gradle/wrapper").mkdir(parents=True)
        (self.root / "gradle/wrapper/gradle-wrapper.jar").write_bytes(b"PK\x03\x04")
        self.write(
            "REUSE.toml",
            f"version = 1\n# Adapted from Keiyoushi extensions-source, same paths, {REVISION}; Keiyoushi.\n"
            '[[annotations]]\npath = ["gradle/wrapper/gradle-wrapper.jar"]\nSPDX-License-Identifier = "Apache-2.0"\n',
        )
        self.assertEqual(provenance.check(self.root), [])

    def test_binary_not_listed_in_reuse_fails(self):
        (self.root / "gradle/wrapper").mkdir(parents=True)
        (self.root / "gradle/wrapper/gradle-wrapper.jar").write_bytes(b"PK\x03\x04\xff\xfe")
        self.assertEqual(
            provenance.check(self.root),
            ["gradle/wrapper/gradle-wrapper.jar: no SPDX-License-Identifier: Apache-2.0 header"],
        )

    def test_adapted_script_elsewhere_must_cite_the_pinned_revision(self):
        self.write("scripts/publish.py", header(".github/scripts/publish-repo.py", OTHER).replace("//", "#"))
        self.assertEqual(provenance.check(self.root), [f"scripts/publish.py: cites revision {OTHER}, not {REVISION}"])

    def test_original_file_elsewhere_is_not_checked(self):
        self.write("src/all/mangahappiness/src/Source.kt", "package mine\n")
        self.assertEqual(provenance.check(self.root), [])


if __name__ == "__main__":
    unittest.main()
