# CMS 도메인 기반·공통 계약 정비 구현 계획서

## 1. 작업 식별

- GitHub 이슈: [#73](https://github.com/NowOne/now-msa/issues/73)
- 수행계획서: `aiworks/plans/2026_10/task_m100_73.md`
- 브랜치: `local/task73`

## 2. 구현 목표

승인된 수행계획서에 따라 `now-cms/GLOSSARY.md`를 작성하여 CMS 도메인의 책임, 용어, 소유 데이터, 상태 모델, 테넌트 경계와 공개 API 원칙을 확정한다. 본 이슈는 공통 계약 정비 문서화 단계이므로 Java 소스나 DBML은 변경하지 않는다.

## 3. 단계별 구현 계획

### 단계 1: CMS 도메인 모델과 용어 정의

- `cms.dbml`의 13개 테이블을 소유 데이터로 정리한다.
- 콘텐츠, 리비전, 발행 이벤트, 라우트, 미리보기 토큰, 미디어 참조, 분류, 웹훅, 리뷰, 게시판의 canonical 용어를 정의한다.
- `Board`와 `Taxon`을 명확히 구분하고 금지할 동의어를 기록한다.

**검증**
- DBML 13개 테이블과 문서의 소유 데이터가 1:1 대응하는지 확인한다.

### 단계 2: 상태 모델·테넌트 경계·공개 계약 정의

- `item_status`와 도메인 상태를 분리한다.
- `cnt_status`, `pub_status`, webhook event `status`의 상태와 전이를 정의한다.
- `comp_oid` tenant anchor와 교차 도메인 참조 규칙을 정의한다.
- InterService, GraphQL, persistence REST의 공개 원칙과 금지 사항을 정의한다.

**검증**
- 상태값과 기본값이 DBML과 일치하는지 확인한다.
- 모든 CMS 테이블이 `comp_oid`를 갖는지 확인한다.

### 단계 3: 모듈·보안·검증 책임 정의

- 14개 `now-cms` 모듈의 책임을 정리한다.
- `now-corp`, `now-login`, `now-am`, `now-flm` 등 외부 도메인 의존 경계를 정리한다.
- 관리 행위별 인증/인가 원칙과 민감정보 보호 원칙을 정리한다.
- 후속 이슈가 사용할 검증 경로와 책임 분담을 정의한다.

**검증**
- 실제 Gradle 모듈 목록 및 의존성 방향과 문서가 일치하는지 확인한다.

### 단계 4: `now-cms/GLOSSARY.md` 작성 및 일관성 검토

- 위 정의를 `now-cms/GLOSSARY.md`에 한국어로 작성한다.
- DBML과 기존 DTO/Entity/Repository/GraphQL 소스를 대조한다.
- 결정할 수 없는 항목을 미결정 설계 질문으로 남긴다.
- `GLOSSARY-MAP.md`의 상태 표를 갱신할 필요 여부를 판단한다.

**검증**
- 이슈 #73의 완료 조건을 문서 수준에서 확인한다.
- 문서 외 소스 변경이 없는지 `git diff`로 확인한다.

### 단계 5: 단계별 완료보고서 작성 및 승인 요청

- `aiworks/working/2026_10/task_m100_73_stage1.md`를 작성한다.
- 변경 파일, 검토 결과, 남은 미결정 항목을 기록한다.
- 작업지시자 승인을 요청한다.

**검증**
- 보고서 경로와 파일명이 `AGENTS.md` 규칙을 충족하는지 확인한다.

## 4. 검증 예산

| 주장 | 책임 | 최소 증거 |
| --- | --- | --- |
| 도메인 모델이 CMS DBML을 정확히 설명한다 | 단계 1~2 담당 | DBML 13개 테이블·상태값 대조표 |
| tenant 및 공개 경계가 명확하다 | 단계 2~3 담당 | `comp_oid` 보유 테이블과 API 공개 원칙 대조 |
| 모듈 책임이 실제 구조와 일치한다 | 단계 3 담당 | Gradle 모듈·의존성 목록 대조 |
| 이슈 완료 조건이 충족된다 | 단계 4 담당 | 체크리스트 및 `git diff` |

## 5. 변경 범위

예상 변경 파일:

- `now-cms/GLOSSARY.md` (신규)
- `GLOSSARY-MAP.md` (CMS 문서 상태 갱신 시에만 수정)
- `aiworks/working/2026_10/task_m100_73_stage1.md` (신규)

이번 단계에서는 다음을 변경하지 않는다.

- `docs/db/dbml/cms.dbml`
- Java/Kotlin 소스
- GraphQL schema
- Gradle 설정
- GitHub Issue 상태

## 6. 완료 기준

- [ ] 단계 1~4가 완료된다.
- [ ] 단계별 완료보고서가 작성된다.
- [ ] 작업지시자 승인 후 다음 단계로 진행한다.
- [ ] 승인 전 Git commit을 수행하지 않는다.
