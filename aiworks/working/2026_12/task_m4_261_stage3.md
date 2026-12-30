# #261 · m4 · local/task261 · 3단계

계약 검사는 DBML → Entity → Input·DTO → 관리자 SDL → Mutation Resolver를 연결한다. 등록 필드 9개를 검사하고 condCount는 조건 수에서 파생하지만 현재 SDL에 공개된 값이다. 공통 DTO의 deleteUser·deleteTime은 직접 부여 SDL에서 비공개다. compOid는 공통 입력의 문맥이고 직접 부여 테이블의 새 열로 만들지 않는다.

필드 누락·타입 오류·입력 변환 누락·비공개 노출·Resolver 우회 표본과 실제 계약을 대조해 Python 2건을 통과했다. Hibernate 7.4.1, H2 메모리 DB에 입력해 기존 SQL에서 99, 100, 200, 201과 수정 후 200, 300의 결과를 검증했다. 등록 시 누락은 #45 역할 부여와 같은 0과 4102441199000으로, 수정 시 생략은 기존 값 유지로 처리한다. DBML의 null 무기한 메모와 달리 SQL의 비교식은 null을 제외한다. 과거 null 데이터의 이관과 정책 변경은 제외했다.

Graphify가 52,578개 노드와 133,094개 엣지를 갱신했다. 심볼이 없는 파일 259개 경고가 있었고 그래프는 추적하지 않는다.

Full HIGH · Hyper-Waterfall과 Java 코딩 규칙, 테스트 우선 절차 적용. 2026-12-15 전체 승인 범위로 진행한다. 운영 DB와 생성기는 사용하지 않는다.
