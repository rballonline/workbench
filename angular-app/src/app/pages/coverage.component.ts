import { Component, ChangeDetectionStrategy, OnInit, computed, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import type { CoverageProject, CoverageSummary } from '@shared/types';

@Component({
  selector: 'app-coverage',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="space-y-8">
      <div>
        <h2 class="text-3xl font-bold">Test coverage</h2>
        <p class="text-sm text-gray-600">
          Line and branch coverage from the backend (JaCoCo) and both front ends (Vitest).
        </p>
      </div>

      @if (loaded() && !summary()) {
        <div class="p-4 rounded bg-blue-50 border border-blue-200 text-blue-800 text-sm">
          No coverage report found. Generate one with <code>scripts/coverage.sh</code>
        </div>
      }

      @if (summary(); as s) {
        <p class="text-xs text-gray-500">Generated {{ s.generatedAt | date: 'medium' }}</p>

        <div class="grid gap-4 md:grid-cols-3">
          @for (project of s.projects; track project.name) {
            <div class="border rounded p-4">
              <h3 class="font-semibold">{{ project.name }}</h3>
              <p class="text-xs text-gray-500 mb-2">{{ project.tool }}</p>
              @if (project.missing || !project.lines || !project.branches) {
                <p class="text-sm text-gray-500">No report for this project yet.</p>
              } @else {
                <div class="text-4xl font-bold" [class]="textClass(project.lines.pct)">
                  {{ project.lines.pct }}%
                </div>
                <p class="text-xs text-gray-500 mb-2">
                  Lines {{ project.lines.covered }}/{{ project.lines.total }}
                </p>
                <div class="h-2 rounded bg-gray-200">
                  <div class="h-2 rounded" [class]="barClass(project.lines.pct)" [style.width.%]="project.lines.pct"></div>
                </div>
                <p class="text-xs text-gray-500 mt-2">
                  Branches {{ project.branches.pct }}% ({{ project.branches.covered }}/{{ project.branches.total }})
                </p>
              }
            </div>
          }
        </div>

        @for (project of withGroups(); track project.name) {
          <section>
            <h3 class="text-xl font-semibold mb-2">{{ project.name }}</h3>
            <table class="w-full border-collapse text-sm">
              <thead>
                <tr>
                  <th class="text-left p-2">Area</th>
                  <th class="text-left p-2 w-2/5">Lines</th>
                  <th class="text-right p-2">Branches</th>
                </tr>
              </thead>
              <tbody>
                @for (group of project.groups; track group.name) {
                  <tr class="border-t">
                    <td class="p-2">{{ group.name }}</td>
                    <td class="p-2">
                      <div class="flex items-center gap-3">
                        <div class="h-1.5 flex-1 rounded bg-gray-200">
                          <div class="h-1.5 rounded" [class]="barClass(group.lines.pct)" [style.width.%]="group.lines.pct"></div>
                        </div>
                        <span class="text-xs whitespace-nowrap">
                          {{ group.lines.pct }}% ({{ group.lines.covered }}/{{ group.lines.total }})
                        </span>
                      </div>
                    </td>
                    <td class="p-2 text-right text-xs">{{ group.branches.pct }}%</td>
                  </tr>
                }
              </tbody>
            </table>
          </section>
        }
      }
    </div>
  `
})
export class CoverageComponent implements OnInit {
  protected readonly summary = signal<CoverageSummary | null>(null);
  protected readonly loaded = signal(false);
  protected readonly withGroups = computed(() =>
    (this.summary()?.projects ?? []).filter(
      (p): p is CoverageProject & { groups: NonNullable<CoverageProject['groups']> } =>
        !p.missing && !!p.groups?.length
    )
  );

  async ngOnInit(): Promise<void> {
    try {
      const res = await fetch('/assets/coverage-summary.json');
      // A dev server answers unknown paths with index.html, so check it really is JSON.
      this.summary.set(res.ok ? ((await res.json()) as CoverageSummary) : null);
    } catch {
      this.summary.set(null);
    }
    this.loaded.set(true);
  }

  protected textClass(pct: number): string {
    return pct >= 80 ? 'text-green-600' : pct >= 50 ? 'text-amber-600' : 'text-red-600';
  }

  protected barClass(pct: number): string {
    return pct >= 80 ? 'bg-green-500' : pct >= 50 ? 'bg-amber-500' : 'bg-red-500';
  }
}
