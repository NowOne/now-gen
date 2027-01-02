import re
import tempfile
from pathlib import Path
import unittest
from unittest.mock import patch

import dashboard
import domains
import observe
import regression
from collect_am import MODULES, ROOT, module_path


class DomainTests(unittest.TestCase):
    def test_component_alias_and_artifact_share_the_same_implementation(self):
        self.assertEqual(domains.parse('organization'), ['now-hr'])
        self.assertEqual(module_path(':now-hr-application'), 'components/organization/application')
        self.assertEqual(domains.affected(['components/organization/application/src/main/java/X.java']), {'now-hr'})
        with self.assertRaises(ValueError):
            domains.parse('organization,now-hr')

    def test_unregistered_module_has_no_evidence_directory(self):
        for invalid in (':unknown-project', ':now-hr:now-hr-api', ':../build'):
            with self.subTest(module=invalid), self.assertRaises(ValueError):
                module_path(invalid)

    def test_every_adapter_and_shared_platform_change_runs_regression(self):
        for path in ['adapters/persistence/jpa/Example.java', 'adapters/storage/Example.java',
                     'adapters/messaging/spring/Example.java', 'platform/security/access/Example.java']:
            self.assertEqual(domains.affected([path]), set(domains.REGISTRY))
        self.assertEqual(domains.affected(['adapters/integration/security-impl/Example.java']), {'now-inter'})

    def test_chat_web_has_one_owner_and_selects_integration_and_solution_domains(self):
        path = 'adapters/integration/chat-web/src/main/java/com/nowone/web/chat/ChatController.java'
        self.assertEqual([owner for root, owner in domains.FOLDERS.items() if path.startswith(root)], ['now-inter'])
        self.assertEqual(domains.affected([path]), {'now-inter', 'solutions'})
        for source in ('ui/chat/build.gradle', 'ui/runtime/chat/src/Example.ts'):
            self.assertEqual(domains.affected([source]), {'solutions'})

    def test_registry_covers_every_domain_root_and_loads_explicit_test_sources(self):
        for folder in MODULES.values():
            if folder.startswith(("tools/ai", "tools/architecture")):
                continue
            owners = [d for prefix, d in domains.FOLDERS.items() if (folder + "/").startswith(prefix)]
            self.assertEqual(len(owners), 1, folder)
        for folder in domains.FOLDERS:
            self.assertTrue(any((path + "/").startswith(folder) for path in MODULES.values()), folder)
        levels = {}
        for domain, config in domains.REGISTRY.items():
            for tier in domains.LEVELS:
                for module, names in config[tier].items():
                    self.assertIn(module.removeprefix(":"), MODULES)
                    self.assertFalse(module_path(module).startswith("tools/"), module)
                    self.assertNotIn("now-cm-gen", module)
                    for name in names:
                        self.assertEqual(levels.setdefault((module, name), tier), tier)
                        self.assertRegex(name, r"^[\w.]+Test$")
                        self.assertFalse(name.endswith("GenTest"))
                        path = ROOT / module_path(module) / "src/test/java" / (name.replace(".", "/") + ".java")
                        self.assertTrue(path.is_file(), path)
                        self.assertNotIn('Tag("source-generation")', path.read_text(encoding="utf-8"))
            probe = config["probe"]
            self.assertIn(probe["test"], domains.bindings([domain], "full")[probe["module"]])
            target = ROOT / module_path(probe["module"]) / "src/main/java" / (probe["target"].replace(".", "/") + ".java")
            self.assertTrue(target.is_file(), target)

    def test_application_tiers_share_a_module_but_keep_disjoint_tests(self):
        path = ":now-am-application"
        quick = domains.bindings(["now-am"], "quick")[path]
        full = domains.bindings(["now-am"], "full")[path]
        self.assertEqual(len(quick), 7)
        self.assertEqual(len(full - quick), 15)
        self.assertTrue(quick < full)

    def test_solution_changes_select_their_executable_regressions(self):
        self.assertEqual(domains.affected(["platform/security/access/src/main/java/Example.java"]), set(domains.REGISTRY))
        for module in ("sample", "minimal"):
            self.assertEqual(domains.affected([f"solutions/{module}/src/main/java/Example.java"]), {"solutions"})
        self.assertEqual(set(domains.bindings(["solutions"], "full")),
                         {":now-cm-access", ":now-minimal", ":now-content"})

    def test_solution_checks_follow_content_file_and_shared_contracts(self):
        self.assertEqual(domains.affected(["database/dbml/cms.dbml"]), {"now-cms", "solutions"})
        self.assertEqual(domains.affected(["components/file/application/src/main/File.java"]),
                         {"now-flm", "solutions"})
        self.assertEqual(domains.affected(["components/reference/api/src/main/Contract.java"]),
                         {"now-share", "solutions"})

    def test_standalone_projects_are_not_business_domains(self):
        paths = ["tools/ai/build.gradle", "tools/ai/another-project/src/main/java/Example.java"]
        self.assertEqual(domains.affected(paths), set())
        self.assertEqual(domains.affected(paths + ["components/organization/service.java"]), {"now-hr"})
        with self.assertRaises(ValueError):
            domains.parse("now-misc")

    def test_shared_architecture_changes_affect_every_domain(self):
        for path in ("tools/architecture/build.gradle",
                     "tools/architecture/src/test/java/quality/DomainArchitectureTest.java"):
            self.assertEqual(domains.affected([path]), set(domains.REGISTRY))
        with self.assertRaises(ValueError):
            domains.parse("now-quality")

    def test_routing_and_union(self):
        self.assertEqual(domains.affected(["database/dbml/hr.dbml"]), {"now-hr"})
        self.assertEqual(domains.affected(["solutions/admin/src/graphqlall/hr/a", "components/authorization/a"]),
                         {"now-mvc-server", "now-hr", "now-am"})
        self.assertEqual(domains.affected(["gradle/quality.gradle"]), set(domains.REGISTRY))
        for bad in ("", "now-hr,", "now-hr,now-hr", "all,now-am", "now-foo"):
            with self.assertRaises(ValueError):
                domains.parse(bad)
        with self.assertRaises(ValueError):
            domains.select("now-am", {"now-hr"})
        self.assertEqual(domains.select(None, {"now-hr"}), ["now-hr"])

    def test_shared_admin_module_is_not_counted_twice(self):
        selected = domains.parse("all")
        merged = domains.bindings(selected, "quick")[":now-admin-mvc-server"]
        self.assertEqual(len(merged), len(set(merged)))
        self.assertTrue(any(n.endswith(".HrGroupAuditIntegrationTest") for n in merged))
        self.assertTrue(any(n.endswith(".AmAuthorizationWiringTest") for n in merged))

    def test_hr_stage_and_final_use_hr_only(self):
        report = dict(domains=["now-hr"], runs={})
        with patch.object(regression.observe, "execute", return_value={"cases": {"a": "PASS"}}) as execute, \
                patch.object(regression.observe, "python_tests", return_value=0):
            regression.measure("stage", [], report)
            self.assertEqual(list(report["runs"]), ["gate", "boundaries"])
            report["runs"] = {}
            regression.measure("final", [], report)
            self.assertEqual(list(report["runs"]), ["full1", "probes"])
            for call in execute.call_args_list:
                self.assertIn("-Pdomain=now-hr", call.args[1])

    def test_incomplete_profile_cannot_be_accepted(self):
        report = dict(phase="baseline", domains=["now-hr"], runs={"baseline": dict(cases={"one": "PASS"})})
        self.assertEqual(regression.assess(report, None), "BLOCKED")

    def test_measurement_requires_fresh_xml_from_the_registered_target(self):
        with tempfile.TemporaryDirectory() as tmp, patch.object(observe, "ROOT", Path(tmp)):
            probe = domains.REGISTRY["now-hr"]["probe"]
            root = Path(tmp) / module_path(probe["module"]) / "build/reports"
            xml = root / "jacoco/sampleCoverage/sampleCoverage.xml"
            pit = root / "pit/mutations.xml"
            xml.parent.mkdir(parents=True)
            pit.parent.mkdir()
            target = probe["target"]
            xml.write_text(f'<report><class name="{target}"/><counter type="LINE" covered="1" missed="0"/></report>')
            self.assertIsNone(observe.measurement(probe, 0))
            pit.write_text(f'<mutations><mutation status="KILLED"><mutatedClass>{target}</mutatedClass></mutation></mutations>')
            self.assertEqual(observe.measurement(probe, 0)["mutations"], ["KILLED"])
            self.assertIsNone(observe.measurement(probe, pit.stat().st_mtime_ns + 1))
            self.assertIsNone(observe.measurement(dict(probe, target="Other"), 0))

    def test_summary_separates_shared_and_nested_cases(self):
        case = next(name for name in domains.REGISTRY["now-hr"]["quick"][":now-admin-mvc-server"]
                    if "HrGroupAudit" in name)
        run = {"cases": {case + "$Nested/test": "PASS"}}
        totals = domains.totals(["now-am", "now-hr", "now-mvc-server"], run)
        self.assertEqual([c["PASS"] for c in totals.values()], [0, 1, 1])
        html = dashboard.domain_table(dict(totals=totals, runs={"probes": {"measurements": {
            "now-hr": {"mutations": ["KILLED", "SURVIVED"],
                       "coverage": [{"type": "LINE", "covered": "23", "missed": "4"}]}}}}))
        self.assertIn("now-hr", html)
        self.assertIn("1/2", html)
        self.assertIn("23/27", html)

    def test_multi_module_dashboard_keeps_distinct_fresh_evidence(self):
        selected = ["now-hr"]
        by_case = {next(iter(names)) + "/test": module
                   for module, names in domains.bindings(selected, "quick").items()}
        run = dict(cases=dict.fromkeys(by_case, "PASS"), modules=by_case, failures={}, failed_tasks=[],
                   status="PASS", exit_code=0, started="2026-12-15T01:00:00+00:00")
        report = dict(commit="a"*40, tree="b"*40, domains=selected, phase="stage", status="PASS",
                      environment=dict(os="local", jdk="25", gradle="9.1.0"), runs={"quick": run})
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder).resolve()
            attempt = regression.publish(root, report)
            checks = regression.metrics.read_run(attempt / "quick.json")["checks"]
            paths = {attempt / item["evidence"]["path"] for item in checks}
            self.assertEqual(len(paths), len(set(by_case.values())))
            for path in paths:
                evidence = regression.metrics.read_run(path)
                self.assertEqual(len(evidence["cases"]), 1)
                self.assertEqual(evidence["module"], by_case[next(iter(evidence["cases"]))])
            self.assertNotIn("원문 미확인", (root / "index.html").read_text(encoding="utf-8"))

    def test_partial_architecture_results_block_the_stage(self):
        selected = ["now-corp", "now-ct"]
        cases = {name + "/a": module for module, names in domains.bindings(selected, "gate").items()
                 for name in names}

        def passed(mapping):
            return dict(cases=dict.fromkeys(mapping, "PASS"), modules=mapping, status="PASS",
                        failures={}, exit_code=0, failed_tasks=[])

        rules = {"quality.DomainArchitectureTest/" + domain: ":now-quality" for domain in selected}
        report = dict(phase="stage", domains=selected, runs={
            "gate": passed(cases), "boundaries": passed(rules)})
        self.assertEqual(regression.assess(report, passed(cases)), "PASS")
        report["runs"]["boundaries"] = passed(dict.fromkeys(rules, ":now-cm"))
        self.assertEqual(regression.assess(report, passed(cases)), "BLOCKED")
        rules.popitem()
        report["runs"]["boundaries"] = passed(rules)
        self.assertEqual(regression.assess(report, passed(cases)), "BLOCKED")
