import { TestBed } from '@angular/core/testing';
import type { Me } from '@shared/types';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiService } from '../core/services/api.service';
import { UserStore } from './user.store';

const bob: Me = { id: 'bob', name: 'Bob', roles: ['VIEWER'], permissions: ['DESTINATION_READ'], locationIds: [] };

describe('UserStore access', () => {
  const getMe = vi.fn();
  let store: UserStore;

  beforeEach(() => {
    getMe.mockReset();
    TestBed.configureTestingModule({ providers: [{ provide: ApiService, useValue: { getMe } }] });
    store = TestBed.inject(UserStore);
  });

  it('has no permissions before /me loads', () => {
    expect(store.me()).toBeNull();
    expect(store.can('DESTINATION_READ')).toBe(false);
  });

  it('exposes the permissions the server returned', async () => {
    getMe.mockResolvedValue(bob);

    await store.loadMe();

    expect(store.can('DESTINATION_READ')).toBe(true);
    expect(store.can('DESTINATION_DELETE')).toBe(false);
    expect(store.can('PERMISSIONS_MANAGE')).toBe(false);
  });

  it('treats a failed /me (401, backend down) as no access', async () => {
    getMe.mockResolvedValueOnce(bob);
    await store.loadMe();
    getMe.mockRejectedValueOnce(new Error('401'));

    await store.loadMe();

    expect(store.me()).toBeNull();
    expect(store.can('DESTINATION_READ')).toBe(false);
  });
});
