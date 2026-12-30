# #220 최종 결과보고서 v1 — 입력 키 암호화의 연산·저장 IV 일치 보장

- [GitHub NowOne/now-msa #220](https://github.com/NowOne/now-msa/issues/220) · `V1.0.0 (m100)` · Full / HIGH · `local/task220` · 2026-12-08 KST.
- 기준: `e253548f59280ce485c85b73c7293328494e7bd7`. [수행계획서 v1](../../plans/2026_12/task_m100_220.md) 및 [구현계획서 v1](../../plans/2026_12/task_m100_220_impl.md)의 승인 범위로 수행했다.
- 현재 `FINAL_APPROVED`: Batch Stage 1~3 완료. 최종 결과와 지정 문서 4개의 로컬 커밋이 승인되었으며, 로컬 커밋 실행은 대기 중이다.

## 결과

`InputSecretInitKeyService`의 신규 쓰기는 레코드당 IV를 한 번 생성해 암호 연산과 저장에 같은 값을 사용한다. 소거 전에 기존 HEX `enc.iv.salt`로 직렬화하고, 파라미터 생성 전 실패를 포함한 IV·입력·결과 정리를 검증했다. 공개 시그니처, 저장 형식, PBKDF2·salt 정책 및 기존 읽기 코드는 변경하지 않았다.

| 단계 | 커밋 | 결과 |
|---|---|---|
| [Stage 1](../../working/2026_12/task_m100_220_stage1.md) | `43186ae499552e56bcd1a1291f2fc16ea368ecf1` | 최소 수정·결정적 단일 IV 및 정리 회귀 |
| [Stage 2](../../working/2026_12/task_m100_220_stage2.md) | `eb0626e7fd5e67871f71484c72cf57898dfd8d85` | 세 프로필의 새 인스턴스 왕복·독립 JCA·합성 기존 형식 확인 |
| [Stage 3](../../working/2026_12/task_m100_220_stage3.md) | `8613d633e1c1b7be82cd54776d2c6a024065ae76` | [가이드](../../../docs/manual/security/crypto-verification.md) 추가·최종 결합 회귀 |

## 검증 증거

| 실행 | 클래스 / 테스트 | 실패 / 오류 / 건너뜀 |
|---|---:|---:|
| 현 HEAD 변경 전 기준선 A·B·C | 8 / 42 | 0 / 0 / 0 |
| Stage 1 수정 후 코어 D | 4 / 16 | 0 / 0 / 0 |
| Stage 2 코어 D·BC E | 9 / 41 | 0 / 0 / 0 |
| Stage 3 최종 D·E·C | **10 / 48** | **0 / 0 / 0** |

최종 48건은 코어 16·BC 25·SDK 7건이다. 이전 실행을 중복 합산하지 않았으며 #219 결과를 현 기준선으로 재사용하지 않았다. 정확한 Gradle 명령과 dry-run·실행·수집의 직접 종료 코드 0, 신규 XML의 시각·클래스·SHA-256은 Stage 3 보고서와 `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task220-stage3.v7hj6dO8/`에 보존했다.

JDK AES-GCM, BC AES-GCM, BC ARIA-GCM에서 실제 PBKDF2, 서로 다른 새 쓰기·읽기 인스턴스, 저장 salt·IV를 사용하는 독립 JCA 호출 경로를 확인했다. 독립 JCA는 별도 호출 경로이지 반드시 다른 암호 구현이라는 뜻은 아니다. 정상 합성 기존 형식은 읽혔고, 저장 IV가 다른 합성 자료는 인증 실패하며 재시도하지 않았다. Stage 1·2 보안·명세 리뷰에서 중단이 필요한 회귀는 없었다.

Stage 1·2 파일 한정 Palantir 및 Graphify는 종료 코드 0이다. Graphify는 HTML을 만들지 않고 승인된 Git 무시 로컬 출력만 남겼다. SQL 파서·구문 추출·심볼 누락 경고가 있어 완전한 의미 분석을 주장하지 않는다. Stage 3은 문서 전용이라 다시 실행하지 않았다. `now-cm/GLOSSARY.md`, `now-inter/GLOSSARY.md`는 없었다. Hyper-Waterfall·WSM·Skill Router·verification-planning·java-coding-standards를 작업 단계에 맞춰 적용했다.

## 중단·재개와 승인 이력

수행계획과 Stage 1~3의 명시적 `batch 모드 승인` 뒤 별도 구현계획·실행 권한을 승인받아 11:21:57 KST에 착수했다. Stage 완료마다 검증·경로·커밋을 대조한 뒤 사전 일괄 승인으로 다음 단계에 진입했다. 최종 결과 승인은 자동 처리하지 않는다.

Stage 2에서 D 본 실행은 종료 0이었으나 임시 `xml.py`가 Python 표준 패키지를 가려 증거 수집이 종료 1이었다. 즉시 `BLOCKED`로 중단하고 추가 검증·커밋을 하지 않았다. 작업지시자가 새 수집기·보존 D XML 검증·유효 시 Batch 재개를 명시적으로 승인했다. 13:10:41 KST에 새 수집기를 `python3 -I`로 실행해 원본·복사본의 시각·대상·해시를 검증했고, **D 재실행 없이 증거를 재사용**했다. 최초 실패 증거는 보존했다. 이후 E·Graphify 및 Stage 3을 승인 범위로 수행했다.

검증 실패·범위 초과·미결 설계·예산 초과·파괴적 조작·외부 연동·사용자 변경 충돌의 7개 중단 조건을 적용했다. Stage 3 커밋은 13:18:18 KST로 착수부터 116분 21초이며 120분 마감 13:21:57 KST 이내다. 버전 관리 대상 누적 11개 경로와 무시된 WSM은 30파일 이내이고 Stage 커밋 3개는 상한 6개 이내다. Graphify 출력은 승인된 예산 제외 대상이다.

## 한계와 최종 승인 범위

테스트는 실제 holder를 바꾸지 않고 조회·합성 비밀번호만 대체했다. 실제 비밀번호 변환과 전역 holder 수명, 제공자 내부 버퍼 정리, 동일 인스턴스의 다중 salt 캐시, 비 GCM 생성자 옵션은 검증하거나 새로 보장하지 않는다. 운영 사용·손실·기존 기록 복구·배포 호환성은 확인하지 않았다. 운영 자료 조회·복구·덮어쓰기·이관, 전체 빌드·생성 테스트는 하지 않았다.

**사용자 “승인”은 최종 결과와 아래 정확한 문서 4개의 로컬 커밋에만 적용된다. 로컬 커밋은 아직 실행하지 않았다.**

1. `aiworks/plans/2026_12/task_m100_220.md`
2. `aiworks/plans/2026_12/task_m100_220_impl.md`
3. `aiworks/todos/2026_12/todo_20261208.md`
4. `aiworks/report/2026_12/task_m100_220_report.md`

WSM·Graphify·임시 증거는 커밋하지 않는다. 통합·push·운영 배포·Issue 종료·Worktree 정리는 수행하지 않았으며 이번 승인에 포함되지 않았다.
