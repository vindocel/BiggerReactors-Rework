"""Store lookup regression tests use mocked responses and never access accounts."""

import importlib.util
import io
import json
import os
from pathlib import Path
import runpy
import tempfile
import unittest
from unittest.mock import call, patch
from urllib.error import HTTPError, URLError

SPEC = importlib.util.spec_from_file_location("published", Path(__file__).with_name("check-published.py"))
published = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(published)
MC = "1.21.1"
VERSION = "0.1.7"
NAME = "v0.1.7+1.21.1"
FILE = "biggerreactorsrework-1.21.1-0.1.7.jar"
TARGETS = ("1.21.1", "26.1.2", "26.3")


def cf_page(files, project=123):
    return {"id": project, "files": files}


def cf_file(name=NAME, filename=FILE, mc=MC, loader="NeoForge"):
    return {"display": name, "name": filename, "versions": [mc, loader]}


def ct_file(file_id=1, name=NAME, filename=FILE, mc=MC, loader="NeoForge", project=123):
    return {"id": file_id, "modId": project, "displayName": name, "fileName": filename,
            "gameVersions": [mc, loader]}


def ct_page(files, *, index=0, size=2, total=None):
    return {"data": files, "pagination": {"index": index, "pageSize": size,
            "resultCount": len(files), "totalCount": len(files) if total is None else total}}


def ct_call(index):
    return call(f"https://api.curse.tools/v1/cf/mods/123/files?index={index}&pageSize=50", {},
                expected_status=200)


def http_response(body, status=200):
    response = io.BytesIO(body)
    response.status = status
    return response


def mr_version(name=NAME, filename=FILE, mc=MC, loader="neoforge"):
    return {"version_number": name, "game_versions": [mc], "loaders": [loader],
            "files": [{"filename": filename}]}


class PublishedChecks(unittest.TestCase):
    def plan(self):
        return published.publication_plan("123", "project", "token", MC, VERSION,
                                          "biggerreactorsrework")

    @patch.object(published, "fetch_json")
    def test_both_missing(self, fetch):
        fetch.side_effect = [cf_page([]), []]
        self.assertEqual(self.plan(), {"curseforge": True, "modrinth": True})

    @patch.object(published, "fetch_json")
    def test_both_exist(self, fetch):
        fetch.side_effect = [cf_page([cf_file()]), [mr_version()]]
        self.assertEqual(self.plan(), {"curseforge": False, "modrinth": False})

    @patch.object(published, "fetch_json")
    def test_only_modrinth_missing(self, fetch):
        fetch.side_effect = [cf_page([cf_file()]), []]
        self.assertEqual(self.plan(), {"curseforge": False, "modrinth": True})

    @patch.object(published, "fetch_json")
    def test_only_curseforge_missing(self, fetch):
        fetch.side_effect = [cf_page([]), [mr_version()]]
        self.assertEqual(self.plan(), {"curseforge": True, "modrinth": False})

    @patch.object(published, "fetch_json")
    def test_legacy_display_name_uses_filename(self, fetch):
        fetch.side_effect = [cf_page([cf_file(name="Dimensional Flux Miner 0.1.7")]),
                             [mr_version(name="older-title")]]
        self.assertEqual(self.plan(), {"curseforge": False, "modrinth": False})

    @patch.object(published, "fetch_json")
    def test_names_without_v(self, fetch):
        fetch.side_effect = [cf_page([cf_file(name=NAME[1:], filename="other.jar")]),
                             [mr_version(name=NAME[1:], filename="other.jar")]]
        self.assertEqual(self.plan(), {"curseforge": False, "modrinth": False})

    @patch.object(published, "fetch_json")
    def test_other_minecraft_or_loader_does_not_match(self, fetch):
        fetch.side_effect = [cf_page([cf_file(mc="26.3")]), [mr_version(loader="fabric")]]
        self.assertEqual(self.plan(), {"curseforge": True, "modrinth": True})

    @patch.object(published, "fetch_json")
    def test_other_channel_does_not_match(self, fetch):
        fetch.side_effect = [cf_page([cf_file(name="v0.1.7-beta.1+1.21.1", filename="beta.jar")]),
                             [mr_version(name="v0.1.7-beta.1+1.21.1", filename="beta.jar")]]
        self.assertEqual(self.plan(), {"curseforge": True, "modrinth": True})

    @patch.object(published, "fetch_json")
    def test_cfwidget_public_endpoint_without_credentials(self, fetch):
        fetch.side_effect = [cf_page([cf_file()]), []]
        self.assertEqual(self.plan(), {"curseforge": False, "modrinth": True})
        self.assertEqual(fetch.call_args_list[0], call("https://api.cfwidget.com/123", {}, expected_status=200))
        self.assertEqual(fetch.call_count, 2)
        self.assertTrue(fetch.call_args.args[0].startswith("https://api.modrinth.com/"))

    @patch.object(published, "fetch_json")
    def test_wrong_curseforge_loader_does_not_match(self, fetch):
        fetch.side_effect = [cf_page([cf_file(loader="Forge")]), []]
        self.assertEqual(self.plan(), {"curseforge": True, "modrinth": True})

    @patch.object(published, "fetch_json")
    def test_modrinth_failure_does_not_produce_plan(self, fetch):
        fetch.side_effect = [cf_page([]), RuntimeError("unavailable")]
        with self.assertRaises(RuntimeError):
            self.plan()

    @patch.object(published, "fetch_json")
    def test_invalid_cfwidget_response_uses_fallback(self, fetch):
        for response in (None, {}, {"id": 123}, cf_page([], project=456), cf_page([], project=123.0),
                         cf_page({}), cf_page([{}]), cf_page([cf_file(), {}]), cf_page([cf_file(filename="")]),
                         cf_page([{**cf_file(), "versions": "1.21.1"}])):
            with self.subTest(response=response):
                fetch.reset_mock()
                fetch.side_effect = [response, ct_page([ct_file()]), []]
                self.assertEqual(self.plan(), {"curseforge": False, "modrinth": True})
                self.assertEqual(fetch.call_args_list[1], ct_call(0))

    @patch.object(published, "urlopen")
    def test_cfwidget_transport_and_pending_responses_use_fallback(self, request):
        for response in (TimeoutError(), URLError("unavailable"), ConnectionResetError(),
                         HTTPError("https://api.cfwidget.com/123", 503, "unavailable", {}, None),
                         http_response(b"not JSON"), http_response(b'{"id":123,"files":[]}', status=202)):
            with self.subTest(response=response):
                request.reset_mock()
                request.side_effect = [response, http_response(json.dumps(ct_page([])).encode()), http_response(b"[]")]
                self.assertEqual(self.plan(), {"curseforge": True, "modrinth": True})
                for public_call in request.call_args_list[:2]:
                    self.assertEqual(set(public_call.args[0].header_items()),
                                     {("User-agent", "BiggerReactorsRework/release-check")})
                    self.assertEqual(public_call.kwargs["timeout"], 30)

    @patch.object(published, "fetch_json")
    def test_curse_tools_finds_match_on_later_page(self, fetch):
        for minecraft in TARGETS:
            with self.subTest(minecraft=minecraft):
                fetch.reset_mock()
                other_targets = [mc for mc in TARGETS if mc != minecraft]
                first = ct_page([ct_file(mc=other_targets[0]), ct_file(2, mc=other_targets[1])], total=4)
                match = ct_file(3, name=f"{VERSION}+{minecraft}", filename="legacy.jar", mc=minecraft)
                if minecraft == "26.3":
                    match = ct_file(3, name="Legacy title", filename=f"biggerreactorsrework-{minecraft}-{VERSION}.jar",
                                    mc=minecraft)
                second = ct_page([match, ct_file(4, mc=minecraft, loader="Forge")], index=2, total=4)
                fetch.side_effect = [None, first, second, []]
                plan = published.publication_plan("123", "project", "token", minecraft, VERSION,
                                                  "biggerreactorsrework")
                self.assertEqual(plan, {"curseforge": False, "modrinth": True})
                self.assertEqual(fetch.call_args_list[1:3], [ct_call(0), ct_call(2)])

    @patch.object(published, "fetch_json")
    def test_curse_tools_confirms_absence_after_all_pages(self, fetch):
        other_channel = ct_file(3, name=f"v{VERSION}-beta.1+{MC}",
                                filename=f"biggerreactorsrework-{MC}-{VERSION}-beta.1.jar")
        pages = [ct_page([ct_file(mc="26.3"), ct_file(2, loader="Fabric")], total=3),
                 ct_page([other_channel], index=2, total=3)]
        fetch.side_effect = [None, *pages, [mr_version()]]
        self.assertEqual(self.plan(), {"curseforge": True, "modrinth": False})
        self.assertEqual(fetch.call_args_list[1:3], [ct_call(0), ct_call(2)])

    @patch.object(published, "fetch_json")
    def test_invalid_curse_tools_files_stop_lookup(self, fetch):
        for invalid_fields in ({"id": 0}, {"id": True}, {"id": "2"}, {"id": 1}, {"modId": 456},
                               {"modId": 123.0}, {"displayName": None}, {"fileName": ""},
                               {"gameVersions": MC}, {"gameVersions": [MC, None]}):
            with self.subTest(fields=invalid_fields):
                fetch.side_effect = [None, ct_page([ct_file(), {**ct_file(2), **invalid_fields}])]
                with self.assertRaisesRegex(RuntimeError, "CFWidget and Curse Tools"):
                    self.plan()

    @patch.object(published, "fetch_json")
    def test_broken_curse_tools_pagination_stops_lookup(self, fetch):
        first = ct_page([ct_file(mc="26.3"), ct_file(2, loader="Fabric")], total=4)
        valid_last = ct_page([ct_file(3), ct_file(4)], index=2, total=4)
        broken_pages = [RuntimeError("unavailable"), None, {"data": []}, {**valid_last, "data": {}},
                        ct_page([], index=2, total=4), ct_page([ct_file(3)], index=2, total=4),
                        ct_page([ct_file(3), ct_file(4)], index=0, total=4),
                        ct_page([ct_file(3)], index=2, total=3),
                        ct_page([ct_file(2), ct_file(4)], index=2, total=4)]
        for field, value in (("resultCount", 1), ("totalCount", "4"), ("index", 2.0), ("pageSize", 0)):
            broken_pages.append({**valid_last, "pagination": {**valid_last["pagination"], field: value}})
        for page in broken_pages:
            with self.subTest(page=page):
                fetch.reset_mock()
                fetch.side_effect = [None, first, page]
                with self.assertRaisesRegex(RuntimeError, "CFWidget and Curse Tools"):
                    self.plan()
                self.assertEqual(fetch.call_args_list[1:], [ct_call(0), ct_call(2)])

    @patch("urllib.request.urlopen")
    def test_both_providers_fail_without_writing_outputs(self, request):
        request.side_effect = [URLError("private transport error"), http_response(b"private response body")]
        with tempfile.TemporaryDirectory(prefix="brr-store-check-") as folder:
            output = Path(folder) / "outputs.txt"
            output.write_text("existing=value\n", encoding="utf-8")
            env = {"CURSEFORGE_ID": "123", "MODRINTH_ID": "project", "MODRINTH_TOKEN": "private-token",
                   "MINECRAFT": MC, "VERSION": VERSION, "GITHUB_OUTPUT": str(output)}
            with patch.dict(os.environ, env, clear=True), patch("sys.stderr", new_callable=io.StringIO) as stderr:
                with self.assertRaises(SystemExit) as error:
                    runpy.run_path(published.__file__, run_name="__main__")
                self.assertEqual(error.exception.code, 1)
                self.assertIn("CFWidget and Curse Tools", stderr.getvalue())
                self.assertNotIn("private", stderr.getvalue())
            self.assertEqual(output.read_text(encoding="utf-8"), "existing=value\n")
            self.assertEqual(request.call_count, 2)

    @patch.object(published, "fetch_json")
    def test_missing_configuration_never_queries(self, fetch):
        with self.assertRaises(ValueError):
            published.publication_plan("", "project", "token", MC, VERSION, "biggerreactorsrework")
        fetch.assert_not_called()

    @patch.object(published, "urlopen")
    def test_http_error_does_not_expose_token_or_body(self, request):
        request.side_effect = HTTPError("https://example.test", 401, "private response", {}, None)
        with self.assertRaisesRegex(RuntimeError, "HTTP 401") as error:
            published.fetch_json("https://example.test", {"Authorization": "private-token"})
        self.assertNotIn("private", str(error.exception))

    @patch.object(published, "publication_plan")
    @patch("builtins.print")
    def test_cfwidget_needs_no_curseforge_secret(self, printing, plan):
        plan.return_value = {"curseforge": False, "modrinth": True}
        with tempfile.TemporaryDirectory(prefix="dfm-store-check-") as folder:
            output = Path(folder) / "outputs.txt"
            with patch.dict(os.environ, {"CURSEFORGE_ID": "123", "MODRINTH_ID": "project",
                                         "MODRINTH_TOKEN": "token", "MINECRAFT": MC,
                                         "VERSION": VERSION, "GITHUB_OUTPUT": str(output)}, clear=True):
                published.main()
            self.assertEqual(plan.call_args.args, ("123", "project", "token", MC, VERSION,
                                                   "biggerreactorsrework"))
            self.assertEqual(output.read_text(), "curseforge=false\nmodrinth=true\n")


if __name__ == "__main__":
    unittest.main()
