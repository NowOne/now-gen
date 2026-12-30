import { useLayoutEffect, useMemo, useRef } from 'react'
import { createPortal } from 'react-dom'
import { TabulatorFull } from 'tabulator-tables'
import 'tabulator-tables/dist/css/tabulator.min.css'
import type { GridContent } from './Grid'

// Tabulator가 셀의 크기와 배치를 맡고 입력·권한·저장 동작은 공통 React 컴포넌트가 관리한다.
export default function EditableGrid({ columns, rows }: GridContent) {
  const element = useRef<HTMLDivElement>(null)
  const slots = useMemo(() => Array.from({length: rows.length + 1}, () =>
    Array.from({length: columns.length}, () => document.createElement('div'))), [rows.length, columns.length])
  const current = useRef(rows)
  useLayoutEffect(() => { current.current = rows }, [rows])
  useLayoutEffect(() => {
    const table = new TabulatorFull(element.current!, {
      layout: 'fitColumns',
      data: slots.slice(1).map((_, id) => ({ id })),
      columns: slots[0].map((header, i) => ({
        title: '', field: 'field' + i, minWidth: 130, headerSort: false,
        titleFormatter: () => header,
        formatter: cell => slots[cell.getRow().getData().id + 1][i],
      })),
    })
    table.on('rowDblClick', (_, row) => current.current[row.getData().id].open())
    return () => { table.destroy() }
  }, [slots])
  return (
    <>
      <div ref={element} />
      {columns.map(({ title }, i) => createPortal(title, slots[0][i], 'head' + i))}
      {rows.map(({ cells }, r) => cells.map((cell, i) => createPortal(cell, slots[r + 1][i], r + ':' + i)))}
    </>
  )
}
