
## opencode command 사용법 
- .opencode/commands/evaluate.md 설치

1. 신규 평가 시작

```text
/evaluate new 01 all
```

2. 공통 기반 평가

```text
/evaluate 2026-12-01 02 all
/evaluate 2026-12-01 04 shared
/evaluate 2026-12-01 05 shared
/evaluate 2026-12-01 06 shared
```

3. now-cms 평가

```text
/evaluate 2026-12-01 03 now-cms
/evaluate 2026-12-01 04 now-cms
/evaluate 2026-12-01 05 now-cms
/evaluate 2026-12-01 06 now-cms
```

4. now-hr 평가

```text
/evaluate 2026-12-01 03 now-hr
/evaluate 2026-12-01 04 now-hr
/evaluate 2026-12-01 05 now-hr
/evaluate 2026-12-01 06 now-hr
```

5. 종합 평가

```text
/evaluate 2026-12-01 07 now-cms
```


6. 최종 아키텍처

```text
/evaluate 2026-12-01 03 now-cms
                  │
                  ▼
       .opencode/commands/evaluate.md
                  │
                  ▼
         평가 인자 및 범위 해석
                  │
          ┌───────┼──────────┐
          ▼       ▼          ▼
       README   공통 규칙   Stage 문서
          │       │          │
          └───────┼──────────┘
                  ▼
           기존 보고서 확인
                  │
                  ▼
              실제 평가
                  │
                  ▼
           보고서 저장 및 종료
```


7. 개별 프로젝트 검사 

```text
/project-eval now-cm/now-cm-cmm
```

8. 하위 프로젝트 일괄 평가

```text
/project-eval now-hr --all
```

[일괄 평가 절차](../../../.agents/skills/project-eval/SKILL.md#all-projects)에 따라 등록된 하위 프로젝트마다 평가서를 작성하고 종합표에 연결한다. `/project-eval now-hr`는 지정 경로를 한 단위로 평가한다.

