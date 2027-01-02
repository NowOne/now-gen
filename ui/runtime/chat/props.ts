import type { Home } from './api'
import type { ChatSession } from './session'

export type Props = { session: ChatSession; home: Home; state: ReturnType<ChatSession['snapshot']> }
