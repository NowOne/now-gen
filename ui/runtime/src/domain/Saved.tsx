import { Pagination } from '../Pagination'
import { ViewSettings } from './ViewSettings'
import { compileStudio, studioInput } from './studio'
import { useState, type ReactNode } from 'react'
import { SlidersHorizontal } from 'lucide-react'
import { useMutation, useQuery } from '@tanstack/react-query'
import { z } from 'zod'
import { type Row, type Screen, fields } from '../contracts'
import { admin, load, request, t } from '../network/api'
import { Button, Modal, ErrorText } from '../ui'
import { format, label, value } from './policy'
import sources from '../data/sources.json'
import templates from '../data/templates.json'

const endpoint = admin + '/api/a2ui'
const route = z.string().regex(/^[a-z][a-z0-9-]{0,63}$/)
const widget = z.object({
  id: z.string(),
  component: z.string(),
  dataSource: z.string(),
  columns: z.array(z.string()),
  pageSize: z.number().int().min(1).max(1000).optional(),
  binding: z.object({ source: z.string(), filter: z.record(z.string(), z.string()) }).optional(),
  bindDepartment: z.string().optional(),
  filter: z
    .object({
      field: z.string(),
      minLength: z.number().optional(),
      maxLength: z.number().optional(),
      required: z.boolean().optional(),
    })
    .optional(),
  highlight: z.object({ field: z.string(), op: z.string(), value: z.unknown() }).optional(),
})
const independent = z.object({
  title: z.string(),
  format: z.enum(['nowone.page/1', 'nowone.page/2']),
  layout: z.enum(['Row', 'Column']),
  widgets: z.array(widget),
})
type Spec = z.infer<typeof independent>
type Saved = { slug: string; source: string; revision: number; spec: Row }
type Version = { revision: number; title: string; slug: string; published?: boolean; status?: string }
export function restoreScreen(s: Screen, spec: Row) {
  const data = z
    .object({
      title: z.string().optional(),
      widgets: z.array(z.object({ id: z.string(), pageSize: z.number().int().min(1).max(1000).optional() })),
      body: z.object({ component: z.enum(['Row', 'Column']), children: z.array(z.string()) }).optional(),
    })
    .parse(spec)
  const grid = data.widgets.find((w) => w.id.startsWith('Grid_'))
  if (!data.widgets.every((w) => s.widgets.some((x) => x.id === w.id))) throw Error('다른 화면의 위젯')
  return {
    ...s,
    title: data.title ?? s.title,
    pageSize: grid?.pageSize ?? s.pageSize,
    direction: data.body?.component,
    reverse: data.body ? data.body.children[0] !== s.primary : s.reverse,
  }
}
function ReadWidget({
  item,
  sourceRow,
  select,
}: {
  item: Spec['widgets'][number]
  sourceRow?: Row
  select: (row?: Row) => void
}) {
  const source = sources[item.dataSource as keyof typeof sources]
  const [page, setPage] = useState(0),
    [term, setTerm] = useState(''),
    [modal, setModal] = useState(true)
  const form = item.component === 'A2FormUI'
  const view = ['A2ViewUI', 'A2ModalUI'].includes(item.component)
  const map: Record<string, string> = item.binding?.filter ?? (item.bindDepartment ? { groupOid: 'oid' } : {})
  const params = Object.fromEntries(Object.entries(map).map(([k, v]) => [k, sourceRow?.[v]]))
  const bound = Boolean(item.binding || item.bindDepartment)
  const [size, setSize] = useState(item.pageSize ?? 10)
  const filters = {
    ...(term && item.filter ? { [item.filter.field]: term } : {}),
    ...params,
    ...source.fixedFilters,
  }
  const q = useQuery({
    queryKey: ['source', item.dataSource, filters, page, size],
    enabled: !form && (!bound || Boolean(sourceRow)),
    queryFn: ({ signal }) =>
      load(
        source.operation,
        {
          searchParam: {
            size,
            page,
            needPage: true,
            columnList: Object.entries(filters)
              .filter(([, v]) => value(v))
              .map(([column, keyword]) => ({ column, keyword: value(keyword), opType: 'EQUAL' })),
          },
        },
        signal,
      ),
  })
  const cols = item.columns
    .map((k) => fields[source.entity].find((f) => f.name === k))
    .filter((f) => f !== undefined)
  if (bound && !sourceRow) return <div className="panel empty">앞 항목을 선택하세요.</div>
  const rows = q.data?.list ?? []
  const details = (
    <dl className="details p-4">
      {cols.map((f) => (
        <div key={f.name}>
          <dt>{label(f)}</dt>
          <dd>{format(rows[0] ?? {}, f, source.entity)}</dd>
        </div>
      ))}
    </dl>
  )
  return (
    <section className="panel">
      <h2 className="panel-head">{source.label}</h2>
      {(form || item.filter) && (
        <form
          className="filters"
          onSubmit={(e) => {
            e.preventDefault()
            const input = Object.fromEntries(new FormData(e.currentTarget))
            setPage(0)
            if (form) select(input)
            else {
              select(undefined)
              const next = value(input[item.filter!.field])
              if (page === 0 && next === term) void q.refetch()
              setTerm(next)
            }
          }}
        >
          {(form ? item.columns : [item.filter!.field]).map((k) => (
            <label key={k}>
              {fields[source.entity].find((f) => f.name === k)?.label ?? k}
              <input
                name={k}
                required={item.filter?.required}
                minLength={item.filter?.minLength}
                maxLength={item.filter?.maxLength}
              />
            </label>
          ))}
          <Button variant="default" type="submit">
            검색
          </Button>
        </form>
      )}
      <ErrorText error={q.error} />
      {!form &&
        (view ? (
          item.component === 'A2ModalUI' ? (
            modal ? (
              <Modal close={() => setModal(false)} title={source.label}>
                {details}
              </Modal>
            ) : (
              <Button onClick={() => setModal(true)}>상세</Button>
            )
          ) : (
            details
          )
        ) : (
          <>
            <div className="scroll">
              <table>
                <thead>
                  <tr>
                    {cols.map((f) => (
                      <th key={f.name}>{label(f)}</th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {rows.map((r, i) => (
                    <tr key={i} onClick={() => select(r)}>
                      {cols.map((f, j) => {
                        const text = format(r, f, source.entity),
                          h = item.highlight,
                          highlight =
                            h?.field === f.name &&
                            (h.op === 'contains' ? text.includes(value(h.value)) : text === value(h.value))
                        return (
                          <td key={f.name}>
                            {j === 0 ? (
                              <button
                                className="text-link"
                                onClick={(e) => {
                                  e.stopPropagation()
                                  select(r)
                                }}
                              >
                                {highlight ? <mark>{text}</mark> : text}
                              </button>
                            ) : (
                              text
                            )}
                          </td>
                        )
                      })}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination
              page={page}
              size={size}
              total={q.data?.total ?? 0}
              onSize={next => {
                select(undefined)
                setSize(next)
                setPage(0)
              }}
              onPage={index => {
                select(undefined)
                setPage(index)
              }}
            />
          </>
        ))}
    </section>
  )
}
function Report({ spec }: { spec: Spec }) {
  const [selected, set] = useState<Record<string, Row | undefined>>({})
  return (
    <>
      <h1>{spec.title}</h1>
      <div className={'workspace ' + spec.layout}>
        {spec.widgets.map((w) => {
          const parent = selected[w.binding?.source ?? w.bindDepartment ?? '']
          return (
            <ReadWidget
              key={w.id + JSON.stringify(parent)}
              item={w}
              sourceRow={parent}
              select={(r) => {
                const next = { ...selected, [w.id]: r },
                  changed = new Set([w.id])
                for (const other of spec.widgets)
                  if (changed.has(other.binding?.source ?? other.bindDepartment ?? '')) {
                    delete next[other.id]
                    changed.add(other.id)
                  }
                set(next)
              }}
            />
          )
        })}
      </div>
    </>
  )
}
export function SavedWorkspace({
  screen,
  initial,
  render,
}: {
  screen: Screen
  initial?: Saved
  render: (s: Screen) => ReactNode
}) {
  const original: Row = templates[screen.route as keyof typeof templates] ?? {}
  const [inputMode, setInputMode] = useState('JSON')
  const [spec, setSpec] = useState<Row | undefined>(initial?.spec)
  const [text, write] = useState(JSON.stringify(initial?.spec ?? original, null, 2))
  const [slug, setSlug] = useState(initial?.slug ?? ''),
    [revision, setRevision] = useState(initial?.revision ?? 0)
  const [open, setOpen] = useState(new URLSearchParams(location.search).get('editor') === 'json')
  const [history, setHistory] = useState<Version[]>([])
  const [editSource, setEditSource] = useState(initial?.source ?? screen.route)
  const pages = useQuery<Version[]>({
    queryKey: ['pages'],
    queryFn: () => request(endpoint + '/manage'),
    enabled: open,
  })
  const operation = useMutation({
    mutationFn: async (action: string) => {
      const source = editSource
      if (action === 'reset') {
        setEditSource(initial?.source ?? screen.route)
        setSlug(initial?.slug ?? '')
        setRevision(initial?.revision ?? 0)
        setSpec(undefined)
        write(JSON.stringify(original, null, 2))
        return
      }
      if (['preview', 'draft', 'save'].includes(action)) {
        const input = inputMode === 'Express' ? await compileStudio(text,screen) : JSON.parse(text)
        const candidate = studioInput(input, screen)
        if (candidate.format) independent.parse(candidate)
        else restoreScreen(screen, candidate)
        const body = JSON.stringify({ source, revision, spec: candidate })
        const address =
          action === 'preview'
            ? '/validate'
            : '/pages/' + route.parse(slug) + '?draft=' + (action === 'draft')
        const response = await request(endpoint + address, { method: 'POST', body })
        if (response) setRevision(response.revision)
        setSpec(candidate)
      } else if (action.startsWith('edit/')) {
        const key = route.parse(action.slice(5))
        const current = pages.data?.find(p=>p.slug===key)
        if (!current) throw Error('현재 버전을 새로고침하세요.')
        const version: Saved = await request(endpoint+'/pages/'+key+'/history/'+current.revision)
        if (!version.spec.format && (version.source !== screen.route)) throw Error('원본 메뉴에서 편집하세요. '+version.source)
        setEditSource(version.source)
        setSlug(key)
        setRevision(version.revision)
        setSpec(version.spec)
        write(JSON.stringify(version.spec,null,2))
      } else if (action.startsWith('history/')) {
        const key = route.parse(action.slice(8))
        setHistory(
          (await request(endpoint + '/pages/' + key + '/history')).map((v: number) => ({ revision: v, slug: key })),
        )
      } else {
        if (!confirm('해당 버전의 변경을 적용할까요?')) return
        const changed = await request(endpoint + '/pages/' + action, { method: 'POST' })
        if(changed?.slug===slug){
          setRevision(changed.revision)
          if(action.includes('/restore/')){
            const latest: Saved=await request(endpoint+'/pages/'+slug+'/history/'+changed.revision)
            write(JSON.stringify(latest.spec,null,2))
            setSpec(latest.spec)
            setEditSource(latest.source)
          }
        }
        setHistory([])
      }
      if (open) await pages.refetch()
    },
  })
  const act = (a: string) => operation.mutate(a)
  const parsed: Row | null = (() => {
    try { return JSON.parse(text) } catch { return null }
  })()
  function editTitle(title: string) {
    if (parsed) write(JSON.stringify({ ...parsed,title }, null, 2))
  }
  const print = spec?.format ? independent.safeParse(spec) : null
  return (
    <>
      <div className="flex justify-end float-right mb-2">
        <Button aria-expanded={open} onClick={() => setOpen(!open)}>
          <SlidersHorizontal />
          {t('화면 관리', 'Manage views')}
        </Button>
      </div>
      {open && (
        <section className="panel p-4 mb-4">
          <div className="flex flex-wrap gap-2 mb-3">
            {pages.data?.map((p) => (
              <details key={p.slug}>
                <summary>
                  {p.title} · v{p.revision}
                </summary>
                {p.published && (
                  <a data-saved className="text-link" href={admin + '/a2ui/' + p.slug}>
                    열기
                  </a>
                )}
                <Button onClick={() => act('edit/' + p.slug)}>{p.status==='DRAFT'?'임시 저장본 편집':'편집'}</Button>
                <Button onClick={() => act('history/' + p.slug)}>이력</Button>
                <Button
                  onClick={() => {
                    const target = prompt('복사할 경로')
                    if (target && route.safeParse(target).success)
                      act(p.slug + '/copy/' + target + '?current=' + p.revision)
                  }}
                >
                  복사
                </Button>
                {p.published && (
                  <Button onClick={() => act(p.slug + '/unpublish?current=' + p.revision)}>게시 해제</Button>
                )}
              </details>
            ))}
          </div>
          {history.map((h) => (
            <Button
              key={h.slug+'-'+h.revision}
              onClick={() =>
                act(
                  h.slug +
                    '/restore/' +
                    h.revision +
                    '?current=' +
                    pages.data?.find((p) => p.slug === h.slug)?.revision,
                )
              }
            >
              v{h.revision} 복원
            </Button>
          ))}
          <div className="flex flex-wrap gap-3 mb-3">
            <label>{t('입력 방식','Input format')}
              <select value={inputMode} onChange={event => setInputMode(event.target.value)}>
                <option>JSON</option>
                <option>Express</option>
                {document.documentElement.dataset.studioAi === 'true' && <option value="AI">AI JSON</option>}
              </select>
            </label>
            {inputMode !== 'Express' && parsed && !parsed.createSurface && (
              <label>{t('화면 제목','Page title')}
                <input value={value(parsed.title)} onChange={event => editTitle(event.target.value)} />
              </label>
            )}
          </div>
          <textarea
            aria-label="Page JSON"
            rows={8}
            className="font-mono"
            value={text}
            onChange={(e) => write(e.target.value)}
          />
          <fieldset disabled={operation.isPending} className="flex flex-wrap items-center gap-2">
            <input
              className="max-w-56"
              aria-label="Page URL"
              placeholder="부여할 경로"
              value={slug}
              onChange={(e) => {
                setSlug(e.target.value)
                setRevision(e.target.value === initial?.slug ? initial.revision : 0)
              }}
            />
            <Button onClick={() => act('preview')}>적용</Button>
            <Button onClick={() => act('reset')}>복원</Button>
            <Button onClick={() => act('draft')}>임시 저장</Button>
            <Button variant="default" onClick={() => act('save')}>
              게시
            </Button>
            {revision > 0 && <span>v{revision}</span>}
          </fieldset>
          <ErrorText error={operation.error ?? pages.error} />
        </section>
      )}
      {print ? (
        print.success ? (
          <Report key={JSON.stringify(spec)} spec={print.data} />
        ) : (
          <ErrorText error={print.error} />
        )
      ) : (
        <ViewSettings screen={spec ? restoreScreen(screen, spec) : screen} render={render} />
      )}
    </>
  )
}
