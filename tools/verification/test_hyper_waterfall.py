"""Hyper-Waterfall의 실제 상태표와 스킬, YAML 예시의 일관성을 검사한다."""
from pathlib import Path
import re
import unittest
from urllib.parse import unquote

import yaml
from markdown_it import MarkdownIt

ROOT = Path(__file__).resolve().parents[2]
FLOW = ROOT / "aiworks/agents/hyper-waterfall"


def read(name):
    return (FLOW / name).read_text(encoding="utf-8")


def examples(name):
    return [yaml.safe_load(block.removesuffix("---\n")) for block in re.findall(r"```yaml\n(.*?)```", read(name), re.S)]


def instructions():
    for name in ("AGENTS.md", "platform/AGENTS.md", "adapters/integration/AGENTS.md", "ui/runtime/AGENTS.md",
                 ".opencode/memory/module_rules.md", ".agents/skills/java-coding-standards/SKILL.md"):
        yield ROOT / name
    yield from FLOW.rglob("*.md")
    yield from (ROOT / "aiworks/manual/hyper-waterfall").glob("*.md")
    yield from (ROOT / ".opencode/commands").glob("todaytodo*.md")
    for skill in ("todaytodo", "todaytodo-batch", "hyper-waterfall", "skill-router", "verify"):
        yield from (ROOT / ".agents/skills" / skill).rglob("*.md")


def link_sources():
    yield from instructions()
    for base in (".agents/skills", ".opencode/skills", "aiworks/coding-agent/opencode/skills"):
        yield from (ROOT / base).rglob("*.md")
    # 배포·명령 예시는 과거 버전의 문구를 보존하고 링크만 확인한다.
    yield ROOT / "aiworks/coding-agent/README.md"
    yield from (ROOT / "aiworks/coding-agent/opencode/commands").glob("todaytodo*.md")
    yield from (ROOT / "aiworks/prompt/archive").rglob("todaytodo.md")


class WorkflowTests(unittest.TestCase):
    def setUp(self):
        self.edges = {}
        cells = []
        for token in MarkdownIt().enable("table").parse(read("state-machine.md")):
            if token.type == "tr_open":
                cells = []
            elif token.type == "inline":
                cells.append(token.content)
            if token.type != "tr_close" or cells[0] == "현재 상태":
                continue
            source, target, guard = cells
            self.assertRegex(source, r"^[A-Z_]+$")
            self.assertRegex(target, r"^[A-Z_]+$")
            self.assertNotIn((source, target), self.edges)
            self.edges[source, target] = guard

    def parents(self, target):
        return {a for a, b in self.edges if b == target}

    def test_issue_workflow_does_not_require_pilot_measurements(self):
        flow = read("workflow.md")
        state = read("state-machine.md")
        self.assertNotRegex(flow + state, r"report_pilot\.py (start|observe|status|finish|list|evaluate|link)\b|P4 측정|전사 횟수")
        self.assertIn("독립 검증", flow)
        self.assertIn("FINAL_APPROVED", state)
        self.assertIn("report_pilot.py check", state)

    def test_batch_uses_two_documents_without_skipping_plan_check(self):
        self.assertIn("Batch", self.edges.get(("BRANCH_CREATED", "TASK_PLAN_DRAFTED"), ""))
        self.assertEqual(self.parents("TASK_PLAN_DRAFTED"), {"BRANCH_CREATED"})
        self.assertIn("Batch", self.edges["TASK_PLAN_DRAFTED", "PLAN_CHECKED"])
        self.assertIn("대화형", self.edges["TASK_PLAN_DRAFTED", "PLAN_CHECKED"])
        rules = read("batch-mode.md").split('id="batch-documents"')[1].split('## 2.')[0]
        self.assertEqual(re.findall(r"`(aiworks/[^`]+\.md)`", rules), [
            "aiworks/plans/yyyy_mm/task_m{N}_{issue}.md",
            "aiworks/report/yyyy_mm/task_m{N}_{issue}_report.md"])

    def test_entry_reaches_common_checks_and_batch_rules(self):
        entry = read("../../../.agents/skills/todaytodo/SKILL.md")
        alias = read("../../../.agents/skills/todaytodo-batch/SKILL.md")
        self.assertIn("../todaytodo/SKILL.md", alias)
        self.assertIn("`todaytodo <issue> batch`", alias)
        self.assertIn("`todaytodo <issue> [batch]`", entry)
        self.assertIn("workflow.md#entry", entry)
        self.assertIn("workflow-state-manager.md#handoff", entry)
        self.assertNotIn("git rev-parse HEAD", entry)
        self.assertNotRegex(entry, r"(?i)(?:LOW|MEDIUM|HIGH|CRITICAL).*verify")
        self.assertIn("승인", entry)
        self.assertIn("batch", entry)
        self.assertNotIn("TODO_RECORDED", read("workflow.md"))
        self.assertIn("TODO_RECORDED", read("workflow-state-manager.md").split('id="legacy"')[1])
        guide = read("workflow.md").split('id="entry"')[1].split('id="minimal-change"')[0]
        for ref in ("quality.md#planned-scope", "batch-mode.md#batch-mode", "batch-mode.md#batch-documents", "batch-mode.md#batch-input",
                    "quality.md", "verification.md#stage-check", "verification.md#scope"):
            self.assertIn(ref, guide)
        self.assertIn("workflow.md#entry", read("../../../.agents/skills/hyper-waterfall/SKILL.md"))
        self.assertIn("verification.md", read("../../../.agents/skills/verify/SKILL.md"))
        self.assertIn("verification.md#scope", read("../../../.agents/skills/skill-router/SKILL.md"))

    def test_default_work_uses_request_and_result(self):
        rules = (ROOT / "AGENTS.md").read_text(encoding="utf-8")
        self.assertIn("docs/guide/workflow.md#entry", rules)
        self.assertIn("작업 요청 자체가 승인", rules)
        self.assertIn("결과만 보고", rules)
        self.assertIn("`now_gen`에서만", rules)
        self.assertNotIn("integration-contract.md#router-timing", rules)
        self.assertNotIn("hyper-waterfall/workflow.md#entry", rules)

    def test_optional_router_entry_points_share_the_tier_policy(self):
        root = ROOT / ".agents/skills"
        for path in (root / "hyper-waterfall/SKILL.md", root / "skill-router/SKILL.md",
                     FLOW / "workflow.md"):
            with self.subTest(path=path):
                body = path.read_text(encoding="utf-8")
                self.assertIn("integration-contract.md#router-timing", body)
                self.assertNotRegex(body, r"단계마다 .*?Skill Router|skill-router`가 단계마다")
        for name in ("hyper-waterfall", "skill-router"):
            meta = yaml.safe_load((root / name / "SKILL.md").read_text(encoding="utf-8").split("---\n", 2)[1])
            self.assertIn("Light", meta["description"])

    def test_router_timing_and_reselection_conditions(self):
        contract = read("integration-contract.md")
        self.assertIn('id="router-timing"', contract)
        policy = contract.split('id="router-timing"', 1)[1].split("\n## ", 2)[1]
        rows = [row for row in policy.splitlines() if row.startswith("| ")]
        light = next(row for row in rows if row.startswith("| Light |"))
        self.assertRegex(light, "착수.*1회")
        self.assertIn("재호출 없이", light)
        standard = next(row for row in rows if row.startswith("| Standard"))
        self.assertIn("단계 진입·재개", standard)
        self.assertIn("기존 입력", standard)
        conditions = re.findall(r"(?m)^- \*\*([^*]+)\*\*", policy)
        self.assertCountEqual(conditions, [
            "범위 변경", "위험도 변경", "승인 범위 변경", "검증 요청 변경", "재개 근거 부족",
        ])
        self.assertIn("independentVerificationRequested", policy)
        self.assertIn("quality.md#retry", policy)
        self.assertIn("기존 선택", policy)
        for ref in ("#resume", "quality.md", "verification.md#scope", "state-machine.md", "#task-tiers"):
            self.assertIn(ref, policy)

    def test_light_routing_preserves_approvals_and_verification(self):
        rules = read("workflow.md").split('id="light-result"', 1)[1].split("\n### ", 2)[1]
        for ref in ("integration-contract.md#router-timing", "verification.md#stage-check",
                    "verification.md#scope", "risk-policy.md", "최초 승인", "최종 승인"):
            self.assertIn(ref, rules)
        self.assertIn("verification.md#stage-check", read("state-machine.md"))
        self.assertIn("#test-first", rules)
        self.assertLess(rules.index("#test-first"), rules.index("#stage-check"))
        self.assertLess(rules.index("#stage-check"), rules.index("최종 승인"))
        self.assertIn("BLOCKED", read("integration-contract.md"))
        self.assertIn("최종 승인", self.edges["FINAL_REPORT_DRAFTED", "FINAL_APPROVED"])
        self.assertIn("최초·최종 승인", read("integration-contract.md"))

    def test_independent_verification_follows_the_scope_table(self):
        rows = [line for line in read("verification.md").splitlines() if line.startswith("| ")]
        light = next(line for line in rows if line.startswith("| Light MEDIUM |"))
        low = next(row for row in rows if row.startswith("| LOW "))
        self.assertIn("실행하지 않는다", low)
        self.assertIn("Standard", low)
        self.assertIn("Light", low)
        self.assertIn("verify", low)
        self.assertIn("명시적으로 요청한 경우에만", light)
        standard = next(line for line in rows if line.startswith("| Standard MEDIUM"))
        self.assertIn("기본 1회", standard)

    def test_router_can_reuse_the_choice_after_resume(self):
        request, response = examples("integration-contract.md")
        for key in ("tier", "risk", "consumers", "independentVerificationRequested",
                    "approvedScope", "availableSkills", "changedPaths", "acceptanceCriteria"):
            self.assertIn(key, request)
        self.assertIsInstance(request["independentVerificationRequested"], bool)
        self.assertIn(request["tier"], ("LIGHT", "STANDARD", "FULL"))
        self.assertEqual(request["risk"], response["classification"]["risk"])
        self.assertIn("integration-contract.md", read("task-state-template.md"))
        self.assertIn("Light", read("integration-contract.md"))
        router = read("task-state-template.md").split("## 4. Skill Router")[1].split("## 5.")[0]
        for key in ("consumers", "tier", "independentVerificationRequested", "requiredChecks"):
            self.assertIn(key, router)
        self.assertIn("quality.md", router)
        self.assertIn("변경", router)
        self.assertIn("원본", router)
        self.assertIn("규칙", router)
        self.assertIn("승인", router)
        self.assertIn("수락", router)

    def test_issue_entry_uses_one_conditional_guide(self):
        workflow = read("workflow.md")
        self.assertIn('id="entry"', workflow)
        guide = workflow.split('id="entry"')[1].split('id="minimal-change"')[0]
        for trigger in ("신규", "재개", "Light", "Batch", "단계", "최종"):
            self.assertIn(trigger, guide)
        for ref in ("#resume", "#initial-baseline", "#task-tiers", "batch-mode.md",
                    "integration-contract.md", "verification.md#scope", "state-machine.md"):
            self.assertIn(ref, guide)
        for name in ("hyper-waterfall", "todaytodo"):
            skill = read(f"../../../.agents/skills/{name}/SKILL.md")
            self.assertIn("workflow.md#entry", skill)
            self.assertNotIn("issue-provider.md", skill)
        self.assertIn('id="entry"', read("workflow.md"))

    def test_baseline_precedes_plan_file(self):
        text = read("workflow.md").split("## 착수 또는 재개")[1].split('id="minimal-change"')[0]
        self.assertLess(text.index("quality.md#initial-baseline"), text.index("[Tier별 기록](#task-tiers)"))
        for name in ("batch-mode.md", "state-machine.md"):
            self.assertIn("quality.md#initial-baseline", read(name))
        self.assertIn("quality.md#initial-baseline", self.edges["BRANCH_CREATED", "TASK_PLAN_DRAFTED"])
        policy = read("quality.md").split('id="initial-baseline"', 1)[1].split("\n## ", 2)[1]
        self.assertIn("--isolated", policy)
        self.assertIn("--reuse-baseline", policy)

    def test_plan_and_every_stage_require_checks(self):
        self.assertEqual(self.parents("PLAN_CHECKED"), {"TASK_PLAN_DRAFTED"})
        self.assertEqual(self.parents("VERIFICATION_PENDING"), {"STAGE_CHECKING", "STAGE_VERIFIED"})
        self.assertIn("자체 PASS", self.edges["STAGE_CHECKING", "VERIFICATION_PENDING"])
        self.assertIn("FINAL", self.edges["STAGE_VERIFIED", "VERIFICATION_PENDING"])
        self.assertEqual(self.parents("STAGE_IMPLEMENTING"), {"PLAN_CHECKED", "STAGE_VERIFIED"})
        self.assertEqual(self.parents("STAGE_CHECKING"), {"STAGE_IMPLEMENTING"})
        self.assertEqual(self.parents("STAGE_VERIFIED"), {"STAGE_CHECKING", "VERIFICATION_COMPLETED"})
        self.assertIn("PASS", self.edges["STAGE_CHECKING", "STAGE_VERIFIED"])
        self.assertIn("STAGE PASS", self.edges["VERIFICATION_COMPLETED", "STAGE_VERIFIED"])

    def assert_decision(self, rules, condition, *required):
        matches = [line.split("|")[2] for line in rules.splitlines() if line.startswith(f"| {condition} |")]
        self.assertEqual(len(matches), 1, condition)
        for term in required:
            self.assertIn(term, matches[0], condition)

    def test_commit_only_and_both_integration_targets(self):
        skill = read("../../../.agents/skills/todaygit/SKILL.md")
        self.assertIn("git-worktree.md#local-integration", skill)
        self.assertNotRegex(skill, r"다른 브랜치.*커밋으로|local/task\{N\}.*병합")
        rules = read("git-worktree.md").split('id="local-integration"')[1].split("## Git Worktree 운영 원칙")[0]
        for request, evidence in (
            ("커밋만", ["커밋", "종료"]),
            ("공식 Issue", ["local/task{N}", "프로젝트", "번호"]),
            ("내부 작업", ["local/task-{주제}", "내부 ID", "기준"]),
            ("불일치", ["보류"]),
        ):
            self.assert_decision(rules, request, *evidence)
        for proof in ("최종 승인", "로컬 통합 승인", "HEAD", "Worktree", "승인 커밋"):
            self.assertIn(proof, rules)
        self.assertIn("로컬 통합", self.edges["FINAL_APPROVED", "MERGED"])

    def test_request_intent_selects_only_the_next_action(self):
        guide = read("workflow.md").split('id="entry"')[1].split('id="minimal-change"')[0]
        for intent, required in (
            ("조회·검토", ["읽기 전용", "종료"]),
            ("신규 구현", ["최초 승인", "수락", "#planned-scope"]),
            ("재개", ["#resume", "기존 모드", "승인 범위"]),
            ("승인·통합", ["최종 승인", "로컬 통합", "각각"]),
        ):
            with self.subTest(intent=intent):
                self.assert_decision(guide, intent, *required)
        self.assertEqual(guide.count("로컬 통합"), 1)
        self.assertIn("issue-provider.md", guide)
        self.assertIn("workflow-state-manager.md#internal", guide)
        self.assertIn("batch-mode.md#batch-mode", guide)
        self.assertEqual(self.parents("FINAL_APPROVED"), {"FINAL_REPORT_DRAFTED"})

    def test_approval_inputs_are_reused_until_scope_changes(self):
        flow = read("workflow.md")
        plan = flow.split('id="plan-check"')[1].split('id="acceptance-id"')[0]
        for field in ("최초 승인", "수락 ID", "소비자", "필수 검사", "기준선", "실제", "차이"):
            self.assertIn(field, plan)
        self.assertIn("#holds", plan)
        self.assertIn("verification.md#scope", plan)
        self.assertIn("#initial-baseline", plan)
        for place in ("단계 상태", "최종 보고"):
            self.assert_decision(flow, place, "AC-01", "테스트")
        self.assertIn("기존 ID", flow)
        self.assertIn("새 ID", flow)
        self.assertIn("CHANGE_PENDING", read("state-machine.md"))

    def test_resume_exact_commit_or_recover_candidates(self):
        resume = read("workflow-state-manager.md").split('id="resume"')[1].split('id="legacy"')[0]
        direct = resume.split("후보 탐색")[0]
        for evidence in ("지정 커밋", "Worktree", "승인 원본", "검증 대상", "후속 커밋"):
            self.assertIn(evidence, direct)
        self.assertNotIn("git worktree list", direct)
        self.assertNotIn("후보별", direct)
        self.assertEqual(resume.count("git worktree list --porcelain"), 1)
        fallback = resume.split("후보 탐색", 1)[1]
        self.assertIn("후보별", fallback)
        self.assertIn("git worktree list", fallback)
        for reason in ("모호", "불일치", "근거 부족"):
            self.assertIn(reason, fallback)
        self.assertIn("누적 사용량", resume)
        self.assertIn("잔여 예산", resume)
        self.assertIn("보류", resume)

    def test_integration_smoke_and_approval_drift(self):
        rules = read("quality.md").split('id="integration-smoke"')[1].split("\n## ", 1)[0]
        for scenario, required in (
            ("동일", ["승인 트리", "환경", "산출물", "새로 실행"]),
            ("결과 기록만", ["내용", "문서", "스모크"]),
            ("소스·설정 변경", ["영향", "재검증", "재승인"]),
            ("근거 부족", ["전체 필수 검사", "BLOCKED"]),
        ):
            with self.subTest(scenario=scenario):
                self.assert_decision(rules, scenario, *required)
        self.assertIn("check_workflow.py", rules)
        self.assertIn("누락", rules)
        self.assertIn("quality.md#integration-smoke", read("git-worktree.md"))
        self.assertRegex(read("state-machine.md"), r"통합 검증 실패.*MERGED.*보류")
        self.assertEqual(self.parents("MERGED"), {"FINAL_APPROVED"})

    def test_final_and_integration_cannot_bypass_verification(self):
        self.assertEqual(self.parents("FINAL_REPORT_DRAFTED"), {"STAGE_VERIFIED", "VERIFICATION_COMPLETED"})
        self.assertIn("LOW", self.edges["STAGE_VERIFIED", "FINAL_REPORT_DRAFTED"])
        self.assertIn("FINAL PASS", self.edges["VERIFICATION_COMPLETED", "FINAL_REPORT_DRAFTED"])
        self.assertEqual(self.parents("FINAL_APPROVED"), {"FINAL_REPORT_DRAFTED"})
        self.assertEqual(self.parents("MERGED"), {"FINAL_APPROVED"})
        self.assertEqual(self.parents("ISSUE_CLOSED"), {"MERGED"})
        self.assertEqual(self.parents("INTERNAL_COMPLETED"), {"MERGED"})
        self.assertIn("공식", self.edges["MERGED", "ISSUE_CLOSED"])
        self.assertIn("통합 검증", self.edges["MERGED", "INTERNAL_COMPLETED"])
        self.assertIn("최종 승인", self.edges["MERGED", "INTERNAL_COMPLETED"])
        self.assertEqual(self.parents("BRANCH_CREATED"), {"ISSUE_REGISTERED", "INTERNAL_REGISTERED"})

    def test_paths_reach_closure_and_cannot_skip_the_first_check(self):
        def can_close(origin, finish, stop=None):
            # STAGE 판정에서 FINAL 전이로 빠지는 경로는 허용하지 않는다.
            pending = [(origin, None)]
            seen = set()
            while pending:
                state, scope = pending.pop()
                if state == finish:
                    return True
                if state == stop or (state, scope) in seen:
                    continue
                seen.add((state, scope))
                for (source, target), guard in self.edges.items():
                    if source != state or "BLOCKED" in guard:
                        continue
                    if state == "VERIFICATION_COMPLETED" and f"{scope} PASS" not in guard:
                        continue
                    next_scope = scope
                    if target == "VERIFICATION_PENDING":
                        next_scope = "STAGE" if state == "STAGE_CHECKING" else "FINAL"
                    pending.append((target, next_scope))
            return False

        for start, end in (("ISSUE_REGISTERED", "ISSUE_CLOSED"), ("INTERNAL_REGISTERED", "INTERNAL_COMPLETED")):
            self.assertTrue(can_close(start, end))
            for checkpoint in ("PLAN_CHECKED", "STAGE_CHECKING", "STAGE_VERIFIED", "FINAL_APPROVED", "MERGED"):
                with self.subTest(start=start, checkpoint=checkpoint):
                    self.assertFalse(can_close(start, end, stop=checkpoint))

    def test_internal_identity_can_resume_without_issuing_a_number(self):
        self.assertIn("workflow-state-manager.md#internal", read("workflow.md"))
        manager = read("workflow-state-manager.md")
        self.assertIn("task_internal_{internal_id}.md", manager)
        self.assertIn("task_{provider}_{issue}.md", manager)
        self.assertIn("task_m0_{internal_id}", manager)
        self.assertIn("workflow-state-manager.md#internal", read("task-state-template.md"))
        self.assertIn("internal", read("issue-provider.md"))
        self.assertIn("공식", self.edges["ISSUE_REGISTERED", "BRANCH_CREATED"])
        template = yaml.safe_load(read("task-state-template.md").split("---\n", 2)[1])
        self.assertEqual(template["internal_id"], "")
        self.assertIsNone(template["issue"])
        self.assertIn("NOT_APPLICABLE", manager.split('id="internal"')[1].split("## 2.")[0])
        self.assertIn("승인 원본", self.edges["INTERNAL_REGISTERED", "BRANCH_CREATED"])

    def test_stage_count_and_retry_rules_have_one_source(self):
        self.assertNotRegex(read("workflow.md"), r"[23]~[46]단계")
        for name in ("state-machine.md", "verification.md"):
            self.assertIn("quality.md#retry", read(name))
        self.assertIn("최초", read("workflow.md"))
        self.assertIn("최종 승인", read("workflow.md"))

    def test_initial_state_has_no_assumed_success(self):
        state = yaml.safe_load(read("task-state-template.md").split("---\n", 2)[1])
        self.assertEqual(state["schema_version"], 2)
        self.assertEqual(state["approvals"], dict.fromkeys(["initial", "final_report", "issue_close"], "PENDING"))
        self.assertEqual(state["stage_check"]["result"], "PENDING")
        self.assertFalse(state["stage_check"]["candidate_tree"])
        self.assertEqual(state["verification"]["result"], "PENDING")
        self.assertIsNone(state["verification"]["required"])

    def test_router_and_batch_use_the_same_transition_policy(self):
        request, response = examples("integration-contract.md")
        self.assertTrue(response["requiredChecks"])
        self.assertEqual(response["approvalGate"], "NONE")
        self.assertIn("구현", " ".join(request["approvedScope"]))
        batch, = examples("batch-mode.md")
        self.assertEqual(batch["mode"], "BATCH")
        self.assertTrue(batch["batch"]["scope"])
        self.assertIn("verification.md#stage-check", read("batch-mode.md"))

    def test_batch_entry_points_share_automatic_budget_defaults(self):
        plan, = examples("batch-mode.md")
        self.assertEqual(plan["batch"]["budget"], {
            "max_minutes": 120, "max_files": 35, "max_commits": 6,
        })
        self.assertRegex(read("batch-mode.md"), r"지정한 항목.*우선.*생략한 항목.*기본값")
        rules = read("batch-mode.md").split('id="batch-mode"')[1].split('id="batch-input"')[0]
        self.assertIn("Light", rules)
        self.assertIn("INTERACTIVE", rules)
        self.assertRegex(rules, r"재개.*누적 사용량.*유지")
        self.assertRegex(rules, r"기본값.*보류")
        self.assertRegex(rules, r"최초 승인.*Batch 실행.*허용")

    def test_active_instructions_do_not_restore_intermediate_approval(self):
        for path in instructions():
            content = path.read_text(encoding="utf-8")
            if path == FLOW / "workflow-state-manager.md":
                content = re.sub(r"### 구형 상태.*?(?=\n## 4\.)", "", content, flags=re.S)
            with self.subTest(path=path.relative_to(ROOT)):
                self.assertNotRegex(content,
                                    r"STAGE_REVIEW_PENDING|STAGE_APPROVED|(?:TASK|IMPL)_PLAN_APPROV"
                                    r"|approvals\.(current_stage|batch_approval)|단계 승인 요청|다음 단계 진입 승인")

    def test_am_checks_are_bound_to_the_workflow(self):
        rules = read("quality.md")
        for phase in ("baseline", "stage", "final", "report"):
            self.assertIn(f"tools/verification/quality/waterfall.py {phase} --base", rules)
        for path in ("workflow.md", "state-machine.md", "verification.md", "batch-mode.md"):
            with self.subTest(path=path):
                self.assertIn("quality.md", read(path))
        state = yaml.safe_load(read("task-state-template.md").split("---\n", 2)[1])
        self.assertEqual(state["quality"]["status"], "PENDING")
        self.assertFalse(state["quality"]["base"])

    def test_workflow_links_and_anchors(self):
        """작업 규칙 내부의 링크를 확인한다. 독립 배포하는 개발 문서는 자체 색인에서 검사한다."""
        parser = MarkdownIt().enable("table")
        for page in sorted(set(link_sources())):
            for token in parser.parse(page.read_text(encoding="utf-8")):
                for child in token.children or ():
                    href = child.attrGet("href")
                    if not href or "://" in href:
                        continue
                    with self.subTest(page=page.relative_to(ROOT), href=href):
                        name, _, anchor = unquote(href).partition("#")
                        target = (page.parent / name).resolve() if name else page
                        if target.is_relative_to(ROOT / "docs"):
                            relative = target.relative_to(ROOT / "docs")
                            self.assertTrue(
                                (not any(part.startswith(".") for part in relative.parts)
                                 and (not relative.parts or relative.parts[0] != "manual"))
                                or target in (ROOT / "docs/manual/now-gen.html", ROOT / "docs/manual/prd.html"),
                                href)
                            if not (ROOT / "docs").exists():
                                continue
                        self.assertTrue(target.exists())
                        if anchor:
                            body = target.read_text(encoding="utf-8")
                            ids = set(re.findall(r'<a\s+id="([^"]+)"', body))
                            for heading in re.findall(r"^#{1,6} +(.+)$", body, re.M):
                                ids.add(re.sub(r"[^\w -]", "", heading.lower()).replace(" ", "-"))
                            self.assertIn(anchor, ids)


if __name__ == "__main__":
    unittest.main()
