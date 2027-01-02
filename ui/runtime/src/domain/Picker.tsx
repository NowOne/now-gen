import { isPublicBoard } from './BoardAccess'
import { currentScope } from './recovery'
import { useEffect, useRef, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { ArrowDownUp } from 'lucide-react'
import { fields, type Row } from '../contracts'
import { ListGrid } from '../Grid'
import { Pagination } from '../Pagination'
import { load, t } from '../network/api'
import { Button, ErrorText, Modal } from '../ui'
import { caption, format, label, value } from './policy'

export function Picker({
  entity,
  choose,
  close,
  code,
  multiple = false,
}: {
  entity: string
  choose: (row: Row) => void
  close: () => void
  code?: string
  multiple?: boolean
}) {
  const [selected, setSelected] = useState(new Set<string>())
  const [collecting, setCollecting] = useState(false)
  const [failure, setFailure] = useState<unknown>()
  const request = useRef<AbortController | null>(null)
  useEffect(() => () => request.current?.abort(), [])
  const [scope] = useState(() => currentScope(document))
  const changed = () => JSON.stringify(currentScope(document)) !== JSON.stringify(scope)
  const unavailable = () => Error(t('검색 결과를 다시 확인해 주세요.', 'Check the search results again.'))
  function check(rows: Row[]) {
    if (multiple && (changed() || rows.some(row =>
      !value(row.oid) || value(row.oid).includes(',') ||
      (scope.company && row.compOid && row.compOid !== scope.company)))) throw unavailable()
    return rows
  }
  const [term, setTerm] = useState('')
  const [page, setPage] = useState(0)
  const [size, setSize] = useState(10)
  const [sort, setSort] = useState<{ column: string; order: 'ASC' | 'DESC' }>()
  const columns = fields[entity].filter(f => f.header)
  // 연락처처럼 정확히 일치해야 하는 열은 부분 검색에서 제외한다.
  const searchable = columns.filter(f => /(?:Name|Id|Title|Code|Slug|^code)$/.test(f.name))
  const searchParam = {
    needPage: true, page, size,
    columnList: code ? [{ column: 'codeType', keyword: code, opType: 'EQUAL' }] : [],
    // 검색어의 OR 조건은 직무·직급 등 원래의 코드 분류 안에서만 적용한다.
    group: term ? {
      or: true,
      columnList: searchable.map(f => ({ column: f.name, keyword: term, opType: 'LIKE_BOTH' })),
    } : undefined,
    sortList: [
      ...(sort ? [sort] : []),
      ...(multiple && sort?.column !== 'oid' ? [{column:'oid', order:'ASC'}] : []),
    ],
  }
  const q = useQuery({
    queryKey: ['picker', scope, entity, searchParam],
    queryFn: async ({ signal }) => {
      const result = await load('listWithPage' + entity, { searchParam }, signal)
      check(result.list)
      return result
    },
  })
  const list = multiple && changed() ? [] : q.data?.list ?? []
  const rows = entity === 'CmsBoard' ? list.filter(isPublicBoard) : list
  const total = multiple && changed() ? 0 : q.data?.total ?? 0
  function pick(row: Row) {
    if (collecting) return
    if (!multiple) return choose(row)
    const id = value(row.oid)
    setSelected(current => {
      const next = new Set(current)
      if (next.has(id)) next.delete(id)
      else next.add(id)
      return next
    })
  }
  async function selectResults() {
    const controller = new AbortController()
    request.current = controller
    setCollecting(true)
    setFailure(undefined)
    try {
      // 서버가 허용한 동일 검색 조건으로 전 페이지를 읽은 뒤 한 번에 반영한다.
      const ids = new Set<string>()
      for (let index = 0; index * size < total; index++) {
        const result = await load('listWithPage' + entity, {
          searchParam: { ...searchParam, page: index },
        }, controller.signal)
        if (result.total !== total || result.list.length !== Math.min(size, total - index * size)) throw unavailable()
        for (const row of check(result.list)) ids.add(value(row.oid))
      }
      if (ids.size !== total) throw unavailable()
      setSelected(ids)
    } catch (error) {
      if (!controller.signal.aborted) setFailure(error)
    } finally {
      if (!controller.signal.aborted) setCollecting(false)
    }
  }
  const searchLabel = searchable.map(label).join(' / ')
  return (
    <Modal close={close} title={t('항목 선택', 'Select record')}
      footer={multiple && (
        <div className="flex justify-end">
          <Button variant="default" disabled={changed() || !selected.size || collecting || q.isFetching || !!q.error || !!failure}
            onClick={() => changed() ? setFailure(unavailable()) : choose({ oid: [...selected].join(',') })}>
            {t('선택 완료', 'Confirm selection')} ({selected.size})
          </Button>
        </div>
      )}>
      <section className="selection-grid" aria-busy={q.isFetching || collecting}>
        <fieldset disabled={collecting} className="min-w-0">
          <form
            className="flex gap-2 mb-3"
            onSubmit={event => {
              event.preventDefault()
              event.stopPropagation()
              const keyword = String(new FormData(event.currentTarget).get('keyword') ?? '').trim()
              if (keyword === term && !page) void q.refetch()
              if (keyword !== term) setSelected(new Set())
              setFailure(undefined)
              setTerm(keyword)
              setPage(0)
            }}
          >
            <input type="search" name="keyword" aria-label={searchLabel} placeholder={searchLabel} />
            <Button variant="default" type="submit">{t('검색', 'Search')}</Button>
          </form>
          {multiple && <div className="flex flex-wrap gap-2 mb-3">
            <Button disabled={!rows.length || q.isFetching || !!q.error}
              onClick={() => setSelected(new Set([...selected, ...rows.map(row => value(row.oid))]))}>
              {t('현재 페이지 선택', 'Select this page')}
            </Button>
            <Button disabled={!total || q.isFetching || !!q.error} onClick={selectResults}>
              {collecting ? t('선택 중…', 'Selecting…') : t('검색 결과 전체 선택', 'Select all results')}
            </Button>
            <Button onClick={() => { setSelected(new Set()); setFailure(undefined) }}>
              {t('선택 해제', 'Clear selection')}
            </Button>
          </div>}
          <ErrorText error={q.error || failure} />
          {q.isPending ? <p role="status">{t('불러오는 중…', 'Loading…')}</p> : !q.error && (
            <>
              {rows.length ? (
                <div className="scroll">
                  <ListGrid
                    pick
                    key={rows.length}
                    columns={[
                      ...columns.map(field => {
                        const direction = sort?.column === field.name ? sort.order : undefined
                        return {
                          label: label(field),
                          sort: direction ? (direction === 'ASC' ? 'ascending' as const : 'descending' as const) : undefined,
                          title: (
                            <button
                              type="button"
                              disabled={field.sort === false}
                              onClick={() => {
                                setPage(0)
                                setSort({ column: field.name, order: direction === 'ASC' ? 'DESC' : 'ASC' })
                              }}
                            >
                              {label(field)}
                              {field.sort !== false && (direction ? direction === 'ASC' ? ' ↑' : ' ↓' : <ArrowDownUp />)}
                            </button>
                          ),
                        }
                      }),
                      { title: t('선택', 'Select') },
                    ]}
                    rows={rows.map(row => ({
                      oid: value(row.oid),
                      open: () => pick(row),
                      cells: [
                        ...columns.map(field => format(row, field, entity) || '—'),
                        multiple ? (
                          <input
                            type="checkbox"
                            aria-label={value(row.permName) || caption(entity, row)}
                            checked={selected.has(value(row.oid))}
                            onClick={e => e.stopPropagation()}
                            onChange={() => pick(row)}
                          />
                        ) : <Button variant="ghost">{t('선택', 'Select')}</Button>,
                      ],
                    }))}
                  />
                </div>
              ) : <p role="status">{t('조회된 항목이 없습니다.', 'No results')}</p>}
              <Pagination page={page} size={size} total={total} onPage={setPage}
                onSize={next => {
                  setSize(next)
                  setPage(0)
                }}
              />
            </>
          )}
        </fieldset>
      </section>
    </Modal>
  )
}
