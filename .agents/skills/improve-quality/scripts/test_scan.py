"""JDK 구문 분석, 도메인 간 소비자 및 재검토 차이 검증."""
import json
import subprocess
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

import scan


class InventoryTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name).resolve()
        self.subject = "components/demo/application/src/main/java/a/Price.java"
        self.test = "solutions/admin/src/test/java/b/OrderTest.java"
        self.bindings = {":admin": {"b.OrderTest"}}
        self.files = [self.subject, self.test]
        self.write("gradle/modules.json", json.dumps({
            "demo-application": "components/demo/application", "admin": "solutions/admin", "now-cm-gen": "tools/ai"}))
        self.write("gradle/quality-domains.json", json.dumps({"now-demo": {"roots": ["components/demo"]}}))
        self.write(self.subject, "package a; class Price { int cost(int n) { if (n < 0) throw new Error(); return n; } }")
        self.write(self.test, "package b; import a.Price; class OrderTest { @Test void total() { new Price().cost(3); } }")

    def write(self, name, code):
        path = self.root / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(code, encoding="utf-8")

    def run_scan(self, profile=None):
        def git(root, *args):
            return "\0".join(self.files) if args[0] == "ls-files" else "a" * 40

        with patch.object(scan, "git", git):
            return scan.inventory(self.root, ["now-demo"], self.bindings if profile is None else profile)

    def test_cross_domain_reference_and_profile_are_distinct(self):
        before = self.run_scan({})
        self.assertEqual(before["sources"][self.subject]["status"], "outside-profile")
        after = self.run_scan()
        row = after["sources"][self.subject]
        self.assertEqual(row["tests"], [self.test])
        self.assertTrue(row["methods"][0]["call_hint"])
        self.assertEqual(row["methods"][0]["decisions"], 2)
        self.assertEqual(scan.compare(before, after)["status_changes"][self.subject],
                         ["outside-profile", "profile-reference"])

    def test_generator_disabled_comments_strings_and_imports_are_not_evidence(self):
        self.write(self.test, 'package b; import a.Price; class OrderTest { @Test void t() { /* Price */ String x = "Price"; } }')
        for name, tag in (("Auto", '@Tag("source-generation")'), ("Off", "@Disabled"), ("PriceGenTest", "")):
            path = f"components/demo/application/src/test/java/a/{name}.java"
            self.files.append(path)
            self.write(path, f"package a; {tag} class {name} {{ @Test void t() {{ new Price(); }} }}")
        self.files.append("components/demo/application/src/main/resources/가격.graphqls")
        self.write(self.files[-1], "type Price { value: Int }")
        data = self.run_scan()
        self.assertEqual(data["test_counts"], {"generator": 2, "junit": 1, "check-disabled": 1})
        self.assertEqual(data["counts"], {"resource": 1, "no-reference": 1})
        self.assertIn("가격.graphqls", "\n".join(scan.review(data)))

    def test_new_test_and_source_change_are_separate(self):
        self.files.remove(self.test)
        before = self.run_scan()
        self.files.append(self.test)
        self.write(self.subject, "package a; class Price { int cost(int n) { return n; } }")
        diff = scan.compare(before, self.run_scan())
        self.assertEqual(diff["sources"]["changed"], [self.subject])
        self.assertEqual(diff["tests"]["added"], [self.test])
        self.assertEqual(diff["status_changes"][self.subject], ["no-reference", "profile-reference"])
        with self.assertRaises(ValueError):
            scan.compare(before, dict(before, domains=["now-other"]))

    def test_indirect_caller_does_not_count_as_a_direct_test(self):
        caller = "components/demo/application/src/main/java/a/Order.java"
        self.files.append(caller)
        self.write(caller, "package a; class Order { int total() { return new Price().cost(3); } }")
        self.write(self.subject, "package a; class Price { int cost(int n) { return n; } void a() {} void b() {} void c() {} }")
        self.write(self.test, "package b; import a.Order; class OrderTest { @Test void t() { new Order().total(); } }")
        data = self.run_scan()
        row = data["sources"][self.subject]
        self.assertEqual(row["status"], "no-reference")
        self.assertEqual(row["consumer_tests"], {caller: [self.test]})
        checklist = "\n".join(scan.review(data))
        self.assertIn("외 1개", checklist)
        self.assertIn(self.test, checklist)

    def test_syntax_error_blocks_partial_inventory(self):
        self.write(self.subject, "class Price {")
        with self.assertRaises(subprocess.CalledProcessError):
            self.run_scan()

    def test_new_generator_path_is_excluded_from_junit_evidence(self):
        path = "tools/ai/src/test/java/tools/GeneratorTest.java"
        self.files.append(path)
        self.write(path, "package tools; class GeneratorTest { @Test void make() {} }")
        data = self.run_scan()
        self.assertEqual(data["tests"][path]["kind"], "generator")
        self.assertEqual(data["tests"][path]["module"], ":now-cm-gen")

    def test_missing_domain_cannot_look_clean(self):
        self.files = [self.test]
        with self.assertRaises(ValueError):
            self.run_scan()


if __name__ == "__main__":
    unittest.main()
