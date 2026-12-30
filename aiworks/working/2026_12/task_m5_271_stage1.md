# #271 관리자 컨텍스트에서 이벤트 리스너 시험 전용 빈을 분리

리스너 시험의 중첩 설정 여섯 곳을 Spring Boot의 TestConfiguration으로 선언했다. 기존 테스트는 필요한 설정을 계속 직접 등록한다. 관리자 기본 컨텍스트는 컴포넌트 스캔에서 이를 제외하며 전역 빈 덮어쓰기 설정은 그대로다.

- 변경 전 `0140a8585`의 관리자 기본 컨텍스트 1건은 BeanDefinitionOverrideException으로 실패했다. 같은 명령의 이벤트 리스너 48건은 통과했다.
- 변경 후 관리자 전체 검사에서 기본 컨텍스트와 이벤트 리스너 49건 모두 통과했다. 기본 Node 26.15 설정에서는 CMS 스키마 시험 별개 1건이 Node의 MODULE_TYPELESS_PACKAGE_JSON 진단 문구를 TSV 행으로 읽어 실패했다. Spotless는 통과했다.
- 같은 Gradle 명령을 `NODE_OPTIONS=--disable-warning=MODULE_TYPELESS_PACKAGE_JSON` 조건으로 다시 사용하여 전후 전체 관리자 결과를 비교한다. 브라우저 E2E는 별도 실행 조건이 있는 시험이다.

Node 경고 유형 하나를 끈 동일 조건의 전체 비교는 기준 199건 통과·1건 실패·1건 생략, 후보 200건 통과·0건 실패·1건 생략이었다. 각 테스트 ID 및 반복 실행 순번을 대조한 결과 기본 컨텍스트만 실패에서 통과로 바뀌었다. 생략은 같은 A2uiBrowserTest다. 후보 Gradle 및 Spotless는 종료 0이다.
