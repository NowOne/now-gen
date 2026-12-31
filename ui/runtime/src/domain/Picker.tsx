import { isPublicBoard } from './BoardAccess'
import { useState } from 'react'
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
  const [selected, setSelected] = useState<string[]>([])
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
    sortList: sort ? [sort] : [],
  }
  const q = useQuery({
    queryKey: ['picker', entity, searchParam],
    queryFn: ({ signal }) => load('listWithPage' + entity, { searchParam }, signal),
  })
  const list = q.data?.list ?? []
  const rows = entity === 'CmsBoard' ? list.filter(isPublicBoard) : list
  const total = q.data?.total ?? 0
  function pick(row: Row) {
    if (!multiple) return choose(row)
    const id = value(row.oid)
    setSelected(current => current.includes(id) ? current.filter(key => key !== id) : [...current, id])
  }
  const searchLabel = searchable.map(label).join(' / ')
  return (
    <Modal close={close} title={t('항목 선택', 'Select record')}
      footer={multiple && (
        <div className="flex justify-end">
          <Button variant="default" disabled={!selected.length} onClick={() => choose({ oid: selected.join(',') })}>
            {t('선택 완료', 'Confirm selection')} ({selected.length})
          </Button>
        </div>
      )}>
      <section className="selection-grid" aria-busy={q.isFetching}>
        <form
          className="flex gap-2 mb-3"
          onSubmit={event => {
            event.preventDefault()
            event.stopPropagation()
            const keyword = String(new FormData(event.currentTarget).get('keyword') ?? '').trim()
            if (keyword === term && !page) void q.refetch()
            setTerm(keyword)
            setPage(0)
          }}
        >
          <input type="search" name="keyword" aria-label={searchLabel} placeholder={searchLabel} />
          <Button variant="default" type="submit">{t('검색', 'Search')}</Button>
        </form>
        <ErrorText error={q.error} />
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
                      ...columns.map(field => format(row, field) || '—'),
                      multiple ? (
                        <input
                          type="checkbox"
                          aria-label={value(row.permName) || caption(entity, row)}
                          checked={selected.includes(value(row.oid))}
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
      </section>
    </Modal>
  )
}
