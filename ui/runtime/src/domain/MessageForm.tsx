import { useState } from 'react'
import { useMutation } from '@tanstack/react-query'
import { language, t } from '../network/api'
import { changeMessage, companyMessage, messageKeys } from '../network/messages'
import { Button, ErrorText } from '../ui'

export function MessageForm() {
  const keys = messageKeys()
  const [key, select] = useState(keys[0])
  const [text, edit] = useState(companyMessage(key))
  const save = useMutation({
    mutationFn: (value: string) => changeMessage(key, value),
    onSuccess: () => location.reload(),
  })
  return (
    <details className="mt-4">
      <summary>{t('회사 문구 관리', 'Company terminology')} ({language})</summary>
      <form className="grid gap-3 mt-3" onSubmit={event => {
        event.preventDefault()
        save.mutate(text)
      }}>
        <label>{t('메시지 키', 'Message key')}
          <select value={key} disabled={save.isPending} onChange={event => {
            select(event.target.value)
            edit(companyMessage(event.target.value))
          }}>
            {keys.map(name => <option key={name} value={name}>{name}</option>)}
          </select>
        </label>
        <label>{t('회사 문구', 'Company text')}
          <input required maxLength={500} value={text} disabled={save.isPending}
            onChange={event => edit(event.target.value)} />
        </label>
        <ErrorText error={save.error} />
        <footer className="flex flex-wrap justify-end gap-2">
          <Button disabled={save.isPending} onClick={() => save.mutate('')}>{t('원문 복원', 'Restore original')}</Button>
          <Button type="submit" disabled={save.isPending} variant="default">{t('문구 저장', 'Save text')}</Button>
        </footer>
      </form>
    </details>
  )
}
