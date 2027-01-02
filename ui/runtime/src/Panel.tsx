import { isPublicBoard } from './domain/BoardAccess'
import { Pagination } from './Pagination'
import { batchValidation } from './domain/input'
import { ValidationPreview } from './domain/ValidationPreview'
import { registerCommand } from './domain/palette'
import { runAction, NavigationCatalog } from './domain/catalog'
import { reopenSearch, restoreSearch } from './network/searchState'
import { message } from './network/messages'
import { CmGrid } from './Grid'
import { useEffect, useState, useMemo, useRef, type ReactNode } from 'react'
import { hashKey, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { refreshRecords } from './network/refreshRecords'
import {
  useReactTable,
  getCoreRowModel,
  flexRender,
  type ColumnDef,
  type SortingState,
} from '@tanstack/react-table'
import {
  ChevronRight,
  Plus,
  Search,
  RotateCw,
  Folder,
  FolderOpen,
  ChevronDown,
  ArrowDownUp,
  Inbox,
  MoreHorizontal,
  ListTree,
  MousePointerClick,
  Pencil,
  Eye,
  Trash2,
  ShieldCheck,
  ContactRound,
  Copy,
  ListPlus,
  Zap,
  Building2,
  Download,
} from 'lucide-react'
import { fields, type Row, type Screen, type Widget } from './contracts'
import { base, readonly, load, request, t } from './network/api'
import { caption, format, isTree, isImmutable, label, search, value } from './domain/policy'
import { PostFilters, PostGrid, copyPost, posts } from './domain/Posts'
import { SiteMenu } from './domain/SiteMenu'
import { Publication } from './domain/Publication'
import { Editor } from './domain/Editor'
import { loadCachePage } from './domain/cache'
import { childPanels } from './domain/relations'
import { Command, commands, Upload } from './domain/Actions'
import { Button, ErrorText, Modal } from './ui'
type Props = { screen: Screen; widget: Widget; parent?: Row; selected?: Row; select: (row?: Row) => void }
type Edit = { mode: 'create' | 'get' | 'update' | 'delete'; row: Row; widget?: Widget }
const rowOperations = [
  ['get', '상세', Eye],
  ['update', '수정', Pencil],
  ['delete', '삭제', Trash2],
] as const

const relatedActionIcons = new Map([
  ['ShareIpFilter', ShieldCheck],
  ['HrUserMeta', ContactRound],
])

function Tree({
  rows,
  w,
  selected,
  select,
  tools,
}: {
  rows: Row[]
  w: Widget
  selected?: Row
  select: (row: Row) => void
  tools: (r: Row) => ReactNode
}) {
  const [term, setTerm] = useState(''),
    [fold, setFold] = useState<Set<string>>(new Set())
  const children = new Map<string, Row[]>(),
    ids = new Set(rows.map((r) => value(r.oid)))
  for (const r of rows) {
    const ancestor = value(r.parentOid)
    const k = ids.has(ancestor) ? ancestor : ''
    children.set(k, [...(children.get(k) ?? []), r])
  }
  const seen = new Set<string>()
  function level(nodes: Row[], depth: number): ReactNode {
    return nodes.map((r, i) => {
      const key = value(r.oid),
        sub = children.get(key),
        open = !fold.has(key)
      if (seen.has(key) || depth > 64) return null
      seen.add(key)
      return (
        <div key={key || i}>
          <div
            className="branch"
            data-selected={selected?.oid === r.oid}
            style={{ paddingLeft: Math.min(8, depth) * 14 + 6 }}
          >
            {sub && !term ? (
              <button
                aria-label={open ? '접기' : '펼치기'}
                aria-expanded={open}
                onClick={() => {
                  const next = new Set(fold)
                  if (open) next.add(key)
                  else next.delete(key)
                  setFold(next)
                }}
              >
                {open ? <ChevronDown /> : <ChevronRight />}
              </button>
            ) : (
              <span className="w-4" />
            )}
            <button className="branch-title" data-oid={key} onClick={() => select(r)}>
              {selected?.oid === r.oid ? <FolderOpen /> : <Folder />}
              {caption(w.entity, r)}
            </button>
            {tools(r)}
          </div>
          {!term && sub && open && level(sub, depth + 1)}
        </div>
      )
    })
  }
  return (
    <>
      <div className="tree-search">
        <input
          type="search"
          aria-label="트리 검색"
          placeholder={t('이름 검색', 'Search')}
          value={term}
          onChange={(e) => setTerm(e.target.value)}
        />
        <Button onClick={() => setFold(fold.size ? new Set() : new Set(ids))}>
          {fold.size ? '펼치기' : '접기'}
        </Button>
      </div>
      <div className="tree">
        {level(
          term
            ? rows.filter((r) => caption(w.entity, r).toLowerCase().includes(term.toLowerCase()))
            : (children.get('') ?? rows),
          0,
        )}
      </div>
    </>
  )
}
export function Panel({ screen: s, widget: w, parent, selected, select }: Props) {
  const client = useQueryClient()
  const tree = isTree(w),
    list = ['List', 'Navigation'].includes(w.kind),
    detail = w.kind === 'View'
  const form = fields[w.entity]
  const postList = s.flow==='cms-content' && w.id===s.primary
  const initial: Row = postList && new URLSearchParams(location.search).get('kind')==='PAGE' ? {kind:'PAGE'} : s.flow === 'membership' && w.kind === 'Grid' ? { itemStatus: 'ENABLED' } : {}
  const [draft, setDraft] = useState<Row>(initial),
    [filters, setFilters] = useState<Row>(initial)
  const [page, setPage] = useState(0),
    [size, setSize] = useState(s.pageSize)
  const [sorting, setSorting] = useState<SortingState>(() =>
    form.filter((f) => f.order).map((f) => ({ id: f.name, desc: f.order === 'DESC' })),
  )
  const [validating, validate] = useState(false)
  const [edit, setEdit] = useState<Edit>(),
    [actions, setActions] = useState<Row>(),
    [command, setCommand] = useState<{ name: string; row: Row }>()
  const [notice, setNotice] = useState(''),
    [expanded, setExpanded] = useState(false)
  const searches = postList ? [] : form.filter((f) => (s.search && w.kind === 'Grid' ? s.search.includes(f.name) : f.filter))
  const transferable = w.id === s.primary && w.kind === 'Grid' && Boolean(document.querySelector('.now-a2ui'))
  const route = s.origin ?? s.route
  const [restoring, setRestoring] = useState(() => transferable && new URLSearchParams(location.search).has('nowPage'))
  const reopen = useMutation({
    mutationFn: () => reopenSearch(route, page, size, searches, draft, sorting),
  })
  useEffect(() => {
    if (!restoring) return
    const controller = new AbortController()
    restoreSearch(route, searches, s.pageSize, controller.signal).then(({ index, size, conditions, sorting: order }) => {
      if (controller.signal.aborted) return
      const restored = { ...initial, ...conditions }
      setDraft(restored)
      setFilters(restored)
      setPage(index)
      setSize(size)
      // 이력에서 읽은 열은 현재 화면이 정렬을 허용한 경우에만 서버로 보낸다.
      const sortable = table.getAllLeafColumns().filter(column => column.getCanSort())
      if (Array.isArray(order) && order.length <= sortable.length && order.every(item =>
        item && typeof item.desc === 'boolean' && sortable.some(column => column.id === item.id)
      )) {
        setSorting(order.map(({ id, desc }) => ({ id, desc })))
      }
      if (searches.slice(3).some(f => f.name in conditions)) setExpanded(true)
    }).catch(() => {
      if (!controller.signal.aborted) setNotice(t('검색 상태가 만료되었거나 권한이 없습니다.', 'Search state expired or unavailable.'))
    }).finally(() => {
      if (!controller.signal.aborted) setRestoring(false)
    })
    return () => controller.abort()
  }, [restoring, route])
  const waiting = w.binding && !parent
  const name = detail ? w.operations.get : (w.operations.listWithPage ?? w.operations.list)
  const company = JSON.parse(sessionStorage.getItem('_sel_cpny') || '{}')
  const params = detail
    ? { oid: company.oid ?? document.getElementById('server-val-id')?.dataset.company }
    : search(s, w, parent, filters, page, size, sorting)
  const result = useQuery({
    queryKey: ['records', s.route, w.id, params],
    enabled: !waiting && !restoring,
    queryFn: ({ signal }) =>
      postList ? posts(filters,page,size,signal) :
      'cacheKey' in params && params.cacheKey ? loadCachePage(name,params.searchParam,params.cacheKey,signal)
      : load(name, params, signal),
  })
  // 마지막 행 삭제나 다른 사용자의 변경으로 현재 페이지가 사라진 경우에만 이동한다.
  useEffect(() => {
    if (!result.isSuccess || result.isFetching || !page || result.data.list.length) return
    const last = Math.max(0, Math.ceil(result.data.total / size) - 1)
    if (page > last) setPage(last)
  }, [result.isSuccess, result.isFetching, result.data, page, size])
  const rawRows = result.data?.list ?? []
  const rows = w.entity === 'CmsBoard' && s.flow === 'cms-content-board' ? rawRows.filter(isPublicBoard) : rawRows,
    total = result.data?.total ?? 0
  const rights = result.data && 'rights' in result.data ? result.data.rights as Awaited<ReturnType<typeof posts>>['rights'] : undefined
  const trash = postList && filters.view==='TRASH'
  const related = childPanels(s, w).filter(item=>!postList || rights?.histories?.includes(item.widget.entity))
  const copy = useMutation({
    mutationFn:copyPost,
    onSuccess:row=>{setActions(undefined);setEdit({mode:'create',row})},
  })
  const [child, openChild] = useState<{ widget: Widget; title: string; row: Row }>()
  const canWrite =
    !readonly &&
    !isImmutable(w) &&
    !['SimpleTree', 'ExampleTree', 'Folder', 'Dashboard', 'Navigation', 'List'].includes(w.kind)
  const fileSelection = canWrite && w.entity === 'FlmFile'
  const [checked, check] = useState<string[]>([])
  const fileIds = rows.map((row) => value(row.oid)).filter((id) => checked.includes(id))
  const canCommand = canWrite || (!readonly && w.entity === 'ShareHistory')
  const eventList = postList ? [] as {name:string;label:string}[] : commands(w.entity)
  if (postList && rights?.canPublish && !trash) {
    eventList.push({name:'publicationCmsContent',label:t('발행 관리','Publication')})
  } else if (!postList && w.entity === 'CmsContent') {
    eventList.push(
      { name: 'issueCmsPreviewToken', label: '미리보기 발급' },
      { name: 'publicationCmsContent', label: t('발행 관리', 'Publication') },
    )
  }
  if (w.entity === 'CmsContent' && s.flow === 'cms-content-taxon') {
    eventList.push(...commands('CmsContentTaxon'))
  }
  const createCommands = eventList.filter((c) =>
    w.entity !== 'CmsContent'
      ? /^(connect|issue|schedule|resolve)/.test(c.name)
      : c.name === 'connectCmsContentTaxon',
  )
  function commandRow(row: Row) {
    if (w.entity === 'CmsContent' && s.flow === 'cms-content-taxon')
      return { ...row, taxonOid: parent?.oid, revOid: row.draftRevOid ?? row.liveRevOid }
    if (w.entity === 'CmsContentBoard') return { ...row, boardOid: parent?.oid }
    return row
  }
  const hasActions = postList
    ? related.length>0 || (!trash && (rights?.canGet || (canCommand && rights?.canPublish)))
    : canCommand || s.flow === 'corp-company' || s.flow === 'select-company'
  const tools = (r: Row) =>
    hasActions ? (
      <Button variant="ghost" aria-label={message('action.more')} onClick={() => setActions(r)}>
        <MoreHorizontal />
      </Button>
    ) : null
  const heads = useMemo<ColumnDef<Row>[]>(() => {
    const visible =
      s.columns && w.kind === 'Grid'
        ? s.columns.map((n) => form.find((f) => f.name === n)!)
        : form.filter((f) => f.header)
    return (visible.length ? visible : form.filter((f) => f.view).slice(0, 5)).map((f) => ({
      accessorKey: f.name,
      id: f.name,
      header: label(f),
      enableSorting: f.sort !== false,
      cell: (c) => {
        const text = format(c.row.original, f, w.entity, s.origin ?? s.route)
        if (!text) return '—'
        if (f.name === 'itemStatus') return <span data-status={value(c.getValue())}>{text}</span>
        if (f.name === 'userName')
          return (
            <span className="person">
              <span
                aria-hidden
                className="initial"
                data-initial={Array.from(text)[0]}
                data-tone={text.charCodeAt(0) % 3}
              />
              {text}
            </span>
          )
        return text
      },
    }))
  }, [s, w, form])
  const table = useReactTable({
    data: rows,
    columns: heads,
    getCoreRowModel: getCoreRowModel(),
    manualSorting: true,
    state: { sorting },
    onSortingChange: (change) => {
      setPage(0)
      setSorting(change)
    },
  })
  // 등록된 작업은 외부에서 넘긴 값을 직접 바인딩하지 않고 현재 조회한 행을 다시 찾는다.
  const rowNavigation=new NavigationCatalog()
  function registerRow(name:string, kind:'inline'|'panel'|'custom',run:(row:Row)=>void|Promise<void>) {
    rowNavigation.register(name,{kind,accept:['oid','index'],run:({oid,index})=>{
      const record=rows[Number(index)]
      if (!record || value(record.oid)!==oid) throw Error(t('항목을 다시 선택하세요.','Select a record again.'))
      return run(record)
    }})
  }
  registerRow('select','inline',select)
  for(const child of related)
    registerRow('panel-'+child.widget.id,'panel',row=>openChild({...child,row}))
  for(const cmd of eventList)
    registerRow('command-'+cmd.name,'custom',row=>setCommand({...cmd,row:commandRow(row)}))
  function jump(name:string,row:Row) {
    void rowNavigation.open(name,{oid:value(row.oid),index:String(rows.indexOf(row))}).catch(error=>setNotice(String(error)))
  }
  const returning = useRef<(()=>void)|undefined>(undefined)
  function returnFromEditor() {
    setEdit(undefined)
    returning.current?.()
    returning.current=undefined
  }
  function invoke(mode: 'get'|'update'|'delete', row:Row) {
    const event = { event: { name:mode,context: { oid:row.oid } } }
    runAction(w,event,!canWrite,action => {
      const navigation=new NavigationCatalog()
      navigation.register(mode,{
        kind:'modal',accept:['oid'],
        run:args=>new Promise<void>((resolve,reject)=>{
          if (row.oid && args.oid!==value(row.oid)) return reject(Error('선택한 항목을 다시 확인하세요.'))
          returning.current=resolve
          setEdit({mode,row})
        }),
        refresh,
      })
      void navigation.open(mode,action.args).catch(error=>setNotice(String(error)))
    })
  }
  function refresh() {
    void refreshRecords(client, s.route)
    void client.invalidateQueries({ queryKey: ['picker'] })
  }
  function done() {
    const registered=Boolean(returning.current)
    returnFromEditor()
    setActions(undefined)
    select(undefined)
    setNotice(t('변경을 반영했습니다.', 'Changes saved.'))
    if (registered) return
    if (edit?.mode === 'create' && !edit.widget) setPage(0)
    refresh()
  }
  function apply(data: Row) {
    // 같은 조건으로 검색해도 현재 서버 값을 다시 조회한다.
    if (page === 0 && hashKey([params]) === hashKey([search(s, w, parent, data, 0, size, sorting)])) {
      void result.refetch()
    }
    setFilters(data)
    setPage(0)
    select(undefined)
  }
  async function companySelect(row: Row) {
    try {
      if (s.flow === 'corp-company')
        await request(base + '/api/hi/admin/change/company', {
          method: 'POST',
          body: new URLSearchParams({ compOid: value(row.oid) }),
        })
      sessionStorage.setItem(
        '_sel_cpny',
        JSON.stringify({ oid: row.oid, name: row.compName, id: row.compId }),
      )
      client.clear()
      location.reload()
    } catch (e) {
      setNotice(String(e))
    }
  }
  const canCreate = canWrite && w.operations.create && (!postList || rights?.canAdd)
  function newPost() {
    setEdit({mode:'create',row:{cntType:filters.kind || 'POST',boardOid:filters.board}})
  }
  const createLabel = filters.kind==='PAGE'?t('새 페이지 작성','New page'):filters.kind==='DOC'?t('새 문서 작성','New document'):t('새 글 쓰기','New post')
  const title = parent
    ? caption(s.widgets.find((x) => x.id === w.binding?.source)?.entity ?? w.entity, parent)
    : s.title
  if (waiting)
    return (
      <div className="panel empty">
        <MousePointerClick />
        <h3>{t('목록에서 항목을 선택해 주세요.', 'Select an item from the list.')}</h3>
      </div>
    )
  return (
    <section className="panel" data-widget={w.id} aria-busy={result.isFetching || restoring}>
      <header className="panel-head">
        <div className="flex items-center gap-2">
          {tree && <ListTree className="text-accent" />}
          <h2>{tree ? t('탐색', 'Browse') : list ? t('목록', 'List') : title}</h2>
          <span className="count">{total.toLocaleString()}</span>
        </div>
        <div className="flex flex-wrap gap-2">
          <Button ref={registerCommand(name,t('새로고침','Refresh')+' · '+w.entity)} variant="ghost" aria-label={t('새로고침', 'Refresh')} onClick={refresh}>
            <RotateCw className={result.isFetching ? 'animate-spin' : ''} />
          </Button>
          {canWrite && w.entity==='CmsRoute' && w.id===s.primary && <SiteMenu/>}
          {transferable && searches.length > 0 && (
            <Button variant="ghost" disabled={restoring || reopen.isPending} onClick={() => reopen.mutate()}>
              {t('검색 상태로 다시 열기', 'Reopen with filters')}
            </Button>
          )}
          {fileSelection && fileIds.length > 0 && (
            <Button
              onClick={() =>
                setCommand({
                  name: 'changeFolderFlmFile',
                  row: { fileIdList: fileIds.join(','), folderOid: parent?.oid },
                })
              }
            >
              복사·이동 ({fileIds.length})
            </Button>
          )}
          {canCommand &&
            createCommands.map((cmd) => (
              <Button ref={registerCommand(cmd.name,cmd.label+' · '+w.entity)} key={cmd.name} onClick={() => setCommand({ ...cmd, row: commandRow({}) })}>
                {cmd.label}
              </Button>
            ))}
          {canWrite && w.operations.create && Object.hasOwn(batchValidation,w.entity) && (
            <Button onClick={()=>validate(true)}>{t('여러 행 검증','Validate rows')}</Button>
          )}
          {canCreate && !detail && (
            <Button
              ref={registerCommand(w.operations.create,(postList?createLabel:message('action.create'))+' · '+w.entity)}
              variant="default"
              onClick={postList ? newPost : () =>
                setEdit({
                  mode: 'create',
                  row: s.flow === 'share-code' ? { codeType: filters.codeType || 'JOB' } : {},
                })
              }
            >
              <Plus />
              {postList ? createLabel : message('action.create')}
            </Button>
          )}
        </div>
      </header>
      {postList && <PostFilters draft={draft} setDraft={setDraft} apply={apply} rights={rights}/>}
      <ErrorText error={reopen.error} />
      {notice && (
        <button className="notice" role="status" onClick={() => setNotice('')}>
          {notice} ×
        </button>
      )}
      {!tree && !detail && Boolean(searches.length) && (
        <form
          className="filters"
          onSubmit={(e) => {
            e.preventDefault()
            apply(draft)
          }}
        >
          {searches.slice(0, expanded ? undefined : 3).map((f) => {
            const props = {
              name: f.name,
              value: value(draft[f.name]),
              onChange: (e: React.ChangeEvent<HTMLSelectElement | HTMLInputElement>) => {
                const next = { ...draft, [f.name]: e.target.value }
                setDraft(next)
                if (f.name === 'codeType') apply(next)
              },
            }
            return (
              <label key={f.name}>
                {label(f)}
                {f.choices?.length ? (
                  <select {...props}>
                    <option value="">{t('전체', 'All')}</option>
                    {f.choices.map((c) => (
                      <option value={c.value} key={c.value}>
                        {t(c.label, c.en)}
                      </option>
                    ))}
                  </select>
                ) : (
                  <input {...props} type="search" placeholder={label(f)} />
                )}
              </label>
            )
          })}
          <div className="flex flex-wrap gap-1 self-end">
            {searches.length > 3 && (
              <Button onClick={() => setExpanded(!expanded)}>{expanded ? '접기' : '상세'}</Button>
            )}
            <Button
              onClick={() => {
                setDraft(initial)
                apply(initial)
              }}
            >
              {message('action.reset')}
            </Button>
            <Button variant="default" type="submit">
              <Search />
              {message('action.search')}
            </Button>
          </div>
        </form>
      )}
      {['Dashboard', 'Grid'].includes(w.kind) && ['FlmFile', 'FlmAttach'].includes(w.entity) && (
        <Upload entity={w.kind === 'Dashboard' ? 'Dashboard' : w.entity} parent={parent} done={refresh} />
      )}
      {result.error ? (
        <ErrorText error={result.error} />
      ) : result.isPending ? (
        <p className="empty" role="status">
          {t('불러오는 중…', 'Loading…')}
        </p>
      ) : !rows.length ? (
        <div className="empty">
          <Inbox />
          {t('조회된 항목이 없습니다.', 'No results')}
          {postList && (Object.values(filters).some(Boolean)
            ? <Button onClick={()=>{setDraft({});apply({})}}>{t('필터 초기화','Clear filters')}</Button>
            : canCreate && <Button onClick={newPost}>{t('첫 글 작성','Write first post')}</Button>)}
        </div>
      ) : postList ? (
        <PostGrid widget={w} route={s.route} rows={rows} rights={rights} trash={trash} writable={canWrite}
          edit={row=>invoke('update',row)} publication={row=>jump('command-publicationCmsContent',row)}
          tools={tools} done={message=>{setNotice(message);refresh()}}/>
      ) : tree ? (
        <Tree rows={rows} w={w} selected={selected} select={row=>jump('select',row)} tools={tools} />
      ) : list ? (
        <div>
          {rows.map((r, i) => (
            <button
              key={i}
              data-oid={value(r.oid)}
              className="picker"
              data-selected={selected?.oid === r.oid}
              onClick={() => {
                if (s.flow === 'select-company') void companySelect(r)
                else if (w.kind === 'Navigation' && /^\/adm\/[a-z0-9-]+$/.test(value(r.resUrl)))
                  location.assign(base + value(r.resUrl))
                else select(r)
              }}
            >
              {caption(w.entity, r)}
              <ChevronRight />
            </button>
          ))}
        </div>
      ) : detail ? (
        <div className="p-5">
          <dl className="details">
            {form
              .filter((f) => f.view)
              .map((f) => (
                <div key={f.name}>
                  <dt>{label(f)}</dt>
                  <dd>{format(rows[0], f, w.entity, s.origin ?? s.route)}</dd>
                </div>
              ))}
          </dl>
          {canWrite && <Button onClick={() => setEdit({ mode: 'update', row: rows[0] })}>수정</Button>}
        </div>
      ) : (
        <CmGrid
          route={s.route}
          kind={w.kind}
          columns={[
            ...(fileSelection ? [{ title: (
              <input type="checkbox" aria-label="현재 페이지 전체 선택"
                checked={fileIds.length === rows.length}
                onChange={(e) => check(e.target.checked ? rows.map((row) => value(row.oid)) : [])} />
            ) }] : []),
            ...table.getFlatHeaders().map(h => ({
              label: String(h.column.columnDef.header),
              sort: h.column.getIsSorted()
                ? (h.column.getIsSorted() === 'asc' ? 'ascending' as const : 'descending' as const)
                : undefined,
              title: (
                <button disabled={!h.column.getCanSort()} onClick={h.column.getToggleSortingHandler()}>
                  {flexRender(h.column.columnDef.header, h.getContext())}
                  {h.column.getCanSort() && (h.column.getIsSorted()
                    ? h.column.getIsSorted() === 'asc' ? ' ↑' : ' ↓'
                    : <ArrowDownUp />)}
                </button>
              ),
            })),
            { title: message('action.more') },
          ]}
          rows={table.getRowModel().rows.map(r => ({
            oid: value(r.original.oid),
            open: () => invoke('get',r.original),
            cells: [
              ...(fileSelection ? [(
                <input type="checkbox" aria-label={caption(w.entity, r.original) + ' 선택'}
                  checked={fileIds.includes(value(r.original.oid))}
                  onChange={(e) => {
                    const id = value(r.original.oid)
                    check(e.target.checked ? [...fileIds, id] : fileIds.filter(key => key !== id))
                  }} />
              )] : []),
              ...r.getVisibleCells().map((c, i) => {
                const text = flexRender(c.column.columnDef.cell, c.getContext())
                return i === 0
                  ? <button className="text-link" onClick={() => invoke('get',r.original)}>{text}</button>
                  : text
              }),
              <div className="flex items-center gap-1">
                {canWrite && w.operations.update && (
                  <Button ref={registerCommand(w.operations.update,message('action.update')+' · '+caption(w.entity,r.original))} variant="ghost" onClick={() => invoke('update',r.original)}>
                    <Pencil aria-hidden="true" />
                    {message('action.update')}
                  </Button>
                )}
                {tools(r.original)}
              </div>,
            ],
          }))}
        />
      )}
      {!tree && !detail && (
        <Pagination
          page={page}
          size={size}
          total={total}
          onPage={setPage}
          onSize={value => {
            setSize(value)
            setPage(0)
          }}
        />
      )}
      {validating && <ValidationPreview entity={w.entity} close={()=>validate(false)}/>}
      {edit && (
        <Editor
          {...edit}
          widget={edit.widget ?? w}
          screen={s}
          parent={parent}
          close={returnFromEditor}
          done={done}
          page={w.kind.endsWith('Grid') && !edit.widget && total > size ? {
            index: page,
            previous: page > 0 ? () => setPage(page - 1) : undefined,
            next: (page + 1) * size < total ? () => setPage(page + 1) : undefined,
          } : undefined}
        />
      )}
      {actions && (
        <Modal title={caption(w.entity, actions)} close={() => setActions(undefined)}>
          <div className="row-action-stack">
            {rowOperations.map(
              ([m, title, Icon]) =>
                w.operations[m] &&
                (!postList || (!trash && (m==='get' ? rights?.canGet : m==='update' && rights?.canEdit))) &&
                (m === 'get' || canWrite) && (
                  <Button
                    key={m}
                    variant={m === 'delete' ? 'danger' : 'outline'}
                    className={m === 'delete' ? 'row-action-delete' : undefined}
                    onClick={() => {
                      invoke(m,actions)
                      setActions(undefined)
                    }}
                  >
                    <Icon aria-hidden="true" />
                    {title}
                  </Button>
                ),
            )}
            {postList && !trash && canCreate && rights?.canGet && <>
              <Button disabled={copy.isPending} onClick={()=>copy.mutate(actions.oid)}>
                <Copy aria-hidden="true" />
                {t('글 복사','Copy as draft')}
              </Button>
              <ErrorText error={copy.error}/>
            </>}
            {related.map((item) => {
              const Icon = relatedActionIcons.get(item.widget.entity) ?? ListTree
              return (
                <Button
                  key={item.widget.id}
                  onClick={() => {
                    jump('panel-'+item.widget.id,actions)
                    setActions(undefined)
                  }}
                >
                  <Icon aria-hidden="true" />
                  {item.title}
                </Button>
              )
            })}
            {canWrite && tree && (
              <Button
                onClick={() => {
                  setEdit({ mode: 'create', row: { parentOid: actions.oid, groupType: actions.groupType } })
                  setActions(undefined)
                }}
              >
                <ListPlus aria-hidden="true" />
                하위 추가
              </Button>
            )}
            {canCommand &&
              eventList.map((cmd) => (
                <Button
                  key={cmd.name}
                  onClick={() => {
                    jump('command-'+cmd.name,actions)
                    setActions(undefined)
                  }}
                >
                  <Zap aria-hidden="true" />
                  {cmd.label}
                </Button>
              ))}
            {w.entity === 'CorpCompany' && (
              <Button onClick={() => void companySelect(actions)}>
                <Building2 aria-hidden="true" />
                회사 선택
              </Button>
            )}
            {w.entity === 'HrGroupUser' && (
              <Button
                onClick={() => {
                  setEdit({
                    mode: 'get',
                    row: { oid: actions.userOid },
                    widget: s.widgets.find((x) => x.id === 'ViewModal_HrUser'),
                  })
                  setActions(undefined)
                }}
              >
                <ContactRound aria-hidden="true" />
                사용자 상세
              </Button>
            )}
            {['FlmFile', 'FlmFileItem'].includes(w.entity) &&
              ([['view', Eye], ['download', Download]] as const).map(([k, Icon]) => (
                <a
                  key={k}
                  className="inline-flex items-center gap-1.5 rounded-[var(--control-radius)] border border-line bg-card px-3 py-2 font-medium hover:bg-muted"
                  target="_blank"
                  rel="noopener noreferrer"
                  href={
                    base +
                    '/api/' +
                    (w.entity === 'FlmFile' ? 'files' : 'attach') +
                    '/' +
                    k +
                    '/' +
                    encodeURIComponent(value(actions.oid))
                  }
                >
                  <Icon aria-hidden="true" />
                  {k}
                </a>
              ))}
          </div>
        </Modal>
      )}
      {child && (
        <Modal
          title={child.title}
          close={() => {
            openChild(undefined)
            refresh()
          }}
        >
          {child.widget.entity === 'FlmFileItem' && (
            <Upload entity="FlmAttach" parent={child.row} done={refresh} />
          )}
          <Panel
            screen={{ ...s, columns: undefined, search: undefined }}
            widget={child.widget}
            parent={child.row}
            select={() => {}}
          />
        </Modal>
      )}
      {command?.name === 'publicationCmsContent' ? (
        <Publication oid={value(command.row.oid)} close={() => setCommand(undefined)} done={refresh} />
      ) : command && (
        <Command
          {...command}
          close={() => setCommand(undefined)}
          done={() => {
            check([])
            refresh()
          }}
        />
      )}
    </section>
  )
}
