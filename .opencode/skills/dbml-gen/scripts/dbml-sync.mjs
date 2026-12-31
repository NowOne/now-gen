#!/usr/bin/env node
// 선택 도구. DBML 목록과 기준 스냅샷 차이만 읽는다. 실제 생성은 Gradle이 담당한다.
import fs from 'node:fs';
import path from 'node:path';
import process from 'node:process';

const DBML_DIR = path.join('database', 'dbml');
const BASELINE_REL = path.join('database', 'dbml-gen-baseline.json');

function fail(msg) {
  process.stderr.write(`dbml-sync: ${msg}\n`);
  process.exit(1);
}

function findRepoRoot(start) {
  let dir = path.resolve(start);
  for (;;) {
    if (
      fs.existsSync(path.join(dir, DBML_DIR)) &&
      fs.existsSync(path.join(dir, 'settings.gradle'))
    ) {
      return dir;
    }
    const parent = path.dirname(dir);
    if (parent === dir) return null;
    dir = parent;
  }
}

const DBML_KEYWORDS = new Set(['Indexes', 'Note', 'Ref', 'Project', 'Enum', 'TableGroup']);

function parseDbmlSettings(bracket) {
  if (!bracket) return [];
  const inner = bracket.replace(/^\[/, '').replace(/\]$/, '');
  const parts = [];
  let cur = '';
  let quote = null;
  for (let i = 0; i < inner.length; i++) {
    const c = inner[i];
    if (quote) {
      cur += c;
      if (c === '\\') cur += inner[++i] ?? '';
      else if (c === quote) quote = null;
      continue;
    }
    if (c === '"' || c === "'") {
      quote = c;
      cur += c;
      continue;
    }
    if (c === ',') {
      parts.push(cur.trim());
      cur = '';
      continue;
    }
    cur += c;
  }
  if (cur.trim()) parts.push(cur.trim());
  return parts.filter((p) => p !== '');
}

function parseDbmlFile(absPath, relPath) {
  const raw = fs.readFileSync(absPath, 'utf8');
  // strip triple quoted blocks and line comments so brace matching is stable
  let text = raw.replace(/'''[\s\S]*?'''/g, ' ');
  text = text.replace(/^\s*\/\/.*$/gm, ' ');

  const tables = new Map();

  const tableRe = /\bTable\s+([A-Za-z_][A-Za-z0-9_]*)\s*\{/g;
  let m;
  while ((m = tableRe.exec(text)) !== null) {
    const name = m[1];
    const open = text.indexOf('{', m.index);
    let depth = 0;
    let end = -1;
    for (let i = open; i < text.length; i++) {
      if (text[i] === '{') depth++;
      else if (text[i] === '}') {
        depth--;
        if (depth === 0) {
          end = i;
          break;
        }
      }
    }
    if (end === -1) continue;

    const body = text.slice(open + 1, end);
    const columns = [];
    const indexes = [];

    for (const line of body.split('\n')) {
      const t = line.trim();
      if (t === '') continue;
      if (t.startsWith('Indexes')) continue;
      if (t.startsWith('Note')) continue;

      // (col, col) [name: 'x']  -> index definition
      const idxMatch = t.match(/^\(([^)]*)\)\s*(?:\[([^\]]*)\])?$/);
      if (idxMatch) {
        indexes.push({
          columns: idxMatch[1]
            .split(',')
            .map((s) => s.trim())
            .filter((s) => s !== ''),
          settings: parseDbmlSettings(idxMatch[2] ? `[${idxMatch[2]}]` : null),
        });
        continue;
      }

      const colMatch = t.match(
        /^([A-Za-z_][A-Za-z0-9_]*)\s+([A-Za-z]+(?:\s*\([0-9,\s]*\))?)\s*(\[[^\]]*\])?\s*$/,
      );
      if (!colMatch) continue;
      const colName = colMatch[1];
      if (DBML_KEYWORDS.has(colName)) continue;
      columns.push({
        name: colName,
        type: colMatch[2].replace(/\s+/g, ''),
        settings: parseDbmlSettings(colMatch[3]),
        raw: t,
      });
    }

    tables.set(name, { name, file: relPath, columns, indexes });
  }

  const refs = [];
  const refRe =
    /^\s*Ref:\s*([A-Za-z0-9_.]+)\.([A-Za-z0-9_]+)\s*([<>-]{1,2})\s*([A-Za-z0-9_.]+)\.([A-Za-z0-9_]+)\s*(?:\[([^\]]*)\])?\s*$/gm;
  let r;
  while ((r = refRe.exec(text)) !== null) {
    refs.push({
      fromTable: r[1],
      fromColumn: r[2],
      relation: r[3],
      toTable: r[4],
      toColumn: r[5],
      settings: parseDbmlSettings(r[6] ? `[${r[6]}]` : null),
    });
  }

  return { tables, refs };
}

function loadAllDbml(root) {
  const dir = path.join(root, DBML_DIR);
  if (!fs.existsSync(dir)) fail(`DBML directory not found: ${dir}`);
  const files = fs.readdirSync(dir).filter((f) => f.toLowerCase().endsWith('.dbml')).sort();
  const tables = new Map();
  const refs = [];
  for (const f of files) {
    const abs = path.join(dir, f);
    const rel = path.join(DBML_DIR, f);
    const parsed = parseDbmlFile(abs, rel);
    for (const [name, t] of parsed.tables) {
      if (tables.has(name)) t.duplicateIn = tables.get(name).file;
      tables.set(name, t);
    }
    refs.push(...parsed.refs);
  }
  return { tables, refs, files };
}

function baselinePath(root) {
  return path.join(root, BASELINE_REL);
}

function saveBaseline(root, dbml) {
  const tables = {};
  for (const [name, t] of dbml.tables) {
    tables[name] = {
      file: t.file,
      columns: t.columns.map((c) => ({ name: c.name, type: c.type, settings: c.settings })),
      indexes: t.indexes,
    };
  }
  const payload = {
    version: 1,
    updatedAt: new Date().toISOString(),
    source: 'dbml-gen skill / dbml-sync.mjs',
    tables,
  };
  const p = baselinePath(root);
  fs.mkdirSync(path.dirname(p), { recursive: true });
  fs.writeFileSync(p, JSON.stringify(payload, null, 2) + '\n', 'utf8');
  return {
    path: path.relative(root, p),
    tableCount: Object.keys(tables).length,
    updatedAt: payload.updatedAt,
  };
}

function loadBaseline(root) {
  const p = baselinePath(root);
  if (!fs.existsSync(p)) return null;
  try {
    return JSON.parse(fs.readFileSync(p, 'utf8'));
  } catch (e) {
    fail(`baseline parse failed: ${p} (${e.message})`);
  }
}

/** What changed in the DBML since the baseline was taken. */
function diffBaseline(dbml, baseline) {
  const changed = [];
  const baseTables = baseline?.tables ?? {};

  for (const [name, t] of dbml.tables) {
    const base = baseTables[name];
    if (!base) {
      changed.push({ kind: 'table-added', table: name, file: t.file, columnCount: t.columns.length });
      continue;
    }
    const baseCols = new Map((base.columns ?? []).map((c) => [c.name, c]));
    const curCols = new Map(t.columns.map((c) => [c.name, c]));

    for (const c of t.columns) {
      const b = baseCols.get(c.name);
      if (!b) {
        changed.push({
          kind: 'column-added',
          table: name,
          file: t.file,
          column: c.name,
          type: c.type,
          settings: c.settings,
        });
        continue;
      }
      if (b.type !== c.type) {
        changed.push({
          kind: 'column-type-changed',
          table: name,
          file: t.file,
          column: c.name,
          from: b.type,
          to: c.type,
        });
      }
      const bSet = new Set((b.settings ?? []).map((s) => s.split(':')[0].trim().toLowerCase()));
      const cSet = new Set(c.settings.map((s) => s.split(':')[0].trim().toLowerCase()));
      for (const key of ['pk', 'not null', 'unique', 'increment']) {
        if (bSet.has(key) !== cSet.has(key)) {
          changed.push({
            kind: 'column-setting-changed',
            table: name,
            file: t.file,
            column: c.name,
            setting: key,
            from: bSet.has(key),
            to: cSet.has(key),
          });
        }
      }
    }
    for (const c of base.columns ?? []) {
      if (!curCols.has(c.name)) {
        changed.push({ kind: 'column-removed', table: name, file: t.file, column: c.name, type: c.type });
      }
    }

    // index changes: identify an index by its column tuple
    const baseIdx = new Map((base.indexes ?? []).map((ix) => [ix.columns.join(','), ix]));
    const curIdx = new Map(t.indexes.map((ix) => [ix.columns.join(','), ix]));
    for (const [key, ix] of curIdx) {
      const b = baseIdx.get(key);
      if (!b) {
        changed.push({
          kind: 'index-added',
          table: name,
          file: t.file,
          indexColumns: ix.columns,
          settings: ix.settings,
        });
        continue;
      }
      const bSet = new Set((b.settings ?? []).map((s) => s.split(':')[0].trim().toLowerCase()));
      const cSet = new Set((ix.settings ?? []).map((s) => s.split(':')[0].trim().toLowerCase()));
      for (const attr of ['unique']) {
        if (bSet.has(attr) !== cSet.has(attr)) {
          changed.push({
            kind: 'index-changed',
            table: name,
            file: t.file,
            indexColumns: ix.columns,
            attribute: attr,
            from: bSet.has(attr),
            to: cSet.has(attr),
          });
        }
      }
    }
    for (const [key, ix] of baseIdx) {
      if (!curIdx.has(key)) {
        changed.push({
          kind: 'index-removed',
          table: name,
          file: t.file,
          indexColumns: ix.columns,
        });
      }
    }
  }

  for (const name of Object.keys(baseTables)) {
    if (!dbml.tables.has(name)) {
      changed.push({ kind: 'table-removed', table: name, file: baseTables[name].file });
    }
  }

  return changed;
}

function parseArgs(argv) {
  const out = { _: [] };
  for (let i = 0; i < argv.length; i++) {
    const a = argv[i];
    if (a.startsWith('--')) {
      const key = a.slice(2);
      const next = argv[i + 1];
      if (next && !next.startsWith('--')) {
        out[key] = next;
        i++;
      } else {
        out[key] = true;
      }
    } else {
      out._.push(a);
    }
  }
  return out;
}

function selectTables(dbml, args) {
  if (args.table) {
    const t = String(args.table);
    if (!dbml.tables.has(t)) fail(`table not present in any DBML file: ${t}`);
    return [t];
  }
  if (args.file) {
    const f = String(args.file);
    const names = [...dbml.tables.values()].filter((t) => t.file.endsWith(f)).map((t) => t.name);
    if (!names.length) fail(`no tables found in file: ${f}`);
    return names;
  }
  return [...dbml.tables.keys()];
}

function main() {
  const args = parseArgs(process.argv.slice(2));
  const cmd = args._[0] ?? 'diff';
  const root = args.root ? path.resolve(String(args.root)) : findRepoRoot(process.cwd());
  if (!root) fail('repo root not found. pass --root <dir>.');

  const dbml = loadAllDbml(root);
  if (cmd === 'baseline') {
    if (args._[1] === 'path') return console.log(path.relative(root, baselinePath(root)));
    if (args._[1] === 'save') return console.log(JSON.stringify(saveBaseline(root, dbml), null, 2));
    fail('baseline path 또는 baseline save를 사용하세요.');
  }
  if (cmd === 'list') {
    const rows = selectTables(dbml, args).sort().map((table) => {
      const entry = dbml.tables.get(table);
      return { table, dbmlFile: entry.file, columns: entry.columns.length };
    });
    if (args.json) console.log(JSON.stringify(rows, null, 2));
    else for (const row of rows) console.log(row.table, row.dbmlFile, row.columns);
    return;
  }
  if (cmd !== 'changed' && cmd !== 'diff') fail('list, changed, diff, baseline 중 선택하세요.');
  const baseline = loadBaseline(root);
  if (!baseline) fail('비교할 DBML 기준 스냅샷이 없습니다.');
  const changes = diffBaseline(dbml, baseline).filter((change) =>
    (!args.table || change.table === args.table) &&
    (!args.file || change.file.endsWith(args.file)));
  if (args.json) console.log(JSON.stringify(changes, null, 2));
  else {
    console.log('DBML 변경 수', changes.length);
    for (const change of changes) console.log(change.table, change.kind, JSON.stringify(change));
  }
}

main();
