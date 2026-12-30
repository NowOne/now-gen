import { expect, test } from 'vitest'
import { operations } from '../src/contracts'
import { acceptsSetting } from '../src/domain/settings'

const definition = {
  key: 'ssx.share.history.page-size',
  owner: 'ShareConfig',
  type: 'INTEGER',
  defaultValue: '50',
  policy: 'MAXIMUM',
  min: 1,
  max: 500,
}

test('설정 편집은 모듈의 형식과 상위 보안 기준을 적용한다', () => {
  for (const value of ['0', '51', '20.5', '2x', '2e1', '01', 'bad'])
    expect(acceptsSetting(definition, value)).toBe(false)
  expect(acceptsSetting(definition, '50')).toBe(true)
  expect(acceptsSetting({ ...definition, policy: 'MINIMUM' }, '49')).toBe(false)
  expect(acceptsSetting({ ...definition, owner: 'STARTUP' }, '50')).toBe(false)
  expect(acceptsSetting({ ...definition, policy: 'FIXED' }, '50')).toBe(false)
  expect(acceptsSetting({ ...definition, type: 'BOOLEAN', policy: 'OVERRIDE' }, 'true')).toBe(true)
  expect(acceptsSetting({ ...definition, type: 'BOOLEAN', policy: 'OVERRIDE' }, '1')).toBe(false)
})

test('편집 화면에서 소유자·출처와 기본값 및 제한을 함께 조회한다', () => {
  expect(operations.listShareSettings).toContain('list: definitions')
  for (const field of ['key', 'value', 'owner', 'source', 'type', 'defaultValue', 'min', 'max', 'policy'])
    expect(operations.listShareSettings).toContain(field)
})

import { readFileSync } from 'node:fs'
import { fields } from '../src/contracts'
import { verifySettings } from '../tools/settings'

test('설정 원본의 타입·범위가 편집기에 적용되고 구조·표현 충돌을 찾는다', () => {
  const dbml = readFileSync('../../database/dbml/share.dbml', 'utf8')
  const metadata = JSON.parse(readFileSync('../../components/reference/application/src/main/resources/META-INF/now/config.json', 'utf8'))
  const config = fields.ShareConfig
  const page = metadata.find((r: {key: string}) => r.key === 'ssx.default.grid.page-size')
  verifySettings(dbml, metadata, config)
  expect(acceptsSetting(page, String(page.min))).toBe(true)
  expect(acceptsSetting(page, String(page.max + 1))).toBe(false)
  expect(() => verifySettings(dbml, [page, page], config)).toThrow(/중복/)
  expect(() => verifySettings(dbml, [{ ...page, min: page.max + 1 }], config)).toThrow(/범위/)
  expect(() => verifySettings(dbml, [page], config.map(f => f.name === 'configValue' ? { ...f, max: 1 } : f))).toThrow(/configValue/)
  expect(() => verifySettings(dbml.replace('config_id VARCHAR(50)', 'config_id VARCHAR(5)'), [page], config)).toThrow(/설정 키/)
})

import { configControl, configError } from '../src/domain/settings'

test('환경 설정은 inputUi와 valid만 해석하고 지원하지 않는 정보는 원래 입력란으로 돌린다', () => {
  for (const raw of ['', ' ', '{"inputUi":"textarea"}', '{"inputUi":"unsupported"}', null])
    expect(configControl(raw).kind).toBe('textarea')
  expect(configControl('{')).toMatchObject({kind:'textarea', invalid:true})
  expect(configControl('{"inputUi":"text"}').kind).toBe('text')
  expect(configControl('{"inputUi":"useYn"}').options?.map(o=>o.value)).toEqual(['true','false'])
  const select = configControl(JSON.stringify({inputUi:'select',input:{options:[{value:'a',title:'가'},{value:'b',selected:true}]}}))
  expect(select.options?.map(o=>o.value)).toEqual(['a','b'])
  expect(configError(select,'x')).toBeTruthy()
  expect(configError(select,'a')).toBeUndefined()
})

test('관리자 설정의 숫자 범위와 텍스트 검증을 입력 형식별로 적용한다', () => {
  const days = configControl('{"inputUi":"number","valid":{"min":1,"max":365,"digits":true}}')
  for (const raw of ['1','365']) expect(configError(days,raw)).toBeUndefined()
  for (const raw of ['0','366','3.5','1e2','abc']) expect(configError(days,raw)).toBeTruthy()
  const count = configControl('{"inputUi":"digit","valid":{"max":3}}')
  expect(configError(count,'4')).toBeTruthy()
  expect(configError(count,'3')).toBeUndefined()
  expect(configError(count,'-1')).toBeTruthy()
  const text = configControl('{"inputUi":"text","valid":{"minlength":2,"maxlength":4,"onlySpecialCharacter":true}}')
  expect(configError(text,'!?')).toBeUndefined()
  for (const raw of ['!', '!!!!?', 'a!', '한글']) expect(configError(text,raw)).toBeTruthy()
})
