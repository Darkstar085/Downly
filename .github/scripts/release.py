#!/usr/bin/env python3
import hashlib
import html
import json
import os
import re
import shutil
import subprocess
import sys
from pathlib import Path
from urllib import request

def run(command):
    print("$ " + " ".join(command), flush=True)
    subprocess.run(command, check=True)

def output(command):
    return subprocess.check_output(command, text=True).strip()

def version_info():
    text = Path("app/build.gradle.kts").read_text(encoding="utf-8")
    match = re.search(r'versionName = "([^"]+)"', text)
    if not match:
        raise SystemExit("Could not determine app versionName.")
    version = match.group(1)
    return version, f"v{version}", f"Downly_v{version}.apk"

def apk_path():
    return Path(os.environ.get("GITHUB_WORKSPACE", ".")) / version_info()[2]

def validate(requested=""):
    version, _, _ = version_info()
    if requested and requested != version:
        raise SystemExit(f"Requested version {requested!r} does not match app version {version!r}.")
    if not re.fullmatch(r"[0-9]+(?:\.[0-9]+){1,3}(?:[-+][A-Za-z0-9.-]+)?", version):
        raise SystemExit("Use a semantic version such as 1.0 or 1.2.3.")
    print(f"Release version validated: {version}")

def build():
    run(["chmod", "+x", "./gradlew"])
    run(["./gradlew", "assembleRelease", "--stacktrace"])
    candidates = sorted(Path("app/build/outputs/apk/release").glob("*.apk"))
    if not candidates:
        raise SystemExit("No release APK was produced.")
    target = apk_path()
    shutil.copy2(candidates[0], target)
    print(f"Release APK: {target} ({target.stat().st_size} bytes)")

def verify():
    target = apk_path()
    if not target.is_file() or target.stat().st_size == 0:
        raise SystemExit(f"Release APK is missing or empty: {target}")
    sdk_root = os.environ.get("ANDROID_SDK_ROOT") or os.environ.get("ANDROID_HOME")
    if not sdk_root:
        raise SystemExit("Android SDK root is not configured.")
    candidates = []
    for path in (Path(sdk_root) / "build-tools").glob("*/apksigner"):
        match = re.search(r"/build-tools/([0-9]+(?:\.[0-9]+)*)/", str(path))
        if path.is_file() and match:
            candidates.append((tuple(int(x) for x in match.group(1).split(".")), path))
    if not candidates:
        raise SystemExit("Android Build Tools apksigner was not found.")
    signer = sorted(candidates, key=lambda item: item[0])[-1][1]
    run([str(signer), "verify", "--verbose", str(target)])
    run([str(signer), "verify", "--print-certs", str(target)])

def release_tags():
    repo = os.environ["GITHUB_REPOSITORY"]
    text = output(["gh", "release", "list", "--repo", repo, "--limit", "100", "--json", "tagName", "--jq", ".[].tagName"])
    return [line for line in text.splitlines() if line]

SKIP_COMMIT_TYPES = {"chore", "ci", "build", "docs", "test"}
SKIP_NOTE_PREFIXES = (
    "prepare downly",
    "prepare for ",
    "bump version",
    "update apk download badge",
    "update download badge",
    "commit generated download json",
)

def notes():
    _, tag, _ = version_info()
    tags = release_tags()
    previous = next((item for item in tags if item != tag), "")
    range_value = f"{previous}..HEAD" if previous else "HEAD"
    commits = output(["git", "log", range_value, "--no-merges", "--pretty=format:%s"]).splitlines()
    entries, seen = [], set()
    for subject in commits:
        if ":" not in subject:
            continue
        prefix, raw_item = subject.split(":", 1)
        commit_type = re.split(r"[(<!]", prefix, maxsplit=1)[0].strip().lower()
        if commit_type in SKIP_COMMIT_TYPES:
            continue
        item = raw_item.strip()
        lower = item.lower()
        if not item or lower.startswith(SKIP_NOTE_PREFIXES) or lower in seen:
            continue
        seen.add(lower)
        entries.append(f"- {item[0].upper()}{item[1:]}")
    if not entries:
        entries.append("- Maintenance and improvements.")
    if previous:
        entries += ["", f"**Full Changelog:** https://github.com/{os.environ['GITHUB_REPOSITORY']}/compare/{previous}...{tag}"]
    Path("RELEASE_NOTES.md").write_text("## What's new\n\n" + "\n".join(entries) + "\n", encoding="utf-8")
    print(Path("RELEASE_NOTES.md").read_text(encoding="utf-8"))

def manifest():
    version, tag, filename = version_info()
    apk = apk_path()
    if not apk.is_file():
        raise SystemExit(f"Release APK is missing: {apk}")
    payload = {
        "version": version,
        "tag": tag,
        "name": f"Downly {version}",
        "description": Path("RELEASE_NOTES.md").read_text(encoding="utf-8"),
        "download_url": f"https://github.com/{os.environ['GITHUB_REPOSITORY']}/releases/download/{tag}/{filename}",
        "size": apk.stat().st_size,
        "sha256": hashlib.sha256(apk.read_bytes()).hexdigest(),
        "published_at": output(["date", "-u", "+%Y-%m-%dT%H:%M:%SZ"])
    }
    Path("app-release.json").write_text(json.dumps(payload, indent=2) + "\n", encoding="utf-8")
    print("Generated app-release.json")

def release():
    _, tag, _ = version_info()
    apk, manifest_file = apk_path(), Path("app-release.json")
    repo = os.environ["GITHUB_REPOSITORY"]
    if not apk.is_file() or not manifest_file.is_file():
        raise SystemExit("Release APK or update manifest is missing.")
    view = subprocess.run(["gh", "release", "view", tag, "--repo", repo], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    if view.returncode == 0:
        raise SystemExit(f"Release {tag} already exists. Bump app version before publishing.")
    run(["gh", "release", "create", tag, str(apk), str(manifest_file), "--repo", repo, "--title", f"Downly {version_info()[0]}", "--notes-file", "RELEASE_NOTES.md", "--latest"])

def split_messages(lines, max_chars=3300):
    chunks, current, current_length = [], [], 0
    for line in lines:
        parts = [line[i:i + max_chars] for i in range(0, len(line), max_chars)] or [""]
        for part in parts:
            if current and current_length + len(part) + 1 > max_chars:
                chunks.append("\n".join(current))
                current, current_length = [], 0
            current.append(part)
            current_length += len(part) + 1
    if current:
        chunks.append("\n".join(current))
    return chunks

def notify():
    token = os.environ.get("TELEGRAM_BOT_TOKEN", "").strip()
    chat_id = os.environ.get("TELEGRAM_CHAT_ID", "").strip()
    if not token or not chat_id:
        print("Skipping Telegram notification (TELEGRAM_BOT_TOKEN or TELEGRAM_CHAT_ID not set).")
        return

    version, tag, _ = version_info()
    repo = os.environ["GITHUB_REPOSITORY"]
    previous = next((item for item in release_tags() if item != tag), "")
    prev_version = previous.lstrip("v")
    version_line = (
        f"<code>{html.escape(prev_version)}</code> ➜ <code>{html.escape(version)}</code>"
        if prev_version
        else f"<code>{html.escape(version)}</code>"
    )

    notes_path = Path("RELEASE_NOTES.md")
    bullets = []
    if notes_path.is_file():
        for line in notes_path.read_text(encoding="utf-8").splitlines():
            stripped = line.strip()
            if stripped.startswith("- "):
                item = stripped[2:].strip()
                if item.lower().startswith(SKIP_NOTE_PREFIXES):
                    continue
                bullets.append(f"• {html.escape(item)}")

    if not bullets:
        bullets = ["• Bug fixes and performance improvements"]
    elif len(bullets) > 8:
        extra = len(bullets) - 8
        bullets = bullets[:8] + [f"• <i>…and {extra} more improvements</i>"]

    changelog_chunks = split_messages(bullets)
    target = apk_path()
    size_line = (
        f"\n📦 <b>APK Size:</b> <code>{target.stat().st_size / (1024 * 1024):.1f} MB</code>"
        if target.is_file()
        else ""
    )

    header = (
        "⬇️ <b>Downly Update Available!</b>\n\n"
        "<i>A new version of Downly is ready to download.</i>\n\n"
        f"🚀 <b>Version:</b> {version_line}"
        f"{size_line}\n\n"
    )
    messages = [
        header + "📝 <b>What's New</b>\n" + changelog_chunks[0],
        *[
            f"📝 <b>What's New (continued {index}/{len(changelog_chunks) - 1})</b>\n\n{chunk}"
            for index, chunk in enumerate(changelog_chunks[1:], start=1)
        ],
    ]

    for index, message in enumerate(messages):
        payload = {
            "chat_id": chat_id,
            "text": message,
            "parse_mode": "HTML",
            "disable_web_page_preview": True,
        }
        if index == 0:
            payload["reply_markup"] = {
                "inline_keyboard": [
                    [
                        {
                            "text": f"⬇️ Download v{version}",
                            "url": f"https://github.com/{repo}/releases/tag/{tag}",
                        }
                    ]
                ]
            }
        req = request.Request(
            f"https://api.telegram.org/bot{token}/sendMessage",
            data=json.dumps(payload).encode("utf-8"),
            headers={"Content-Type": "application/json"},
            method="POST",
        )
        with request.urlopen(req, timeout=20) as resp:
            body = json.loads(resp.read().decode("utf-8"))
            if not body.get("ok"):
                raise SystemExit(f"Telegram API error: {body}")
    print("Telegram update notification sent.")

if __name__ == "__main__":
    stage = sys.argv[1] if len(sys.argv) > 1 else ""
    if stage == "validate": validate(sys.argv[2] if len(sys.argv) > 2 else "")
    elif stage == "build": build()
    elif stage == "verify": verify()
    elif stage == "notes": notes()
    elif stage == "manifest": manifest()
    elif stage == "release": release()
    elif stage == "notify": notify()
    else: raise SystemExit("Usage: release.py {validate|build|verify|notes|manifest|release|notify} [version]")
