# 내부 작업 · now-js 테스트 실행 시간 비교 · Light MEDIUM

요청자는 기존 검증 항목을 유지하면서 세 가지 개선을 순서대로 적용하고 각 단계의 시간을 비교하도록 승인했다. 기준 커밋은 `9266a3e14`다. 각 단계에서 단위 테스트 이름 279개와 실행 횟수를 최초 목록에 대조했다. 모든 항목이 매번 통과했고 생략은 0건이다.

## 단계별 결과

Windows와 Node.js v26.15.0에서 의존성과 작업 폴더를 고정했다. 각 단계의 직전 커밋과 변경본을 앞뒤, 뒤앞, 앞뒤 순으로 실행했다. 표의 단위는 초이고 단축률은 Node 테스트 실행기의 `duration_ms` 중앙값을 기준으로 한다. 각 행의 검사 범위가 달라 단축률을 합산할 수 없다.

| 비교 범위 | 변경 전 3회 | 변경 후 3회 | 중앙값 | 단축률 |
| --- | --- | --- | --- | ---: |
| 1. 번들·임시 화면 4건 | 5.392 / 5.001 / 8.978 | 4.373 / 3.532 / 3.621 | 5.392 → 3.621초 | 32.8% |
| 2. 기본·WebJar 빌드 파일 5건 | 2.954 / 3.195 / 3.181 | 3.159 / 2.961 / 3.015 | 3.181 → 3.015초 | 5.2% |
| 3. 카탈로그 8건 | 3.861 / 4.976 / 4.940 | 4.952 / 3.597 / 3.979 | 4.940 → 3.979초 | 19.5% |

- **1단계** [Vite 빌드](../../../now-ui/now-js/test/page-bundle.test.mjs)와 [임시 화면 검사](../../../now-ui/now-js/test/page-inputs.test.mjs)를 별도 파일에서 실행한다. 검사 4건과 단언을 유지했고 등록부 변경은 매번 새 프로세스에서 읽는다. [단독 실행 명령](../../../docs/manual/a2ui/testing.md)에도 두 파일을 지정했다.
- **2단계** [화면 수집](../../../now-ui/now-js/tools/bundle/collect-pages.mjs)의 파일 읽기를 겹치고 오류는 등록 순서대로 보고한다. [번들 플러그인](../../../now-ui/now-js/tools/bundle/page-bundles.mjs)은 수집할 때 검증된 경로와 원문이 모두 일치할 때만 결과를 재사용한다. 등록부와 파일 목록은 빌드마다 다시 검사한다. 검증한 배치 56개를 직접 재컴파일해 대조했고 의도적으로 잘못된 원문을 넣었을 때 로더와 입력 수집이 모두 거부했다. 복원 후 재검사도 통과했다. `write: false` 빌드의 기본 138개와 WebJar 145개 파일의 경로와 SHA-256이 변경 전후 같았다.
- **3단계** [내보내기](../../../scripts/export-a2ui-catalog.mjs)에서 선택한 형식의 출력만 직렬화한다. [SDK 복원 검증](../../../now-ui/now-js/tools/catalog/validate.mjs)의 원본 JSON을 대조에 재사용한다. 모든 형식에서 등록부, 위젯·서버 속성, SDK 복원, 원문 컴파일 대조, 화면별 참조 검사를 유지했다. 전체·공식 JSON·가이드와 56개 화면별 업무·배치·문맥, 검사·쓰기 입력까지 173개 요청의 SHA-256이 일치했다. 쓰기는 메모리에서 네 파일의 경로와 내용을 대조했다.

## 재현과 해석

`now-ui/now-js`에서 아래 명령을 실행했다. 원본 로그는 작업 폴더의 `build/`에 있다. 1단계 변경 전에는 임시 화면 검사가 첫 파일에 있어 해당 파일 하나로 4건을 실행했다.

```powershell
node --test test/page-bundle.test.mjs test/page-inputs.test.mjs
node --test test/page-bundle.test.mjs test/pagejs-inventory.test.mjs
node --test test/catalog-export.test.mjs
node --test "test/*.test.mjs" "test/*.js"
```

각 시점에 한 차례씩 측정한 전체 279건은 최초, 1단계, 2단계, 3단계 순으로 14.156 / 8.906 / 8.984 / 10.084초였다. 실행 환경의 부하에 따라 결과가 달라진다. 2단계의 화면 수집 첫 시안은 화면 추가·삭제를 포함한 6건에서 5.23초에서 6.04초로 늘었다. 파일 읽기를 병행한 최종안은 두 빌드 파일 5건으로 범위를 고정했다. 두 차례의 교차 측정 총 6쌍에서 3.19초에서 3.02초로 줄었다. 3단계는 3쌍 중 2쌍이 빨라졌다. 시간 로그 접두어는 각 단계의 `s1`, `s2final`, `s3`과 변경 전 `v0`, 변경 후 `v1`이다. 전체 검사는 `initial-unit-1`, `stage1-unit`, `stage2final-unit`, `stage3-unit`을 대조했다.

## 누적 검증

`python -B scripts/worktree.py ui`에서 단위 279건, 템플릿 3건, 카탈로그 파일 대조, TypeScript와 Vite 빌드가 통과했다. 기본 Playwright 실행 파일이 없어 설치된 Chrome을 지정하고 `pnpm --dir now-ui/now-js test:browser all page-bundle pagejs`를 실행했다. 개발 모드 4건과 미리보기 5건이 통과했다. 미리보기 전용 1건은 기존 조건에 따라 개발 모드에서 생략했다. 원본은 `build/ui-final.log`와 `build/page-browser-chrome.log`다. 문서 검사 `python -B scripts/check-docs.py`는 오류 0건이었다.

관리자 서버 도메인의 MEDIUM 기준선, 누적 Gate, 아키텍처 검사와 최종 대조가 모두 PASS였다. 최종 코드 커밋은 `b918dd51c`이다. `python -B scripts/quality/waterfall.py`로 baseline, stage, final, report를 실행했다. 기준선 커밋은 최초 커밋으로 고정했다. `git diff --check`에서 공백 오류가 없었다.

## 승인과 로컬 통합

작업지시자가 이 대화에서 결과보고서 커밋 `df5605a8b`를 최종 승인하고 `local/devel` 통합을 요청했다. 관리자 상세 화면과 입력 폼이 반영된 `eeaee719a`에 병합 커밋 `37392469f`로 통합했다. 변경 파일 11개가 모두 승인본과 일치했다.

통합 후 `python -B scripts/worktree.py ui`에서 단위 279건과 템플릿 3건이 모두 통과했다. 승인본의 단위 테스트 279개 이름을 대조해 누락이 없음을 확인했다. 카탈로그 대조, 타입 검사와 Vite 빌드도 통과했다. Chrome에서 `pnpm --dir now-ui/now-js test:browser all a2ui page-bundle pagejs page-scope membership ported`를 실행해 개발 모드 16건과 배포 미리보기 17건이 통과했다. 미리보기 전용 1건은 개발 모드에서만 생략됐다. 통합 원본은 원본 저장소의 `build/now-js-test-speed-integrated.log`와 `build/now-js-test-speed-integrated-browser.log`에 있다.
