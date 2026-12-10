#!/usr/bin/env python3
"""
Serverless GitHub-to-Telegram Release Sync Script.

Fetches the latest GitHub releases for tracked client applications
(KUMO Android Universal, v2rayN Windows, v2rayN Linux), verifies integrity,
uploads binaries up to 2 GB via Telethon MTProto to the target Telegram channel,
and updates manifest.json for zero-bandwidth bot delivery.
"""

from __future__ import annotations

import argparse
import asyncio
import hashlib
import html
import json
import os
import re
import sys
import tempfile
import urllib.error
import urllib.request
from datetime import datetime, timezone
from pathlib import Path
from typing import Any


APP_SPECS: dict[str, dict[str, Any]] = {
    "kumo_android": {
        "repo": "TheMRVX/kumo",
        "title_fa": "☁️ KUMO VPN (اندروید)",
        "hashtag": "#kumo_android",
        "asset_regex": r"^KUMO_[^-]+_universal\.apk$",
        "exclude_substrings": ("-fdroid",),
    },
    "v2rayn_windows": {
        "repo": "2dust/v2rayN",
        "title_fa": "💻 v2rayN (ویندوز)",
        "hashtag": "#v2rayn_windows",
        "asset_exact": "v2rayN-windows-64-desktop.zip",
    },
    "v2rayn_linux": {
        "repo": "2dust/v2rayN",
        "title_fa": "🐧 v2rayN (لینوکس)",
        "hashtag": "#v2rayn_linux",
        "asset_exact": "v2rayN-linux-64.deb",
    },
}


def select_release_asset(app_key: str, assets: list[dict[str, Any]]) -> dict[str, Any] | None:
    """Select the target release asset for an app_key from GitHub release assets."""
    spec = APP_SPECS.get(app_key)
    if not spec or not assets:
        return None

    exact = spec.get("asset_exact")
    if exact:
        for asset in assets:
            if asset.get("name") == exact:
                return asset
        return None

    pattern = spec.get("asset_regex")
    excludes = spec.get("exclude_substrings", ())
    if pattern:
        regex = re.compile(pattern)
        for asset in assets:
            name = asset.get("name", "")
            if any(ex in name for ex in excludes):
                continue
            if regex.match(name):
                return asset
    return None


def should_sync_asset(
    existing_entry: dict[str, Any] | None,
    tag: str,
    asset_name: str,
    size_bytes: int,
    force: bool = False,
) -> bool:
    """Return True if the asset has changed or force=True."""
    if force or not existing_entry:
        return True
    return not (
        existing_entry.get("tag") == tag
        and existing_entry.get("asset_name") == asset_name
        and int(existing_entry.get("size_bytes") or 0) == int(size_bytes or 0)
        and int(existing_entry.get("message_id") or 0) > 0
    )


def verify_sha256_from_sums(sums_text: str, asset_name: str, actual_sha256: str) -> bool:
    """Verify actual_sha256 against a SHA256SUMS.txt file if the asset is listed."""
    expected = None
    for line in sums_text.splitlines():
        parts = line.strip().split()
        if len(parts) >= 2:
            digest = parts[0].strip().lower()
            fname = parts[-1].lstrip("*").strip()
            if fname == asset_name:
                expected = digest
                break
    if expected is None:
        return True
    return expected == actual_sha256.lower()


def build_channel_caption(
    app_key: str,
    tag: str,
    asset_name: str = "",
    size_bytes: int = 0,
    sha256: str = "",
    is_first_release: bool = False,
) -> str:
    """Build a concise, UX-friendly Persian HTML caption for @KUMO_VPN_NEWS."""
    spec = APP_SPECS[app_key]
    safe_tag = html.escape(tag)

    if app_key == "kumo_android" and is_first_release:
        return (
            "☁️ <b>انتشار KUMO VPN برای اندروید</b>\n\n"
            "پس از ماه‌ها طراحی و توسعه، نسخهٔ اولیه <b>KUMO VPN</b> با رابط کاربری کاملاً بازطراحی‌شده، "
            "سرعت بالا و تمرکز بر سادگی و پایداری آمادهٔ دریافت است.\n\n"
            f"▫️ نسخه: <code>{safe_tag}</code>\n\n"
            "ℹ️ <b>نکته حین نصب:</b>\n"
            "در برخی گوشی‌ها، Google Play Protect پیش از نصب فایل را اسکن می‌کند؛ "
            "پس از اتمام اسکن و نمایش پیام «This app looks safe»، روی <b>Install</b> بزنید.\n\n"
            f"{spec['hashtag']}"
        )

    if app_key == "kumo_android":
        return (
            "☁️ <b>نسخه جدید KUMO VPN (اندروید)</b>\n"
            f"▫️ نسخه: <code>{safe_tag}</code>\n\n"
            f"{spec['hashtag']}"
        )

    return (
        f"<b>{html.escape(spec['title_fa'])}</b>\n"
        f"▫️ نسخه: <code>{safe_tag}</code>\n\n"
        f"{spec['hashtag']}"
    )


def _github_headers() -> dict[str, str]:
    headers = {
        "Accept": "application/vnd.github+json",
        "User-Agent": "kumo-release-sync/1.0",
    }
    token = os.getenv("GITHUB_TOKEN", "").strip()
    if token:
        headers["Authorization"] = f"Bearer {token}"
    return headers


def fetch_latest_release(repo: str) -> dict[str, Any]:
    """Fetch the latest non-draft GitHub release metadata for repo."""
    url = f"https://api.github.com/repos/{repo}/releases/latest"
    req = urllib.request.Request(url, headers=_github_headers())
    with urllib.request.urlopen(req, timeout=30) as resp:
        return json.loads(resp.read().decode("utf-8"))


def download_file_with_sha256(url: str, dest_path: Path) -> str:
    """Stream-download a URL to dest_path and return its hex SHA-256."""
    req = urllib.request.Request(url, headers=_github_headers())
    hasher = hashlib.sha256()
    with urllib.request.urlopen(req, timeout=300) as resp, open(dest_path, "wb") as out:
        while True:
            chunk = resp.read(1024 * 1024)
            if not chunk:
                break
            out.write(chunk)
            hasher.update(chunk)
    return hasher.hexdigest()


def download_text_optional(url: str) -> str | None:
    """Download a small text file (e.g. SHA256SUMS.txt), returning None on failure."""
    try:
        req = urllib.request.Request(url, headers=_github_headers())
        with urllib.request.urlopen(req, timeout=30) as resp:
            return resp.read().decode("utf-8", errors="replace")
    except Exception:
        return None


async def upload_to_telegram(
    api_id: int,
    api_hash: str,
    bot_token: str,
    channel: str,
    file_path: Path,
    caption: str,
) -> int:
    """Upload file_path via Telethon MTProto (supports up to 2 GB) and return message_id."""
    from telethon import TelegramClient
    from telethon.sessions import MemorySession

    target: int | str = int(channel) if re.fullmatch(r"-?\d+", channel.strip()) else channel.strip()
    client = TelegramClient(MemorySession(), api_id, api_hash)
    await client.start(bot_token=bot_token)
    try:
        msg = await client.send_file(
            target,
            file=str(file_path),
            caption=caption,
            parse_mode="html",
            force_document=True,
        )
        return int(msg.id)
    finally:
        await client.disconnect()


async def run_sync(
    manifest_path: Path,
    force_app: str = "none",
    dry_run: bool = False,
) -> bool:
    """Run release sync across APP_SPECS. Returns True if manifest changed."""
    if manifest_path.exists():
        manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    else:
        manifest = {"schema_version": 1, "channel": "", "updated_at": "", "apps": {}}

    apps_map: dict[str, Any] = manifest.setdefault("apps", {})
    channel = os.getenv("TG_RELEASE_CHANNEL", "@KUMO_VPN_NEWS").strip()
    manifest["channel"] = channel

    api_id_raw = os.getenv("TG_API_ID", "").strip()
    api_hash = os.getenv("TG_API_HASH", "").strip()
    bot_token = os.getenv("TG_UPLOADER_BOT_TOKEN", "").strip()

    if not dry_run and (not api_id_raw or not api_hash or not bot_token):
        raise RuntimeError(
            "Missing required Telegram credentials: TG_API_ID, TG_API_HASH, TG_UPLOADER_BOT_TOKEN"
        )

    changed = False
    for app_key, spec in APP_SPECS.items():
        repo = spec["repo"]
        print(f"[{app_key}] Checking latest release for {repo}...")
        release = fetch_latest_release(repo)
        tag = release.get("tag_name") or ""
        published_at = release.get("published_at") or ""
        assets = release.get("assets") or []

        asset = select_release_asset(app_key, assets)
        if not asset:
            print(f"[{app_key}] WARNING: No matching asset found in release {tag}")
            continue

        asset_name = asset["name"]
        size_bytes = int(asset.get("size") or 0)
        download_url = asset["browser_download_url"]
        force = force_app in ("all", app_key)

        if not should_sync_asset(apps_map.get(app_key), tag, asset_name, size_bytes, force=force):
            print(f"[{app_key}] Up to date ({tag} / {asset_name}). Skipping.")
            continue

        print(f"[{app_key}] Syncing {tag}: {asset_name} ({size_bytes / (1024 * 1024):.2f} MB)")
        if dry_run:
            print(f"[{app_key}] Dry run: would download {download_url} and upload to {channel}")
            continue

        with tempfile.TemporaryDirectory(prefix=f"sync_{app_key}_") as tmp_dir:
            dest_path = Path(tmp_dir) / asset_name
            actual_sha256 = download_file_with_sha256(download_url, dest_path)

            sums_asset = next((a for a in assets if a.get("name") == "SHA256SUMS.txt"), None)
            if sums_asset:
                sums_text = download_text_optional(sums_asset["browser_download_url"])
                if sums_text and not verify_sha256_from_sums(sums_text, asset_name, actual_sha256):
                    raise RuntimeError(f"SHA-256 verification failed for {asset_name}!")

            is_first_release = app_key not in apps_map
            caption = build_channel_caption(
                app_key,
                tag,
                asset_name=asset_name,
                size_bytes=size_bytes,
                sha256=actual_sha256,
                is_first_release=is_first_release,
            )
            message_id = await upload_to_telegram(
                api_id=int(api_id_raw),
                api_hash=api_hash,
                bot_token=bot_token,
                channel=channel,
                file_path=dest_path,
                caption=caption,
            )

        apps_map[app_key] = {
            "repo": repo,
            "tag": tag,
            "asset_name": asset_name,
            "size_bytes": size_bytes,
            "sha256": actual_sha256,
            "channel": channel,
            "message_id": message_id,
            "download_url": download_url,
            "published_at": published_at,
        }
        changed = True
        print(f"[{app_key}] Uploaded successfully -> {channel} msg_id={message_id}")

    if changed:
        manifest["schema_version"] = 1
        manifest["updated_at"] = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
        manifest_path.parent.mkdir(parents=True, exist_ok=True)
        manifest_path.write_text(json.dumps(manifest, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    return changed


def main() -> int:
    parser = argparse.ArgumentParser(description="Sync GitHub releases to Telegram channel")
    parser.add_argument("--manifest", type=Path, default=Path("manifest.json"))
    parser.add_argument(
        "--force-app",
        default="none",
        choices=["none", "all", *APP_SPECS.keys()],
    )
    parser.add_argument("--dry-run", action="store_true")
    args = parser.parse_args()

    try:
        asyncio.run(run_sync(args.manifest, force_app=args.force_app, dry_run=args.dry_run))
    except Exception as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
