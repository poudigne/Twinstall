#!/usr/bin/env python3
"""Validate a Twinstall catalog.

Checks the JSON Schema (catalog/schema.json), then the rules a schema can't express:
unique ids and package names (when given), regexes that compile, and a capture group in every
versionPattern and versionNamePattern. Problems are printed as `<id>.<field>: <problem>`.

Usage: python catalog/tools/validate_catalog.py [catalog.json] [--schema schema.json]
Needs: pip install jsonschema
"""
import argparse
import json
import re
import sys
from pathlib import Path

import jsonschema

CATALOG_DIR = Path(__file__).resolve().parent.parent


def entry_label(catalog, path):
    """Turn a schema error path like apps/3/source/url into `<id>.source.url`."""
    parts = list(path)
    if len(parts) >= 2 and parts[0] == "apps" and isinstance(parts[1], int):
        apps = catalog.get("apps") or []
        app = apps[parts[1]] if parts[1] < len(apps) else {}
        app_id = app.get("id") if isinstance(app, dict) else None
        rest = ".".join(str(p) for p in parts[2:])
        label = app_id or f"apps[{parts[1]}]"
        return f"{label}.{rest}" if rest else label
    return ".".join(str(p) for p in parts) or "(document)"


SOURCE_DEFS = {"github": "githubSource", "html": "htmlSource", "page": "pageSource"}


def schema_problems(catalog, schema):
    validator = jsonschema.Draft202012Validator(schema)
    problems = []
    for error in sorted(validator.iter_errors(catalog), key=lambda e: list(e.absolute_path)):
        path = list(error.absolute_path)
        # A source fails `oneOf` as a whole. Re-check it against the definition for its
        # declared type so the message names the actual field.
        if error.validator == "oneOf" and path[-1:] == ["source"]:
            declared = error.instance.get("type") if isinstance(error.instance, dict) else None
            if declared not in SOURCE_DEFS:
                problems.append(f"{entry_label(catalog, path)}.type: unknown source type {declared!r} (expected github, html or page)")
                continue
            sub_schema = {"$defs": schema["$defs"], "$ref": f"#/$defs/{SOURCE_DEFS[declared]}"}
            for sub in jsonschema.Draft202012Validator(sub_schema).iter_errors(error.instance):
                problems.append(f"{entry_label(catalog, path + list(sub.absolute_path))}: {sub.message}")
            continue
        problems.append(f"{entry_label(catalog, path)}: {error.message}")
    return problems


def rule_problems(catalog):
    problems = []
    seen_ids, seen_packages = {}, {}
    for index, app in enumerate(catalog.get("apps") or []):
        if not isinstance(app, dict):
            continue
        label = app.get("id") or f"apps[{index}]"
        app_id, package = app.get("id"), app.get("packageName")
        if app_id in seen_ids:
            problems.append(f"{label}.id: duplicate id (also apps[{seen_ids[app_id]}])")
        elif app_id:
            seen_ids[app_id] = index
        if package in seen_packages:
            problems.append(f"{label}.packageName: duplicate package name {package} (also {seen_packages[package]})")
        elif package:
            seen_packages[package] = label

        source = app.get("source") if isinstance(app.get("source"), dict) else {}
        for field in ("assetPattern", "apkPattern", "versionPattern"):
            pattern = source.get(field)
            if not isinstance(pattern, str):
                continue
            try:
                compiled = re.compile(pattern)
            except re.error as e:
                problems.append(f"{label}.source.{field}: invalid regular expression ({e})")
                continue
            if field == "versionPattern" and compiled.groups < 1:
                problems.append(f"{label}.source.versionPattern: needs a capture group for the version")

        pattern = app.get("versionNamePattern")
        if isinstance(pattern, str):
            try:
                if re.compile(pattern).groups < 1:
                    problems.append(f"{label}.versionNamePattern: needs a capture group (group 1 is compared)")
            except re.error as e:
                problems.append(f"{label}.versionNamePattern: invalid regular expression ({e})")
    return problems


def validate(catalog_path, schema_path):
    try:
        catalog = json.loads(Path(catalog_path).read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as e:
        return [f"(document): cannot read {catalog_path}: {e}"]
    schema = json.loads(Path(schema_path).read_text(encoding="utf-8"))
    return schema_problems(catalog, schema) + rule_problems(catalog)


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("catalog", nargs="?", default=CATALOG_DIR / "catalog.json")
    parser.add_argument("--schema", default=CATALOG_DIR / "schema.json")
    args = parser.parse_args()

    problems = validate(args.catalog, args.schema)
    for problem in problems:
        print(problem)
    if problems:
        print(f"\n{args.catalog}: {len(problems)} problem(s)", file=sys.stderr)
        return 1
    print(f"{args.catalog}: valid")
    return 0


if __name__ == "__main__":
    sys.exit(main())
