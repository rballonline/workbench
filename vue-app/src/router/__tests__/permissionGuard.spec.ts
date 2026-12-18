import type { Me } from '@shared/types'
import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { router } from '@/router'
import { useUserStore } from '@/stores/useUserStore'

const getMe = vi.fn()
vi.mock('@/composables/useApi', () => ({ useApi: () => ({ getMe }) }))
vi.mock('@/components/pages/PermissionsPage.vue', () => ({ default: { template: '<div />' } }))
vi.mock('@/components/pages/HomePage.vue', () => ({ default: { template: '<div />' } }))

const alice: Me = {
  id: 'alice',
  name: 'Alice',
  roles: ['ADMIN'],
  permissions: ['DESTINATION_READ', 'PERMISSIONS_MANAGE'],
}
const bob: Me = { id: 'bob', name: 'Bob', roles: ['VIEWER'], permissions: ['DESTINATION_READ'], locationIds: [] }

describe('permissions route guard', () => {
  beforeEach(async () => {
    setActivePinia(createPinia())
    getMe.mockReset()
    await router.push('/')
  })

  it('lets a user with PERMISSIONS_MANAGE in', async () => {
    getMe.mockResolvedValue(alice)

    await router.push('/permissions')

    expect(router.currentRoute.value.name).toBe('permissions')
  })

  it('sends a user without it home', async () => {
    getMe.mockResolvedValue(bob)

    await router.push('/permissions')

    expect(router.currentRoute.value.name).toBe('home')
  })

  it('sends someone home when /me fails (no card)', async () => {
    getMe.mockRejectedValue(new Error('401'))

    await router.push('/permissions')

    expect(router.currentRoute.value.name).toBe('home')
  })

  it('loads /me once and reuses it for later navigations', async () => {
    getMe.mockResolvedValue(alice)

    await router.push('/permissions')
    await router.push('/')
    await router.push('/permissions')

    expect(getMe).toHaveBeenCalledTimes(1)
  })

  it('does not fetch /me for routes with no permission requirement', async () => {
    await router.push('/settings').catch(() => {})

    expect(getMe).not.toHaveBeenCalled()
    expect(useUserStore().meLoaded).toBe(false)
  })
})
