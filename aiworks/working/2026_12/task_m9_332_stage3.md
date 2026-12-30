# #332 M9 Stage 3 — CMS 원문 편집과 Revision (Full HIGH, BATCH)

기준 Stage 2 37246140c. 사용자 승인 범위인 M9-02 미디어 없는 원문 편집을 검증했다. M9-01b 및 미디어 편집 보류 상태 유지.

- `/adm/cms-content?nowJsApp=true`의 상세 본문 편집에서 선택 시 CMS 편집 청크를 지연 로드한다. 기존 CMS Draft Revision 계약 및 낙관적 경쟁 제어를 사용한다. TEXT, HTML, MARKDOWN, JSON 원문에 자동 정규화를 적용하지 않는다. HTML 및 Markdown 표시 미리보기는 기존 DOMPurify와 제한 HTML 태그를 사용하고 위험 요소를 제거한다. Markdown raw HTML 비허용, markdown-it 15.1.1 고정 버전.
- 초안은 로그인 주체/출처/콘텐츠에 묶어 세션 저장소에 2시간 보존하고 재진입 시 복구한다. Revision 충돌에서는 입력 및 최신 원문을 비교해 명시적 재적용 뒤 저장한다. 공개 Revision 포인터를 변경하지 않는다. 기존 미디어 참조와 대표 이미지 계약은 유지한다.
- RED→GREEN 회귀, now-js Vitest 132/132, lint/typecheck PASS, Vite JAR 조립 PASS. 실제 JAR `build/332/stage3-jar-2/jar.json` 16/16 PASS (Stage 1~2 회귀 9, CMS 7). HTML 위험 표시 제거/정확 원문, 나가기·재진입 복구, 서로 다른 실제 API 저장 충돌·재적용·공개 포인터 유지, Markdown/JSON/TEXT 원문 왕복을 확인했다. HR 일반 화면에서 세 전문 청크 미로드.
- 선택 화면은 기존 텍스트 편집 입력과 안전 표시 미리보기로 구성했다. 미디어 연결 및 미디어 상속·정책은 보류한다. 신규 라이브러리는 CMS 청크 경계로 한정한다.

## 단계 품질

후보 tree `84043d992fcc09dfc2ef170e48f50db63756b91d`. 전체 도메인 quality quick/gate/boundaries/architecture PASS. 근거 `aiworks/quiality/2026-12-19/hyper-waterfall/18-00-04_all/2026-12-19_19-15-46_stage/evidence.json`. Graphify 증분 PASS 54,942 노드, 140,786 edges, 1,926 communities. 단계 자체 PASS (미디어 없는 CMS 범위).
