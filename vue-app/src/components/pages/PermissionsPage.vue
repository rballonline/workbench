<template>
  <div class="pa-6 pa-sm-8">
    <div class="text-h6 mb-4">{{ t('permissionsPage.heading') }}</div>

    <ApiErrorAlert :failure="error" />

    <v-card class="mb-6" elevation="1">
      <v-card-title class="text-subtitle-1 pa-4 pb-0">{{ t('permissionsPage.rolePermissions') }}</v-card-title>

      <v-table density="compact">
        <thead>
          <tr>
            <th>{{ t('permissionsPage.role') }}</th>
            <th v-for="p in ALL_PERMISSIONS" :key="p" class="text-caption text-center">{{ p }}</th>
          </tr>
        </thead>

        <tbody>
          <tr v-for="role in roles" :key="role.name">
            <td class="font-weight-medium">{{ role.name }}</td>

            <td v-for="p in ALL_PERMISSIONS" :key="p" class="text-center">
              <v-checkbox-btn
                :model-value="role.permissions.includes(p)"
                @update:model-value="toggleRolePermission(role, p)"
              />
            </td>
          </tr>
        </tbody>
      </v-table>
    </v-card>

    <v-card elevation="1">
      <v-card-title class="text-subtitle-1 pa-4 pb-0">{{ t('permissionsPage.userRoles') }}</v-card-title>

      <v-table density="compact">
        <thead>
          <tr>
            <th>{{ t('permissionsPage.user') }}</th>
            <th v-for="role in roles" :key="role.name" class="text-caption text-center">{{ role.name }}</th>
          </tr>
        </thead>

        <tbody>
          <tr v-for="user in users" :key="user.id">
            <td>{{ user.name }} <span class="text-caption text-medium-emphasis">({{ user.id }})</span></td>

            <td v-for="role in roles" :key="role.name" class="text-center">
              <v-checkbox-btn
                :disabled="user.id === userStore.me?.id"
                :model-value="user.roles.includes(role.name)"
                @update:model-value="toggleUserRole(user, role.name)"
              />
            </td>
          </tr>
        </tbody>
      </v-table>

      <v-card-text class="text-caption text-medium-emphasis">{{ t('permissionsPage.selfNote') }}</v-card-text>
    </v-card>
  </div>
</template>

<script setup lang="ts">
  import type { AdminRole, AdminUser, Permission } from '@shared/types'
  import { ALL_PERMISSIONS } from '@shared/types'
  import { onMounted, ref } from 'vue'
  import { useI18n } from 'vue-i18n'
  import ApiErrorAlert from '@/components/ApiErrorAlert.vue'
  import { type ApiFailure, classifyError, useApi } from '@/composables/useApi'
  import { useUserStore } from '@/stores/useUserStore'

  const { t } = useI18n()
  const api = useApi()
  const userStore = useUserStore()

  const users = ref<AdminUser[]>([])
  const roles = ref<AdminRole[]>([])
  const error = ref<ApiFailure | null>(null)

  async function load () {
    ;[users.value, roles.value] = await Promise.all([api.listAdminUsers(), api.listAdminRoles()])
  }

  async function run (action: () => Promise<unknown>) {
    error.value = null
    try {
      await action()
    } catch (error_) {
      error.value = classifyError(error_)
    }
  }

  function toggleUserRole (user: AdminUser, role: string) {
    const next = user.roles.includes(role) ? user.roles.filter(r => r !== role) : [...user.roles, role]
    return run(async () => {
      await api.setUserRoles(user.id, next)
      await load()
    })
  }

  async function toggleRolePermission (role: AdminRole, permission: Permission) {
    const next = role.permissions.includes(permission)
      ? role.permissions.filter(p => p !== permission)
      : [...role.permissions, permission]
    await run(async () => {
      await api.setRolePermissions(role.name, next)
      await load()
    })
    await userStore.loadMe()
  }

  onMounted(() => run(load))
</script>
