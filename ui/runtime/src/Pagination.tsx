import { ChevronFirst, ChevronLast, ChevronLeft, ChevronRight } from 'lucide-react'
import { t } from './network/api'
import { Button } from './ui'

type Props = {
  page: number
  size: number
  total: number
  onPage: (index: number) => void
  onSize?: (size: number) => void
}

export function Pagination({ page, size, total, onPage, onSize }: Props) {
  const pages = Math.max(1, Math.ceil(total / size))
  const start = Math.max(0, Math.min(page - 2, pages - 5))
  const numbers = Array.from({ length: Math.min(5, pages) }, (_, i) => start + i)
  return (
    <footer className="pager">
      <span>
        {total ? 1 + page * size : 0}–{Math.min(total, (page + 1) * size)} / {total}
      </span>
      {onSize && (
        <select aria-label={t('페이지 크기', 'Page size')} value={size} onChange={e => onSize(Number(e.target.value))}>
          {[...new Set([10, 20, 30, 50, 100, size])].sort((a, b) => a - b).map(n => (
            <option key={n}>{n}</option>
          ))}
        </select>
      )}
      <nav aria-label={t('페이지 이동', 'Pagination')}>
        {pages > 5 && (
          <Button aria-label={t('첫 페이지', 'First page')} disabled={!page} onClick={() => onPage(0)}>
            <ChevronFirst />
          </Button>
        )}
        <Button aria-label={t('이전', 'Previous')} disabled={!page} onClick={() => onPage(page - 1)}>
          <ChevronLeft />
        </Button>
        {numbers.map(index => (
          <Button
            key={index}
            aria-current={index === page ? 'page' : undefined}
            variant={index === page ? 'default' : 'outline'}
            onClick={() => index !== page && onPage(index)}
          >
            {index + 1}
          </Button>
        ))}
        <Button aria-label={t('다음', 'Next')} disabled={page >= pages - 1} onClick={() => onPage(page + 1)}>
          <ChevronRight />
        </Button>
        {pages > 5 && (
          <Button aria-label={t('마지막 페이지', 'Last page')} disabled={page >= pages - 1} onClick={() => onPage(pages - 1)}>
            <ChevronLast />
          </Button>
        )}
      </nav>
    </footer>
  )
}
