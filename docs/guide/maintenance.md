---
type: Playbook
title: "새 자료 유지와 검증"
description: "소스 변경에 맞춰 코드 색인과 회귀 기준, 개발 문서의 근거를 유지하는 절차를 안내한다."
tags: [문서, 색인, 유지보수]
---
# 새 자료 유지와 검증

[목차](contents.md) · [현재 색인](../ref/index.md) · [대표 사례](../review/baseline.md)

## 운영 Java 변경 시

[2차 검토 기록](../review/review.md)은 당시 소스와 실행 범위를 묶은 스냅샷이다. `python -B -X utf8 docs/tools/review.py 클래스명`이 변경됨을 표시하면 현재 소스와 테스트부터 확인한다. 파일을 다시 읽지 않고 검토 시점의 해시만 바꾸지 않는다.

1. `python -B -X utf8 docs/tools/java.py --write`로 [전체 모듈 표](../review/java-modules.md)와 로컬 파일별 색인을 갱신한다. JDK 25가 필요하다. 컴파일과 소스 생성은 하지 않는다.
2. `python -B -X utf8 docs/tools/java.py 'CmsBoardPath#buildFullPath' --source`로 선언 위치와 본문을 읽는다. 오버로드는 함께 출력한다. 파일 변경이 감지되면 다시 색인한다.
3. `python -B -X utf8 docs/tools/java.py now-cm-data-jpa --duplicates`로 반복 본문 후보를 찾는다. 위임이 안전한지는 오류 처리·입력 보정·트랜잭션을 대조해 판단한다.
4. `python -B -X utf8 docs/tools/java.py --check`로 표를 대조한다. 아래의 `atlas.py --write`와 문서 감사도 실행한다. 새 모듈·새 파일·파일 이동 후에는 기존 색인 대신 전체 갱신부터 한다.

## 한 건 조회

저장소 루트에서 `python -X utf8 -B docs/tools/atlas.py 키`를 실행한다. 출력은 해당 제목의 본문만 남기고 긴 링크를 줄인다. 정확한 키는 대소문자를 구분하지 않는다. 키가 없으면 종료 코드 1이다.

| 키 예 | 조회 결과 |
|---|---|
| `CmsContent` | 선언된 GraphQL 메서드와 인자, 서비스 메서드, 구현·검사 후보 |
| `now_cms_cnt` | 엔티티, 상속 필드, 조인 및 인덱스 |
| `hr-group-user` | 뷰 키, 화면 선언, 어댑터, 작업과 위젯 |
| `now-login-persistence-jpa` | 선언한 의존성, 직접 소비자, 구현 및 테스트 |
| `A2uiPageController` | HTTP 매핑 선언 |
| `src/a2ui/adapters` | 해당 프런트 폴더의 파일명 |

부분 이름은 [locate.py](../tools/locate.py)로 검색한다. `--in /test/`는 경로 필터, `--refs`는 대소문자를 구분하는 본문 검색이다. 상위 8개 파일, 파일당 6줄의 위치까지만 보인다. `--all`로 전체 후보를 확인한다. 마침표와 하이픈이 다른 파일명도 정규화해 찾는다.

## 수정한 뒤

```powershell
python -X utf8 -B docs/tools/atlas.py
python -X utf8 -B docs/tools/atlas.py --write
python -X utf8 -B docs/tools/audit.py
python -X utf8 -B docs/tools/prove.py --run
```

- 첫 명령은 현재 Git 추적 파일과 무시되지 않은 신규 코드에서 다시 계산한 색인을 비교한다. 코드 구조가 바뀐 경우에만 두 번째 명령으로 `ref/*.md`를 재작성한다. 직접 적는 설명은 `ref` 밖에 둔다.
- [audit.py](../tools/audit.py)는 새 문서 경로만 읽고 시작점에서 모든 장으로 도달 가능한지, 코드 링크와 기준표의 클래스·메서드가 존재하는지 검사한다. 저장소의 `tools/verification/check-docs.py`도 새 설명서가 있으면 이 검사를 호출한다.
- [prove.py](../tools/prove.py)는 표의 테스트 **파일명**에서 실제 클래스 선언을 읽는다. 예를 들어 `DefaultLoginHistoryTest.java`의 이름은 `LoginHistoryTest`다. `--run`이 있어야 오프라인 Gradle을 실행한다. 재실행 시 생성된 XML에서 필수 메서드·건수·실패·오류·건너뜀을 대조한다. 기대값의 의미는 테스트 단언으로 검증한다. 표의 텍스트가 자동으로 테스트 코드가 되지는 않는다.
- 새 기능을 추가하면 [업무 규칙](../design/business.md), [이름 지도](../design/map.md), 기준표의 해당 행과 차트의 기준 시점을 함께 확인한다. 필수 시나리오가 늘면 기준표와 실제 테스트 양쪽에 추가한다. 문서 검사만으로 제품 테스트를 대체하지 않는다.

## 분석 범위와 한계

[atlas.py](../tools/atlas.py)는 현재 파일 형식에 맞춘 정적 분석기다. 직접 선언한 Gradle 프로젝트 의존성, `@Table`과 `@Column`, 상속된 매핑, 서버의 루트 GraphQL 선언, Spring MVC 매핑, 등록 화면 쌍을 읽는다. ‘기능’은 엔티티 또는 GraphQL 진입점을 이름으로 묶은 단위다. 업무 요구 개수와 같지 않다.

정적 색인으로 실제 로딩 상태, 동적 빈·쿼리, 런타임 권한, 운영 스키마, 인덱스 성능과 서비스 동작 전체를 보장할 수 없다. 명명 규칙이 바뀌거나 새 도메인이 등장하면 분석기의 도메인 목록과 해당 추출 규칙부터 고친다. UI 색인은 [화면 선언](../../ui/runtime/src/schema.ts)의 JSON에서 위젯과 기본 작업명을 읽는다. 코드를 읽을 때는 추출 결과와 실제 소스를 대조한다.
