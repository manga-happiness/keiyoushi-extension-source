# SPDX-License-Identifier: Apache-2.0
# Adapted from Keiyoushi extensions-source, .github/scripts/publish-repo.py, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
# Changes: reduced to the one extension of this repository; the index is encoded by hand instead of through generated
# protobuf code, the workflow creates the release, and a changed build under a published versionCode fails.
"""Plans and writes the extension store on the `repo` branch: `index.pb`, `index.json` and `release-assets.json`.

    python scripts/publish_repo.py plan --info <keiyoushi-source-info.json> --store <repo branch checkout>
    python scripts/publish_repo.py write --info ... --store ... --repository <owner/name> --apk ... --jar ... --icon ...

`plan` prints `{"action": "none"}` when the store already has this build, `{"action": "publish", "tag": ...}` for a
new version, and fails when the build changed but its versionCode did not grow. `write` updates the store for the
release `plan` named, which must exist already.
"""

import argparse
import gzip
import json
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
STORE_NAME = "Manga Happiness"
STORE_BADGE = "MH"
CONTENT_WARNINGS = {0: "CONTENT_WARNING_UNSPECIFIED", 1: "CONTENT_WARNING_SAFE", 2: "CONTENT_WARNING_MIXED", 3: "CONTENT_WARNING_NSFW"}


class PublishError(Exception):
    pass


def read_properties(path: Path) -> dict[str, str]:
    values = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if line and not line.startswith("#") and "=" in line:
            key, value = line.split("=", 1)
            values[key.strip()] = value.strip()
    return values


def signing_fingerprint(root: Path = ROOT) -> str:
    """The SHA-256 fingerprint of the publishing certificate, as 64 lowercase hex digits."""
    value = read_properties(root / "publish.properties").get("signing.sha256", "").replace(":", "").lower()
    if len(value) != 64 or any(c not in "0123456789abcdef" for c in value):
        raise PublishError("publish.properties: signing.sha256 must be the 64-digit SHA-256 fingerprint of the publishing certificate")
    return value


# Protocol buffers, proto3 wire format, for the messages of scripts/index.proto. Fields go in field-number order and
# default values are left out, as protobuf's deterministic serialization does.

def _varint(value: int) -> bytes:
    if value < 0:
        raise ValueError("negative values are not used by the index")
    out = bytearray()
    while True:
        byte = value & 0x7F
        value >>= 7
        if value:
            out.append(byte | 0x80)
        else:
            out.append(byte)
            return bytes(out)


def _key(field: int, wire_type: int) -> bytes:
    return _varint(field << 3 | wire_type)


def _string(field: int, value: str | None, always: bool = False) -> bytes:
    if value is None or (value == "" and not always):
        return b""
    data = value.encode("utf-8")
    return _key(field, 2) + _varint(len(data)) + data


def _int(field: int, value: int) -> bytes:
    return _key(field, 0) + _varint(value) if value else b""


def _message(field: int, data: bytes) -> bytes:
    return _key(field, 2) + _varint(len(data)) + data


def encode_index(index: dict) -> bytes:
    """Encodes an index, given with the field names of index.proto, in the protobuf wire format."""
    extensions = b""
    for ext in index["extensionList"]["extensions"]:
        resources = _string(1, ext["resources"].get("apkUrl")) + _string(2, ext["resources"].get("iconUrl")) + _string(501, ext["resources"].get("jarUrl"))
        sources = b""
        for source in ext["sources"]:
            body = _int(1, source["id"]) + _string(2, source["name"]) + _string(3, source["language"]) + _string(4, source["homeUrl"])
            body += b"".join(_string(5, url, always=True) for url in source.get("mirrorUrls", []))
            body += _string(7, source.get("message"), always=True)
            sources += _message(8, body)
        body = (
            _string(1, ext["name"])
            + _string(2, ext["packageName"])
            + _message(3, resources)
            + _string(4, ext["extensionLib"])
            + _int(5, ext["versionCode"])
            + _string(6, ext["versionName"])
            + _int(7, ext["contentWarning"])
            + sources
        )
        extensions += _message(1, body)
    contact = _string(1, index["contact"]["website"]) + _string(2, index["contact"].get("discord"), always=True)
    return (
        _string(1, index["name"])
        + _string(2, index["badgeLabel"])
        + _string(3, index["signingKey"])
        + _message(4, contact)
        + _string(5, index.get("iconUrl"), always=True)
        + _message(101, extensions)
    )


def to_json(index: dict) -> str:
    """The index in protobuf's JSON mapping: int64 values as text, enums by name, proto field names."""
    def ext_json(ext: dict) -> dict:
        return {
            **{key: ext[key] for key in ("name", "packageName", "resources", "extensionLib")},
            "versionCode": str(ext["versionCode"]),
            "versionName": ext["versionName"],
            "contentWarning": CONTENT_WARNINGS[ext["contentWarning"]],
            "sources": [{**source, "id": str(source["id"])} for source in ext["sources"]],
        }

    data = {**index, "extensionList": {"extensions": [ext_json(ext) for ext in index["extensionList"]["extensions"]]}}
    return json.dumps(data, indent=2, ensure_ascii=False) + "\n"


def published(store: Path, package: str) -> tuple[int | None, str | None]:
    """The versionCode and content hash the store publishes for [package], or None for each it lacks."""
    version = None
    index_file = store / "index.json"
    if index_file.exists():
        for ext in json.loads(index_file.read_text(encoding="utf-8"))["extensionList"]["extensions"]:
            if ext["packageName"] == package:
                version = int(ext["versionCode"])
    assets_file = store / "release-assets.json"
    hashes = json.loads(assets_file.read_text(encoding="utf-8")) if assets_file.exists() else {}
    return version, hashes.get(package)


def plan(info: dict, store: Path) -> dict:
    version, content_hash = published(store, info["packageName"])
    if version is None:
        return {"action": "publish", "tag": f"v{info['versionName']}"}
    if info["versionCode"] == version:
        if info["contentHash"] == content_hash:
            return {"action": "none"}
        raise PublishError(
            f"{info['packageName']} {info['versionName']} is already published with other contents: raise versionCode in src/all/mangahappiness/build.gradle.kts"
        )
    if info["versionCode"] < version:
        raise PublishError(f"{info['packageName']}: versionCode {info['versionCode']} is lower than the published {version}")
    return {"action": "publish", "tag": f"v{info['versionName']}"}


def build_index(info: dict, repository: str, tag: str, apk_name: str, jar_name: str, fingerprint: str) -> dict:
    releases = f"https://github.com/{repository}/releases/download/{tag}"
    icon_url = f"https://raw.githubusercontent.com/{repository}/repo/icon/{info['packageName']}.png"
    return {
        "name": STORE_NAME,
        "badgeLabel": STORE_BADGE,
        "signingKey": fingerprint,
        "contact": {"website": f"https://github.com/{repository}"},
        "iconUrl": icon_url,
        "extensionList": {
            "extensions": [
                {
                    "name": info["name"],
                    "packageName": info["packageName"],
                    "resources": {"apkUrl": f"{releases}/{apk_name}", "iconUrl": icon_url, "jarUrl": f"{releases}/{jar_name}"},
                    "extensionLib": info["extensionLib"],
                    "versionCode": info["versionCode"],
                    "versionName": info["versionName"],
                    "contentWarning": info["contentWarning"],
                    "sources": [
                        {
                            "id": int(source["id"]),
                            "name": source["name"],
                            "language": source["lang"],
                            "homeUrl": source["baseUrl"],
                            "mirrorUrls": source.get("mirrorUrls", []),
                        }
                        for source in info["sources"]
                    ],
                }
            ]
        },
    }


def write(info: dict, store: Path, repository: str, apk: Path, jar: Path, icon: Path, fingerprint: str) -> None:
    decision = plan(info, store)
    if decision["action"] != "publish":
        raise PublishError(f"{info['packageName']} {info['versionName']} is already in the store")
    index = build_index(info, repository, decision["tag"], apk.name, jar.name, fingerprint)
    store.mkdir(parents=True, exist_ok=True)
    (store / "index.pb").write_bytes(gzip.compress(encode_index(index), compresslevel=9, mtime=0))
    (store / "index.json").write_text(to_json(index), encoding="utf-8", newline="\n")
    assets = store / "release-assets.json"
    hashes = json.loads(assets.read_text(encoding="utf-8")) if assets.exists() else {}
    hashes[info["packageName"]] = info["contentHash"]
    assets.write_text(json.dumps(hashes, indent=2, sort_keys=True) + "\n", encoding="utf-8", newline="\n")
    (store / "icon").mkdir(exist_ok=True)
    shutil.copyfile(icon, store / "icon" / f"{info['packageName']}.png")


def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("command", choices=("plan", "write"))
    parser.add_argument("--info", type=Path, required=True)
    parser.add_argument("--store", type=Path, required=True)
    parser.add_argument("--repository")
    parser.add_argument("--apk", type=Path)
    parser.add_argument("--jar", type=Path)
    parser.add_argument("--icon", type=Path)
    args = parser.parse_args(argv)
    info = json.loads(args.info.read_text(encoding="utf-8"))
    try:
        if args.command == "plan":
            print(json.dumps(plan(info, args.store)))
        else:
            if not all((args.repository, args.apk, args.jar, args.icon)):
                parser.error("write needs --repository, --apk, --jar and --icon")
            write(info, args.store, args.repository, args.apk, args.jar, args.icon, signing_fingerprint())
    except PublishError as failure:
        print(f"publish: {failure}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
