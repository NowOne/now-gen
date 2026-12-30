# now-share Context

`now-share`는 여러 도메인이 공유하는 공통 설정, 공통 코드, 변경 이력, 서버 키, 인증 코드, IP 필터, 캐시성 데이터를 관리하는 공유 서비스 도메인이다. 이 문서는 now-share에서 사용하는 도메인 용어와 변경 이력/롤백 규칙의 의미를 고정한다.

## Language

### 변경 이력과 롤백

**변경 이력(Change History)**:
감사 추적과 제한적 롤백을 모두 지원하는 도메인 이벤트 기록이다. 모든 변경 이력은 감사 대상이지만, 모든 변경 이력이 롤백 가능한 것은 아니다.
_Avoid_: 단순 로그, 감사 로그 전용, 모든 이벤트 롤백 가능 이력

**이력 체크섬(History Checksum)**:
변경 이력의 주요 내용이 저장 후 달라졌는지 탐지하기 위한 운영용 무결성 값이다. 보안 서명, 부인 방지, 법적 감사 증거로 해석하지 않는다.

**대상 버전(Target Version)**:
같은 변경 대상 안에서 증가하는 변경 순번이다. 변경 이력 row 자체의 버전이 아니라 `targetType`과 `targetOid`가 가리키는 대상의 버전이다.
_Avoid_: versionNo

**롤백 대상 이력 OID(Rollback History OID)**:
현재 롤백 이력이 어떤 원본 변경 이력을 되돌린 것인지 가리키는 식별자다.
_Avoid_: rollbackOid, rollbackHistOid

**롤백 정책 레지스트리(Rollback Policy Registry)**:
변경 이력의 롤백 가능 여부를 `targetType`과 `actionType` 기준으로 판단하는 정책 집합이다. 과거 이력의 판단은 생성 시점의 정책 판단 또는 정책 버전으로 보존되어야 한다.

**롤백 가능 변경 이력(Rollbackable Change History)**:
생성 시점 정책과 현재 실행 정책이 모두 허용하고, 체크섬과 현재 대상 상태 검증을 통과한 변경 이력이다. `ROLLBACK` 이력 자체는 다시 롤백할 수 없다.

**롤백 이력(Rollback History)**:
기존 변경 이력을 수정하거나 삭제하지 않고, 과거 상태 복원 행위를 새 변경으로 기록한 변경 이력이다. 롤백 이력은 항상 새로운 대상 버전을 가진다.

**최신 이력 롤백(Latest History Rollback)**:
같은 `targetType`과 `targetOid`의 최신 대상 버전에 해당하는 변경 이력만 롤백할 수 있다는 규칙이다. 중간 이력 롤백은 후속 변경을 건너뛰므로 허용하지 않는다.

**현재 상태 일치 검증(Current State Match Check)**:
롤백 실행 전에 현재 대상 상태가 원본 변경 이력의 `histAfter`와 일치하는지 확인하는 검증이다. 일치하지 않으면 롤백할 수 없다.

**이력 스냅샷(History Snapshot)**:
`histBefore` 또는 `histAfter`에 저장되는 대상 상태의 정규화된 JSON 표현이다. 같은 의미의 상태는 항상 같은 문자열이 되어야 하며, 화면 표시용 또는 나중에 보정 가능한 파생 값은 포함하지 않는다.

### 롤백 대상

**초기 롤백 가능 대상**:
초기 롤백 정책에서 롤백을 허용하는 대상이다. now-share에서는 `ShareConfig`와 `ShareCode`만 초기 롤백 가능 대상으로 둔다.

**롤백 불가 대상**:
보안, 인증, 트리 구조, 접근 제어, 캐시성 때문에 초기 롤백 정책에서 롤백을 허용하지 않는 대상이다. `ShareServerKey`, `ShareAuthCode`, `ShareGroup`, `ShareIpFilter`, `ShareSolidCache`, `ShareDbCache`, `ShareHistory`가 여기에 속한다.

**소프트 삭제 롤백(Soft Delete Rollback)**:
대상 row가 남아 있고 비활성 상태만 바뀐 삭제를 이전 활성 상태로 복원하는 롤백이다. 복원 결과가 현재 활성 데이터의 도메인 키와 충돌하면 롤백할 수 없다.

**하드 삭제 롤백 불가(Hard Delete Not Rollbackable)**:
대상 row가 실제로 삭제된 변경은 일반 롤백으로 복원하지 않는다는 규칙이다. 하드 삭제 복원은 롤백이 아니라 별도 복구 기능의 책임이다.

### 롤백 실패와 후속 처리

**무결성 의심 이력(Integrity Suspect History)**:
이력 체크섬 검증에 실패한 변경 이력이다. 조회는 허용하지만 롤백은 금지한다.

**롤백 실패 사유(Rollback Failure Reason)**:
관리자에게 제공되는 롤백 실패의 도메인 오류 코드다. 오류 응답에는 원본 `histBefore` 또는 `histAfter` payload를 포함하지 않는다.

**커밋 후 후속 처리(After-Commit Follow-up)**:
롤백 트랜잭션이 성공적으로 커밋된 뒤에 수행하는 캐시 무효화, 모델 갱신, 외부 이벤트 발행이다. 후속 처리 실패는 롤백 트랜잭션 자체를 되돌리지 않고 재시도 또는 보정 대상으로 남긴다.
