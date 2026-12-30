# #127 작업 1단계 완료 — 관리자 샘플 Scene 공급·검증

- [Issue #127](https://github.com/NowOne/now-msa/issues/127), `m100`, `local/task127`. 실행일 2026-11-30, 승인 파일은 11월 수행계획 §5를 따른다.
- `GET /adm/api/ui25d/scenes/stage1`에서 고정 클래스패스 샘플을 제공한다. 서버가 필드, 수치, 식별자, Preset 상속/순환, Asset 종류·버전·경로를 검증하고 읽기 전용 응답으로 해석한다.
- 샘플 JSON과 WebJar SVG, 대상 JUnit과 Chrome CDP 확인 경로를 추가했다.

| 검증 | 결과 |
| --- | --- |
| 대상 Java 3개 Palantir Java Format | 종료 코드 0 |
| Gradle 대상 `bootJar` 및 `Ui25dApiControllerTest` | 종료 코드 0, **5건 / 실패 0 / 오류 0** |
| 실제 localhost 관리자 서버와 Chrome CDP | 익명 302(로그인), 인증 200, `no-store` 및 검증된 Scene 3개, 고정 SVG 200 |
| Node 검증 스크립트 구문 | 종료 코드 0 |

`C:\gh2` 오프라인 캐시 보강은 명시적으로 승인받은 기존 저장소에서 수행했다. 소스 의존성은 그대로다. 실행 로그: `.scratch/ui25d/127/gradle-stage1-online.txt`, `.scratch/ui25d/127/chrome-stage1.txt`.
