import {afterEach,expect,test,vi} from 'vitest'

afterEach(()=>{ vi.unstubAllGlobals(); vi.resetModules() })
test('REQ-044 세 공급자의 조회 파라미터, 결과, 실패 응답, 등록 해제를 대조한다',async()=>{
  vi.stubGlobal('document',{documentElement:{dataset:{}},getElementById:()=>null,querySelector:()=>null})
  vi.stubGlobal('sessionStorage',{})
  const calls: string[]=[]
  const model = {list:[{oid:'42',codeName:'인사'}],totalCount:1}
  const args = {searchParam:{size:10,page:0}}
  vi.stubGlobal('fetch',async (url:string, params:RequestInit)=>{
    calls.push(url)
    const body = JSON.parse(String(params.body))
    expect(url==='/graphql'?body.variables:body).toEqual(args)
    if(url==='/graphql') return Response.json({data:{shareCode:{result:model}}})
    return Response.json(model)
  })
  const {load,registerRestProvider,providers}=await import('../src/network/api')
  const op='listWithPageShareCode'
  const original = await load(op,args)
  expect(original.total).toBe(1)
  const rest=registerRestProvider(op,'/api/codes/query')
  expect(await load(op,args)).toEqual(original)
  expect(()=>registerRestProvider(op,'https://other.invalid')).toThrow()
  rest()
  const remove=providers.register(op,async (name,query)=>{
    expect(name).toBe(op)
    expect(query).toEqual(args)
    return model
  })
  expect(await load(op,args)).toEqual(original)
  remove()
  expect(await load(op,args)).toEqual(original)
  expect(calls).toEqual(['/graphql','/api/codes/query','/graphql'])
  providers.register(op,async()=>({list:null}))
  await expect(load(op,args)).rejects.toThrow('목록 형식')
})
