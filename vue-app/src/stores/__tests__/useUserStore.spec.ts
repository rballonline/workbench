import type { Me } from '@shared/types'
import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { useUserStore } from '@/stores/useUserStore'

const getMe = vi.fn()
vi.mock('@/composables/useApi', () => ({ useApi: () => ({ getMe }) }))

const bob: Me = { id: 'bob', name: 'Bob', roles: ['VIEWER'], permissions: ['DESTINATION_READ'], locationIds: [] }

describe('useUserStore access', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    getMe.mockReset()
  })

  it('has no permissions before /me loads', () => {
    const store = useUserStore()
    expect(store.me).toBeNull()
    expect(store.meLoaded).toBe(false)
    expect(store.can('DESTINATION_READ')).toBe(false)
  })

  it('exposes the permissions the server returned', async () => {
    getMe.mockResolvedValue(bob)
    const store = useUserStore()

    await store.loadMe()

    expect(store.meLoaded).toBe(true)
    expect(store.can('DESTINATION_READ')).toBe(true)
    expect(store.can('DESTINATION_DELETE')).toBe(false)
    expect(store.can('PERMISSIONS_MANAGE')).toBe(false)
  })

  it('treats a failed /me (401, backend down) as no access but still marks it loaded', async () => {
    getMe.mockRejectedValue(new Error('401'))
    const store = useUserStore()

    await store.loadMe()

    expect(store.me).toBeNull()
    expect(store.meLoaded).toBe(true)
    expect(store.can('DESTINATION_READ')).toBe(false)
  })

  it('drops permissions when a reload fails after a success', async () => {
    const store = useUserStore()
    getMe.mockResolvedValueOnce(bob)
    await store.loadMe()
    getMe.mockRejectedValueOnce(new Error('401'))

    await store.loadMe()

    expect(store.can('DESTINATION_READ')).toBe(false)
  })
})
