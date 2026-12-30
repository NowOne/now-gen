# #201 기존 PBKDF2 인코더 정리 — 최종 결과보고서 v3

> 2026-12-06 · `m2` · `local/task201` · [GitHub #201](https://github.com/NowOne/now-msa/issues/201) · Interactive · 최종 승인 대기

## 결과

`PBKDF2PasswordEncoder.getAlgorithm()`이 상위 클래스의 SHA-512 기본값 대신 실제로 설정된 PBKDF2 알고리즘을 반환하도록 보정했다. 생성자·인코딩·검증 메서드 등에 한국어 Javadoc을 추가해 Base64URL salt와 저장 표현, 버퍼 소유권, 오류 및 반환값 계약을 설명했다.

운영 Java와 테스트는 기존 두 파일만 바꿨다. 해시 계산과 기존 고정 기준값은 그대로이며, 관리자 서버 기본 **SHA-512 + salt** 저장 경로는 변경하지 않았다. PW-01 신규 KDF 저장·기존 해시 이관 보류 결정도 유지했다.

## 단계 및 검증

| 단계 | 결과 | 커밋 |
|---|---|---|
| [1. 알고리즘 조회](../../working/2026_12/task_m2_201_stage1_v3.md) | 조회값 보정 및 기존 테스트 파일에 회귀 2개 추가 | `5652e5169` |
| [2. Javadoc](../../working/2026_12/task_m2_201_stage2_v3.md) | 한국어 계약 설명 추가 및 생성 HTML 검증 | `ce48c678f` |
| [3. 최종 검증](../../working/2026_12/task_m2_201_stage3_v3.md) | 모듈 빌드·Javadoc·포맷·Graphify 성공 | `3f72008ee` |

- `.\gradlew.bat :now-cm:now-cm-passwd:build :now-cm:now-cm-passwd:javadoc --rerun-tasks --offline --console=plain` 종료 0. `PasswordEncoderTest.xml` 기준 **39개 실행, 실패·오류·스킵 0**. 대상 클래스의 Javadoc 경고는 0이고 다른 파일의 기존 문서 경고 56건은 수정하지 않았다.
- `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` 종료 0. Worktree 지식 그래프를 갱신했으며 HTML이나 그래프 산출물은 커밋하지 않았다.
- 전체 저장소 테스트, 운영 설정·데이터 확인은 수행하지 않았다. 이 보고는 PBKDF2 내부 조회·문서 범위에 한하며, #201 전체 완료나 운영 반영을 의미하지 않는다. 병합·push·이슈 종료는 하지 않았다.
