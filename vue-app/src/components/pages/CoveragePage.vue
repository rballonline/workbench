<template>
  <div class="pa-6 pa-sm-8">
    <div class="text-h6 mb-1">{{ t('coveragePage.heading') }}</div>
    <p class="text-body-2 text-medium-emphasis mb-6">{{ t('coveragePage.intro') }}</p>

    <v-alert v-if="state === 'missing'" class="mb-6" type="info" variant="tonal">
      {{ t('coveragePage.missing') }} <code>scripts/coverage.sh</code>
    </v-alert>

    <template v-if="summary">
      <p class="text-caption text-medium-emphasis mb-4">
        {{ t('coveragePage.generated', { when: new Date(summary.generatedAt).toLocaleString() }) }}
      </p>

      <v-row class="mb-2">
        <v-col v-for="project in summary.projects" :key="project.name" cols="12" md="4">
          <v-card elevation="1" height="100%">
            <v-card-title class="text-subtitle-1 pa-4 pb-0">{{ project.name }}</v-card-title>
            <v-card-subtitle class="px-4">{{ project.tool }}</v-card-subtitle>

            <v-card-text v-if="project.missing" class="text-medium-emphasis">
              {{ t('coveragePage.noReport') }}
            </v-card-text>

            <v-card-text v-else-if="project.lines && project.branches">
              <div class="text-h4" :class="`text-${colorFor(project.lines.pct)}`">{{ project.lines.pct }}%</div>

              <div class="text-caption text-medium-emphasis mb-2">
                {{ t('coveragePage.lines') }} {{ project.lines.covered }}/{{ project.lines.total }}
              </div>

              <v-progress-linear :color="colorFor(project.lines.pct)" height="8" :model-value="project.lines.pct" rounded />

              <div class="text-caption text-medium-emphasis mt-2">
                {{ t('coveragePage.branches') }} {{ project.branches.pct }}%
                ({{ project.branches.covered }}/{{ project.branches.total }})
              </div>
            </v-card-text>
          </v-card>
        </v-col>
      </v-row>

      <v-card
        v-for="project in withGroups"
        :key="project.name"
        class="mt-6"
        elevation="1"
      >
        <v-card-title class="text-subtitle-1 pa-4 pb-0">{{ project.name }}</v-card-title>

        <v-table density="compact">
          <thead>
            <tr>
              <th>{{ t('coveragePage.group') }}</th>
              <th style="width: 40%">{{ t('coveragePage.lines') }}</th>
              <th class="text-end">{{ t('coveragePage.branches') }}</th>
            </tr>
          </thead>

          <tbody>
            <tr v-for="group in project.groups" :key="group.name">
              <td>{{ group.name }}</td>

              <td>
                <div class="d-flex align-center ga-3">
                  <v-progress-linear
                    :color="colorFor(group.lines.pct)"
                    height="6"
                    :model-value="group.lines.pct"
                    rounded
                  />

                  <span class="text-caption" style="min-width: 7.5em">
                    {{ group.lines.pct }}% ({{ group.lines.covered }}/{{ group.lines.total }})
                  </span>
                </div>
              </td>

              <td class="text-end text-caption">{{ group.branches.pct }}%</td>
            </tr>
          </tbody>
        </v-table>
      </v-card>
    </template>
  </div>
</template>

<script setup lang="ts">
  import type { CoverageProject, CoverageSummary } from '@shared/types'
  import { computed, onMounted, ref } from 'vue'
  import { useI18n } from 'vue-i18n'

  const { t } = useI18n()

  const summary = ref<CoverageSummary | null>(null)
  const state = ref<'loading' | 'ready' | 'missing'>('loading')

  const withGroups = computed(() =>
    (summary.value?.projects ?? []).filter(
      (p): p is CoverageProject & { groups: NonNullable<CoverageProject['groups']> } =>
        !p.missing && !!p.groups?.length,
    ),
  )

  function colorFor (pct: number) {
    if (pct >= 80) return 'success'
    if (pct >= 50) return 'warning'
    return 'error'
  }

  onMounted(async () => {
    try {
      const res = await fetch('/coverage-summary.json')
      // A dev server answers unknown paths with index.html, so check it really is JSON.
      summary.value = res.ok ? ((await res.json()) as CoverageSummary) : null
    } catch {
      summary.value = null
    }
    state.value = summary.value ? 'ready' : 'missing'
  })
</script>
