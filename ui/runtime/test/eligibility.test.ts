import { expect, it } from 'vitest'
import { eligibility } from '../src/domain/eligibility'

it('제외와 권한 회수를 구분하고 최종 유효 목록이 달라지면 확인을 다시 받는다',()=>{
  const ids=['a','b','c','d']
  const reason=(id:string)=>id==='b'?'denied':undefined
  const excluded=new Set(['c'])
  const evaluate=(policy:Parameters<typeof eligibility>[3]='confirm',confirmed?:string[])=>
    eligibility(ids,excluded,reason,policy,confirmed)
  expect(evaluate().ready).toEqual([])
  expect(evaluate().valid).toEqual(['a','d'])
  expect(evaluate().rejected).toEqual([{id:'b',reason:'denied'}])
  expect(evaluate().excluded).toEqual(['c'])
  expect(evaluate('all').ready).toEqual([])
  expect(evaluate('valid').ready).toEqual(['a','d'])
  expect(evaluate('confirm',['a','b','d']).ready).toEqual([])
  expect(evaluate('confirm',['a','d']).ready).toEqual(['a','d'])
  expect(evaluate(id=>id==='d'?undefined:'filtered').ready).toEqual(['d'])
  expect(evaluate(()=>undefined).ready).toEqual(['a','d'])
})
