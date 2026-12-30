# #126 작업 1단계 완료 — 배포·CSP·최소 실행

- Issue [#126](https://github.com/NowOne/now-msa/issues/126), `m100`, `local/task126`. 본 단계는 제품 설계상 Stage 0 검증이다.
- `cfg.template.mappings.xml`에 기존 Gradle 의존성과 같은 Phaser `4.2.1`을 등록했다.
- `templates/ui25d/test.html`의 기존 GET 스크립트와 POST 페이지 스크립트 표식을 `content` fragment 안으로 옮겼다. `base/ui25d/pagejs/test.js`는 Phaser Canvas와 검증용 사각형을 생성한다.

## 검증

| 항목 | 결과 |
| --- | --- |
| JDK 25, `bootJar --offline` 및 WebUI `minifyJS` 제외 | 종료 코드 0, `.scratch/ui25d/126/gradle-bootjar-pagejs.txt` |
| `node --check` / `git diff --check` | 종료 코드 0 |
| 관리자 서버 `localhost:8021`, 기존 로그인 후 Chromium 152.0.7977.167 / DPR 1 | 페이지·Phaser WebJar·nowJS pagejs 각각 HTTP 200, `Phaser.VERSION === '4.2.1'` |
| 로컬 응답 `script-src 'self'; object-src 'none'` | 예기치 않은 콘솔 경고 및 오류 0. `640 × 360` Canvas, Scene 준비, 중앙 픽셀 RGBA `[78,154,117,255]` 확인 |

로컬 CSP는 실행 인자로 지정했으며 저장소의 보안 설정은 변경하지 않았다. 운영 CSP 통과는 작업지시자가 보고했으며, 운영 환경에서 직접 재현하지 않았다. 좌표·입력, DPR 2, 교차 브라우저 및 리소스 종료는 이 검증의 범위가 아니다.
