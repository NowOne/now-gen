# #237 Stage 4 — 안전한 가입·계정 연결·콜백

- Issue #237 / V1.0.0(m2) / `local/task237` / BATCH 사전 승인 Stage 1~5.
- 이전 단계 커밋: `578d416d9777a52e31b0248ab1ae5affb2ee916b`.
- 도메인·흐름·보안 조립의 세 쓰기 범위를 분리했다. 단계 검증과 리뷰를 완료하고 로컬 커밋을 준비한다.

## 변경·리뷰

- 새 create-only 계약으로 동일 owner는 무수정, 다른 owner는 거부, 미존재는 새 OID insert한다. 기존 범용 upsert는 유지하지만 SNS는 신규 경로만 사용한다.
- 미지원 교체 구현체 default는 fail-closed다. unique 경합 예외를 같은 트랜잭션에서 잡아 성공 처리하지 않는다.
- state/provider/OAuth client/시작 사용자/nonce/만료 및 별도의 로컬 로그인 client를 서버 컨텍스트에 결합한다. 코드 교환 전 한 번만 소비한다.
- 기존 로그인 사용자 기본 리다이렉트를 유지하고 명시적인 `link=true` 요청으로 연결을 시작한다. 다른 owner로 소셜 연결을 바꾸지 않는다.
- 원자 소비 잠금은 같은 backing session에 게시한 공용 Map이다. 최초 게시만 짧은 static 잠금으로 보호하고 빈 Map을 제거하지 않아 서로 다른 wrapper·저장소 인스턴스에서도 잠금이 분리되지 않는다.
- 기존 HttpParamService 전체 group 삭제를 제거했다. 시작 client 값만 사용하며 콜백/잔존 group 값을 권위로 사용하지 않는다.
- legacy 생성자와 서버 조립은 local-only factory를 사용한다. Persist/custom 저장소를 조용히 session-only로 대체하지 않는다.
- Apple POST만 공통 콜백 처리에 연결하고 CSRF 예외는 POST 정확 경로 한 곳에만 적용한다.
- Oracle의 도메인·보안 조립 리뷰는 차단급 문제 없음. 흐름 리뷰가 wrapper 잠금 분리 문제를 발견해 같은 owner가 수리했고 재리뷰에서 코드상 해결을 확인했다. 부모도 저장소·콜백·create-only 구현을 직접 읽었다.

## 실제 검증

로그 루트: `C:\Users\nowone\AppData\Local\Temp\opencode\sns-task237\stage4\`.

| 경계 | 건수 | 결과·근거 |
|---|---:|---|
| DefaultLoginAlkServiceTest | 7 | domain focused 종료 코드 0 |
| DefaultLoginUserInterServiceTest | 5 | 신규 경로 위임·미지원 default |
| DefaultSnsInterServiceTest | 13 | 가입/연결의 호출 경계·owner 검증 |
| SessionSnsAuthRequestStoreTest | 10 | 서로 다른 wrapper의 경쟁/초기 게시 회귀 2개는 각각 20회 반복 |
| DefaultSnsAuthHttpActionTest | 5 | 인증 시작·명시적 연결 |
| DefaultSnsResultHttpActionTest | 11 | 검증/단회 소비/owner/client/POST 경계 |
| SnsCallbackSecurityTest | 10 | 실제 CSRF 필터·정확 경로·두 설정 분기·조립 |
| **합계** | **61** | **failures/errors/skipped 모두 0** |

도메인 최종 핵심 명령(종료 코드 0):

```powershell
.\gradlew.bat :now-login:now-login-service-default:test --tests com.nowone.login.service.impl.DefaultLoginAlkServiceTest :now-login:now-login-inter-default:test --tests com.nowone.login.inter.impl.DefaultLoginUserInterServiceTest :now-inter:common-impl:test --tests com.nowone.common.service.impl.DefaultSnsInterServiceTest :now-login:now-login-inter:spotlessCheck :now-login:now-login-inter-default:spotlessCheck :now-login:now-login-service:spotlessCheck :now-login:now-login-service-default:spotlessCheck :now-inter:common-impl:spotlessCheck --offline --console=plain
```

흐름 최종 명령은 `flow-commands.log`, 실행/소비 증거는 `flow-focused.log`와 `flow-TEST-*.xml`에 있다. cm-webmvc·web-common-impl의 지정 3클래스와 두 모듈 전체 포맷 검사가 종료 코드 0이었다.

보안 조립 최종 핵심 명령(종료 코드 0):

```powershell
.\gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests com.nowone.web.mvc.spring.config.SnsCallbackSecurityTest -x :now-cm:now-cm-webui:minifyJS -x :now-cm:now-cm-webui:minifyJsBase -x :now-cm:now-cm-webui:minifyJsLocales -x :now-cm:now-cm-webui:minifyJsInfos -x :now-cm:now-cm-webui:minifyJsUI --offline --console=plain
```

- dry-run에서 GenTest/minify 미포함 확인 후 실제 실행했다. 전체 Boot 컨텍스트·DB·Tomcat을 기동하지 않았고 admin 결과 XML은 지정 클래스 1개뿐이다.
- 변경 Java 파일만 Palantir 적용했다. 도메인 5모듈·흐름 2모듈 전체 검사와 보안 변경 4파일 filtered 포맷 검사 모두 종료 코드 0.
- admin 전체 포맷은 범위 밖 CryptoConfig.java의 기존 위반을 baseline으로 보존했다. 이 파일이나 UI dist를 수정하지 않았다.
- 부모가 domain XML 25건·flow XML 26건·security XML 10건 및 실제 성공 로그를 교차 확인했다. `git diff --check` 종료 코드 0.
- Skill: Java standards·검증 계획·Oracle 읽기 리뷰·부모 범위/증거 검토.

## 한계·다음 단계

대역을 사용하는 도메인 단위 테스트는 DB 롤백을 입증하지 않는다. 실제 가입 쓰기·경합·commit 실패는 Stage 5의 별도 임시 H2/최소 JPA 컨텍스트에서 검증한다.

실제 Apple 브라우저 쿠키·실공급자 로그인·다중 노드·원격 트랜잭션은 미검증이다. Graphify의 마지막 성공은 Stage 2 업데이트이며 최종 정착 후 재갱신한다. 최종 결과 승인·통합·push·Issue 종료는 별도다.
