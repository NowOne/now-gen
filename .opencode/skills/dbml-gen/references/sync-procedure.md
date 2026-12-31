# DBML 변경 확인

소스 생성과 별도로 스킬의 `scripts/dbml-sync.mjs`를 Node.js로 실행할 수 있다. `list --json`은 도메인 파일의 테이블 목록을, `changed --json`과 `diff --json`은 `database/dbml-gen-baseline.json` 대비 DBML 차이를 표시한다. `--table` 또는 `--file`로 거른다.

변경 반영은 도메인의 코드와 테스트를 직접 검토한다. 스냅샷은 명시적으로 갱신을 요청받은 경우에만 `baseline save`로 저장한다. 생성 경로에는 Node.js가 필요 없다.
