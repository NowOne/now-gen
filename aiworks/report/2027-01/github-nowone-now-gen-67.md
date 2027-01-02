# [#67 · 선택형 문서 변환과 원본 권한을 따르는 미리보기 제공하기](https://github.com/NowOne/now-gen/issues/67)

2027-01-02 · [REQ-060](../../../docs/requirements/coverage.md#req-060) · local/task67 작업 트리

논리 파일의 PDF 미리보기는 원본 권한과 버전을 변환 전후에 검사한다. 썸네일과 변환 응답은 저장을 금지한다.

## 검증

저장소 모듈 회귀 시험에서 변환기 없이 원본 다운로드, PDF 응답, 권한 회수 후 동일 주소 차단, 다른 파일 접근 거절과 원본 교체 시 응답 중단을 확인했다.

검사 대상은 AttachmentConversionTest이다.

## 적용 범위

PDF 생성은 선택형 DocumentConverter 빈에 위임한다. PDF 응답은 시험용 변환기로, 썸네일은 임시 JPEG로 검사했다. 기존 RTF 변환기는 그대로 사용할 수 있다.
