# AM 이슈 06: ATTR 퍼미션 대상 자기참조·삭제 규칙

## 1. 이슈 개요

- 대상 도메인: `now-am`
- 우선순위: P1/P2
- 작업 유형: 퍼미션 대상 모델 규칙 정리 이슈
- 참조 문서: `aiworks/tech/now_am_authority_permission_gap_refactor_analysis.md`

`DefaultAmPermSubjectService`는 퍼미션 대상 유형이 `ATTR`이면 `subjectOid`를 자기 `oid`로 설정한다. 본 이슈는 `ATTR` 유형의 자기참조, 조건 연결, 삭제 영향 범위를 정리한다.

## 2. 문제 배경

`ATTR` 퍼미션 대상은 조건 테이블과 연결되는 특수 규칙이다. 삭제, 복제, 마이그레이션 시 자기참조 의미가 깨지면 권한 산정이 잘못될 수 있다.

## 3. 작업 범위

### 3.1 분석 범위

- `ATTR` 유형의 `subjectOid` 자기참조 생성 흐름 확인
- 조건 수 갱신과 조건 테이블 연결 방식 확인
- 삭제 시 조건 데이터 처리 정책 확인
- 복제 또는 마이그레이션 시 자기참조 재설정 필요 여부 검토

### 3.2 구현 후보

- `ATTR` 생성/삭제 규칙 문서화
- 삭제 시 조건 데이터 정합성 처리 추가
- 조건 수 갱신 검증 보강

## 4. 제외 범위

- 역할 대상 `subjectType` 검증은 `am_issue_05.md`에서 다룬다.
- 전체 권한 산정 회귀 테스트는 `am_issue_10.md`에서 다룬다.

## 5. 확인 대상 소스

| 구분 | 경로 또는 대상 | 확인 내용 |
| --- | --- | --- |
| 퍼미션 대상 서비스 | `DefaultAmPermSubjectService` | `ATTR` 자기참조와 조건 수 갱신 |
| 조건 이벤트 | `AmPermSubjectCondEventListener` | 조건 변경 후 부가 처리 |
| 요구사항 | `req_now_am_authority_permission.md` | 퍼미션 대상 규칙 |

## 6. 수용 기준

- `ATTR` 자기참조 의미가 문서화되어야 한다.
- 조건 연결과 조건 수 갱신 규칙이 명확해야 한다.
- 삭제 영향 범위가 정의되어야 한다.

## 6.1 검증 시나리오

| 시나리오 | 기대 결과 |
| --- | --- |
| `ATTR` 퍼미션 대상 생성 | `subjectOid` 자기참조가 설정된다. |
| 조건 추가/삭제 | 조건 수가 일관되게 갱신된다. |
| `ATTR` 퍼미션 대상 삭제 | 조건 데이터 처리 정책이 적용된다. |

## 7. 의존 관계

- 병행 가능: `am_issue_05.md`
- 후속: `am_issue_10.md`에서 회귀 테스트 포함

## 8. 리스크

- 삭제 정책을 잘못 잡으면 고아 조건 데이터가 남을 수 있다.

## 9. 해결 완료

- 저장시 `subjectOid`에  `ATTR` 입력되도록 소스 변경 
- 실제 필용한 데이터는 perm_subject_cond에 입력 
 ```java
        if("ATTR".equals(dto.getSubjectType())) {
        	// perm_subject_cond 에서 조건 입력
        	builder.subjectOid("ATTR");
        }
```        

