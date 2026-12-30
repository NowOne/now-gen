// 관리자 서버에서 제공한 공개키와 요청마다 새로 만든 키만 사용한다.
const bytes = (s: string) => Uint8Array.from(atob(s.replaceAll(' ', '+')), (c) => c.charCodeAt(0))
function base64(data: ArrayBuffer | Uint8Array) {
  const array = new Uint8Array(data)
  let text = ''
  for (let i = 0; i < array.length; i += 16384) text += String.fromCharCode(...array.slice(i, i + 16384))
  return btoa(text)
}
export async function envelope(publicKey: string) {
  const rsa = await crypto.subtle.importKey(
    'spki',
    bytes(publicKey),
    { name: 'RSA-OAEP', hash: 'SHA-256' },
    false,
    ['encrypt'],
  )
  const key = await crypto.subtle.generateKey({ name: 'AES-GCM', length: 256 }, true, ['encrypt', 'decrypt'])
  const wrap = await crypto.subtle.encrypt('RSA-OAEP', rsa, await crypto.subtle.exportKey('raw', key))
  async function seal(text: string) {
    const iv = crypto.getRandomValues(new Uint8Array(12))
    const ciphertext = await crypto.subtle.encrypt(
      { name: 'AES-GCM', iv },
      key,
      new TextEncoder().encode(text),
    )
    return base64(ciphertext) + ':' + base64(iv)
  }
  return {
    seal,
    encsymka: base64(wrap) + ':' + (await seal(String(Date.now()))),
    async open(value: string) {
      const [data, iv] = value.split(':')
      return new TextDecoder().decode(
        await crypto.subtle.decrypt({ name: 'AES-GCM', iv: bytes(iv) }, key, bytes(data)),
      )
    },
  }
}
