"""합성 응답으로 공개 누출, 두 페이지의 순서와 집계 경계를 검증한다."""
import unittest
from load import check, summary


def page(n):
    return "".join(
        f'<a class="story" href="/site/notices/load14/{i:06d}{"?page=2" if n else ""}">'
        f'<strong>bench14-{i:06d}-A</strong></a>'
        for i in range(1+12*n,13+12*n))


class Checks(unittest.TestCase):
    def test_order(self):
        for n in (0,1):
            self.assertEqual(check("list20",n,page(n)), "A")
            with self.assertRaises(ValueError):
                check("list20",n,page(n).replace("000002","000001").replace("000014","000013"))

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
