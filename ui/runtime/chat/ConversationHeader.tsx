import type { Props } from './props'

export function ConversationHeader({ home, state }: Props) {
  const { roomId } = state
  return <header><strong id="title">{home.receipts.some(r => r.roomId === roomId && r.roomType === 'GROUP')
        ? '그룹 · ' + home.rooms.find(r => r.roomId === roomId)?.members.join(', ') : state.title}</strong><small id="state" role="status">{state.status}</small></header>
}
