import { expect, test } from 'vitest'
import { prepare, interpret, modelTask, infer } from '../tools/ai.mjs'
import screens from '../src/data/screens.json' with { type: 'json' }
const prompt =
  'hr-dept-user 기반 신규 화면 "부서별 검토"를 dept-review 경로에 만들고 세로 배치로 20건씩 표시해. 표시 열은 이름, 직무 아이디, 상태. 검색 조건은 이름, 상태.'
const request = prepare(screens, prompt)
const response = { source: 'hr-dept-user', pageSize: 20, direction: 'Column' }
test('복합 화면에서 원본의 업무 식별자, 소속 연결과 대화상자를 유지한다', () => {
  const next = interpret(request, response)
  const original = screens.find((s) => s.route === response.source)
  expect(next).toMatchObject({
    origin: original.route,
    route: 'dept-review',
    title: '부서별 검토',
    direction: 'Column',
    columns: ['userName', 'jobOid', 'itemStatus'],
    search: ['userName', 'itemStatus'],
    widgets: original.widgets,
    dialogs: original.dialogs,
  })
})
test('순서가 뒤바뀐 배치, 미등록 필드, 화면 충돌을 거부한다', () => {
  expect(() => interpret(request, { ...response, direction: 'Row' })).toThrow()
  expect(() => interpret(prepare(screens, prompt.replace('직무 아이디', '비밀번호')), response)).toThrow()
  expect(() => prepare(screens, prompt.replace('dept-review', 'hr-user'))).toThrow()
})

test('확정된 경로는 재생성하지 않고 모호한 경로는 모델이 선택한다', () => {
  const single = modelTask(request)
  expect(single.schema.properties).not.toHaveProperty('source')
  expect(single.decode({ pageSize: 20, direction: 'Column' })).toEqual(response)
  expect(() => interpret(request, single.decode({ pageSize: 30, direction: 'Column' }))).toThrow()
  const numbers = modelTask(prepare(screens, '사용자(hr-user) 50명씩'))
  expect(numbers.schema.properties).toEqual({ pageSize: { type: 'integer' } })
  expect(numbers.decode({ pageSize: 50 })).toEqual({ source: 'hr-user', pageSize: 50 })
  const choice = modelTask(prepare(screens, 'hr-user와 hr-dept-user 중 부서 사용자 20명씩'))
  expect(choice.schema.properties.source.enum).toEqual(expect.arrayContaining(['hr-user', 'hr-dept-user']))
  const selected = { source: 'hr-dept-user', pageSize: 20 }
  expect(choice.decode(selected)).toEqual(selected)
})

test('상주 모델에서 각 요청이 쓴 토큰만 기록한다', async () => {
  let total = 100
  const tokenMeter = {
    getState: () => total,
    diff: (start) => ({ usedInputTokens: total - start, usedOutputTokens: 4 }),
  }
  const model = {
    tokenMeter,
    async run() {
      total += 17
      return { source: 'hr-user', pageSize: 30 }
    },
  }
  const result = await infer(screens, ['hr-user 30명', 'hr-user 30명'], model)
  for (const edit of result) expect(edit.tokens).toEqual({ usedInputTokens: 17, usedOutputTokens: 4 })
})

test('사전으로 확정한 열은 모델 입력에서 빼되 행 수와 배치는 원래 요청에 대조한다', () => {
  const task = modelTask(request)
  expect(task.prompt).not.toContain('직무 아이디')
  expect(task.prompt).toContain('20건')
  expect(task.prompt).toContain('세로 배치')
  const withNumber = prepare(screens, 'hr-user 2026년 목록을 30명씩 표시해.')
  expect(() => interpret(withNumber, { source: 'hr-user', pageSize: 2026 })).toThrow()
  const several = prepare(screens, 'hr-user 5개 부서에서 30명씩 표시해.')
  expect(() => interpret(several, { source: 'hr-user', pageSize: 5 })).toThrow()
})

test('묶음 뒤쪽의 잘못된 열도 추론 전에 거절한다', async () => {
  let calls = 0
  const model = {
    async run() {
      calls++
      return { source: 'hr-user', pageSize: 30 }
    },
  }
  await expect(infer(screens, ['hr-user 30명', 'hr-user 30명. 표시 열은 비밀번호.'], model)).rejects.toThrow()
  expect(calls).toBe(0)
})
