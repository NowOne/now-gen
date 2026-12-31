# DBML 입력

`database/dbml/<도메인>.dbml`이 데이터 모델의 기준이다. `DbmlParser`가 테이블과 컬럼을 `EntityInfo`와 `FieldInfo`로 변환한다. 단일 PK, 컬럼 순서, 크기, 필수 여부와 자료형을 확인한다. `WARN`에 표시된 기본값·외래 키·인덱스는 수동 반영 목록에 기록한다. 지원하지 않는 타입이나 복합 PK를 우회하려고 DBML을 축소하지 않는다.
