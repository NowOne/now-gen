type Failure = { message?: string; extensions?: { errorId?:string; correlationId?:string; exception?:unknown } }
const identifier = (id?:string) => typeof id === 'string' && /^[a-zA-Z0-9._-]{1,100}$/.test(id) ? id : ''

// 서버의 공개 메시지만 사용한다. 내부 dataMap, 스택과 원본 예외는 화면에 복사하지 않는다.
export function publicError(error: Failure, override:(key:string)=>string|undefined) {
  const code = identifier(error.extensions?.errorId)
  const id = identifier(error.extensions?.correlationId)
  const message = (code && override('error.'+code)) || (error.extensions?.exception && !id
    ? '' : error.message)
  const publicText = typeof message==='string' && message.length && !/java\.[a-z]|\n\s*at\s|password\s*[:=]|api[_-]?key\s*[:=]/i.test(message)
    ? message : '요청을 처리할 수 없습니다.'
  const trace = [code,id].filter(Boolean).join(' · ')
  return publicText + (trace ? ' [' + trace + ']' : '')
}
