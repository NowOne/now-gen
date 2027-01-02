import { expect, test } from 'vitest'
import { FormatterCatalog } from '../src/domain/formatters'
import { formatCount } from '../src/domain/preferences'

test('REQ-130 언어, 회사, Client, 사용자, 화면, 필드 순으로 표시 옵션을 덮어쓴다', () => {
  const company = JSON.stringify({defaults:{currency:'KRW'}, languages:{de:{locale:'de-DE'}}})
  const client = JSON.stringify({defaults:{currency:'JPY'}, screens:{bill:{currency:'GBP'}},
    fields:{'Bill.amount':{kind:'currency',currency:'EUR',digits:2},'Bill.memo':{kind:'custom',pattern:'[{value}]'}}})
  const raw = Object.freeze({amount:'123456789012345678901234567890.12500000',memo:'{value}'})
  const catalog = new FormatterCatalog('de','en-US','UTC',company,client,{currency:'USD'})
  expect(catalog.display(raw.amount,'bill','Bill.amount','number')).toBe('123.456.789.012.345.678.901.234.567.890,12 €')
  expect(catalog.display(raw.memo,'bill','Bill.memo','text')).toBe('[{value}]')
  expect(catalog.display('25','bill','Bill.tax','currency')).toContain('£')
  expect(catalog.display('25','other','Bill.tax','currency')).toContain('$')
  expect(new FormatterCatalog('ko','en-US','UTC',company,client,{}).display('25','other','Bill.tax','currency')).toContain('¥')
  expect(new FormatterCatalog('ko','en-US','UTC',company,'',{}).display('25','other','Bill.tax','currency')).toContain('₩')
  expect(raw.amount).toBe('123456789012345678901234567890.12500000')
  expect(formatCount('123456789012345678901','en-US')).toBe('123,456,789,012,345,678,901')
})

test('REQ-130 시간대 경계와 손상된 설정은 기존 값과 다른 필드에 영향을 주지 않는다',()=>{
  const raw = String(Date.UTC(2026,0,1,17))
  const catalog = new FormatterCatalog('en','en-US','UTC','{}',JSON.stringify({fields:{
    'Bill.time':{timeZone:'Asia/Seoul'},'Bill.cost':{kind:'currency',currency:'invalid'}
  }}),{})
  expect(catalog.display(raw,'bill','Bill.time','date')).toContain('1/2/2026')
  expect(catalog.display(raw,'bill','Bill.other','date')).toContain('1/1/2026')
  expect(catalog.display('1234','bill','Bill.cost','number')).toBe('1,234')
  expect(catalog.display('1234','bill','Bill.id','text')).toBe('1234')
})
