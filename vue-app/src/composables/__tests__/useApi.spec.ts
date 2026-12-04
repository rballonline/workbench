import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { ApiError, classifyError, useApi } from '@/composables/useApi'

function respond (status: number, body?: unknown) {
  return Promise.resolve(
    new Response(body === undefined ? null : JSON.stringify(body), { status }),
  )
}

describe('useApi access endpoints', () => {
  const fetchMock = vi.fn()

  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('getMe reads /api/me', async () => {
    fetchMock.mockReturnValue(respond(200, { id: 'alice' }))

    expect(await useApi().getMe()).toEqual({ id: 'alice' })
    expect(fetchMock.mock.calls[0][0]).toBe('/api/me')
  })

  it('setUserRoles PUTs the roles, url-encoding the card id', async () => {
    fetchMock.mockReturnValue(respond(204))

    await useApi().setUserRoles('a/b', ['EDITOR'])

    const [url, init] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/admin/users/a%2Fb/roles')
    expect(init.method).toBe('PUT')
    expect(JSON.parse(init.body)).toEqual({ roles: ['EDITOR'] })
  })

  it('setRolePermissions PUTs the permissions', async () => {
    fetchMock.mockReturnValue(respond(204))

    await useApi().setRolePermissions('VIEWER', ['DESTINATION_READ'])

    const [url, init] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/admin/roles/VIEWER/permissions')
    expect(JSON.parse(init.body)).toEqual({ permissions: ['DESTINATION_READ'] })
  })

  it('lists admin users and roles', async () => {
    fetchMock.mockReturnValueOnce(respond(200, [{ id: 'bob' }]))
    fetchMock.mockReturnValueOnce(respond(200, [{ name: 'VIEWER' }]))
    const api = useApi()

    expect(await api.listAdminUsers()).toEqual([{ id: 'bob' }])
    expect(await api.listAdminRoles()).toEqual([{ name: 'VIEWER' }])
    expect(fetchMock.mock.calls.map(c => c[0])).toEqual(['/api/admin/users', '/api/admin/roles'])
  })

  it('surfaces a 403 problem detail as an ApiError', async () => {
    fetchMock.mockReturnValue(respond(403, { detail: 'Access denied' }))

    await expect(useApi().listAdminUsers()).rejects.toMatchObject({
      status: 403,
      message: 'Access denied',
    })
  })

  it('maps a network failure to status 0', async () => {
    fetchMock.mockRejectedValue(new Error('offline'))

    await expect(useApi().getMe()).rejects.toMatchObject({ status: 0, message: 'offline' })
  })

  it('treats a bodyless 5xx as the backend being unreachable', async () => {
    fetchMock.mockReturnValue(respond(502))

    await expect(useApi().getMe()).rejects.toMatchObject({ status: 0 })
  })
})

describe('classifyError', () => {
  it('classifies by status and field errors', () => {
    expect(classifyError(new ApiError(0, 'x')).kind).toBe('unreachable')
    expect(classifyError(new ApiError(404, 'x')).kind).toBe('notFound')
    expect(classifyError(new ApiError(400, 'x', { name: 'required' }))).toEqual({
      kind: 'validation',
      detail: 'name: required',
    })
    expect(classifyError(new ApiError(403, 'nope'))).toEqual({ kind: 'other', detail: 'nope' })
  })

  it('handles non-ApiError values', () => {
    expect(classifyError(new Error('boom')).detail).toBe('boom')
    expect(classifyError('plain').detail).toBe('plain')
  })
})
