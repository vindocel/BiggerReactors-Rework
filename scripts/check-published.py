"""Read store APIs before uploading; never publish when lookup fails."""

from http.client import HTTPException
import json
import os
from pathlib import Path
import re
import sys
from urllib.error import HTTPError
from urllib.parse import quote, urlencode
from urllib.request import Request, urlopen


def fetch_json(url, headers, *, expected_status=None):
    request = Request(url, headers={"User-Agent": "BiggerReactorsRework/release-check", **headers})
    try:
        with urlopen(request, timeout=30) as response:
            if expected_status is not None and response.status != expected_status:
                raise RuntimeError(f"Store lookup failed (HTTP {response.status}); upload stopped")
            return json.load(response)
    except HTTPError as error:
        raise RuntimeError(f"Store lookup failed (HTTP {error.code}); upload stopped") from None
    except (OSError, HTTPException, ValueError):
        raise RuntimeError("Store lookup failed; upload stopped") from None


def matches_name(value, publish_version):
    return isinstance(value, str) and value.removeprefix("v") == publish_version.removeprefix("v")


def matches_curseforge_file(versions, display_name, file_name, minecraft, publish_version, filename):
    return minecraft in versions and "NeoForge" in versions and (
        matches_name(display_name, publish_version) or file_name == filename)


def cfwidget_exists(project, minecraft, publish_version, filename):
    result = fetch_json(f"https://api.cfwidget.com/{quote(project, safe='')}", {}, expected_status=200)
    if not isinstance(result, dict) or type(result.get("id")) is not int or result["id"] != int(project):
        raise ValueError("Invalid CFWidget project")
    files = result.get("files")
    if not isinstance(files, list):
        raise ValueError("Invalid CFWidget file list")
    # Validate the whole response before using it to decide whether to upload.
    for file in files:
        if (not isinstance(file, dict) or not isinstance(file.get("versions"), list)
                or not all(isinstance(value, str) and value.strip() for value in file["versions"])
                or not all(isinstance(file.get(key), str) and file[key].strip()
                           for key in ("display", "name"))):
            raise ValueError("Invalid CFWidget file")
    return any(matches_curseforge_file(file["versions"], file["display"], file["name"],
                                      minecraft, publish_version, filename) for file in files)


def curse_tools_page(project, index, page_size, total):
    query = urlencode({"index": index, "pageSize": page_size})
    url = f"https://api.curse.tools/v1/cf/mods/{quote(project, safe='')}/files?{query}"
    result = fetch_json(url, {}, expected_status=200)
    if not isinstance(result, dict):
        raise ValueError("Invalid Curse Tools response")
    files = result.get("data")
    pagination = result.get("pagination")
    if not isinstance(files, list) or not isinstance(pagination, dict):
        raise ValueError("Invalid Curse Tools page")
    offset, size, count, reported_total = (
        pagination.get(key) for key in ("index", "pageSize", "resultCount", "totalCount"))
    if (any(type(value) is not int for value in (offset, size, count, reported_total))
            or offset != index or not 0 < size <= page_size or reported_total < index
            or (total is not None and reported_total != total)
            or count != len(files) or count != min(size, reported_total - index)):
        raise ValueError("Inconsistent Curse Tools pagination")
    return files, reported_total


def curse_tools_exists(project, minecraft, publish_version, filename):
    project_id = int(project)
    index = 0
    total = None
    seen_ids = set()
    # The upstream API limits index + pageSize to 10,000.
    while index < 10_000:
        page_size = min(50, 10_000 - index)
        files, total = curse_tools_page(project, index, page_size, total)
        for file in files:
            if not isinstance(file, dict):
                raise ValueError("Invalid Curse Tools file")
            file_id = file.get("id")
            mod_id = file.get("modId")
            versions = file.get("gameVersions")
            if (type(file_id) is not int or file_id <= 0 or file_id in seen_ids
                    or type(mod_id) is not int or mod_id != project_id
                    or not isinstance(versions, list)
                    or not all(isinstance(value, str) and value.strip() for value in versions)
                    or not all(isinstance(file.get(key), str) and file[key].strip()
                               for key in ("displayName", "fileName"))):
                raise ValueError("Invalid Curse Tools file")
            seen_ids.add(file_id)
        if any(matches_curseforge_file(file["gameVersions"], file["displayName"], file["fileName"],
                                       minecraft, publish_version, filename) for file in files):
            return True
        index += len(files)
        if index == total:
            return False
    raise ValueError("Curse Tools pagination exceeds the upstream limit")


def curseforge_exists(project, minecraft, publish_version, filename):
    try:
        return cfwidget_exists(project, minecraft, publish_version, filename)
    except (RuntimeError, ValueError):
        pass
    try:
        return curse_tools_exists(project, minecraft, publish_version, filename)
    except (RuntimeError, ValueError):
        raise RuntimeError("CFWidget and Curse Tools could not verify CurseForge; upload stopped") from None


def modrinth_exists(project, token, minecraft, publish_version, filename):
    query = urlencode({"loaders": json.dumps(["neoforge"]), "game_versions": json.dumps([minecraft]),
                       "include_changelog": "false"})
    versions = fetch_json(f"https://api.modrinth.com/v2/project/{quote(project, safe='')}/version?{query}",
                          {"Authorization": token})
    if not isinstance(versions, list):
        raise ValueError("Invalid Modrinth version list")
    for version in versions:
        if minecraft in version["game_versions"] and "neoforge" in version["loaders"] and (
                matches_name(version["version_number"], publish_version) or
                any(file["filename"] == filename for file in version["files"])):
            return True
    return False


def publication_plan(curseforge_id, modrinth_id, token, minecraft, version, mod_id):
    if not all((curseforge_id, modrinth_id, token, minecraft, version, mod_id)):
        raise ValueError("Missing store lookup configuration")
    if not curseforge_id.isdecimal() or not re.fullmatch(r"[A-Za-z0-9_-]+", modrinth_id):
        raise ValueError("Invalid store project ID")
    publish_version = f"v{version}+{minecraft}"
    filename = f"{mod_id}-{minecraft}-{version}.jar"
    # Finish both reads before emitting any outputs.
    curseforge = curseforge_exists(curseforge_id, minecraft, publish_version, filename)
    modrinth = modrinth_exists(modrinth_id, token, minecraft, publish_version, filename)
    return {"curseforge": not curseforge, "modrinth": not modrinth}


def main():
    properties = dict(line.split("=", 1) for line in Path("gradle.properties").read_text().splitlines()
                      if "=" in line and not line.startswith("#"))
    plan = publication_plan(
        os.environ.get("CURSEFORGE_ID", ""),
        *(os.environ.get(key, "") for key in ("MODRINTH_ID", "MODRINTH_TOKEN", "MINECRAFT", "VERSION")),
        properties["mod_id"])
    output = "".join(f"{store}={str(publish).lower()}\n" for store, publish in plan.items())
    with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as file:
        file.write(output)
    for store, publish in plan.items():
        print(f"{store}: {'missing; publish' if publish else 'already exists; skip'}")


if __name__ == "__main__":
    try:
        main()
    except (RuntimeError, ValueError, KeyError, OSError) as error:
        # Do not echo HTTP response bodies or authentication headers.
        reason = str(error) if isinstance(error, RuntimeError) else "Invalid store response or configuration."
        print(f"::error::Could not verify existing store versions. {reason} "
              "No upload was started.", file=sys.stderr)
        sys.exit(1)
