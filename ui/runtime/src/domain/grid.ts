type GridOptions = {
  screens?: Record<string, string>
  solution?: string
  types?: Record<string, string>
}

export function gridEngine(route: string, kind: string, options: GridOptions) {
  const candidates = [options.screens?.[route], options.solution, options.types?.[kind]]
  for (const engine of candidates) {
    if (engine === 'datatables' || engine === 'tabulator') return engine
  }
  return kind === 'InputGrid' ? 'tabulator' : 'datatables'
}

export function gridOptions(json?: string): GridOptions {
  if (!json) return {}
  try {
    return JSON.parse(json) ?? {}
  } catch {
    return {}
  }
}

// 미등록 화면의 페이지 이동은 명시적 확인을 거친다.
export function pagePolicy(route: string, json?: string) {
  try {
    const mode = JSON.parse(json || '{}')?.[route]
    if (mode === 'keep' || mode === 'block' || mode === 'save') return mode
  } catch {
    return 'confirm'
  }
  return 'confirm'
}
