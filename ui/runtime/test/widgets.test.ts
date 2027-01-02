import { expect, test } from 'vitest'
import { WidgetCatalog, widgetKey, saveWidgets, type WidgetTemplate } from '../src/domain/widgetCatalog'

const scope={user:'a',company:'one',client:'pc'}
const counter:WidgetTemplate={id:'counter',title:'직원 수',component:'A2ViewUI',dataSource:'users',action:'open',formatter:'number'}
const grants=new Set(['users'])
test('Studio는 네 참조가 등록된 템플릿만 조립하고 회사·사용자·Client별로 분리한다',()=>{
  const catalog=new WidgetCatalog([counter])
  expect(catalog.resolve(['counter'],grants)).toEqual([counter])
  for(const key of ['component','dataSource','action','formatter'])
    expect(()=>new WidgetCatalog([{...counter,[key]:'unknown'}])).toThrow()
  expect(()=>new WidgetCatalog([counter,counter])).toThrow()
  expect(()=>new WidgetCatalog([{...counter,url:'/external'}])).toThrow()
  for(const key of ['company','user','client'])
    expect(widgetKey(scope)).not.toBe(widgetKey({...scope,[key]:'other'}))
})
test('권한 회수, 회사 변경, 위조한 참조와 중복은 기존 설정을 보존한다',()=>{
  const catalog=new WidgetCatalog([counter])
  const store=new Map<string,string>()
  const save=(ids:unknown,allowed=grants,current=scope)=>saveWidgets(catalog,scope,current,ids,allowed,store)
  save(['counter'])
  expect(()=>save(['counter'],new Set())).toThrow()
  expect(()=>save([],grants,{...scope,company:'two'})).toThrow()
  expect(()=>save(['counter','counter'])).toThrow()
  expect(()=>save(['forged'])).toThrow()
  expect(store.get(widgetKey(scope))).toBe('["counter"]')
})
