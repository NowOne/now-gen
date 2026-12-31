"""합성 응답으로 공개 누출, 두 페이지의 순서와 집계 경계를 검증한다."""
import unittest
from types import SimpleNamespace
from unittest.mock import Mock, patch

import load
from load import check, summary


def page(n, size=12):
    suffix = "?size=20&amp;page=1" if size == 20 else "?page=2" if n else ""
    return "".join(
        f'<a class="story" href="/site/notices/load14/{i:06d}{suffix}">'
        f'<strong>bench14-{i:06d}-A</strong></a>'
        for i in range(1+12*n,1+12*n+size))


class Checks(unittest.TestCase):
    def test_order(self):
        for n in (0,1):
            self.assertEqual(check("list20",n,page(n)), "A")
            with self.assertRaises(ValueError):
                check("list20",n,page(n).replace("000002","000001").replace("000014","000013"))

    def test_single_page_requires_twenty_visible_ordered_rows(self):
        full = page(0, 20)
        self.assertEqual(check("list20single", 0, full), "A")
        self.assertEqual(check("list20single", 0, full.replace("000001-A", "000001-B")), "B")
        for response in (page(0), page(0, 21), full.replace("000020", "000019"), full + "LEAK14"):
            with self.assertRaises(ValueError):
                check("list20single", 0, response)

    def test_single_page_requests_twenty_rows_in_one_call(self):
        client = Mock()
        client.getresponse.return_value.status = 200
        client.getresponse.return_value.read.return_value = page(0, 20).encode()
        row = load.read(client, "list20single", "single")
        self.assertIsNone(row["error"])
        self.assertEqual(row["calls"], 1)
        client.request.assert_called_once_with("GET", "/site/notices?size=20",
                                               headers={"X-Request-ID": "cms14-single-0"})

    def test_load_distribution_with_optional_single_page(self):
        args = SimpleNamespace(port=18114, timeout=30, samples=5, warmup=1, psql=None)
        with patch("load.HTTPConnection"), patch("load.read") as read:
            read.side_effect = lambda client, key, seq: dict(
                route=key, calls=2 if key == "list20" else 1, ms=1, error=None, version="A")
            for args.single20, routes, requests in ((False, 3, 20), (True, 4, 25)):
                result = load.stage(args, 3, 0)
                self.assertEqual(len(result["warmup"]), routes)
                self.assertEqual(len(result["routes"]), routes)
                self.assertEqual(result["requests"], requests)
                for route in result["routes"].values():
                    self.assertEqual(route["ok"], args.samples)
                if args.single20:
                    self.assertEqual(result["routes"]["list20single"]["goalMs"], 300)

    def test_search(self):
        self.assertEqual(check("search",0,"검색 결과 1000건"+page(0)), "A")
        for prefix in ("검색 결과 999건","LEAK14 검색 결과 1000건"):
            with self.assertRaises(ValueError):
                check("search",0,prefix+page(0))

    def test_version(self):
        with self.assertRaises(ValueError):
            check("detail",0,"<h1>bench14-000001-B</h1>body14-000001-A")

    def test_goal(self):
        rows=[dict(error=None,ms=n,version="A") for n in range(1,101)]
        self.assertEqual(summary("detail",rows,1)["p95ms"],95)
        rows[0]["error"]="timeout"
        result=summary("detail",rows,1)
        self.assertEqual(result["goal"],"미측정")
        self.assertEqual(result["timeout"],1)


if __name__=="__main__":
    unittest.main()
