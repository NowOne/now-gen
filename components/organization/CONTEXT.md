# now-hr Context

now-hr는 업무 사용자와 사용자 집합을 관리하는 HR 도메인이다. 이 컨텍스트의 언어는 사용자, 부서, 가상그룹, 사용자-그룹 관계를 구분하고, 현재 소속과 이력/무효 데이터를 혼동하지 않기 위해 존재한다.

## Language

### 사용자

**HrUser**:
now-hr에서 업무 수행, 조직 소속, 그룹 배정의 대상이 되는 업무 사용자(Workforce User). 자연인(Person) 자체가 아니며, 재입사 시 기존 HrUser를 재활성화하지 않고 새 HrUser를 만든다.
_Avoid_: Person, Employee Master

**userDivision**:
업무 사용자의 종류. canonical 값은 `EMPLOYEE`, `CONTRACTOR`, `SYSTEM`이며, 표시명과 라벨은 공통코드로 관리한다.
_Avoid_: userType

**EMPLOYEE**:
내부 임직원 사용자 구분. 활성 상태에서는 대표 부서가 반드시 필요하다.
_Avoid_: Staff, Internal User

**CONTRACTOR**:
외부 협력자 사용자 구분. 대표 부서는 선택값이다.
_Avoid_: Vendor User, Partner User

**SYSTEM**:
시스템 또는 배치/연동 계정 사용자 구분. 대표 부서는 가질 수 없으며, 일반 부서 관계로 시스템 부서에 가입한다.
_Avoid_: Bot User

**userStatus**:
업무 사용자의 상태. 공통 `UserStatusType`을 사용하며 canonical 값은 `INIT`, `CHANGE_PW`, `ACTIVE`, `REJECT`, `SLEEPER`, `LEAVE`, `OUT`이다.
_Avoid_: inactive flag

**INIT**:
초기화/승인 전 상태. `EMPLOYEE`와 `CONTRACTOR`의 등록 또는 입사/가입 대기 상태로 사용하며, `SYSTEM`에는 허용하지 않는다.
_Avoid_: Draft User

**CHANGE_PW**:
비밀번호 변경이 필요한 시스템 사용 가능 상태. HR 소속은 유지되며 보안/로그인 흐름에서 추가 처리가 필요하다.

**ACTIVE**:
정상 활성 상태. 실제 로그인/권한 허용 여부는 HR 밖의 보안/권한 정책이 함께 판단할 수 있다.

**REJECT**:
회원 또는 사용자 요청 거절 상태. 시스템 사용 대상이 아니며 대표 부서/그룹 배정의 현재 대상에서 제외한다.

**SLEEPER**:
휴면 계정 상태. 시스템 사용 대상이 아니며, 재활성화 정책은 별도 상태 전환 정책에서 다룬다.

**LEAVE**:
휴직 상태. 시스템 사용 여부는 false이지만 HR 소속과 그룹 관계는 유지한다.
_Avoid_: Inactive

**OUT**:
회원 탈퇴 또는 퇴사 상태. 현재 배정 대상이 아니며 재입사 시 새 HrUser를 만든다. user oid는 다른 테이블 연관 관계를 위해 남긴다.
_Avoid_: Deleted User

### 그룹

**HrGroup**:
사용자 집합을 표현하는 범용 그룹. 부서와 가상그룹을 모두 포함한다.
_Avoid_: Department-only model

**groupType**:
그룹의 큰 분류. canonical 값은 `DEPT`, `VG`이며, 표시명과 라벨은 공통코드로 관리한다.

**DEPT**:
부서 유형 그룹. 대표 부서가 될 수 있고, parent/fullPath 계층 의미를 가진다.
_Avoid_: Organization Unit when referring to all groups

**VG**:
가상그룹 유형 그룹. 대표 부서가 될 수 없으며, 권한성 그룹, TF, 교육대상자, 임시그룹 등 세부 목적은 HrGroupMeta로 표현한다.
_Avoid_: Department

**Representative Department**:
사용자의 대표 부서. `HrGroupUser.orgYn = "Y"`인 활성 관계가 진실 공급원이며, 대상 그룹은 반드시 활성 `DEPT`이다.
_Avoid_: Primary Group, Main Group

**HrUser.deptOid**:
현재 대표 부서 조회를 빠르게 하기 위한 비정규화 스냅샷. 대표 부서의 진실 공급원이 아니며 `Representative Department Relation`과 동기화되어야 한다.
_Avoid_: Department Source of Truth

**System Department**:
SYSTEM 계정이 일반 부서 관계로 가입하는 기본 부서. 대표 부서가 아니라 `orgYn = "N"` 관계다.

### 사용자-그룹 관계

**HrGroupUser**:
HrUser와 HrGroup의 관계. 대표 부서 관계와 일반 관계를 모두 표현한다.
_Avoid_: Membership when representative department meaning is needed

**orgYn**:
사용자-그룹 관계가 대표 부서 관계인지 구분하는 값. `Y`는 대표 부서, `N`은 겸직/부가 부서 또는 가상그룹 관계를 의미한다.

**Representative Department Relation**:
`orgYn = "Y"`인 HrGroupUser 관계. 기간을 갖지 않고 현재 대표 부서 상태만 표현한다.

**Additional Group Relation**:
`orgYn = "N"`인 HrGroupUser 관계. DEPT이면 겸직/부가 부서, VG이면 가상그룹 소속을 의미한다.
_Avoid_: Secondary Representative Department

**start_time / end_time**:
`orgYn = "N"` 관계의 유효 기간. 기간은 `[start_time, end_time)` 반열림 구간이고, `end_time = null`은 무기한 유효를 뜻한다.

### 메타와 이력

**HrUserMeta**:
HrUser의 현재 확장 속성. INIT 사용자의 입사 예정 부서나 SYSTEM 계정의 관리 부서 같은 현재 보조 정보를 저장한다.
_Avoid_: User History

**HrGroupMeta**:
HrGroup의 현재 확장 속성. VG의 세부 목적 같은 현재 보조 정보를 저장한다.
_Avoid_: Group History

**plannedDeptOid**:
INIT 사용자의 입사 예정 부서를 나타내는 핵심 HrUserMeta key. 현재 대표 부서가 아니며 입사 확정 시 대표 부서 관계로 승격된다.

**managementDeptOid**:
SYSTEM 계정 등에서 관리 책임 부서를 나타내는 핵심 HrUserMeta key. 대표 부서가 아니다.

**vgPurpose**:
VG의 세부 목적을 나타내는 핵심 HrGroupMeta key. 권한성 그룹, TF, 교육대상자, 임시그룹 같은 목적을 구분한다.

**Domain Event / History**:
대표 부서 변경, 예약 관계 무효화, 메타 변경처럼 과거 사실을 추적하기 위한 별도 이력. HrUserMeta와 HrGroupMeta는 현재 확장 속성만 담는다.

### useYn 의미

**HrUser.useYn**:
HrUser.userStatus의 `UserStatusType.valid`에서 파생되는 호환 필드. `CHANGE_PW`, `ACTIVE`는 `Y`이고, `INIT`, `REJECT`, `SLEEPER`, `LEAVE`, `OUT`은 `N`이다.

**HrGroup.useYn**:
비활성 그룹 또는 폐지 부서를 뜻한다. 무효 데이터가 아니라 과거에 정상 존재했던 그룹일 수 있다.

**HrGroupUser.useYn**:
무효, 취소, 오입력 관계를 뜻한다. 정상 소속 이력으로 보지 않는다.
