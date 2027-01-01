# #20 모바일 편집과 접근성 1·2단계 검증

2027-01-01 · [GitHub #20](https://github.com/NowOne/now-gen/issues/20) · REQ-040.13 · REQ-180 AC-07

## 2027-01-01 · verify.26 재검증 통과

실물 휴대전화·제조사별 입력기와 화면 읽기 사용자 시험을 Android 에뮬레이터 및 AI 모의시험으로 대체했다. [검증 기록](cms20/verify26/result.json)의 홈페이지 A는 [#25 후보](cms25/verify26.json)와 SHA-256이 같다.

- Pixel 5 가상 기기에서 일반 모드와 한국어 TalkBack 모드로 각각 7개 검사를 통과했다. 관리자 오류·편집·미리보기·게시·공개 조회와 직원 글·댓글·답글 흐름을 확인했다. 기존 탭에서 화면 캡처가 시간 초과되어 전용 탭을 전면에 열고 두 모드를 검증했다.
- Tab과 Shift+Tab으로 제목에서 다음 입력란으로 이동하고 돌아왔다. 미리보기에서 본문으로 초점이 복귀했다. 처음에는 키보드가 숨겨져 입력이 없어, Gboard 두벌식이 표시된 본문에서 ㅎㅏㄴㄱㅜㄱ을 눌렀다. 조합 종료 후 ‘한국’이 v2로 저장되고 공개 본문에 한 번만 나타났다.
- AI가 제목과 본문 입력란의 오류 설명 및 제목 초점을 접근성 트리로 확인했다. 로딩 안내가 겹친 초기 녹음은 제외했다. 화면이 안정된 뒤 [최초 게시](cms20/verify26/first.flac)와 [재시도](cms20/verify26/retry.flac)에서 ‘제목을 입력하세요’가 각각 한 번 들렸다. [자동 저장](cms20/verify26/autosave.flac)에서는 저장되지 않음, 임시 저장 중, 임시 저장됨 v1을 확인했다.
- Chromium에서 관리자와 직원이 각각 320·360·390·412·768px로 실행한 10개 사례를 통과했다. 터치와 가로 전환, 한글 조합, 저장 실패·재시도 및 제출 중복 방지는 브라우저 모의시험에 포함된다. 실물 기기 호환성이나 실제 사용자의 수행률은 측정하지 않았다.

[출시 재판정](github-nowone-now-gen-25.md)에 반영했다.

## 이전 판정

두 단계의 자동 검사와 가상 기기의 한글 입력과 한국어 TalkBack 녹음 검증을 마쳤다. 실제 휴대전화의 제조사별 한글 입력기와 화면 읽기 프로그램 사용자의 독립 수행은 미검증이다. #20을 열어 두며 #25의 출시 보류 판정을 유지한다.

- 기준 소스 ae95a70에 본문 초점 수정을 적용한 Spring Boot 1.0.0-verify.20과 격리된 H2를 사용했다. JAR SHA-256은 `6e7acfb317fde723271b469513f711012523f4df60ce19ba809d64e0254580a3`이다.
- 320×720에서 공개 주소 응답 후 본문 하단이 898px까지 밀렸다. 초점 진입과 공개 주소 변경 시 현재 본문이 보이도록 스크롤한다. 선택 영역을 다시 설정하지 않는다. 수정 전 15회 모두 가려졌고 수정 후 15회 모두 하단이 719px에 머물렀다.
- UI 빌드, 타입 검사, UI 검증, 단위 시험 19개 파일 76건과 Spotless를 통과했다.

## 1단계 · Chrome 159.0.8154.113

[모바일 모의 시험 10건](cms20/mobile20.json)에서 관리자와 직원 각각 320·360·390·412·768px로 터치와 가로·세로 전환을 검사했다. 한글 조합을 CDP로 모의하고 자동 저장 실패 후 재시도, 조합 중 저장과 확정, 단일 게시를 확인했다. 직원 글 수정과 댓글 재시도, 답글 수정 및 다시 읽기도 검사했다. 기존 후보와 수정 후보 모두 10건을 통과했다. 위 초점 가림은 별도 반복 검사에서 구분했다.

## 2단계 · Android Chrome

Windows WHPX, Emulator 37.3.10.0, Pixel 5 가상 기기, Google APIs API 34 x86_64 rev 14, Android 14, Chrome 113.0.5672.136을 사용했다. Chrome 사용자 에이전트에는 Android 10으로 표시된다. Google 계정 로그인과 사용 통계 전송은 끈 상태다.

- [Android 검사 7건](cms20/android.json)을 TalkBack 활성화 전후 모두 통과했다. 관리자 제목 오류, 본문 입력, 미리보기와 닫은 뒤 작성 영역 초점 복귀, 게시, 공개 조회, 직원 글 수정, 댓글·답글 등록 및 수정 후 재조회까지 확인했다.
- 별도로 [Gboard 12.4.05 두벌식 화면 키](cms20/hangul20.png)를 눌러 ‘한국’을 입력했다. [조합 시작·변경·완료와 자동 저장 v4](cms20/ime.json), 미리보기 및 게시를 확인했다. 네트워크 실패 재시도는 1단계에서 모의했다.
- TalkBack 14.2.0.618048417 서비스 연결 상태에서 [직원 게시판](cms20/talkback-staff.png)에서 [Tab으로 목록 버튼 이동](cms20/talkback-tab.png), [빈 제목 게시 오류와 초점](cms20/talkback-error.png)을 확인했다. [접근성 트리](cms20/labels.json)의 제목 입력란과 경고는 aria-describedby로 연결됐다. 자동 조작과 시각적 초점 관찰 범위이며 초기 시험에서는 음성을 청취하지 않았다. 아래 추가 시험에서 한국어 음성을 확인했다.

## 추가 검증 · 한국어 TalkBack 제목 오류

Android 기본 언어를 한국어(대한민국)로 설정했다. 시스템과 Chrome에서 ko-KR을 확인했다. 위 후보와 같은 환경에서 수정한 UI를 포함한 JAR의 SHA-256은 `2bef14dd904a2222d3c56d49f057fdf1cfa058e21240a8151c75ec0badce0c77`이다. 전용 가상 기기에서 로그인 후 녹화하고 기기 오디오를 추출해 음량을 보정했다.

1. 새 글을 열고 제목과 본문을 비운 채 바로 게시 버튼으로 이동해 실행했다. [수정 전](cms20/koRed.flac)에는 제목 입력란 설명과 즉시 읽는 경고가 겹쳐 “제목을 입력하세요”가 두 번 들렸다.
2. 제목 오류 문단에서 경고 역할을 제거했다. 초점 복귀, aria-invalid, aria-describedby, 오류 색상과 줄바꿈은 유지했다. [수정 후 최초 게시](cms20/koFixed.flac)와 [같은 화면에서 재시도](cms20/koRetry.flac) 모두 제목 오류 문장이 한 번 들렸다. 입력란 이름 “제목”은 오류 문장 직전에 별도로 읽는다. 최초 게시에서 본문 필수 안내도 들렸다.
3. [자동 저장](cms20/koSave.flac)에서 저장 중과 첫 저장 완료(v1)를 확인했다. 두 번째 저장은 화면에서 v2를 확인했으며 녹음은 완료 문구가 끝나기 전에 종료됐다.

수정 전 실패한 본문 편집 회귀 검사가 수정 후 통과했다. 타입 검사, 단위 시험 76건, 모바일 10건과 Android 7건도 통과했다. 기존 시험 DB에서는 기준 글이 목록에 없어 관리자 검사가 중단됐다. 초기 데이터로 분리한 working 시험에서 관리자 1440px·320px 검사 66건을 통과했다. 접근성 트리와 화면 캡처는 위 초기 시험의 기록이다.

## 재현

1. NOW_CMS_JAR, NOW_CMS_SHA256, CHROME_PATH, NODE_PATH(ui/runtime/node_modules)를 지정한다. NOW_CMS_MOBILE=browser로 `gradlew.bat --offline --max-workers=2 :now-admin-mvc-server:test --rerun --tests "*CmsInstallAcceptanceTest.mobile"`을 실행한다.
2. NOW_CMS_MOBILE=fixture로 같은 시험을 실행한다. build/accept20/device-* 아래 home을 사용해 전용 후보 서버를 127.0.0.1 포트 18220에 기동한다. ANDROID20_ACCOUNTS에는 같은 폴더의 accounts.json 경로를 지정한다. 계정 파일과 DB는 공유하지 않는다.
3. 전용 가상 기기의 Chrome을 열고 해당 기기에만 `adb reverse tcp:18220 tcp:18220`과 `adb forward tcp:19220 localabstract:chrome_devtools_remote`를 적용한다. `node tools/verification/test/android20.cjs`를 실행한다. 이 시험은 로컬 호스트 쿠키를 초기화한다. Gboard 키 입력과 TalkBack 초점 관찰은 별도로 수행한다.
