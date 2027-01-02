import { commandsFor,type Choice } from './domain/palette'
import { currentScope } from './domain/recovery'
import { Dashboard } from './domain/Dashboard'
import { Favorites } from './domain/Favorites'
import { Keyboard } from 'lucide-react'
import { ShortcutHelp } from './domain/ShortcutHelp'
import { combine, defaults, loadKeys, dispatchKey, displayKey } from './domain/shortcuts'
import { NavigationCatalog } from './domain/catalog'
import { displayLayer } from './domain/views'
import { memory } from './domain/recovery'
import { confirmLogin } from './network/relogin'
import { loadMessages } from './network/messages'
import { NoticeInbox } from './domain/NoticeInbox'
import { PreferenceDialog } from './domain/PreferenceDialog'
import { lockEdits, unlockEdits, mayLeave } from './domain/lifecycle'
import { extendSession, invalidateSession, watchSession, verifyOnReturn, type ClientDisplay } from './network/session'
import { createRoot } from 'react-dom/client'
import { useState, useEffect, useCallback, useRef, type ReactNode } from 'react'
import { QueryClientProvider, QueryClient } from '@tanstack/react-query'
import {
  Blocks,
  ChevronRight,
  Moon,
  Sun,
  Search,
  LogOut,
  Languages,
  PanelLeft,
  LayoutGrid,
  UsersRound,
  ShieldCheck,
  FolderOpen,
  Settings,
  FileText,
  Building2,
  KeyRound,
  LockKeyhole,
} from 'lucide-react'
import { screens, buildMessages, type Row, type Screen } from './contracts'
import { Suspense } from 'react'
import { SavedWorkspace } from './domain/Saved'
import { Panel } from './Panel'
import { ApprovalSettings } from './domain/ApprovalSettings'
import { ApprovalInbox } from './domain/ApprovalInbox'
import { FileCheck2 } from 'lucide-react'
import { admin, base, request, t, ko, preferences, preferenceId } from './network/api'
import { Button, Modal } from './ui'
import './styles/nowjs.css'
const client = new QueryClient({
  defaultOptions: { queries: { retry: false, refetchOnWindowFocus: false, gcTime: 0 } },
})
const mount = document.querySelector<HTMLElement>('.now-a2ui')
const root = mount ?? document.getElementById('app')!
const server = document.getElementById('server-val-id')?.dataset
const local = !mount
const href = (s: Screen) =>
  local ? '?screen=' + s.route : admin + (s.route === 'index' ? '' : '/' + s.route)
// 서버의 권한 메뉴는 앱 내부 경로를 제공한다. 배포 경로는 이동할 때만 붙인다.
const allowed = new Set(
  [...document.querySelectorAll<HTMLAnchorElement>('#allowed a[href]')]
    .filter((a) => a.origin === location.origin)
    .map((a) => a.pathname),
)
const visible = screens.filter(
  (s) => local || ((!s.route.startsWith('flm-') && s.route!=='cms-content-media-ref' || document.documentElement.dataset.attachments==='true')
    && (s.route === 'index' || allowed.has(href(s).slice(base.length)) || allowed.has(href(s)))),
)
const postsScreen = visible.find(s=>s.route==='cms-content')
const requested = screens.find((s) =>
  mount
    ? s.view === mount.dataset.view
    : s.route === (new URLSearchParams(location.search).get('screen') || 'hr-dept-user'),
)
const initialScreen = !local && requested?.route==='index' && postsScreen && !mount?.dataset.savedPage
  && !new URLSearchParams(location.search).has('upload') ? postsScreen : requested
const domains: Record<string, [string, typeof Blocks]> = {
  approval: [t('전자결재', 'Approvals'), FileCheck2],
  hr: [t('사용자 관리', 'People'), UsersRound],
  am: [t('권한 관리', 'Access'), ShieldCheck],
  corp: [t('회사 관리', 'Companies'), Building2],
  share: [t('공통 관리', 'Settings'), Settings],
  cms: [t('콘텐츠', 'Content'), FileText],
  advanced: [t('CMS 고급 설정', 'Advanced CMS settings'), Settings],
  login: [t('로그인 관리', 'Sign-in'), KeyRound],
  flm: [t('파일 관리', 'Files'), FolderOpen],
  ct: [t('클라이언트', 'Clients'), Blocks],
  common: [t('시작', 'Overview'), LayoutGrid],
}
const cmsRoutes=['cms-content','cms-board','cms-taxon','cms-route']
const group = (s: Screen) => {
  if(s.route.startsWith('cms-') && !cmsRoutes.includes(s.route)) return 'advanced'
  return s.route.split('-')[0] in domains ? s.route.split('-')[0] : 'common'
}
function cmsLink(route:string,label:string) {
  const target=visible.find(s=>s.route===route)
  if(!target) return null
  if(route==='cms-content') return <a href={href(target)+(local?'&':'?')+'kind=PAGE'}>{label}</a>
  return <a data-route={route} data-nav="menu" href={href(target)}>{label}</a>
}
const title = (s: Screen) => s.route==='approval-settings'?t('결재 설정','Approval settings'):s.route==='approval-inbox'?t('결재함','Approval inbox'):s.route==='cms-route'?t('사이트 설정 · 경로','Site settings · Routes') : (ko ? s.title : s.route.replaceAll('-', ' '))
function Surface({ screen }: { screen: Screen }) {
  const Icon = domains[group(screen)][1]
  const [selected, set] = useState<Record<string, Row | undefined>>({})
  const { createSurface } = structuredClone(buildMessages(screen)[0])
  const body = createSurface.components.find((x) => x.id === 'body')!
  if (screen.direction) body.component = screen.direction
  if (screen.reverse && body.children?.[0] === screen.primary) body.children.reverse()
  const nodes = new Map(createSurface.components.map((n) => [n.id, n]))
  function draw(id: string): ReactNode {
    const node = nodes.get(id)!
    if (node.component === 'Text')
      return (
        <h1 key={id}>
          <Icon aria-hidden />
          {title(screen)}
        </h1>
      )
    if (node.children)
      return (
        <div key={id} className={id === 'body' ? 'workspace ' + node.component : 'surface'}>
          {node.children.map(draw)}
        </div>
      )
    const w = screen.widgets.find((w) => w.id === node.id)
    if (!w || w.component !== node.component || screen.dialogs.includes(id)) return null
    if (w.entity === 'ApprovalSettings') return <ApprovalSettings key={id} widget={id} />
    if (w.entity === 'ApprovalInbox') return <ApprovalInbox key={id} widget={id} size={screen.pageSize} />
    const parent = w.binding ? selected[w.binding.source] : undefined
    return (
      <Panel
        key={id + ':' + String(parent?.oid ?? '')}
        screen={screen}
        widget={w}
        parent={parent}
        selected={selected[id]}
        select={(row) =>
          set((previous) => {
            const next = { ...previous, [id]: row },
              reset = new Set([id])
            for (const child of screen.widgets)
              if (child.binding && reset.has(child.binding.source)) {
                delete next[child.id]
                reset.add(child.id)
              }
            return next
          })
        }
      />
    )
  }
  useEffect(() => {
    root.dataset.view = screen.view
    root.setAttribute('aria-busy', 'false')
    document.title = title(screen) + ' · NowOne'
  }, [screen])
  return <div data-surface={createSurface.surfaceId}>{draw('root')}</div>
}
function MenuSearch({ close,route }: { close: () => void;route:string }) {
  const [query, setQuery] = useState(''),
    [pos, setPos] = useState(0)
  const [actions,setActions]=useState<Choice[]>([])
  const [owner]=useState(()=>JSON.stringify(currentScope(document)))
  const [error,setError]=useState(false)
  const running=useRef(false)
  const [controller]=useState(()=>new AbortController())
  useEffect(()=>{
    const loading=new AbortController()
    commandsFor(route,owner,loading.signal).then(setActions).catch(()=>{})
    return ()=>{loading.abort();controller.abort()}
  },[route,owner,controller])
  async function run(choice:Choice){
    if(running.current)return
    running.current=true
    try{
      const available=await commandsFor(route,owner,controller.signal)
      if(!available.some(item=>item.button===choice.button&&item.access===choice.access&&item.label===choice.label))throw Error()
      close()
      if(choice.button.isConnected&&!choice.button.disabled)choice.button.click()
    }catch{
      if(!controller.signal.aborted){setError(true);setActions([]);setPos(0)}
    }finally{running.current=false}
  }
  const matches=(text:string)=>text.toLowerCase().replaceAll(' ','').includes(query.toLowerCase().replaceAll(' ',''))
  const menus=visible.filter(s=>matches(s.title+s.route))
  const commands=actions.filter(item=>matches(item.label))
  const results=[...menus,...commands]
  return (
    <Modal title={t('메뉴 검색', 'Find a menu')} close={close}>
      <input
        autoFocus
        type="search"
        placeholder={t('메뉴 또는 명령 검색', 'Search menus or commands')}
        value={query}
        onChange={(e) => {
          setQuery(e.target.value)
          setPos(0)
        }}
        onKeyDown={(e) => {
          if (e.nativeEvent.isComposing || !results.length) return
          if (e.key === 'Enter') document.getElementById('result-'+pos)?.click()
          if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
            e.preventDefault()
            const next = (pos + (e.key === 'ArrowDown' ? 1 : -1) + results.length) % results.length
            setPos(next)
            document.getElementById('result-' + next)?.scrollIntoView({ block: 'nearest' })
          }
        }}
      />
      <div className="mt-3 overflow-auto max-h-96">
        {menus.map((s, i) => (
          <a className="picker" data-nav="page" data-route={s.route} key={s.view} id={'result-' + i} data-selected={pos === i} href={href(s)}>
            {title(s)}
            <ChevronRight />
          </a>
        ))}
        {commands.map((choice,index)=><button type="button" data-palette="" className="picker w-full" key={index}
          id={'result-'+(index+menus.length)} data-selected={pos===index+menus.length} onClick={()=>void run(choice)}>
          {choice.label}<small>{t('현재 화면','Current page')}</small>
        </button>)}
        {error&&<p role="alert">{t('권한 또는 대상이 변경되었습니다.','Access or selection changed.')}</p>}
        {!results.length && <p>{t('검색 결과가 없습니다.', 'No results')}</p>}
      </div>
    </Modal>
  )
}
function StepLinks({screen}:{screen:Screen}) {
  const links=displayLayer(document.documentElement.dataset.solutionViews,screen.origin??screen.route).navigation
  if (!links) return null
  const labels={previous:t('이전 단계','Previous step'),next:t('다음 단계','Next step'),tab:t('새 탭','New tab')}
  return <nav data-steps aria-label={t('연결 화면','Related pages')} className="flex gap-4 flex-wrap mb-3">
    {(['previous','next','tab'] as const).map(kind=>{
      const target=visible.find(s=>s.route===links[kind])
      return target && <a key={kind} className="text-link" href={href(target)} data-route={target.route}
        data-nav={kind==='tab'?'tab':'step'} target={kind==='tab'?'_blank':undefined}
        rel={kind==='tab'?'noopener noreferrer':undefined}>{labels[kind]} · {title(target)}</a>
    })}
  </nav>
}
function App() {
  const [expiring, warn] = useState(false)
  const [locked, lock] = useState(false)
  const [current, show] = useState(initialScreen)
  const [saved, setSaved] = useState(() =>
    mount?.dataset.savedPage ? JSON.parse(mount.dataset.savedPage) : undefined,
  )
  const [failure, fail] = useState('')
  const endSession = useCallback(() => {
    lockEdits()
    sessionStorage.removeItem(preferenceId)
    sessionStorage.removeItem('_sel_cpny')
    sessionStorage.removeItem('selectedLang')
    client.clear()
    setSaved(undefined)
    show(undefined)
    lock(true)
  }, [])
  const currentDisplay = useRef('')
  const applyClient = useCallback((display: ClientDisplay) => {
    const key = JSON.stringify(display)
    if (currentDisplay.current === key) return
    currentDisplay.current = key
    if (!preferences.theme) setDark(display.theme === 'dark')
    if (matchMedia('(min-width: 981px)').matches) setNav(display.layout === 'compact')
  }, [])
  useEffect(() => {
    if (local || !current || locked) return
    return verifyOnReturn(admin, current.origin ?? current.route, endSession, applyClient, warn)
  }, [current, locked, endSession, applyClient])
  useEffect(() => {
    if (locked) return
    let pending: AbortController | undefined
    let currentUrl = location.href
    const stop = watchSession(base, endSession)
    async function navigate(url: URL, push: boolean) {
      pending?.abort()
      const controller = new AbortController()
      pending = controller
      try {
        const response = local
          ? null
          : await request(
              admin + '/api/a2ui/pageinfo?' + new URLSearchParams({ path: url.pathname.slice(base.length) }),
              { method: 'POST', signal: controller.signal },
            )
        controller.signal.throwIfAborted()
        if (!local && (response?.kind !== 'a2ui-page' || response.version !== 1 || response.readOnly))
          throw Error('메뉴 접근을 확인하세요.')
        const next = screens.find((s) =>
          local ? s.route === url.searchParams.get('screen') : s.view === response.view,
        )
        if (!next) throw Error('등록되지 않은 화면')
        if (push) history.pushState(null, '', url)
        currentUrl = location.href
        root.setAttribute('aria-busy', 'true')
        client.clear()
        setSaved(response?.savedPage)
        show(next)
        setNav(false)
        fail('')
      } catch (error) {
        if (!controller.signal.aborted) {
          if (!push) location.reload()
          else fail(String(error))
        }
      }
    }
    const routes=new NavigationCatalog()
    for (const kind of ['page','tab','menu','step'] as const) {
      routes.register(kind,{
        kind,accept:['route'],
        run:({route})=>{
          const target=visible.find(s=>s.route===route)
          if (!target) throw Error(t('화면 접근 권한을 확인하세요.','Check page access.'))
          const url=new URL(href(target),location.href)
          if (kind==='tab') {
            window.open(url,'_blank','noopener,noreferrer')
            window.addEventListener('focus',refreshOnReturn,{once:true})
          } else if (mayLeave()) {
            if (!local && target.route==='index' && postsScreen) location.assign(admin+'?upload=1')
            else if (kind==='page' || (!local && url.pathname===admin)) location.assign(url)
            else return navigate(url,true)
          }
        },
      })
    }
    function refreshOnReturn() {
      void client.invalidateQueries({queryKey:['records']})
    }
    function follow(e: MouseEvent) {
      if (e.defaultPrevented || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey || e.button !== 0) return
      const link = (e.target as Element).closest('a[data-nav], a[data-saved]') as HTMLAnchorElement | null
      if (!link) return
      e.preventDefault()
      if (link.dataset.nav) {
        if (link.dataset.nav==='menu' && link.href===location.href && !(link.dataset.route==='index' && postsScreen)) return
        if (link.dataset.route==='cms-content' && new URLSearchParams(location.search).has('kind')) {
          if (mayLeave()) location.assign(link.href)
          return
        }
        void routes.open(link.dataset.nav,{route:link.dataset.route}).catch(error=>fail(String(error)))
      } else if (link.origin===location.origin && link.pathname.startsWith(admin+'/a2ui/') && mayLeave()) {
        void navigate(new URL(link.pathname,location.origin),true)
      }
    }
    function back() {
      if (!mayLeave()) { history.pushState(null, '', currentUrl); return }
      void navigate(new URL(location.href), false)
    }
    document.addEventListener('click', follow)
    window.addEventListener('popstate', back)
    return () => {
      stop()
      pending?.abort()
      window.removeEventListener('focus',refreshOnReturn)
      document.removeEventListener('click', follow)
      window.removeEventListener('popstate', back)
    }
  }, [locked, endSession])
  const [dark, setDark] = useState(preferences.theme === 'dark'),
    [settings, setSettings] = useState(false),
    [nav, setNav] = useState(false),
    [find, setFind] = useState(false)
  const active = current ? group(current) : 'common'
  useEffect(() => {
    document.documentElement.classList.toggle('dark', dark)
  }, [dark])
  const [help,setHelp]=useState(false)
  const pageName=current?.origin??current?.route??''
  const keyId=preferenceId+'.keys.'+pageName
  const baseKeys=combine(defaults,displayLayer(document.documentElement.dataset.solutionViews,pageName).shortcuts)
  const bindings=loadKeys(keyId,baseKeys)
  useEffect(()=>{
    if(locked)return
    const key=(event:KeyboardEvent)=>dispatchKey(event,bindings,{
      find:()=>setFind(true),help:()=>setHelp(true),escape:()=>setNav(false)
    })
    window.addEventListener('keydown',key)
    return ()=>window.removeEventListener('keydown',key)
  },[bindings,locked])
  const [resuming,busy]=useState(false)
  const [denied,deny]=useState(false)
  async function resume() {
    if (resuming) return
    deny(false)
    busy(true)
    try {
      const next=screens.find(screen=>screen.route===memory.pending())
      if (!next || !(await confirmLogin(admin,next.route,next.view))) { deny(true); return }
      if (server?.company) await loadMessages(server.company)
      client.clear()
      unlockEdits()
      currentDisplay.current=''
      fail('')
      warn(false)
      setSettings(false)
      setFind(false)
      setNav(false)
      show(next)
      lock(false)
    } catch { deny(true) }
    finally { busy(false) }
  }
  if (locked) return (
    <main role="alert">
      <p>{t('세션이 종료되었습니다. 다시 로그인하세요.', 'Session ended. Please sign in again.')}</p>
      <a href={admin}>{t('로그인', 'Sign in')}</a>
      {memory.pending() && <div>
        <p>{t('새 탭에서 같은 계정으로 로그인한 뒤 5분 안에 이 탭에서 확인하세요.', 'Sign in with the same account in another tab and verify here within five minutes.')}</p>
        <a href={admin} target="_blank" rel="noopener noreferrer">{t('새 탭에서 로그인', 'Sign in in a new tab')}</a>
        <Button onClick={resume} disabled={resuming}>{t('재로그인 확인','Verify sign-in')}</Button>
      </div>}
      {denied && <p>{t('로그인 또는 복원 권한을 확인할 수 없습니다.', 'Cannot verify sign-in or restore permission.')}</p>}
    </main>
  )
  return (
    <div className={'shell ' + (nav ? 'toggle' : '')}>
      {expiring && <Modal title={t('로그인 만료 예정','Session expiring')} close={() => warn(false)}>
        <p role="alert">{t('곧 로그인이 만료됩니다. 계속 사용할까요?', 'Your session is about to expire. Continue?')}</p>
        <Button onClick={extendSession}>{t('로그인 연장', 'Extend session')}</Button>
      </Modal>}
      {nav && <button aria-label="메뉴 닫기" className="scrim" onClick={() => setNav(false)} />}
      <aside>
        <a href={local ? '?screen=index' : admin} className="brand">
          <svg viewBox="0 0 36 36" fill="none" aria-hidden>
            <rect width="36" height="36" rx="11" fill="#5055EC" />
            <path
              d="M9 25V11L27 25V11"
              stroke="white"
              strokeWidth="4"
              strokeLinejoin="round"
              strokeLinecap="round"
            />
            <path d="M27 15V11" stroke="#8EF1DC" strokeWidth="4" strokeLinecap="round" />
          </svg>
          NowOne
        </a>
        <nav>
          {current&&!saved&&<Dashboard key={'dashboard:'+current.route}/>}
          {current&&!saved&&(!local||document.documentElement.dataset.favorites==='true')&&
            <Favorites key={'favorites:'+current.route} route={current.route} pages={visible} href={href} title={title}/>}
          {Object.entries(domains).map(([key, [name, Icon]]) => {
            const pages = visible.filter((s) => group(s) === key &&
              (local || !postsScreen || !['cms-content-revision','cms-content-review','cms-content-pub-event'].includes(s.route)))
            return pages.length ? (
              <details key={key} open={active === key}>
                <summary>
                  <Icon />
                  {name}
                  <ChevronRight className="ml-auto" />
                </summary>
                {pages.map((s) => (
                  <a data-route={s.route} data-nav="menu" aria-current={current === s ? 'page' : undefined} key={s.view} href={href(s)}>
                    {title(s)}
                  </a>
                ))}
                {key==='cms' && <>
                  {cmsLink('cms-content',t('페이지','Pages'))}
                  {document.documentElement.dataset.attachments==='true' && cmsLink('flm-file-manager',t('미디어','Media'))}
                </>}
              </details>
            ) : null
          })}
        </nav>
        <div className="account">
          <button className="avatar" aria-label={t('환경설정', 'Preferences')} title={t('환경설정', 'Preferences')} onClick={() => setSettings(true)}>
            <Settings />
          </button>
          <div>
            {server?.user || 'NowOne'}
            <small>{server?.company || 'Workspace'}</small>
          </div>
        </div>
      </aside>
      <main>
        <header className="top">
          <Button aria-label="메뉴" variant="ghost" onClick={() => setNav(!nav)}>
            <PanelLeft />
          </Button>
          <span className="breadcrumb">
            {domains[active][0]}
            {current && (
              <>
                <ChevronRight />
                <strong>{title(current)}</strong>
              </>
            )}
          </span>
          <Button className="ml-auto menu-search" onClick={() => setFind(true)}>
            <Search />
            {t('메뉴 검색', 'Find')}
            {bindings.find&&<kbd>{displayKey(bindings.find)}</kbd>}
          </Button>
          <Button variant="ghost" aria-label={t('단축키','Shortcuts')} onClick={()=>setHelp(true)}><Keyboard/></Button>
          {document.documentElement.dataset.notices === 'true' && <NoticeInbox />}
          <Button variant="ghost" aria-label="화면 테마" aria-pressed={dark} onClick={() => {
            preferences.theme = dark ? 'light' : 'dark'
            sessionStorage.setItem(preferenceId, JSON.stringify(preferences))
            setDark(!dark)
          }}>
            {dark ? <Sun /> : <Moon />}
          </Button>
          <Button
            variant="ghost"
            aria-label="언어"
            onClick={() => {
              preferences.selectedLang = ko ? 'en' : 'ko'
              sessionStorage.setItem(preferenceId, JSON.stringify(preferences))
              location.reload()
            }}
          >
            <Languages />
          </Button>
          {server?.password && (
            <a aria-label="비밀번호 변경" href={server.password}>
              <LockKeyhole />
            </a>
          )}
          {server?.logoutUrl && (
            <a aria-label="로그아웃" href={server.logoutUrl} onClick={invalidateSession}>
              <LogOut />
            </a>
          )}
        </header>
        <article>
          {current && <StepLinks screen={current}/>}
          {failure && <p role="alert">{failure}</p>}
          {current ? (
            <Suspense fallback={<p>Loading…</p>}>
              <SavedWorkspace
                key={current.view + (saved?.slug ?? '')}
                screen={current}
                initial={saved}
                render={(s) => <Surface key={JSON.stringify(s)} screen={s} />}
              />
            </Suspense>
          ) : (
            <div role="alert">등록되지 않은 화면입니다.</div>
          )}
        </article>
      </main>
      {settings && <PreferenceDialog close={() => setSettings(false)} password={server?.password} />}
      {help&&<ShortcutHelp bindings={bindings} base={baseKeys} close={()=>setHelp(false)} apply={next=>{
        if(JSON.stringify(next)===JSON.stringify(baseKeys))sessionStorage.removeItem(keyId)
        else sessionStorage.setItem(keyId,JSON.stringify(next))
        setHelp(false)
      }}/>}
      {find && <MenuSearch route={current?.origin??current?.route??''} close={() => setFind(false)} />}
    </div>
  )
}
async function start() {
  if (server?.company && !local) {
    // 일시적으로 문구 서버에 연결할 수 없는 동안에는 번들에 있는 동일 원본을 사용한다.
    await loadMessages(server.company).catch(() => undefined)
  }
  createRoot(root).render(
    <QueryClientProvider client={client}>
      <App />
    </QueryClientProvider>,
  )
}
void start()
