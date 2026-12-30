---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m3_326.md §3'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge · 소스 생성 · 서버/API/기존 base 변경'
---

# #326 M3 공통 UI와 스타일 수행계획

## 1. 목표 및 승인

[#320](https://github.com/NowOne/now-msa/issues/320), [#326](https://github.com/NowOne/now-msa/issues/326) OPEN 및 댓글 각 0건, [#325](https://github.com/NowOne/now-msa/issues/325) CLOSED 및 통합 6938df9d 확인. 최초 승인 “그럼 #320과 #326 이슈의 본문과 코멘트를 확인하고 #326을 BATCH 모드로 진행해줘.” Full HIGH, BATCH. 기준 f22bc8e87e5fd3c004db7b4e8a25fd587f69338f. #278 원복으로 관리자 셸과 로그인 세션 기준이 변경되어 M2 실제 JAR 인증·권한·언어·전송을 재검증한다. 최종 승인 전 통합·Issue 종료는 대기한다.

## 2. 단계

1. M3-01: 루트 전용 디자인 토큰·레이아웃·시스템 글꼴, 외부 native Dialog의 범위·초점 복원과 정리. 실제 390/1280 기존/신규 화면 비교, Context Path 아이콘·캐시·키릴 문자 플랫폼 폰트 대조.
2. M3-02: 필수 선택·읽기 전용 전환, 검색 중 진행·취소·빈 결과·오류 재입력, 한글 조합 제출 방지와 A2UI 입력 대조. 실제 기존 달력과 검증 의존성 확인, 신규 표본의 jQuery 없는 실행 및 전체 회귀.

## 3. 허용 파일

- `now-ui/now-js/src/`의 표본·style·공통 UI 및 메시지·해당 시험, README. 기존 base/dist/js, 서버·API·DB는 변경 범위 밖이다.
- `aiworks/working/2026_12/task_m3_326/` 독립 브라우저/JAR 검증 도구, 관련 단계·독립·최종 보고서와 수행/구현 계획, TODO·상태·REQ-041 진행 기록. Graphify 승인 출력 및 로컬 빌드 증거.

## 4. 검증 및 복원

- M2 기준 21단위 및 실제 M2AuthorizationTest, 전체 품질 baseline/stage/final/report. 단계별 RED/GREEN, pnpm typecheck/lint/format/test/build/sample/consumer, 실제 JAR·Chrome·Context Path 및 기존 HR/A2UI 회귀, 문서 검사·Graphify. 독립 FINAL `aiworks/working/2026_12/task_m3_326_verify.md`.
- 선택 빌드 해제 및 신규 루트 제거, 기존 관리자 셸·표본의 기능·자산과 글꼴 확인. 단계 커밋별 복원.
