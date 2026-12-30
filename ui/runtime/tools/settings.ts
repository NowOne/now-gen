import type { Field, Row } from '../src/contracts'
import { acceptsSetting } from '../src/domain/settings'

/** 서버가 공개한 설정 정의가 실제 DB 열과 편집 필드 안에 들어가는지 검사한다. */
export function verifySettings(dbml: string, metadata: Row[], fields: Field[]) {
  const table = /Table\s+now_share_config\s*\{([\s\S]*?)\n\}/i.exec(dbml)?.[1] ?? ''
  function capacity(name: string) {
    const column = name.replace(/[A-Z]/g, c => '_' + c.toLowerCase())
    const match = new RegExp('^\\s*' + column + '\\s+VARCHAR\\((\\d+)\\)\\s*\\[([^,\\]]+)', 'im').exec(table)
    const field = fields.find(item => item.name === name)
    if (!match || !field?.view || !['InputText','Textarea'].includes(field.type ?? '') ||
        Boolean(field.required) !== /not null/i.test(match[2]) ||
        (field.max != null && field.max !== Number(match[1]))) throw Error('설정 필드 충돌 ' + name)
    return Number(match[1])
  }
  const keyLimit = capacity('configId')
  const valueLimit = capacity('configValue')
  const keys = new Set<string>()
  for (const item of metadata) {
    const key = String(item.key)
    if (keys.has(key)) throw Error('중복 설정 키 ' + key)
    if (key.length > keyLimit) throw Error('설정 키 길이 초과 ' + key)
    keys.add(key)
    const value = String(item.defaultValue)
    if (value.length > valueLimit || (item.owner === 'ShareConfig' && item.policy !== 'FIXED' &&
        !acceptsSetting(item, value))) throw Error('설정 기본값 또는 범위 오류 ' + key)
  }
}
