# [now-js 2.0][P6] JS·CSS 독립 배포와 이전 버전 복원 검증

Status: ready-for-agent

[공식 이슈 #396](https://github.com/NowOne/now-msa/issues/396) · [승인된 계획](../REFACTORING.md)

**선행** P3 · P4 · P5 · **최종 판정** #387 보류

기존 정적 자산 인프라에서 버전별 JS·CSS와 Manifest를 배치하고 활성 버전을 전환한다. Thymeleaf 템플릿 변경은 서버 배포 대상으로 구분한다. #384의 기존 JAR 조합을 복원용으로 유지한다.

- [ ] 검증 환경의 서버 JAR 해시를 고정하고 JS·CSS 교체와 직전 Manifest 복원을 수행한다. 이전 탭과 지연 자산도 확인한다.
- [ ] 이전 HTML/신규 JS, 신규 HTML/신규 JS, 이전 조합 복원을 대조한다. 미지원 버전·누락 청크에서 무한 새로고침과 저장 자동 재전송 0건.
- [ ] 최소·관리자 구성의 첫 전송량·요청 수·화면 전환 시간을 P0과 비교한다. 앱 713.67 kB 경고의 원인과 실제 초기 전송량을 구분한다.
- [ ] 후보 SHA, 자산·JAR 해시, 템플릿·설정·문서 버전, 보류 화면과 재개 조건을 #387에 전달한다.

## 변경 범위와 복원
정적 제공 설정·Manifest 선택과 호환성 검사에 한정한다. 운영 배포·기본값 전환·데이터 정정은 제외한다. 구버전 자산을 보존하고 활성 Manifest를 되돌린다. DBML·GraphQL 스키마 변경 0건.

## 검증 근거
변경 전후 동일 조건의 결과와 SHA, 실패 재현 방법, 미검증 범위를 기록한다. Node 24.24.0과 pnpm 10.34.10에서 `python -B scripts/worktree.py ui`를 실행한다. 기준 문서는 docs/architecture/now-js.md 및 docs/manual/webui/now-js-migration.md다.
