import { z } from 'zod'
import type { Row } from '../contracts'

/** 서버가 공개한 형식 및 제한을 입력할 때 확인한다. 최종 판정은 ShareConfigService가 수행한다. */
export function acceptsSetting(definition: Row, candidate: string) {
  if (definition.owner !== 'ShareConfig' || definition.policy === 'FIXED') return false
  if (!candidate.trim() || candidate.length > 4000) return false
  if (definition.type === 'BOOLEAN') return ['true', 'false'].includes(candidate)
  if (definition.type === 'STRING') return true
  if (definition.type !== 'INTEGER' || !/^-?(0|[1-9][0-9]*)$/.test(candidate)) return false
  const number = Number(candidate)
  if (number < Number(definition.min ?? -2147483648) || number > Number(definition.max ?? 2147483647))
    return false
  if (definition.policy === 'MAXIMUM') return number <= Number(definition.defaultValue)
  if (definition.policy === 'MINIMUM') return number >= Number(definition.defaultValue)
  return definition.policy === 'OVERRIDE'
}

const limit = z.union([z.number(), z.string().trim().regex(/^-?\d+(\.\d+)?$/).transform(Number)])
const configSchema = z.object({
  inputUi: z.string().optional(),
  input: z.object({
    type: z.string().optional(),
    options: z.array(z.object({
      value: z.union([z.string(), z.boolean(), z.number()]).transform(String),
      title: z.string().optional(),
      i18n: z.string().optional(),
    })).optional(),
  }).nullish(),
  valid: z.object({
    digits: z.boolean().optional(),
    number: z.boolean().optional(),
    min: limit.optional(),
    max: limit.optional(),
    minlength: limit.optional(),
    maxlength: limit.optional(),
    onlySpecialCharacter: z.boolean().optional(),
  }).nullish(),
})

type ConfigControl = {
  kind: 'text' | 'textarea' | 'number' | 'digit' | 'select'
  options?: { value: string; title: string; en: string }[]
  valid?: z.infer<typeof configSchema>['valid']
  invalid?: boolean
}

// 정보에서 입력 종류·선택지·검증 조건만 가져온다. 저장된 설정값은 템플릿 기본값보다 우선한다.
export function configControl(info: unknown): ConfigControl {
  if (typeof info !== 'string' || !info.trim()) return { kind: 'textarea' }
  try {
    const { inputUi, input, valid } = configSchema.parse(JSON.parse(info))
    switch (inputUi) {
      case 'useYn':
        return { kind: 'select', valid, options: [
          { value: 'true', title: '사용', en: 'Enabled' },
          { value: 'false', title: '사용 안함', en: 'Disabled' },
        ] }
      case 'text':
      case 'number':
      case 'digit':
      case 'textarea':
        return { kind: inputUi, valid }
    }
    if ((inputUi === 'select' || input?.type === 'select') && input?.options?.length) {
      const options = input.options.map(option => ({
        value: option.value,
        title: option.title || option.value,
        en: option.title || option.value,
      }))
      return { kind: 'select', options, valid }
    }
    return { kind: 'textarea', valid }
  } catch {
    return { kind: 'textarea', invalid: true }
  }
}

export function configError(control: ConfigControl, raw: string): [string, string] | undefined {
  const { kind, options, valid } = control
  if (options && !options.some(option => option.value === raw))
    return ['목록에서 값을 선택하세요.', 'Choose a listed value.']
  if ((kind === 'digit' || valid?.digits) && !/^\d+$/.test(raw))
    return ['숫자만 입력하세요.', 'Enter digits only.']
  if (kind === 'number' || valid?.number || valid?.min != null || valid?.max != null) {
    if (!/^-?(?:\d+\.?\d*|\.\d+)$/.test(raw) || !Number.isFinite(Number(raw)))
      return ['숫자를 입력하세요.', 'Enter a number.']
    if (valid?.min != null && Number(raw) < valid.min)
      return [valid.min + ' 이상으로 입력하세요.', 'Minimum: ' + valid.min]
    if (valid?.max != null && Number(raw) > valid.max)
      return [valid.max + ' 이하로 입력하세요.', 'Maximum: ' + valid.max]
  }
  if (valid?.minlength != null && raw.length < valid.minlength)
    return [valid.minlength + '자 이상 입력하세요.', 'Minimum length: ' + valid.minlength]
  if (valid?.maxlength != null && raw.length > valid.maxlength)
    return [valid.maxlength + '자 이내로 입력하세요.', 'Maximum length: ' + valid.maxlength]
  if (valid?.onlySpecialCharacter && !/^[!-/:-@[-`{-~]+$/.test(raw))
    return ['특수문자만 입력하세요.', 'Enter special characters only.']
}
