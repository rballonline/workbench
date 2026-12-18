import type * as useApiModule from '@/composables/useApi'
import type { AdminRole, AdminUser, Location } from '@shared/types'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createVuetify } from 'vuetify'
import PermissionsPage from '@/components/pages/PermissionsPage.vue'
import { ApiError } from '@/composables/useApi'
import i18n from '@/plugins/i18n'
import { useUserStore } from '@/stores/useUserStore'

const api = {
  listAdminUsers: vi.fn(),
  listAdminRoles: vi.fn(),
  listAdminLocations: vi.fn(),
  setUserLocations: vi.fn(),
  setUserRoles: vi.fn(),
  setRolePermissions: vi.fn(),
  getMe: vi.fn(),
}
vi.mock('@/composables/useApi', async importOriginal => ({
  ...(await importOriginal<typeof useApiModule>()),
  useApi: () => api,
}))

const users: AdminUser[] = [
  { id: 'alice', name: 'Alice Admin', roles: ['ADMIN'], locations: [{ id: 1, name: 'Europe' }] },
  { id: 'bob', name: 'Bob Viewer', roles: ['VIEWER'], locations: [] },
]
const locations: Location[] = [
  { id: 1, name: 'Europe' },
  { id: 2, name: 'Asia' },
]
const roles: AdminRole[] = [
  { name: 'ADMIN', permissions: ['DESTINATION_READ', 'PERMISSIONS_MANAGE'] },
  { name: 'VIEWER', permissions: ['DESTINATION_READ'] },
]

async function mountPage () {
  const wrapper = mount(PermissionsPage, {
    global: { plugins: [createVuetify(), i18n] },
  })
  await flushPromises()
  return wrapper
}

describe('PermissionsPage', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    for (const fn of Object.values(api)) {
      fn.mockReset()
    }
    api.listAdminUsers.mockResolvedValue(users)
    api.listAdminRoles.mockResolvedValue(roles)
    api.listAdminLocations.mockResolvedValue(locations)
    api.setUserLocations.mockResolvedValue(undefined)
    api.setUserRoles.mockResolvedValue(undefined)
    api.setRolePermissions.mockResolvedValue(undefined)
    api.getMe.mockResolvedValue({ id: 'alice', name: 'Alice', roles: ['ADMIN'], permissions: [], locationIds: [] })
    useUserStore().me = { id: 'alice', name: 'Alice', roles: ['ADMIN'], permissions: ['PERMISSIONS_MANAGE'], locationIds: [1] }
  })

  it('lists every user and role', async () => {
    const wrapper = await mountPage()

    expect(wrapper.text()).toContain('Alice Admin')
    expect(wrapper.text()).toContain('Bob Viewer')
    expect(wrapper.text()).toContain('VIEWER')
  })

  it('disables the signed-in user\'s own role checkboxes', async () => {
    const wrapper = await mountPage()

    const rows = wrapper.findAll('tbody')[1].findAll('tr')
    expect(rows[0].find('input').attributes('disabled')).toBeDefined()
    expect(rows[1].find('input').attributes('disabled')).toBeUndefined()
  })

  it('saves a changed user role and reloads', async () => {
    const wrapper = await mountPage()

    const bobRow = wrapper.findAll('tbody')[1].findAll('tr')[1]
    await bobRow.findAll('input')[0].setValue(true)
    await flushPromises()

    expect(api.setUserRoles).toHaveBeenCalledWith('bob', ['VIEWER', 'ADMIN'])
    expect(api.listAdminUsers).toHaveBeenCalledTimes(2)
  })

  it('saves a changed role permission and refreshes /me', async () => {
    const wrapper = await mountPage()

    const viewerRow = wrapper.findAll('tbody')[0].findAll('tr')[1]
    await viewerRow.findAll('input')[1].setValue(true)
    await flushPromises()

    expect(api.setRolePermissions).toHaveBeenCalledWith('VIEWER', ['DESTINATION_READ', 'DESTINATION_WRITE'])
    expect(api.getMe).toHaveBeenCalled()
  })

  it('shows the server error when a save is rejected', async () => {
    api.setUserRoles.mockRejectedValue(new ApiError(400, 'You cannot change your own roles'))
    const wrapper = await mountPage()

    const bobRow = wrapper.findAll('tbody')[1].findAll('tr')[1]
    await bobRow.findAll('input')[0].setValue(true)
    await flushPromises()

    expect(wrapper.text()).toContain('You cannot change your own roles')
  })

  it('shows each user\'s assigned locations as checked', async () => {
    const wrapper = await mountPage()

    const rows = wrapper.findAll('tbody')[2].findAll('tr')
    expect(rows[0].findAll('input')[0].element.checked).toBe(true)
    expect(rows[0].findAll('input')[1].element.checked).toBe(false)
    expect(rows[1].findAll('input')[0].element.checked).toBe(false)
  })

  it('saves a changed user location, reloads and refreshes /me', async () => {
    const wrapper = await mountPage()

    const bobRow = wrapper.findAll('tbody')[2].findAll('tr')[1]
    await bobRow.findAll('input')[1].setValue(true)
    await flushPromises()

    expect(api.setUserLocations).toHaveBeenCalledWith('bob', [2])
    expect(api.listAdminUsers).toHaveBeenCalledTimes(2)
    expect(api.getMe).toHaveBeenCalled()
  })

  it('lets admins change their own locations', async () => {
    const wrapper = await mountPage()

    const aliceRow = wrapper.findAll('tbody')[2].findAll('tr')[0]
    expect(aliceRow.find('input').attributes('disabled')).toBeUndefined()
  })
})
