# #232 Stage 1 보고서 — 변경 전 SNS 회귀 기준선

## 1. 작업 식별·현재 상태
- Issue: https://github.com/NowOne/now-msa/issues/232 / 마일스톤 `m2` (V1.0.0).
- 브랜치: `local/task232`, 작업공간: `/Users/nowone/nowworks/wt/task232/now-msa`.
- 기준 HEAD: `a6bcb90223efb84ba2aaa62778d2e7d761e1a175`.
- 기준 계약: 수행계획 v1 및 구현계획 v1. 문서 경로·검증 V번호는 각 계획서를 따른다.
- 현재 `STAGE_IMPLEMENTING`, Stage 1/3, `current_stage: PENDING`: 기준선 검증 완료, 보고·범위 검토·커밋 대기다.
- 이 보고서는 커밋 전 기록이다. Stage 1 커밋 해시는 아직 없으며 단계 승인·최종 승인을 선행 기록하지 않는다.

## 2. 승인·Skill 적용
- 수행계획·Batch 사전일괄 승인과 구현계획·소스 수정·검증·Stage별 로컬 커밋의 사용자 명시 승인이 상태 문서에 기록되어 있다.
- 구현계획·소스 수정 승인 확인 및 실행 예산 시작: `2026-12-10T11:29:58+0900`.
- Hyper-Waterfall·Skill Router의 읽은 규칙을 Stage 1 기준선·승인 게이트에 적용했다.
- java-coding-standards는 기존 설계에서 읽고 검토했다. 이 단계에서는 Java 코드를 작성하지 않았다.
- tdd·diagnosing-bugs·code-review는 실행 환경에 노출된 설치 Skill이지만 이 기준선 단계에서 실행하지 않았다.

## 3. 변경·증거 범위
- Stage 1 커밋 대상은 승인된 수행/구현계획의 최초 편입, todo 및 이 보고서다. 상태는 로컬 관리하며 강제 Git 추가하지 않는다.
- 생산코드·기존 테스트·공유 fixture·빌드 설정 변경 없음, 신규 Kakao 테스트 파일도 아직 없음: parent 범위 확인 기록 기준이다.
- 계획 SHA-256 불변 확인 기록: 수행 `e8a7af402e9d77dc8e0226c41e0dfd90e8fa198dee8c0a8be62276c44016e464`, 구현 `5815fe26c36fe82a6910ad26f2dcbb89e27493ed241398e60c0d9bf670d77e0e`.
- 증거 디렉터리(E): `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task232-stage1-mn5Z3k/`.
- E의 `V1.log`·`V2.log`·`V5.log`, `baseline-rows.txt`·`baseline-cases.txt` 및 `baseline-xml/`을 읽어 대조했다.
- parent가 실행·종료 코드·Git 범위·커밋 가능 여부를 판정하며, 문서 owner는 읽기 전용으로 근거와 서술을 검토했다.

## 4. 실행 명령·결과
모든 명령의 cwd는 위 작업공간이다. 종료 코드 0은 parent 실행 기록이며 로그의 BUILD SUCCESSFUL도 확인했다.
| 검증 | 정확한 실행 명령 | exit / 로그 |
|---|---|---|
| V1 | `./gradlew --offline :now-cm:now-cm-sns:test --dry-run` | 0 / E의 `V1.log` |
| V2 | `./gradlew --offline :now-cm:now-cm-sns:test --rerun-tasks` | 0 / E의 `V2.log` |
| V5 | `./gradlew --offline :now-cm:now-cm-sns:spotlessCheck` | 0 / E의 `V5.log` |
- V1 graph는 cmm 컴파일·jar와 SNS 컴파일·테스트이며 GenTest·소스 생성 task가 없다. dry-run의 SKIPPED 표시는 테스트 skip 결과가 아니다.
- V2는 실제 test task를 실행했다. V5는 spotlessJavaCheck·spotlessCheck가 성공했으며 spotlessApply는 실행하지 않았다.
- 원본 XML 위치: `now-cm/now-cm-sns/build/test-results/test/TEST-*.xml`; 덮어쓰기 전 사본은 E의 `baseline-xml/`에 보존했다.
- 로그의 native-access·deprecated API/Gradle 경고는 남아 있다. 이번 작업에서 설정·의존성을 변경하지 않았다.

## 5. XML 기준선
| 클래스 | tests | failures | errors | skipped |
|---|---:|---:|---:|---:|
| SnsServiceFactoryAndCallbackTest | 8 | 0 | 0 | 0 |
| SnsUserInfoImmutabilityTest | 10 | 0 | 0 | 0 |
| HttpTransportContractTest | 11 | 0 | 0 | 0 |
| JwkCacheRotationTest | 17 | 0 | 0 | 0 |
| OidcTokenValidationTest | 22 | 0 | 0 | 0 |
| MicrosoftOidcInitializationTest | 25 | 0 | 0 | 0 |
| OauthProviderProfileTest | 45 | 0 | 0 | 0 |
| **합계 7클래스** | **138** | **0** | **0** | **0** |
- 과거 통과 수를 복사한 것이 아니라 이번 V2 XML 기준선이다. 신규 Kakao OIDC 사례는 아직 포함하지 않는다.
- 기존 parameterized 사례에는 같은 클래스·표시명이 반복된다. 부록의 중복 행을 보존하고 후속 비교에서는 `(classname, testcase name)`별 출현 횟수까지 비교한다.

## 6. 위험·미실행·예산
- V3/V4는 신규 테스트 추가 후 수행할 검증으로 이번 단계에서는 미실행이다.
- Graphify 갱신은 미실행: Stage 1에 소스 변경이 없어 갱신 대상 단계가 아니다. 이를 갱신 성공으로 기록하지 않는다.
- 예산 확인 스냅샷: `2026-12-10T11:32:16+0900`, 시작 후 138초, Stage 커밋 0개. 상한은 Stage 1부터 120분/30파일/6커밋이다.
- 보고서 저장 후 정확한 파일 수·허용 범위·diff·예산은 parent가 커밋 직전에 재확인한다. 계획 §5 밖 변경·검증 실패·새 설계 결정이면 즉시 BLOCKED다.

## 7. 다음 게이트·승인 요청
- 검증 완료와 Stage 커밋·자동 승인 완료는 별개다. parent의 보고서·로그·범위 확인 후 승인 범위의 Stage 1 로컬 커밋이 먼저 필요하다.
- 커밋 후 실제 해시와 검증·범위·예산 조건을 확인하고 `사전 일괄 승인(수행계획 v1 Stage 1~3 승인)` 출처로 Stage 1 자동 승인 증거를 기록한다.
- 위 조건을 모두 충족하면 추가 사용자 Stage 승인 없이 Stage 2에 진입할 수 있다. 커밋 전 Stage 2 진입은 금지한다.
- 현재 추가 작업지시자 승인 요청은 없다. 최종 결과 승인·통합·push·Issue 종료는 여전히 별도이며 이 보고서는 사용자 최종 승인이 아니다.

## 부록 A. V2 기준선 전체 사례 — 138개 실행 기록
아래는 baseline-cases.txt의 사례 목록이다. 표시명 중복은 삭제하지 않으며 skip 사례는 없다.
```text
classname	testcase name	result	skip reason
com.nowone.cm.sns.service.SnsServiceFactoryAndCallbackTest	[1] prefix = "http://localhost/cm/sns/result"	passed
com.nowone.cm.sns.service.SnsServiceFactoryAndCallbackTest	[2] prefix = "http://localhost/cm/sns/result/"	passed
com.nowone.cm.sns.service.SnsServiceFactoryAndCallbackTest	[1] prefix = "http://localhost/cm/sns/result"	passed
com.nowone.cm.sns.service.SnsServiceFactoryAndCallbackTest	[2] prefix = "http://localhost/cm/sns/result/"	passed
com.nowone.cm.sns.service.SnsServiceFactoryAndCallbackTest	everyProviderAcceptsOptionsWithoutChangingExistingSiteOrScope()	passed
com.nowone.cm.sns.service.SnsServiceFactoryAndCallbackTest	optionsOverloadsAreForwardedRatherThanSilentlyIgnored()	passed
com.nowone.cm.sns.service.SnsServiceFactoryAndCallbackTest	unsupportedSiteKeepsExistingErrorAndSiteCaseSensitivity()	passed
com.nowone.cm.sns.service.SnsServiceFactoryAndCallbackTest	lastRegistrationWinsAndInfoIsImmutableSnapshot()	passed
com.nowone.cm.sns.service.SnsUserInfoImmutabilityTest	gettersRejectMutationAtEveryMapAndListDepth()	passed
com.nowone.cm.sns.service.SnsUserInfoImmutabilityTest	nonStringNestedMapKeysAreRejected()	passed
com.nowone.cm.sns.service.SnsUserInfoImmutabilityTest	selfReferentialMapIsRejectedForBothFields()	passed
com.nowone.cm.sns.service.SnsUserInfoImmutabilityTest	nullMapsRemainNullForAllFourConstructors()	passed
com.nowone.cm.sns.service.SnsUserInfoImmutabilityTest	arbitraryMutableValuesIncludingMutableNumbersAreRejected()	passed
com.nowone.cm.sns.service.SnsUserInfoImmutabilityTest	selfReferentialListAndMixedContainerCycleAreRejected()	passed
com.nowone.cm.sns.service.SnsUserInfoImmutabilityTest	immutableJsonScalarsKeepTheirExactValuesAndIdentity()	passed
com.nowone.cm.sns.service.SnsUserInfoImmutabilityTest	allFourConstructorsPreserveStringAndOptionalFieldContracts()	passed
com.nowone.cm.sns.service.SnsUserInfoImmutabilityTest	nestedInputsAreDefensivelyCopiedForBothMaps()	passed
com.nowone.cm.sns.service.SnsUserInfoImmutabilityTest	sharedMapAndListDagIsNotMistakenForCycle()	passed
com.nowone.cm.sns.service.abst.HttpTransportContractTest	sanitizerKeepsOnlyTypeAndStackInPublicCauseAndPreservesExistingSnsError()	passed
com.nowone.cm.sns.service.abst.HttpTransportContractTest	[1] boundary = TOKEN	passed
com.nowone.cm.sns.service.abst.HttpTransportContractTest	[2] boundary = PROFILE	passed
com.nowone.cm.sns.service.abst.HttpTransportContractTest	defaultAndExplicitTimeoutsReachEveryRequest()	passed
com.nowone.cm.sns.service.abst.HttpTransportContractTest	[1] boundary = TOKEN	passed
com.nowone.cm.sns.service.abst.HttpTransportContractTest	[2] boundary = PROFILE	passed
com.nowone.cm.sns.service.abst.HttpTransportContractTest	authorizationUrlsAreNotLoggedByAnyOauthProvider()	passed
com.nowone.cm.sns.service.abst.HttpTransportContractTest	[1] boundary = TOKEN	passed
com.nowone.cm.sns.service.abst.HttpTransportContractTest	[2] boundary = PROFILE	passed
com.nowone.cm.sns.service.abst.HttpTransportContractTest	[1] boundary = TOKEN	passed
com.nowone.cm.sns.service.abst.HttpTransportContractTest	[2] boundary = PROFILE	passed
com.nowone.cm.sns.service.abst.JwkCacheRotationTest	rebuildsValidatorForChangedClientInsteadOfUsingMemoizedAudience()	passed
com.nowone.cm.sns.service.abst.JwkCacheRotationTest	rejectsDelayedJwksWithinConfiguredReadTimeout()	passed
com.nowone.cm.sns.service.abst.JwkCacheRotationTest	retainsCacheWhenDiscoveryReplacesMetadataWithEqualValues()	passed
com.nowone.cm.sns.service.abst.JwkCacheRotationTest	detectsInPlaceAlgorithmMutationAndRejectsRemovedAlgorithm()	passed
com.nowone.cm.sns.service.abst.JwkCacheRotationTest	rejectsBadSignatureWithoutRetryingCodeExchange()	passed
com.nowone.cm.sns.service.abst.JwkCacheRotationTest	doesNotLogAuthorizationUrlsOrCredentialsForBaseGoogleAndApple()	passed
com.nowone.cm.sns.service.abst.JwkCacheRotationTest	rejectsDelayedTokenExchangeWithoutRetry()	passed
com.nowone.cm.sns.service.abst.JwkCacheRotationTest	reusesRemoteKeyCacheAcrossDifferentTokenExchanges()	passed
com.nowone.cm.sns.service.abst.JwkCacheRotationTest	keepsLegacyValidationOnRequestGenerationDuringMetadataMutation()	passed
com.nowone.cm.sns.service.abst.JwkCacheRotationTest	replacesCacheWhenTrustedDiscoveryChangesJwksUri()	passed
com.nowone.cm.sns.service.abst.JwkCacheRotationTest	doesNotExposeRemoteTokenErrorDescription()	passed
com.nowone.cm.sns.service.abst.JwkCacheRotationTest	redactsTechnicalCauseWhileRetainingSafeCauseTypeAndStack()	passed
com.nowone.cm.sns.service.abst.JwkCacheRotationTest	detectsInPlaceMetadataJwksMutation()	passed
com.nowone.cm.sns.service.abst.JwkCacheRotationTest	detectsInPlaceEndpointMutation()	passed
com.nowone.cm.sns.service.abst.JwkCacheRotationTest	refreshesUnknownKidWithoutRetryingCodeExchange()	passed
com.nowone.cm.sns.service.abst.JwkCacheRotationTest	rejectsDelayedDiscoveryWithinConfiguredReadTimeout()	passed
com.nowone.cm.sns.service.abst.JwkCacheRotationTest	redactsMalformedTokenResponseIncludingReflectedCredentials()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	rejectsMissingExpectedNonce()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	cannotBypassMandatoryValidationWithNoOpLegacyHook()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	rejectsMissingJwks()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	rejectsWrongAudience()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	rejectsUnsafeOptions()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	rejectsWrongTokenNonce()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	rejectsEncryptedToken()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	appliesStricterLegacyValidationHookAfterMandatoryValidation()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	rejectsAlgorithmAbsentFromMetadata()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	acceptsExplicitlyConfiguredEs256()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	initializesOnlyAfterSubclassConfiguration()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	acceptsExplicitlyConfiguredPs256()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	rejectsAlgorithmNotInTrustedConfiguration()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	rejectsExpiredToken()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	rejectsMissingExpiration()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	rejectsWrongIssuer()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	rejectsBlankSubject()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	rejectsUnavailableDiscovery()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	rejectsUnsignedToken()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	acceptsValidSignedTokenAndExposesVerifiedProfile()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	rejectsMissingTokenNonce()	passed
com.nowone.cm.sns.service.abst.OidcTokenValidationTest	rejectsInvalidSignature()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	acceptsCommonOnlyForExplicitSingleTenant()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	rejectsTokenAlgorithmOutsideMetadataAndTrustedConfiguration()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	rejectsDifferentSignedTidEvenWithTrustedIssuerAndSignature()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	rejectsDiscoveryIssuerOutsideConfiguredTenant()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	rejectsInvalidJwksJson()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	rejectsConsumersWithOrganizationalValidationTenantBeforeNetwork()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	rejectsNonGuidTid()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	substitutesConfiguredGuidBeforeDiscoveryAndPreservesAuthorityTemplate()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	rejectsKeyRestrictedToAnotherIssuer()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	rejectsKeyWithoutIssuerRestriction()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	acceptsConsumersOnlyForKnownPersonalTenant()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	ignoresTokenJkuForKeySourceSelection()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	preservesExistingConstructorAndRejectsUnconfiguredCommon()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	rejectsDifferentIssuerEvenWhenItHasGuidShape()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	rejectsUnrecognizedKeyIssuerTemplate()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	bindsDomainAuthorityToCanonicalGuidFromTrustedDiscovery()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	rejectsCustomDiscoveryMismatch()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	rejectsNonStringKeyIssuer()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	keepsCustomIssuerExactInsteadOfApplyingMicrosoftUrlPattern()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	rejectsMissingTid()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	rejectsDefaultCommonWithoutExplicitValidationTenantBeforeNetwork()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	rejectsInvalidSignatureDespiteMatchingTenantAndKeyIssuer()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	acceptsOrganizationsWithOneOrganizationalTenant()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	rejectsCustomIssuerMismatch()	passed
com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest	rejectsOrganizationsWithPersonalValidationTenantBeforeNetwork()	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	legacySubjectOverrideRemainsInDefaultBridge()	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[1] provider = GOOGLE	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[2] provider = NAVER	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[3] provider = KAKAO	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[4] provider = GITHUB	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[5] provider = FACEBOOK	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[6] provider = LINKEDIN	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[1] provider = GOOGLE	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[2] provider = NAVER	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[3] provider = KAKAO	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[4] provider = GITHUB	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[5] provider = FACEBOOK	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[6] provider = LINKEDIN	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[1] provider = NAVER	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[2] provider = KAKAO	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[3] provider = GITHUB	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[4] provider = FACEBOOK	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[5] provider = LINKEDIN	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	googleRequiresStringSubjectAndHasWorkingDefaultEndpoint()	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[1] provider = GOOGLE	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[2] provider = NAVER	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[3] provider = KAKAO	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[1] provider = GOOGLE	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[2] provider = NAVER	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[3] provider = KAKAO	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[1] provider = GOOGLE	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[2] provider = NAVER	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[3] provider = KAKAO	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[4] provider = GITHUB	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[5] provider = FACEBOOK	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[6] provider = LINKEDIN	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	naverRequiresSuccessfulResultAndNestedId()	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	kakaoOptionalAccountAndProfileTypesDoNotInventText()	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[1] provider = GOOGLE	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[2] provider = NAVER	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[3] provider = KAKAO	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[4] provider = GITHUB	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[5] provider = FACEBOOK	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[6] provider = LINKEDIN	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[1] provider = GOOGLE	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[2] provider = NAVER	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[3] provider = KAKAO	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[4] provider = GITHUB	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[5] provider = FACEBOOK	passed
com.nowone.cm.sns.service.impl.OauthProviderProfileTest	[6] provider = LINKEDIN	passed
```
