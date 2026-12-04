import { TestBed } from '@angular/core/testing';
import type { AdminRole, AdminUser } from '@shared/types';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError, ApiService } from '../core/services/api.service';
import { PermissionsStore } from './permissions.store';
import { UserStore } from './user.store';

const users: AdminUser[] = [{ id: 'bob', name: 'Bob', roles: ['VIEWER'] }];
const roles: AdminRole[] = [{ name: 'VIEWER', permissions: ['DESTINATION_READ'] }];

describe('PermissionsStore', () => {
  const api = {
    listAdminUsers: vi.fn(),
    listAdminRoles: vi.fn(),
    setUserRoles: vi.fn(),
    setRolePermissions: vi.fn(),
    classifyError: vi.fn((e: Error) => ({ kind: 'other', detail: e.message }))
  };
  const userStore = { loadMe: vi.fn() };
  let store: PermissionsStore;

  beforeEach(() => {
    Object.values(api).forEach(fn => 'mockClear' in fn && fn.mockClear());
    userStore.loadMe.mockReset();
    api.listAdminUsers.mockResolvedValue(users);
    api.listAdminRoles.mockResolvedValue(roles);
    api.setUserRoles.mockResolvedValue(undefined);
    api.setRolePermissions.mockResolvedValue(undefined);
    TestBed.configureTestingModule({
      providers: [
        { provide: ApiService, useValue: api },
        { provide: UserStore, useValue: userStore }
      ]
    });
    store = TestBed.inject(PermissionsStore);
  });

  it('loads users and roles', async () => {
    await store.load();

    expect(store.users()).toEqual(users);
    expect(store.roles()).toEqual(roles);
    expect(store.error()).toBeNull();
  });

  it('adds a role to a user and reloads', async () => {
    await store.toggleUserRole(users[0], 'EDITOR');

    expect(api.setUserRoles).toHaveBeenCalledWith('bob', ['VIEWER', 'EDITOR']);
    expect(api.listAdminUsers).toHaveBeenCalledTimes(1);
  });

  it('removes a role from a user', async () => {
    await store.toggleUserRole(users[0], 'VIEWER');

    expect(api.setUserRoles).toHaveBeenCalledWith('bob', []);
  });

  it('grants a permission to a role, reloads, and refreshes /me', async () => {
    await store.toggleRolePermission(roles[0], 'DESTINATION_WRITE');

    expect(api.setRolePermissions).toHaveBeenCalledWith('VIEWER', ['DESTINATION_READ', 'DESTINATION_WRITE']);
    expect(userStore.loadMe).toHaveBeenCalled();
  });

  it('revokes a permission from a role', async () => {
    await store.toggleRolePermission(roles[0], 'DESTINATION_READ');

    expect(api.setRolePermissions).toHaveBeenCalledWith('VIEWER', []);
  });

  it('records the error when a save is rejected, then clears it on the next action', async () => {
    api.setUserRoles.mockRejectedValueOnce(new ApiError(400, 'You cannot change your own roles'));

    await store.toggleUserRole(users[0], 'EDITOR');
    expect(store.error()).toEqual({ kind: 'other', detail: 'You cannot change your own roles' });
    expect(api.listAdminUsers).not.toHaveBeenCalled();

    await store.toggleUserRole(users[0], 'EDITOR');
    expect(store.error()).toBeNull();
  });
});
