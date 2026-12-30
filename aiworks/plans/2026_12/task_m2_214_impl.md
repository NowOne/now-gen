# #214 구현계획서 v1 — 파일 서비스 운영 준비 차단 항목 개선

## 1. 승인 근거와 구현 경계

- [GitHub #214](https://github.com/NowOne/now-msa/issues/214) · `m2`(V1.0.0) · `local/task214` · 기준 `0db0adfc85137e383b46259958ebfd7484f078f2`.
- [수행계획서 v1](task_m2_214.md) §2~5 및 Stage 1~4를 작업지시자가 Batch 모드로 승인했다. **구현계획·소스 수정·로컬 커밋 승인은 대기** 상태다.
- 공통 업로드 어댑터, `DefaultFileUploadService` 스텁, 관리자 보안 조립 및 테스트만 §5 허용 목록 내에서 수정한다. 운영용 파일 서비스·DB·외부 저장소·배포 설정을 만들거나 켜지 않는다. 실제 서비스가 연결된 배포의 생산 동작은 완료로 판정하지 않는다.

## 2. Stage 1 — 기본 비활성·관리자/객체 권한

- `DefaultFileUploadController`, `DefaultFileDownController`, 내부 설정 `FileHttpActivationGuard`, `DefaultFileUploadService`, 관리자 `SecurityConfig`를 소유한다. 기존 컨트롤러 메서드와 서비스 메서드 시그니처는 바꾸지 않는다.
- 두 기본 컨트롤러는 전용 프로필 `file-http`에서만 Spring에 등록한다. 활성화에는 **명시적으로** `fileHttpService`로 연결하고 이 계획의 삭제 계약을 준수하는 `FileUploadService` 및 `fileHttpAccessPolicy`로 연결한 `Predicate<HttpServletRequest>`가 모두 필요하다. 기본 스텁을 `fileHttpService` 후보로 사용하지 않으며, 누락된 정책을 허용으로 대체하지 않는다. 신규 Java 공개 타입 대신 기존 인터페이스와 표준 타입을 사용하는 조립 계약이다. 직접 생성하는 단위 테스트용 생성자는 유지한다.
- `FileHttpActivationGuard`는 활성 MVC 조립에 합류해 파일 컨트롤러의 실제 핸들러 호출을 앞에서 차단한다. 승인 역할은 인증된 `ADMIN`이며, 업무 정책도 신뢰 가능한 주체와 요청의 파일/업무 항목 식별자를 기준으로 접근을 허용해야 한다. 알려지지 않은 핸들러·식별자 또는 정책 판정 불능은 허용하지 않는다. 업로드 대상의 식별자는 입력으로만 사용하며 요청이 소유자나 테넌트를 결정하지 않는다. 차단 요청에서 애플리케이션의 원본 보관·읽기·삭제가 발생하지 않는 것을 검증한다.
- 관리자 `SecurityConfig`에서도 기본 파일 경로를 `ADMIN` 보호 집합에 추가한다. 기존 공개 `/hi/**` 정책, CSRF 및 파일 외 접근 규칙은 유지한다. 등록 조건 검사에서 `url.upload.url`의 사용자 지정 매핑을 활성화 조합에 허용하지 않는다. 직접 스캔·수동 구성 시 보호가 적용되지 않는 조합이 발견되면 활성화를 차단하고 구현을 중단한다.
- `SecurityConfigAuthorizationTest`의 기존 기대값이 실제 정책과 어긋나는 두 건은 파일 보호 집합과 공개 `/hi/**`가 분리된다는 검증으로 재표현한다. 운영의 `/hi/**` 접근 정책을 바꾸거나 기존 실패를 건너뛰지 않는다. `FileHttpContractTest`에는 전체 서버 없이 실제 `SecurityConfig`와 MVC 구성, 임시 저장소·대역 서비스·정책 빈을 등록해 비활성, 구성 누락, 허용·비허용, CSRF를 확인한다.

## 3. Stage 2 — 콘텐츠와 저장 경로 정책

- `AbstractFileDownController`, `AbstractFileStreamController`, 신설 `AbstractFileDownControllerTest`를 소유한다. 일반 다운로드의 데이터와 성공 응답 형식을 유지하되, 인라인을 신뢰할 수 없는 원본은 안전한 형식과 `attachment`로 응답한다.
- 기존 서비스 계약에는 검증된 원본 미디어임을 표시하는 신뢰 가능한 정보가 없다. 따라서 **이번 기본 조합은 원본을 인라인 제공하거나 스트리밍으로 리다이렉트하지 않는다.** 원본은 다운로드 가능하게 하고, 직접 스트림은 검증된 콘텐츠를 확인할 수 없으면 `415`로 거부한다. 새 검증 서비스나 범용 미디어 판별기를 추가하지 않는다. 향후 검증된 스트리밍 지원은 별도 설계 대상으로 남긴다.
- 썸네일은 실제 경로·정규 파일 검증과 검증된 JPEG 정책을 만족하는 경우에만 인라인 응답한다. 썸네일 후보가 없거나 안전한 루트 내에서 정상적으로 부재한 경우만 기존 대체 이미지 규칙을 적용한다. 검증 오류와 파일 형태 불일치를 단순 부재로 취급하지 않는다.
- 안전한 원본 다운로드 바이트·헤더, 열 수 있는 정상 썸네일, 정상 대체 이미지, 경로 정책 거부, 증명되지 않은 스트림 거부를 임시 파일과 정상 데이터로 검증한다. 배포 브라우저·운영 저장소에서는 실행하지 않는다.

## 4. Stage 3 — 저장·삭제 실패 계약

- `FileUploadInfo`, `FileUploadService`, `AbstractFileUploadController`, `AbstractFileUploadControllerTest`, `FileHttpContractTest`를 소유한다. 파일 팩토리는 원본 이동 성공 후에만 해당 요청 파일의 후처리·정리를 맡는다. 컨트롤러는 팩토리 성공 후 서비스 등록 실패에 대해 기존 보상 삭제를 유지한다. 최초 오류를 잃지 않고 정리 실패는 부가 정보로 보존한다.
- 웹 멀티파트에서 MIME이 없으면 안전한 기본값을 저장 전에 확정해 공유 저장 유틸의 최종 이동 뒤 MIME 탐지로 실패하는 창을 만들지 않는다(`FileContentInfo.java:169–177`). 독립 호출용 `InputStream` 오버로드와 공통 저장 유틸의 계약은 변경하지 않는다. 정리 대상이 해당 요청의 산출물인지 확인할 수 없으면 최종 파일을 추정 삭제하지 않는다.
- `removeFile(String)`은 **기존 삭제 ID의 승인 확인 → 재시도에 필요한 메타데이터를 보존한 상태에서 물리 삭제 → 삭제 성공 뒤 메타데이터 확정**의 전체 작업을 맡는다. 컨트롤러는 물리 파일을 다시 삭제하지 않으며 계약을 완료해 유효 결과를 반환한 경우에만 기존 `200` 형식을 유지한다. 확인된 대상이 이미 없는 경우는 재시도 완료로 판단할 수 있으나, 권한·경로·I/O 실패는 성공으로 바꾸지 않는다. checked I/O 실패는 기존 시그니처에 맞춰 원인을 보존한 예외로 표현한다.
- Stage 1의 명시적 연결을 새 삭제 계약에 대한 조립 전제조건으로 둔다. 기존 외부 구현을 자동으로 재사용하지 않는다. 메타데이터 전용 레거시 구현과 호환해야 하거나, 계약 준수 연결을 확인할 수 없으면 범위를 바꾸지 않고 중단한다. 다운로드 ID를 대신 조회해 삭제하거나 운영 트랜잭션을 검증했다고 보고하지 않는다.
- 테스트 대역으로 후처리·등록 실패 후 요청 산출물 정리, 삭제 실패 시 비성공 응답과 원인 및 삭제 메타데이터 보존, 동일 식별자 재시도 성공을 확인한다. 메타데이터 확정 실패 이후의 운영 장애 복구는 검증 범위 밖이다.

## 5. Stage 4 — 격리 조합 회귀 및 최종 증거

- `FileHttpContractTest`의 테스트 전용 서비스로 등록 → 분리된 요청에서 조회·원본 바이트 일치 → 삭제 → 부재를 확인한다. 이 서비스는 운영 빈으로 등록하지 않는다. 관리자 보안, 기존 파일 외 정책, 기본 비활성, 응답 및 실패 계약의 회귀를 한 번의 최종 검증에서 대조한다.
- 작업 수행자가 각 Stage의 정확한 명령·종료 코드·XML과 변경 파일 목록을 남긴다. 최종 검증 담당자는 안정된 작업 트리에서 증거를 대조한다. `aiworks/working/2026_12/task_m2_214_stage1.md`~`task_m2_214_stage4.md` 및 [수행계획 §5](task_m2_214.md#5-예상-영향-범위-및-허용-파일)의 최종 보고서를 같은 작업 브랜치에 남긴다. 승인 후 Stage 4개와 최종 보고서까지 최대 5개 로컬 커밋을 예상한다. 별도 통합·push·Issue 종료 승인은 이 승인에 포함되지 않는다.

## 6. 실행 후보 및 안전 확인

JDK 25, Gradle Wrapper 9.1.0, Windows Worktree, 오프라인 실행. Gradle 출력은 닫힌 로컬 로그와 각 모듈의 `build/test-results/test/TEST-*.xml`로 확인한다.

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-webmvc-upload:test :now-cm:now-cm-webmvc-upload:spotlessCheck
.\gradlew.bat --offline --console=plain :now-mvc-server:now-admin-mvc-server:test `
  --tests 'com.nowone.web.mvc.spring.config.SecurityConfigAuthorizationTest' `
  --tests 'com.nowone.web.mvc.controller.Ui25dMultiplayerControllerTest' `
  -x :now-cm:now-cm-webui:minifyJS
```

- 새 클래스가 작성된 후 관리자 명령에 `--tests 'com.nowone.web.mvc.spring.config.FileHttpContractTest'`를 추가한다. 수정한 Java 모듈의 `spotlessJavaCheck`를 수행하며 `spotlessApply`는 사용하지 않는다.
- 관리자 필터는 기존 코드의 격리 테스트만 실행한다. 전체 관리자 서버 기동·외부 서비스·DB·소스 생성·리소스 재생성은 검증하지 않는다. 드라이런으로 위험 태스크가 없는 경로와 필요한 런타임 리소스를 먼저 확인하고, 확보할 수 없다면 Batch 구현 진입을 차단한다.
- 과거 #213 보고서의 관리자 인가 검사는 11건 중 2건 실패(공개 `/hi/**`를 보호 라우트로 기대)였다. 이를 현재 Worktree 기준선으로 간주하지 않는다. 기준선 실패는 XML에서 이름과 원인을 대조하며, Stage 완료 조건은 해당 범위 검증 종료 0, 신규/회귀 실패 0이다.
- 착수 검증: 대상 모듈 드라이런 종료 0, 실제 모듈 테스트 4건·실패 0·오류 0·건너뜀 0 및 Spotless 통과(종료 0, `task214-baseline-upload.log`, 모듈 JUnit XML). 관리자 드라이런 첫 시도는 존재하지 않는 `syncMinifiedResources`를 제외 대상으로 지정해 종료 1이었다. 위 명령대로 `minifyJS`만 제외한 드라이런은 종료 0이며 439개 태스크 중 생성기·압축·발행·서버 기동·타 모듈 테스트가 없음을 확인했다(`task214-baseline-admin-dry-v2.log`).
- 현재 Worktree의 관리자 기준선: 위 선택 명령 종료 1, 15건 중 13건 통과·실패 2건·오류 0·건너뜀 0(`task214-baseline-admin.log`, 관리자 JUnit XML). `Ui25dMultiplayerControllerTest`는 4/4 통과했고, `SecurityConfigAuthorizationTest`는 9/11 통과했다. 실패한 `addRolesUrls_shouldIncludeHiPatterns`, `getRolesUrls_shouldIncludeAllProtectedUrls`는 #213 보고와 동일하다. 이는 구현 전 기준선이며 Stage 검증 성공으로 간주하지 않는다. Stage 1에서는 기존 공개 정책 자체를 바꾸지 않고 해당 기대를 §2대로 검증해, 같은 테스트 선택을 건너뜀 없이 종료 0으로 통과해야 한다.
- 중단 조건은 수행계획 §6과 같다. 검증 실패나 미결 계약 발생 시 상태를 `BLOCKED`로 기록하고 미완료 Stage를 커밋하지 않는다. 기존 로컬 산출물과 배포 데이터에 직접 복구 작업을 하지 않는다.

## 7. 승인 요청

다음 승인 범위는 **구현계획서 v1, 승인된 Batch Stage 1~4의 소스 수정 및 단계별 로컬 커밋**이다. 특히 기존 조합은 서비스 없이는 비활성이고, 선택된 구현의 삭제 책임이 명확해야 하며, 검증된 원본 미디어 연결이 없어 기본 스트리밍은 제공하지 않는다는 범위를 포함한다. 운영 기능 추가, 최종 승인, 통합, push 및 Issue 종료는 별도다.
