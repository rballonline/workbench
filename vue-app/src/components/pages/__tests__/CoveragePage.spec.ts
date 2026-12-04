import type { CoverageSummary } from '@shared/types'
import { flushPromises, mount } from '@vue/test-utils'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createVuetify } from 'vuetify'
import CoveragePage from '@/components/pages/CoveragePage.vue'
import i18n from '@/plugins/i18n'

function stat (covered: number, total: number) {
  return {
    covered,
    total,
    pct: Math.round((covered / total) * 1000) / 10,
  }
}

const summary: CoverageSummary = {
  generatedAt: '2026-12-04T10:00:00.000Z',
  projects: [
    {
      name: 'spring-reactive',
      tool: 'JaCoCo',
      lines: stat(90, 100),
      branches: stat(5, 10),
      groups: [{ name: 'security', lines: stat(90, 100), branches: stat(5, 10) }],
    },
    { name: 'vue-app', tool: 'Vitest (v8)', missing: true },
  ],
}

async function mountPage () {
  const wrapper = mount(CoveragePage, { global: { plugins: [createVuetify(), i18n] } })
  await flushPromises()
  return wrapper
}

describe('CoveragePage', () => {
  const fetchMock = vi.fn()

  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('shows each project with its overall line coverage and its areas', async () => {
    fetchMock.mockResolvedValue(Response.json(summary))

    const text = (await mountPage()).text()

    expect(text).toContain('spring-reactive')
    expect(text).toContain('90%')
    expect(text).toContain('90/100')
    expect(text).toContain('security')
  })

  it('says a project has no report instead of showing zeros', async () => {
    fetchMock.mockResolvedValue(Response.json(summary))

    expect((await mountPage()).text()).toContain('No report for this project yet.')
  })

  it('tells the user how to generate a report when there is none', async () => {
    fetchMock.mockResolvedValue(new Response('not found', { status: 404 }))

    expect((await mountPage()).text()).toContain('scripts/coverage.sh')
  })

  it('treats a non-JSON response (SPA fallback html) as missing', async () => {
    fetchMock.mockResolvedValue(new Response('<html></html>'))

    expect((await mountPage()).text()).toContain('scripts/coverage.sh')
  })
})
