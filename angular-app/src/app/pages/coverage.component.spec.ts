import { TestBed } from '@angular/core/testing';
import type { CoverageSummary } from '@shared/types';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { CoverageComponent } from './coverage.component';

const stat = (covered: number, total: number) => ({
  covered,
  total,
  pct: Math.round((covered / total) * 1000) / 10
});

const summary: CoverageSummary = {
  generatedAt: '2026-12-04T10:00:00.000Z',
  projects: [
    {
      name: 'spring-reactive',
      tool: 'JaCoCo',
      lines: stat(90, 100),
      branches: stat(5, 10),
      groups: [{ name: 'security', lines: stat(90, 100), branches: stat(5, 10) }]
    },
    { name: 'vue-app', tool: 'Vitest (v8)', missing: true }
  ]
};

describe('CoverageComponent', () => {
  const fetchMock = vi.fn();

  beforeEach(() => {
    fetchMock.mockReset();
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => vi.unstubAllGlobals());

  async function render(): Promise<string> {
    const fixture = TestBed.createComponent(CoverageComponent);
    fixture.detectChanges();
    await new Promise(resolve => setTimeout(resolve));
    fixture.detectChanges();
    return (fixture.nativeElement as HTMLElement).textContent ?? '';
  }

  it('shows each project with its overall line coverage and its areas', async () => {
    fetchMock.mockResolvedValue(new Response(JSON.stringify(summary)));

    const text = await render();

    expect(text).toContain('spring-reactive');
    expect(text).toContain('90%');
    expect(text).toContain('90/100');
    expect(text).toContain('security');
  });

  it('says a project has no report instead of showing zeros', async () => {
    fetchMock.mockResolvedValue(new Response(JSON.stringify(summary)));

    expect(await render()).toContain('No report for this project yet.');
  });

  it('tells the user how to generate a report when there is none', async () => {
    fetchMock.mockResolvedValue(new Response('not found', { status: 404 }));

    expect(await render()).toContain('scripts/coverage.sh');
  });

  it('treats a non-JSON response (SPA fallback html) as missing', async () => {
    fetchMock.mockResolvedValue(new Response('<html></html>'));

    expect(await render()).toContain('scripts/coverage.sh');
  });

  it('colours by threshold', () => {
    const c = TestBed.createComponent(CoverageComponent).componentInstance as unknown as {
      barClass(p: number): string;
    };
    expect(c.barClass(95)).toBe('bg-green-500');
    expect(c.barClass(60)).toBe('bg-amber-500');
    expect(c.barClass(10)).toBe('bg-red-500');
  });
});
