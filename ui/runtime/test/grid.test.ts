import { expect, test } from 'vitest'
import { gridEngine } from '../src/domain/grid'

test('화면, 솔루션, 유형, 플랫폼 순으로 그리드 엔진을 정한다', () => {
  const options = { screens: { 'hr-user': 'tabulator' }, solution: 'datatables', types: { Grid: 'tabulator' } }
  expect(gridEngine('hr-user', 'Grid', options)).toBe('tabulator')
  expect(gridEngine('hr-dept', 'Grid', options)).toBe('datatables')
  expect(gridEngine('hr-dept', 'Grid', { types: options.types })).toBe('tabulator')
  expect(gridEngine('hr-dept', 'Grid', {})).toBe('datatables')
  expect(gridEngine('hr-dept', 'InputGrid', {})).toBe('tabulator')
  expect(gridEngine('hr-dept', 'Grid', { solution: 'bad' })).toBe('datatables')
})
