"""작업 지침과 스킬의 상대 링크 및 문서 앵커를 검사한다."""
from pathlib import Path
import re
import unittest
from urllib.parse import unquote

from markdown_it import MarkdownIt

ROOT = Path(__file__).resolve().parents[2]


def instructions():
    for name in ("AGENTS.md", "platform/AGENTS.md", "adapters/integration/AGENTS.md", "ui/runtime/AGENTS.md",
                 ".opencode/memory/module_rules.md", ".agents/skills/java-coding-standards/SKILL.md"):
        yield ROOT / name
    yield from (ROOT / "aiworks/agents").glob("*.md")
    yield from (ROOT / ".opencode/commands").glob("*.md")


def link_sources():
    yield from instructions()
    for base in (".agents/skills", ".opencode/skills", "aiworks/coding-agent/opencode/skills"):
        yield from (ROOT / base).rglob("*.md")
    # 배포·명령 예시는 과거 버전의 문구를 보존하고 링크만 확인한다.
    yield ROOT / "aiworks/coding-agent/README.md"
    yield ROOT / "aiworks/prompt/archive/commands/todaytodo.md"


class InstructionTests(unittest.TestCase):
    def test_issue_guides_are_linked_from_root(self):
        rules = (ROOT / "AGENTS.md").read_text(encoding="utf-8")
        for guide in ("git-worktree", "issue-provider", "issue-tracker"):
            self.assertIn(f"(aiworks/agents/{guide}.md)", rules)
        self.assertIn("docs/guide/workflow.md#entry", rules)
        self.assertIn("작업 요청 자체가 승인", rules)
        self.assertIn("결과만 보고", rules)

    def test_instruction_links_and_anchors(self):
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
