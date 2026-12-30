# 과거 평가와 보고서의 소스 확인

생성기는 `0d5444882`에서 이동했고 `ec5618c26`에서 생성 방식이 바뀌었다. 아래 표에서 현재 저장소에 없는 파일을 이름으로 찾는다. 저장소 루트에서 해당 행의 명령을 실행하면 작업 파일을 바꾸지 않고 당시 원문을 볼 수 있다. 줄 번호는 원문 기준이다. 재평가에서 별도 커밋을 명시한 경우 그 커밋을 우선한다.

- 현재 생성 방식은 [DBML 생성 절차](../../docs/manual/source-generation-workflow.md), 현재 품질 검사는 [CI 가이드](../../docs/manual/quality/ci.md)를 확인한다.
- 2026-12-12 [평가 회차](../agents/evaluation/reports/2026-12-12/README.md)의 기준은 `e26e1cea5`이다. #246은 계획과 구현에서 사용한 입력이 다르다. #266의 워크플로는 삭제 전 커밋으로 확인한다.

| 당시 파일과 관련 행 | 원문을 여는 명령 |
|---|---|
| <a id="am-quality-3c9703f24"></a>`am-quality.yml` · #266 | `git show 3c9703f24:.github/workflows/am-quality.yml` |
| <a id="abstractmvcsourcegenerator-e26e1cea5-l79"></a><a id="abstractmvcsourcegenerator-e26e1cea5-l83"></a><a id="abstractmvcsourcegenerator-e26e1cea5-l99"></a>`AbstractMvcSourceGenerator.java` · 79, 83, 99행 | `git show e26e1cea5:now-cm/now-cm-gen/src/main/java/com/nowone/cm/gen/source/generator/abst/AbstractMvcSourceGenerator.java` |
| <a id="abstractsourcegentest-e26e1cea5"></a><a id="abstractsourcegentest-e26e1cea5-l9"></a>`AbstractSourceGenTest.java` · 9행 | `git show e26e1cea5:now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/AbstractSourceGenTest.java` |
| <a id="sourcegenerationpathtest-e26e1cea5"></a>`SourceGenerationPathTest.java` | `git show e26e1cea5:now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/SourceGenerationPathTest.java` |
| <a id="abstractamgentest-e26e1cea5-l8"></a>`AbstractAmGenTest.java` · 8행 | `git show e26e1cea5:now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/am/mvc/AbstractAmGenTest.java` |
| <a id="ampermsubjectgentest-e26e1cea5-l16"></a><a id="ampermsubjectgentest-e26e1cea5-l28"></a>`AmPermSubjectGenTest.java` · 16, 28행 | `git show e26e1cea5:now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/am/mvc/AmPermSubjectGenTest.java` |
| <a id="amresourcegentest-e26e1cea5-l21"></a><a id="amresourcegentest-e26e1cea5-l47"></a>`AmResourceGenTest.java` · 21, 47행 | `git show e26e1cea5:now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/am/mvc/AmResourceGenTest.java` |
| <a id="amrolesubjectgentest-e26e1cea5-l25"></a>`AmRoleSubjectGenTest.java` · 25행 | `git show e26e1cea5:now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/am/mvc/AmRoleSubjectGenTest.java` |
| <a id="abstracthrgentest-e26e1cea5-l5"></a>`AbstractHrGenTest.java` · 5행 | `git show e26e1cea5:now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/hr/mvc/AbstractHrGenTest.java` |
| <a id="hrgroupgentest-e26e1cea5-l56"></a><a id="hrgroupgentest-e26e1cea5-l61"></a>`HrGroupGenTest.java` · 56, 61행 | `git show e26e1cea5:now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/hr/mvc/HrGroupGenTest.java` |
| <a id="hrgroupusergentest-037baeff7"></a>`HrGroupUserGenTest.java` · #246 변경 전 | `git show 037baeff7:now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/hr/mvc/HrGroupUserGenTest.java` |
| <a id="hrgroupusergentest-73f270404"></a>`HrGroupUserGenTest.java` · #246 반영 후 | `git show 73f270404:now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/hr/mvc/HrGroupUserGenTest.java` |
| <a id="hrgroupusergentest-e26e1cea5-l12"></a><a id="hrgroupusergentest-e26e1cea5-l16"></a><a id="hrgroupusergentest-e26e1cea5-l28"></a><a id="hrgroupusergentest-e26e1cea5-l82"></a>`HrGroupUserGenTest.java` · 12, 16, 28, 82행 | `git show e26e1cea5:now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/hr/mvc/HrGroupUserGenTest.java` |
| <a id="sharegroupgentest-e26e1cea5-l122"></a><a id="sharegroupgentest-e26e1cea5-l13"></a><a id="sharegroupgentest-e26e1cea5-l144"></a><a id="sharegroupgentest-e26e1cea5-l47"></a>`ShareGroupGenTest.java` · 13, 47, 122, 144행 | `git show e26e1cea5:now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/share/mvc/ShareGroupGenTest.java` |
| <a id="sharehistorygentest-e26e1cea5-l60"></a>`ShareHistoryGenTest.java` · 60행 | `git show e26e1cea5:now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/share/mvc/ShareHistoryGenTest.java` |

## 재평가·검증 이후 행 번호가 바뀐 파일

아래에는 각 검토에서 사용한 버전과 당시 행을 적었다. 파일명 링크는 현재 소스를 연다.

| 당시 위치 | 원문을 여는 명령 |
|---|---|
| <a id="hrgroupjparepository-l60"></a>[HrGroupJPARepository.java](../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupJPARepository.java) · 60행 | `git show 6c62b28ed:now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupJPARepository.java` |
| <a id="defaulthrgroupuserservice-l413"></a>[DefaultHrGroupUserService.java](../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java) · 413행 | `git show 83179fff9:now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java` |
| <a id="abstractshareeventhistoryinterservice-l20"></a>[AbstractShareEventHistoryInterService.java](../../now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/abst/AbstractShareEventHistoryInterService.java) · 20행 | `git show 57d7d73f9:now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/abst/AbstractShareEventHistoryInterService.java` |
| <a id="sharegroupeventlistener-l77"></a><a id="sharegroupeventlistener-l107"></a>[ShareGroupEventListener.java](../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/event/ShareGroupEventListener.java) · 77, 107행 | `git show 57d7d73f9:now-share/now-share-service-default/src/main/java/com/nowone/share/service/event/ShareGroupEventListener.java` |
| <a id="defaultsharecodeservice-l98"></a>[DefaultShareCodeService.java](../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java) · 98행 | `git show 8b942a449:now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java` |

[이전 자료 찾기](README.md) · [작업 기록 찾기](../records/README.md)
