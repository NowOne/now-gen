import { z } from 'zod'
import type { Field, Row } from '../contracts'
import { secretName } from './recovery'

const name = z.string().regex(/^[A-Za-z][A-Za-z0-9_]{0,99}$/)
const condition = z.strictObject({field:name, equals:z.string(), not:z.boolean().optional()})
const rule = z.strictObject({
  visible:condition.optional(), enabled:condition.optional(), required:condition.optional(),
  calculate:z.strictObject({
    op:z.enum(['concat','sum']), from:z.array(name).min(1).max(20), separator:z.string().max(80).optional(),
  }).optional(),
})
export const formRules = z.record(name,rule)
type Rule = z.infer<typeof rule> & {hiddenValue?:string; resetOn?:string}
type State = {visible:boolean;enabled:boolean;required:boolean;computed:boolean;resetOn?:string}

// 고정값과 유형 전환 초기화는 업무 선언에서만 허용한다.
const subject = {visible:{field:'subjectType',equals:'ATTR',not:true},hiddenValue:'ATTR',resetOn:'subjectType'}
const builtins: Record<string,Record<string,Rule>> = {
  AmPermSubject:{subjectOid:subject,subjectName:subject},
  AmPermSubjectCond:{condOid:{resetOn:'condType'},condName:{resetOn:'condType'}},
}

export function hasRules(entity:string) {
  return Object.hasOwn(builtins,entity)
}

function calculate(spec: NonNullable<Rule['calculate']>, values: Row) {
  const parts = spec.from.map(key => String(values[key] ?? ''))
  if (spec.op === 'concat') {
    const result = parts.join(spec.separator ?? '')
    return result.length <= 10000 ? result : ''
  }
  if (parts.some(v => !/^\d+$/.test(v) || !Number.isSafeInteger(Number(v)))) return ''
  const result = parts.reduce((sum, value) => sum + Number(value), 0)
  return Number.isSafeInteger(result) ? String(result) : ''
}

export function compileRules(entity:string, fields:Field[], raw:unknown = {}) {
  const standard = builtins[entity] ?? {}
  const rules: Record<string,Rule> = {...formRules.parse(raw), ...standard}
  const allowed = new Map(fields.filter(f => f.type && f.type !== 'Hidden' && !secretName.test(f.name)).map(f => [f.name,f]))
  const visiting = new Set<string>()
  const order = new Set<string>()
  function visit(key:string) {
    const field = allowed.get(key)
    if (!field) throw Error('허용하지 않은 폼 항목입니다.')
    if (visiting.has(key)) throw Error('계산 의존성이 순환합니다.')
    if (!Object.hasOwn(rules,key) || order.has(key)) return
    const spec = rules[key]
    if (!Object.hasOwn(standard,key) && (field.readonly || spec.calculate && field.type !== 'InputText'))
      throw Error('수정할 수 없는 폼 항목입니다.')
    visiting.add(key)
    for (const test of [spec.visible,spec.enabled,spec.required]) if (test) visit(test.field)
    for (const dep of spec.calculate?.from ?? []) visit(dep)
    visiting.delete(key)
    order.add(key)
  }
  for (const key of Object.keys(rules)) visit(key)
  return (input:Row, original:Row) => {
    const values = {...input}
    const states:Record<string,State> = Object.create(null)
    const matches = (test: z.infer<typeof condition>) =>
      (String(values[test.field] ?? '') === test.equals) !== Boolean(test.not)
    for (const key of order) {
      const spec = rules[key]
      const visible = !spec.visible || matches(spec.visible)
      const enabled = visible && (!spec.enabled || matches(spec.enabled))
      const required = enabled && Boolean(allowed.get(key)?.required || spec.required && matches(spec.required))
      if (!enabled) values[key] = !visible && spec.hiddenValue !== undefined ? spec.hiddenValue : original[key]
      else if (spec.calculate) values[key] = calculate(spec.calculate, values)
      states[key] = {visible,enabled,required,computed:!!spec.calculate,resetOn:spec.resetOn}
    }
    return {values,states}
  }
}
