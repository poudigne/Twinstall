#!/usr/bin/env python3
"""Resolve every catalog entry against its live source.

For each app, prints `<id>  <version>  <apk url>`, or `<id>  FAILED  <reason>`, and
exits non-zero if any entry fails. An entry's `icon` and `screenshots`, when present, must serve images;
entries without one only get a warning. This contacts GitHub and third-party sites, so it's a
maintainer tool rather than a required CI check. Set GITHUB_TOKEN to avoid GitHub's
60 requests per hour limit for anonymous clients.

Resolution rules (the app follows the same rules):
- github: the newest release (prereleases only if includePrerelease) that has an asset
  whose name matches assetPattern. Version = the release tag.
- html: fetch url, take every href on the page, resolve it against the page URL, and
  keep the first one where apkPattern matches. Version = group 1 of versionPattern
  applied to that link.
- page: a page where the user downloads the app themselves (often behind a sign-in).
  Never fetched, since such sites refuse automated requests; reported as `manual download`.

Usage: python catalog/tools/check_sources.py [catalog.json] [--only <id> ...]
"""
import argparse
import json
import os
import re
import sys
import urllib.error
import urllib.request
from html.parser import HTMLParser
from pathlib import Path
from urllib.parse import urljoin

CATALOG = Path(__file__).resolve().parent.parent / "catalog.json"
USER_AGENT = "Twinstall-catalog-check"
TIMEOUT = 30


class SourceError(Exception):
    pass


def http_get(url, headers=None):
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT, **(headers or {})})
    try:
        with urllib.request.urlopen(request, timeout=TIMEOUT) as response:
            return response.geturl(), response.read().decode("utf-8", errors="replace")
    except urllib.error.HTTPError as e:
        raise SourceError(f"HTTP {e.code} for {url}") from e
    except urllib.error.URLError as e:
        raise SourceError(f"cannot reach {url}: {e.reason}") from e


def check_image(url, label):
    """The URL must answer 2xx with an image/* content type."""
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    try:
        with urllib.request.urlopen(request, timeout=TIMEOUT) as response:
            content_type = response.headers.get_content_type()
            response.read(1)
    except urllib.error.HTTPError as e:
        raise SourceError(f"{label}: HTTP {e.code} for {url}") from e
    except urllib.error.URLError as e:
        raise SourceError(f"{label}: cannot reach {url}: {e.reason}") from e
    if not content_type.startswith("image/"):
        raise SourceError(f"{label}: {url} is {content_type}, not an image")


def resolve_github(source):
    headers = {"Accept": "application/vnd.github+json"}
    token = os.environ.get("GITHUB_TOKEN")
    if token:
        headers["Authorization"] = f"Bearer {token}"
    _, body = http_get(f"https://api.github.com/repos/{source['repo']}/releases?per_page=30", headers)
    asset_pattern = re.compile(source["assetPattern"])
    for release in json.loads(body):  # newest first
        if release.get("draft") or (release.get("prerelease") and not source["includePrerelease"]):
            continue
        for asset in release.get("assets", []):
            if asset_pattern.search(asset["name"]):
                return release["tag_name"], asset["browser_download_url"]
    raise SourceError(f"no release of {source['repo']} has an asset matching {source['assetPattern']!r}")


class _LinkCollector(HTMLParser):
    def __init__(self):
        super().__init__()
        self.links = []

    def handle_starttag(self, tag, attrs):
        for name, value in attrs:
            if name == "href" and value:
                self.links.append(value)


def resolve_html(source):
    page_url, body = http_get(source["url"])
    collector = _LinkCollector()
    collector.feed(body)
    apk_pattern = re.compile(source["apkPattern"])
    for link in collector.links:
        absolute = urljoin(page_url, link)
        if apk_pattern.search(absolute):
            match = re.search(source["versionPattern"], absolute)
            if not match:
                raise SourceError(f"versionPattern does not match the APK link {absolute}")
            return match.group(1), absolute
    raise SourceError(f"no link on {source['url']} matches {source['apkPattern']!r}")


def resolve_page(source):
    """Never fetched: the user downloads from the page themselves."""
    return "manual download", source["url"]


RESOLVERS = {"github": resolve_github, "html": resolve_html, "page": resolve_page}


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("catalog", nargs="?", default=CATALOG)
    parser.add_argument("--only", nargs="+", metavar="ID", help="check only these app ids")
    args = parser.parse_args()

    catalog = json.loads(Path(args.catalog).read_text(encoding="utf-8"))
    apps = [a for a in catalog["apps"] if not args.only or a["id"] in args.only]
    width = max((len(a["id"]) for a in apps), default=0)
    failures = 0
    warnings = 0
    for app in apps:
        source = app["source"]
        try:
            resolver = RESOLVERS.get(source["type"])
            if resolver is None:
                raise SourceError(f"unknown source type {source['type']!r}")
            version, apk_url = resolver(source)
            if "icon" in app:
                check_image(app["icon"], "icon")
            else:
                warnings += 1
            for index, screenshot in enumerate(app.get("screenshots", [])):
                check_image(screenshot, f"screenshot {index + 1}")
            note = "" if "icon" in app else "  (warning: no icon)"
            print(f"{app['id']:<{width}}  {version:<20}  {apk_url}{note}")
        except (SourceError, re.error, KeyError, ValueError) as e:
            failures += 1
            print(f"{app['id']:<{width}}  {'FAILED':<20}  {e}")
    print(f"\n{len(apps) - failures}/{len(apps)} sources resolved, {warnings} without an icon", file=sys.stderr)
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
