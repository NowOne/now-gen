import { expect, test } from 'vitest'
import { languageFor, timeZoneFor, formatInstant, preferenceKey } from '../src/domain/preferences'

test('REQ-128 인증 전후 언어 우선순위에서 비어 있거나 미지원인 값만 건너뛴다', () => {
  const all = { selectedLang: 'en_US', userLocale: 'ko', clientLocale: 'en', companyLocale: 'ko', browserLocale: 'en-US', systemLocale: 'ko' }
  const { selectedLang, ...user } = all
  const { userLocale, ...client } = user
  const { clientLocale, ...company } = client
  const { companyLocale, ...browser } = company
  const { browserLocale, ...system } = browser
  expect([all,user,client,company,browser,system].map(c=>languageFor(c,true))).toEqual(['en','ko','en','ko','en','ko'])
  expect(languageFor({...all, selectedLang:'ko'},false)).toBe('ko')
  expect(languageFor({...user, clientLocale:'ko'},false)).toBe('en')
  expect(languageFor({...user, browserLocale:'xx'},false)).toBe('en')
  expect(languageFor({...company, browserLocale:''},false)).toBe('ko')
  expect(preferenceKey('a','co1','/adm')).not.toBe(preferenceKey('b','co1','/adm'))
  expect(preferenceKey('a','co1','/adm')).not.toBe(preferenceKey('a','co2','/adm'))
  expect(preferenceKey('a','co1','/adm')).not.toBe(preferenceKey('a','co1','/other'))
})

test('REQ-129 시간대 우선순위와 자정, 일광 절약 시간 전환에도 epoch는 변하지 않는다', () => {
  const all = { userZone:'Asia/Seoul',clientZone:'Europe/Berlin',companyZone:'America/New_York',systemZone:'UTC' }
  const { userZone, ...client } = all
  const { clientZone, ...company } = client
  const { companyZone, ...system } = company
  expect([all,client,company,system].map(timeZoneFor)).toEqual(['Asia/Seoul','Europe/Berlin','America/New_York','UTC'])
  expect(timeZoneFor({...client,userZone:'Invalid/Zone'})).toBe('Europe/Berlin')
  const utc=Date.parse('2026-01-01T17:31:29.012Z')
  expect(formatInstant(utc,'en','Asia/Seoul')).toContain('1/2/2026')
  expect(formatInstant(utc,'en','UTC')).toContain('1/1/2026')
  const start=Date.parse('2026-03-08T06:59:00Z')
  expect(formatInstant(start,'en','America/New_York')).toContain('1:59:00')
  expect(formatInstant(start+60000,'en','America/New_York')).toContain('3:00:00')
})
