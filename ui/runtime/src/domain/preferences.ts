type Locales = {
  selectedLang?: string
  userLocale?: string
  clientLocale?: string
  companyLocale?: string
  browserLocale?: string
  systemLocale?: string
}

export function languageFor(data: Locales, signedIn: boolean) {
  const { selectedLang, userLocale, clientLocale, companyLocale, browserLocale, systemLocale } = data
  const candidates = signedIn
    ? [selectedLang, userLocale, clientLocale, companyLocale, browserLocale, systemLocale]
    : [selectedLang, browserLocale, clientLocale, systemLocale]
  for (const locale of candidates) {
    const code = locale?.trim().toLowerCase().split(/[-_]/)[0]
    if (code === 'en' || code === 'ko') return code
  }
  return 'ko'
}

type Zones = { userZone?: string; clientZone?: string; companyZone?: string; systemZone?: string }

export function timeZoneFor({ userZone, clientZone, companyZone, systemZone }: Zones) {
  for (const zone of [userZone, clientZone, companyZone, systemZone]) {
    if (!zone) continue
    try {
      return new Intl.DateTimeFormat('en', { timeZone: zone }).resolvedOptions().timeZone
    } catch {
      // 지원하지 않는 설정 한 건이 다른 화면이나 하위 우선순위 적용을 막지 않게 한다.
    }
  }
  return Intl.DateTimeFormat().resolvedOptions().timeZone
}

const formats = new Map<string, Intl.DateTimeFormat>()
export function formatInstant(epoch: number, language: string, timeZone: string) {
  const key = language + ':' + timeZone
  let format = formats.get(key)
  if (!format) {
    format = new Intl.DateTimeFormat(language, {
      timeZone, year: 'numeric', month: 'numeric', day: 'numeric',
      hour: 'numeric', minute: '2-digit', second: '2-digit',
    })
    formats.set(key, format)
  }
  return format.format(epoch)
}

// 사용자·회사·Client마다 같은 브라우저 탭에서도 설정을 분리한다.
export function preferenceKey(owner: string, company: string, client: string) {
  return 'now.preferences.' + JSON.stringify([owner, company, client])
}

export const regions = ['ko-KR', 'en-US', 'en-GB', 'de-DE', 'fr-FR', 'ja-JP'] as const
export type Preferences = { region?: string; theme?: 'light' | 'dark'; selectedLang?: string; userZone?: string }
export function readPreferences(key: string): Preferences {
  try {
    const saved = JSON.parse(sessionStorage[key] ?? '{}')
    return {
      region: regions.includes(saved.region) ? saved.region : '',
      theme: saved.theme === 'dark' || saved.theme === 'light' ? saved.theme : undefined,
      selectedLang: saved.selectedLang === 'ko' || saved.selectedLang === 'en' ? saved.selectedLang : '',
      userZone: typeof saved.userZone === 'string' ? saved.userZone : '',
    }
  } catch {
    return {}
  }
}

export function formatCount(raw: string, locale: string) {
  return /^-?\d+$/.test(raw) ? new Intl.NumberFormat(locale).format(BigInt(raw)) : raw
}
