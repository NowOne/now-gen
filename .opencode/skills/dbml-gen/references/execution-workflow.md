# 실행 절차

1. 저장소 루트에서 실제 DBML과 기존 구현을 확인한다. 단일 테이블은 `-Ptable`, 한 파일 전체는 `-Pdomain` 또는 `-PdbmlFile`로 고른다.
2. `-PoutputDir`로 빈 임시 경로를 지정하고 `:now-cm-gen:previewSources` 또는 `:now-cm-gen:previewProject`를 실행한다. 프로젝트에 소스를 넣을 때만 `-PwithSources=true`를 추가한다.
3. 새 파일, 기존 파일, 지원되지 않는 제약과 출력 위치를 보고한다. 분석 모드에서는 종료한다. 미리보기 오류나 충돌이 있으면 쓰지 않는다.
4. 명시적으로 요청된 최초 생성만 같은 인자로 `generateSources` 또는 `generateProject`를 한 번 실행한다. 임시 경로를 생략하면 기본 출력 위치 `tools/ai/generated/`를 사용한다.
5. 실제 결과와 미리보기를 대조한다. 기존 소스 덮어쓰기, 실패 후 자동 재시도, 루트 설정 자동 편집을 하지 않는다. 프로젝트를 적용한 뒤 대상 컴파일과 업무 테스트를 확인한다.
