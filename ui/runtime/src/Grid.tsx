import { lazy, Suspense, useLayoutEffect, useRef, type ReactNode } from 'react'
import DataTable from 'datatables.net'
import { gridEngine, gridOptions } from './domain/grid'

const EditableGrid = lazy(() => import('./EditableGrid'))
const options = gridOptions(document.documentElement.dataset.gridEngines)
export type GridContent = {
  columns: { label?: string; sort?: 'ascending' | 'descending'; title: ReactNode }[]
  rows: { oid: string; cells: ReactNode[]; open: () => void }[]
}

// 정렬·검색·페이징은 공통 서버 계약으로 처리한다. 같은 표를 엔진과 React가 중복 정렬하지 않는다.
export function ListGrid({ columns, rows, pick = false }: GridContent & { pick?: boolean }) {
  const element = useRef<HTMLTableElement>(null)
  useLayoutEffect(() => {
    const table = new DataTable(element.current!, {
      ordering: false, searching: false, paging: false, info: false, autoWidth: false,
    })
    return () => { table.destroy() }
  }, [])
  return (
    <div>
      <table className="records" ref={element}>
        <thead>
          <tr>{columns.map((column, i) => <th key={i} aria-sort={column.sort}>{column.title}</th>)}</tr>
        </thead>
        <tbody>
          {rows.map(({ oid, cells, open }, index) => (
            <tr key={index} data-oid={oid} onClick={pick ? open : undefined} onDoubleClick={pick ? undefined : open}>
              {cells.map((cell, i) => <td key={i} data-label={columns[i].label}>{cell}</td>)}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}

export function CmGrid({ route, kind, ...content }: GridContent & { route: string; kind: string }) {
  const engine = gridEngine(route, kind, options)
  const key = content.columns.length + ':' + content.rows.length
  return (
    <div className="scroll" data-grid-engine={engine}>
      {engine === 'datatables' ? <ListGrid key={key} {...content} /> : (
        <Suspense fallback={<div aria-busy="true" />}>
          <EditableGrid key={key} {...content} />
        </Suspense>
      )}
    </div>
  )
}
