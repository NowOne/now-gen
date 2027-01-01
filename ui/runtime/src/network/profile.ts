import { admin, request } from './api'

export type Profile = {
  editable: string[]
  required: string[]
  verification: boolean
  aliasApproval?: boolean
  userName: string
  userAlias?: string
  userPicture?: string
  userLocale?: string
  userEmail?: string
  handPhone?: string
}

const endpoint = admin + '/api/profile'
export function readProfile(signal: AbortSignal): Promise<Profile> {
  return request(endpoint, { cache: 'no-store', signal })
}
export function updateProfile(changes: Record<string, string>) {
  return request(endpoint, { method: 'PUT', body: JSON.stringify(changes) })
}
export function requestAlias(alias: string) {
  const key = Array.from(crypto.getRandomValues(new Uint32Array(4))).join('-')
  return request(admin + '/api/hr/profile/alias-approvals', {
    method: 'POST',
    body: JSON.stringify({ alias, key }),
  })
}
export function contact(action: 'start' | 'cancel' | 'confirm', input?: Record<string, string>) {
  return request(endpoint + '/contact/' + action, { method: 'POST', body: JSON.stringify(input) })
}
