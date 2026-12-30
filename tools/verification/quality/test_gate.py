import unittest

from gate import classify


class GateTest(unittest.TestCase):
    def test_an_absent_consumer_never_passes(self):
        self.assertEqual(classify(0, "> Task :a:qualitySample", [":a", ":b"]), "MISSING")

    def test_execution_failure_is_not_a_test_failure(self):
        self.assertEqual(classify(1, "Task not found", [":a"]), "ERROR")
        self.assertEqual(classify(1, "> Task :a:qualitySample FAILED\n1 test completed, 1 failed", [":a"]), "FAIL")

    def test_current_execution_required(self):
        for status in (" SKIPPED", " FROM-CACHE", " UP-TO-DATE", " NO-SOURCE"):
            self.assertEqual(classify(0, "> Task :a:qualitySample" + status, [":a"]), "MISSING")
        self.assertEqual(classify(0, "> Task :a:qualitySample", [":a"]), "PASS")

    def test_pair_requires_same_candidate_and_no_missing_checks(self):
        """로컬과 CI의 커밋·내용·필수 대상·선택 검사의 사유가 모두 있어야 한다."""
        from gate import compare_runs
        local = dict(command=["./gradlew","qualityGate"], domains=["now-am"], modules=[":one"],
                     commit="a"*40, before="b"*64, after="b"*64, status="PASS", exit_code=0,
                     optional={"browser":"별도 실행"}, origin="local")
        ci = dict(local, origin="ci")
        compare_runs(local,ci)
        for change in (dict(origin="local"),dict(commit="0"*40),dict(before="e"*64,after="e"*64),
                       dict(status="MISSING"),dict(exit_code=1),dict(modules=[]),dict(optional={"browser":""})):
            with self.assertRaises(ValueError):
                compare_runs(local,dict(ci,**change))
