# #339 S0-01 기존 작업과 SPA 소비자 대조

마일스톤 6 · local/task339 · Standard MEDIUM · 18bd09eab. [설계](../../../docs/manual/webui/now-js-migration.md) 37건과 [세부 검증](../../../docs/manual/webui/now-js-issues.md) 57건을 대조했다. [경로표](../../../docs/reference/now-js-migration.md)의 파일별 대응 → 소속 제목 M → 아래 한 행 → 담당 S 순으로 찾는다. 원본 수는 최초 소유 경로 수다. 0은 별도 소유 경로가 없다는 뜻이다. SHA는 통합 근거이며 조건부·미완료 행은 한계를 확인한 기준이다. 경로는 현재 트리에서 확인할 대표 소비 지점이다.

| 설계 | 원본 | 세부 검증 | 소비자 | 담당 | 판정 | 근거 SHA | 확인 경로 | 미검증·후속 |
|---|---:|---|---|---|---|---|---|---|
| M0-01 | 0 | M0-01 | 이전담당자 | S0 | 재사용 | 512b8f4fb | `docs/reference/now-js-migration.md` | 현재 남은 호출과 배포별 메뉴 |
| M0-02 | 0 | M0-02 | HR조회 | S10 | 재사용 | e2d350fd1 | `docs/reference/now-js-hr-baseline.md` | SPA 뒤로 가기와 재진입 |
| M0-03 | 0 | M0-03 | 배포담당 | S15 | 수정 | 5d786c1a0 | `docs/reference/now-js-rollback.md` | 게시본과 캐시 동시 복원 |
| M1-01 | 0 | M1-01 | JS·TS개발자 | S1 | 재사용 | 89b60d8aa | `now-ui/now-js/tsconfig.json` | 별도 SPA 산출물 |
| M1-02 | 0 | M1-02 | 솔루션개발자 | S2 | 수정 | 89b60d8aa | `now-ui/now-js/src/index.ts` | 확장 중복·순환 차단 |
| M1-03 | 0 | M1-03 | 관리자JAR | S1 | 수정 | 89b60d8aa | `now-ui/now-js/vite.config.js` | HTML 진입과 청크 경로 |
| M2-01 | 2 | M2-01 | 화면종료처리 | S3 | 재사용 | 6938df9d6 | `now-ui/now-js/src/core/core.ts` | 라우트 전환 연쇄 해제 |
| M2-02 | 2 | M2-02 | HR조회 | S4 | 재사용 | 6938df9d6 | `now-ui/now-js/src/network/transport.ts` | 세션 교체 중 요청 취소 |
| M2-03 | 2 | M2-03 | 사용자캐시 | S4 | 수정 | 6938df9d6 | `now-ui/now-js/src/storage/cache.ts` | 탭간 회사 변경 격리 |
| M2-04 | 28 | M2-04 | 다국어위젯 | S5 | 수정 | 6938df9d6 | `now-ui/now-js/src/i18n/messages.ts` | 카탈로그별 누락 검사 |
| M3-01 | 9 | M3-01 | 본문컨테이너 | S3 | 수정 | 9fcb65e65 | `now-ui/now-js/src/style.css` | Workspace 스타일 격리 |
| M3-02 | 6 | M3-02 | 소속편집창 | S5 | 수정 | 9fcb65e65 | `now-ui/now-js/src/domains/hr/membership-editor.ts` | Form·Dialog 공통 속성 |
| M4-01 | 2 | M4-01 | 소속목록 | S10 | 재사용 | 42fe5ca2b | `now-ui/now-js/src/domains/hr/membership.ts` | 실제 게시본 원본 연결 |
| M4-02 | 12 | M4-02 | 부서선택 | S5 | 수정 | 42fe5ca2b | `now-ui/now-js/src/ui/tree/index.ts` | 선언형 Tree 선택 해제 |
| M4-03 | 6 | M4-03 | 사용자목록 | S5 | 수정 | 42fe5ca2b | `now-ui/now-js/src/ui/grid/index.ts` | 문서별 열·페이징 전환 |
| M4-04 | 2 | M4-04 | 부서사용자 | S6 | 교체 | 42fe5ca2b | `now-ui/now-js/src/domains/hr/department-users.ts` | 고정 마운트를 문서 렌더러로 대체 |
| M5-01 | 3 | M5-01 | 사용자찾기 | S10 | 재사용 | 1bae0ab58 | `now-ui/now-js/src/domains/hr/user-picker.ts` | 복귀 시 포커스 |
| M5-02 | 1 | M5-02a,M5-02b | 소속편집 | S10 | 수정 | 1bae0ab58 | `now-ui/now-js/src/domains/hr/membership-write.ts` | 저장 후 게시 화면 재조회 |
| M6-01 | 45 | M6-01a,M6-01b | 문서검증기 | S5 | 수정 | 04a277fa3 | `now-ui/now-js/src/a2ui/document.ts` | 권한별 필드와 확장 등록 |
| M6-02 | 43 | M6-02 | 화면실행기 | S6 | 수정 | 04a277fa3 | `now-ui/now-js/src/a2ui/surface.ts` | 복수 배치 및 역순 응답 |
| M6-03 | 10 | M6-03a,M6-03b | Studio편집자 | S8 | 수정 | 04a277fa3 | `now-ui/now-js/src/a2ui/studio.ts` | S7 게시본과 이전 Revision 연계 |
| M6-04 | 5 | M6-04 | 초안작성자 | S9 | 수정 | 04a277fa3 | `now-ui/now-js/src/a2ui/ai.ts` | 실제 모델과 자동 게시 차단 |
| M7-01 | 11 | M7-01a,M7-01b | 로그인사용자 | S4 | 수정 | 976511cd8 | `now-ui/now-js/src/session/session.ts` | 다중 탭 만료 전파 |
| M7-02 | 2 | M7-02a,M7-02b | 회사전환자 | S4 | 수정 | 976511cd8 | `now-ui/now-js/src/storage/preferences.ts` | 이전 회사 선택 제거 |
| M7-03 | 4 | M7-03a,M7-03b | 메뉴이동 | S3 | 교체 | 976511cd8 | `now-ui/now-js/src/route/state.ts` | URL·이력·이탈 취소 통합 |
| M8-01 | 19 | M8-01a,M8-01b | 인사관리 | S12 | 수정 | 14f5235a7 | `now-ui/now-js/src/domains/hr/hr-admin.ts` | 업무별 게시 후 회귀 |
| M8-02 | 48 | M8-02a,M8-02b | 권한관리 | S7 | 수정 | 14f5235a7 | `now-ui/now-js/src/domains/am/am-admin.ts` | 메뉴 게시 취소 후 직접 접근 |
| M8-03 | 53 | M8-03a,M8-03b | 회사관리 | S12 | 수정 | 14f5235a7 | `now-ui/now-js/src/domains/management/company.ts` | Client·로그인별 솔루션 제외 |
| M8-04 | 52 | M8-04a,M8-04b,M8-04c | 공통관리 | S12 | 수정 | 14f5235a7 | `now-ui/now-js/src/domains/management/share.ts` | 동기화 후 캐시 갱신 |
| M8-05 | 58 | M8-05a,M8-05b | 콘텐츠관리 | S12 | 수정 | 14f5235a7 | `now-ui/now-js/src/domains/management/cms.ts` | 미디어 포함 게시 |
| M9-01 | 36 | M9-01a,M9-01b,M9-01c | 파일관리 | S13 | 수정 | 1be9705b9 | `now-ui/now-js/src/domains/flm/file-manager.ts` | 01b 확정·해제 및 권한 상속 보류 |
| M9-02 | 1 | M9-02 | CMS편집자 | S13 | 재사용 | 1be9705b9 | `now-ui/now-js/src/domains/management/cms-editor.ts` | 미디어 버전 고정 |
| M9-03 | 0 | M9-03a,M9-03b,M9-03c,M9-03d,M9-03e | 업무보고서 | S13 | 조건부 | 1be9705b9 | `docs/manual/webui/now-js-issues.md` | 03a~e 소비 화면·입력 계약 |
| M9-04 | 51 | M9-04 | 장면실행 | S13 | 재사용 | 1be9705b9 | `now-ui/now-js/src/domains/ui25d/scene-adapter.ts` | SPA 재진입 GPU 자원 해제 |
| M9-05 | 22 | M9-05 | 장면표본 | S13 | 폐기후보 | 1be9705b9 | `aiworks/working/2026_12/task_m9_332_probe.cjs` | 선택 앱 전용 Spine 제외 유지 여부 |
| M10-01 | 0 | M10-01a,M10-01b | 외부소비자 | S14 | 수정 | 18bd09eab | `now-ui/now-js/examples/consumer.ts` | 미완료 독립 설치·배포 조립 |
| M10-02 | 0 | M10-02a,M10-02b | 전환담당 | S15 | 수정 | 18bd09eab | `docs/reference/now-js-rollback.md` | 미완료 솔루션별 복귀 훈련 |

## 범위와 회귀

- 최초 d132ff593d61의 535개 중 522개는 현행이며 13개는 14f5235a7에서 빠진 M9-01 문서·블록·청크다. 상대 링크만 읽는 기존 검사 예제는 522개만 읽었다. 아래 검사는 5d786c1a0 보존 링크도 읽어 최초 트리와 현행을 따로 비교한다. 535개를 현재 배포 수로 쓰지 않는다.
- M0~3 보완 e83453b25, M8 선행 b7da3048c도 포함한다. app.ts의 mountMembership과 createRouteState는 고정 화면과 경로 상태를 연결한다. S6 문서 실행과 S3 Router로 교체할 때 기존 MVC 진입은 복귀 수단으로 유지한다.
- [#332 결과](../../report/2026_12/task_m9_332_report.md)와 5bbd8920a 기준 기본 5/6 통합은 M9-01a·01c·02·04·05다. 01b는 mediaOid 고정·다중 관계·업무 권한 상속 확정 후 재개한다. 03a~e는 Chart·Dashboard·Calendar·Excel/CSV·Report별 실제 소비 화면과 입력 계약이 필요하다. M10 네 항목은 미완료다.
- 폐기 후보는 선택 배포의 Spine 전용 의존 경로로 한정한다. templates/ui25d/test.html의 stage6 분기가 cm.spine.js와 spine-phaser-v4.min.js 및 stage6.js를 읽는다. 선택 앱에서는 사용 불가 안내와 일반 장면을 제공하고 Stage 6이 필요하면 기본·표본 JAR로 복귀한다. 다른 UI25D 자산과 기존 파일은 유지한다.
- Hyper-Waterfall·Skill Router 적용. 제품 소스·계약 변경 없음. 최초와 단계 문서 검사 234페이지 7,736링크 오류 0, 도메인 baseline과 stage는 NOT_APPLICABLE. Python 3.11.6에서 아래 코드를 저장소 루트에서 실행해 37/57/535/522/13과 PASS를 확인한다. 중복·누락·담당 누락은 각각 0건이다. 다음은 S0-02다.

```python
import subprocess as sp, re
from pathlib import Path
from collections import Counter
def read(p): return Path(p).read_text(encoding="utf-8")
def git(*args): return sp.check_output(["git",*args]).decode().strip()
root="now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base"
def tree(rev): return set(git("ls-tree","-r","--name-only",rev+":"+root).splitlines())
old,now=tree("d132ff593d61"),tree("18bd09eab")
ref=read("docs/reference/now-js-migration.md").split("\n## 파일별 대응\n")[1]
files={}
for line in ref.splitlines():
    if m:=re.match(r"### (M\d+-\d+) ·",line): owner=m[1]
    if m:=re.match(r"^\| \[([^\]]+)\]\((?:\.\./\.\./|https://github.com/NowOne/now-msa/blob/5d786c1a0c131ba90246ca6821da3757d3476f5c/)"+re.escape(root)+r"/([^)]+)\)",line):
        assert m[1]==m[2] and m[1] not in files
        files[m[1]]=owner
assert set(files)==old and len(old)==535 and now<=old and len(now)==522
print(Counter(files[k] for k in old-now)); assert {files[k] for k in old-now}=={"M9-01"}
manual="docs/manual/webui/now-js-"
ids=re.findall(r"\*\*(M\d+-\d+)\*\*",read(manual+"migration.md"))
details=re.findall(r"^#### \[(M\d+-\d+[a-z]?)\]",read(manual+"issues.md"),re.M)
assert len(ids)==len(set(ids))==37 and len(details)==len(set(details))==57
assert {i.rstrip("abcde") for i in details}==set(ids) and set(files.values())<=set(ids)
counts=Counter(files.values())
print(len(ids),len(details),len(files),len(now),len(old-now))
rows=[s.strip("|").strip().split(" | ") for s in read("aiworks/working/2026_12/task_m6_339_stage1.md").splitlines() if s.startswith("| M")]
assert [r[0] for r in rows]==ids
for i,n,parts,consumer,stage,action,sha,path,gap in rows:
    assert int(n)==counts[i] and parts.split(",")==[d for d in details if d.rstrip("abcde")==i]
    assert re.fullmatch(r"S([0-9]|1[0-5])",stage) and consumer and action and gap
    sp.run(["git","merge-base","--is-ancestor",sha,"18bd09eab"],check=True)
    sp.run(["git","cat-file","-e","18bd09eab:"+path.strip(chr(96))],check=True)
print("PASS")
```
