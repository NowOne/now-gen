---
version: alpha
name: NowOne 관리자
description: 한국어 업무 목록에서 현재 위치와 다음 작업을 구분하는 밝은 테마와 어두운 테마
colors:
  primary: "#5456cf"
  primary-hover: "#4445b5"
  on-primary: "#ffffff"
  light:
    bg: "#f7f7f8"
    sidebar-bg: "#ececf0"
    card: "#ffffff"
    line: "#e2e2e6"
    ink: "#202126"
    soft: "#60616c"
    muted: "#f1f1f4"
    active: "#ebecff"
    accent: "#4648bc"
    positive: "#067552"
    negative: "#ae3347"
  dark:
    bg: "#131417"
    sidebar-bg: "#0c0d10"
    card: "#1b1c20"
    line: "#34353c"
    ink: "#f2f2f4"
    soft: "#b5b6c1"
    muted: "#25262c"
    active: "#323355"
    accent: "#c0c2ff"
    positive: "#69e7bc"
    negative: "#ffa0ad"
typography:
  body:
    fontFamily: "Pretendard Variable, Pretendard, Noto Sans KR, Malgun Gothic, system-ui, sans-serif"
    fontSize: 14px
    lineHeight: 1.5
    letterSpacing: -0.015em
  title:
    fontSize: 25px
    fontWeight: 710
    letterSpacing: -0.9px
  panel-title:
    fontSize: 16px
    fontWeight: 680
    letterSpacing: -0.25px
spacing:
  form: 15px
  panel: 18px
rounded:
  control: 4px
  panel: 10px
components:
  primary-button:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    rounded: "{rounded.control}"
---

# NowOne 관리자

## Overview

사용자는 부서를 선택하고 소속 목록을 읽으며 같은 화면에서 여러 건을 수정한다. 탐색 메뉴는 작업 공간과 구별되는 중성 회색 바탕을 사용한다. 흰색 또는 짙은 회색 패널에는 검색 조건과 결과를 함께 둔다. 현재 위치는 작은 점과 연한 남보라색 배경으로, 저장 같은 주요 동작은 진한 남보라색 버튼으로 표시한다.

## Colors

[공통 테마](ui/runtime/src/styles/nowjs.css)의 `:root`와 `.dark`에서 같은 역할의 변수를 사용한다. 예를 들어 `colors.dark.accent`는 어두운 테마의 `--accent`다. 두 테마의 값을 변경할 때 이 문서도 함께 갱신한다.

| 용도 | 배경 | 글자와 기호 |
|---|---|---|
| 작업 공간 | `--bg` | 제목은 `--ink`, 보조 정보는 `--soft` |
| 탐색 메뉴 | `--sidebar-bg` (`:root` `#ececf0`, `.dark` `#0c0d10`) | 메뉴는 `--ink`, 계정 보조 정보는 `--soft` |
| 목록, 입력란, 대화상자 | `--card` | 본문은 `--ink`, 경계선은 `--line` |
| 표 머리글, 행에 마우스를 올린 상태 | `--muted` | 열 이름은 `--soft`, 행 내용은 `--ink` |
| 현재 메뉴, 결과 건수 | `--active` | `--accent` |
| 저장·등록 | `bg-primary`, 마우스를 올리면 `hover:bg-primary-hover` | `text-white` |

## Typography

한글은 `--body-font`를 상속한다. 표의 숫자는 자릿수를 비교하기 쉽게 고정 폭 숫자를 쓴다. 제목에는 업무명, 패널에는 조회 대상과 건수를 표시한다. 예를 들어 ‘부서별 사용자’ 화면에서 부서를 바꾸면 목록 제목에서도 선택한 부서를 확인할 수 있어야 한다.

## Layout

관련 검색 조건은 한 폼에 모으고 결과 위에 둔다. 화면 폭이 980px 이하이면 탐색 메뉴를 접고 패널을 세로로 쌓는다. 표는 패널 안에서 사용할 수 있는 폭이 700px 이하일 때 [열 이름과 값을 한 행에 묶는다](ui/runtime/src/styles/records.css). 긴 부서명과 영문 계정으로 320px에서도 정렬과 행 작업을 확인한다.

## Components

- [공통 버튼과 대화상자](ui/runtime/src/ui.tsx)를 사용한다. 편집 창에서는 ‘저장’을 기본 동작으로, ‘취소’를 테두리 버튼으로 표시한다.
- 현재 메뉴에 `aria-current="page"`를 설정한다. 키보드 초점은 `--accent` 색의 2px 외곽선을 2px 띄워 표시한다.
- 처리 상태에는 ‘사용’, ‘삭제’처럼 의미가 드러나는 글자를 함께 쓴다. 검색 결과가 비면 조건을 바꾸거나 초기화하는 방법을 안내한다.

## Do's and Don'ts

- 화면을 추가할 때 [관리자 화면 작성 기준](docs/design/web.md)을 따라 기존 패널과 폼을 재사용한다. 화면별 색상 상수와 중첩 패널은 피한다.
- [테마 전환 검사](ui/runtime/test/lifecycle.mjs)에서 현재 메뉴와 결과 건수의 색이 두 테마에서 일치하고 개인 설정 초기화 후 원래 색으로 돌아오는지 확인한다.
