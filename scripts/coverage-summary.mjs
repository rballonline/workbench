#!/usr/bin/env node
// Folds the four coverage reports into one coverage-summary.json that the Coverage page in
// both front ends reads. Run scripts/coverage.sh to produce the reports first.
import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { dirname, relative, resolve, sep } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')

const pct = (covered, total) => (total === 0 ? 100 : Math.round((covered / total) * 1000) / 10)
const stat = (covered, total) => ({ covered, total, pct: pct(covered, total) })

function summarize (name, tool, groups) {
  const list = [...groups.entries()]
    .map(([group, g]) => ({ name: group, lines: stat(g.lc, g.lt), branches: stat(g.bc, g.bt) }))
    .sort((a, b) => a.name.localeCompare(b.name))
  const sum = key => list.reduce((acc, g) => [acc[0] + g[key].covered, acc[1] + g[key].total], [0, 0])
  const [lc, lt] = sum('lines')
  const [bc, bt] = sum('branches')
  return { name, tool, lines: stat(lc, lt), branches: stat(bc, bt), groups: list }
}

const bucket = () => ({ lc: 0, lt: 0, bc: 0, bt: 0 })

function fromJacoco (name, pkgPrefix) {
  const file = resolve(root, `${name}/build/reports/jacoco/jacocoFullReport/jacocoFullReport.csv`)
  if (!existsSync(file)) return { name, tool: 'JaCoCo', missing: true }
  const [header, ...rows] = readFileSync(file, 'utf8').trim().split('\n').map(l => l.split(','))
  const col = Object.fromEntries(header.map((h, i) => [h, i]))
  const groups = new Map()
  for (const r of rows) {
    const pkg = r[col.PACKAGE].replace(pkgPrefix, '') || '(root)'
    const g = groups.get(pkg) ?? bucket()
    g.lc += +r[col.LINE_COVERED]
    g.lt += +r[col.LINE_COVERED] + +r[col.LINE_MISSED]
    g.bc += +r[col.BRANCH_COVERED]
    g.bt += +r[col.BRANCH_COVERED] + +r[col.BRANCH_MISSED]
    groups.set(pkg, g)
  }
  return summarize(name, 'JaCoCo', groups)
}

function fromVitest (name, dir, srcPrefix) {
  const file = resolve(root, dir, 'coverage/coverage-summary.json')
  if (!existsSync(file)) return { name, tool: 'Vitest (v8)', missing: true }
  const data = JSON.parse(readFileSync(file, 'utf8'))
  const base = resolve(root, dir, srcPrefix)
  const groups = new Map()
  for (const [path, s] of Object.entries(data)) {
    if (path === 'total') continue
    const parts = relative(base, path).split(sep)
    const group = parts.length > 1 ? parts.slice(0, Math.min(2, parts.length - 1)).join('/') : '(root)'
    const g = groups.get(group) ?? bucket()
    g.lc += s.lines.covered
    g.lt += s.lines.total
    g.bc += s.branches.covered
    g.bt += s.branches.total
    groups.set(group, g)
  }
  return summarize(name, 'Vitest (v8)', groups)
}

const summary = {
  generatedAt: new Date().toISOString(),
  projects: [
    fromJacoco('spring-reactive', /^com\.tiltedev\.springreactive\.?/),
    fromJacoco('spring-mvc', /^com\.tiltedev\.springmvc\.?/),
    fromVitest('vue-app', 'vue-app', 'src'),
    fromVitest('angular-app', 'angular-app', 'src/app'),
  ],
}

for (const out of ['vue-app/public/coverage-summary.json', 'angular-app/src/assets/coverage-summary.json']) {
  const target = resolve(root, out)
  mkdirSync(dirname(target), { recursive: true })
  writeFileSync(target, `${JSON.stringify(summary, null, 2)}\n`)
}

for (const p of summary.projects) {
  console.log(p.missing ? `${p.name}: no report found` : `${p.name}: ${p.lines.pct}% lines (${p.lines.covered}/${p.lines.total})`)
}
