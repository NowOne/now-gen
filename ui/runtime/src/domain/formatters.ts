import { z } from 'zod'
import { formatCount, formatInstant, type Preferences } from './preferences'

const options = z.strictObject({
  locale: z.string().max(40).optional(),
  timeZone: z.string().max(80).optional(),
  currency: z.string().regex(/^[A-Z]{3}$/).optional(),
  digits: z.number().int().min(0).max(38).optional(),
})
const field = options.extend({
  kind: z.enum(['number','currency','date','custom']).optional(),
  pattern: z.string().max(100).refine(s => s.split('{value}').length === 2).optional(),
})
type Options = z.infer<typeof field>
type Kind = NonNullable<Options['kind']> | 'text'

function layer(json: string, language: string) {
  let data
  try { data = JSON.parse(json || '{}') } catch { data = {} }
  const parse = (value: unknown) => options.safeParse(value).data ?? {}
  const screens = new Map(Object.entries(data?.screens ?? {}).map(([k,v]) => [k, parse(v)]))
  const fields = new Map(Object.entries(data?.fields ?? {}).map(([k,v]) => [k, field.safeParse(v).data ?? {}]))
  return { defaults: { ...parse(data?.languages?.[language]), ...parse(data?.defaults) }, screens, fields }
}

// 표시 전용. 서버가 현재 사용자에게 전달한 범위만 읽고 행이나 입력 모델을 수정하지 않는다.
export class FormatterCatalog {
  private readonly layers
  private readonly base: Options
  private readonly numbers = new Map<string,Intl.NumberFormat>()
  constructor(language: string, locale: string, zone: string, company: string, client: string, user: Preferences) {
    this.layers = [layer(company,language), layer(client,language)]
    this.base = {locale, timeZone:zone, ...this.layers[0].defaults, ...this.layers[1].defaults}
    if (user.region) this.base.locale = user.region
    if (user.userZone) this.base.timeZone = user.userZone
    if (user.currency) this.base.currency = user.currency
  }

  display(raw: string, route: string, key: string, fallback: Kind) {
    if (!raw) return raw
    const [company,client] = this.layers
    const {kind, locale, timeZone, currency, digits, pattern}: Options = {
      ...this.base, ...company.screens.get(route), ...client.screens.get(route),
      ...company.fields.get(key), ...client.fields.get(key),
    }
    try {
      const selected = kind ?? fallback
      switch (selected) {
        case 'text': return raw
        case 'custom': return pattern?.replace('{value}', () => raw) ?? raw
        case 'date': return /^-?\d+$/.test(raw) ? formatInstant(Number(raw), locale!, timeZone!) : raw
        case 'number':
        case 'currency': {
          if (!/^-?\d+(?:\.\d+)?$/.test(raw)) return raw
          if (selected === 'number' && digits == null && !raw.includes('.')) return formatCount(raw, locale!)
          if (selected === 'currency' && !currency) return raw
          const id = JSON.stringify([locale,selected,currency,digits])
          let formatter = this.numbers.get(id)
          if (!formatter) {
            formatter = new Intl.NumberFormat(locale, {
              style: selected === 'currency' ? 'currency' : 'decimal', currency,
              minimumFractionDigits: digits,
              maximumFractionDigits: digits ?? (selected === 'number' ? 38 : undefined),
              roundingMode: 'halfEven',
            })
            this.numbers.set(id, formatter)
          }
          // Number로 변환하면 큰 정밀 소수의 끝자리가 손실된다.
          return formatter.format(raw as Intl.StringNumericLiteral)
        }
      }
    } catch { return raw }
  }
}
