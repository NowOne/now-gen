# #205 Stage 3 — 비밀번호 서비스 소비 경계 회귀 검증

- [GitHub NowOne/now-msa #205](https://github.com/NowOne/now-msa/issues/205) / `m2` (V1.0.0) / `local/task205`
- [구현계획서 v1](../../plans/2026_12/task_m2_205_impl.md) / HIGH · Interactive / Stage 2 기준 `a63f80bd7`
- 승인 범위: Stage 3 테스트·최종 범위 검증, 단계 보고서와 로컬 커밋. Stage 3 결과, 최종 승인, 통합, push 및 Issue 종료는 미승인.
- 적용: Hyper-Waterfall(단계·승인), Skill Router(범위·위험), java-coding-standards(Java 테스트), verification-planning(검증 증거와 기준선 대조).

## 변경 범위

`now-inter/common-impl/src/test/java/com/nowone/common/service/impl/DefaultPasswordInterServiceValidationTest.java`에서 실제 `DefaultPasswordValidator`와 `DefaultPasswordInterService.initPassword(..., true)`를 연결한다. 정책 설정·인코딩·저장은 테스트 대역을 사용한다. 정상 입력에서 인코딩된 결과의 저장 요청을, 정책 위반 시 기존 오류 및 인코딩·저장 미호출을 단언한다.

운영 서비스 소스, Gradle 설정, 스키마, 운영 데이터는 변경하지 않는다. 서버를 기동하지 않으며 실제 자격증명이나 공유 DB를 사용하지 않는다.

## 검증

- `.\gradlew.bat --offline --no-daemon --console=plain :now-inter:common-impl:test --tests 'com.nowone.common.service.impl.DefaultPasswordInterServiceValidationTest' :now-inter:common-impl:spotlessCheck` 및 동일 명령의 `--dry-run`은 종료 0. XML 기준 신규 경계 테스트 2건, 실패·오류·건너뜀 0(`task205-stage3-password-validation.log`).
- 변경 전 기준선: `now-cm-validator` `NO-SOURCE`, `common-impl` 테스트 9건 통과. Stage 2에서는 검증기 테스트 19건이 통과했다.
- 최종 범위 명령: `.\gradlew.bat --offline --no-daemon --console=plain :now-cm:now-cm-validator:build :now-inter:common-impl:test :now-inter:common-impl:spotlessCheck :now-cm:now-cm-web:processResources :now-cm:now-cm-webmvc-boot:processResources`.
- 결과: 종료 0(`stage3-final.log`). 모듈 빌드, 두 Java 모듈의 Spotless 및 두 메시지 모듈의 리소스 처리 통과. XML 기준 검증기 19건, 소비자 11건(기준선 9건 + 신규 2건), 총 30건이며 실패·오류·건너뜀 0. 검증기의 빌드 및 테스트는 Stage 2 이후 입력 변경이 없어 최신 결과를 재사용했다.
- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 0(`stage3-graphify.log`), HTML 미생성. 파서 부재 및 부분 추출 경고는 있어 그래프를 소스·테스트 증거의 대체물로 사용하지 않는다. 임시 로그 디렉터리: `task205-2348f86d-a298-4426-88c1-23e557e4b31e`.
- 작업 브랜치의 누적 변경 28개를 수행계획서 §5와 대조했다. Stage 3에서 테스트·단계 문서·할 일 외 변경은 없다. 저장소 전체 테스트, 실서버, 운영 로그 등은 미검증이다.

## 다음 승인

Stage 3 결과의 명시적 승인을 요청한다. 승인 후 최종 결과보고서와 할 일 갱신을 작성한다. 최종 결과보고서 승인과 통합·push·Issue 종료는 별도 게이트다.
