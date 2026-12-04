import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import type { AdminRole, AdminUser, Me } from '@shared/types';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { PermissionsStore } from '../store/permissions.store';
import { UserStore } from '../store/user.store';
import { PermissionsComponent } from './permissions.component';

const users: AdminUser[] = [
  { id: 'alice', name: 'Alice Admin', roles: ['ADMIN'] },
  { id: 'bob', name: 'Bob Viewer', roles: ['VIEWER'] }
];
const roles: AdminRole[] = [
  { name: 'ADMIN', permissions: ['DESTINATION_READ', 'PERMISSIONS_MANAGE'] },
  { name: 'VIEWER', permissions: ['DESTINATION_READ'] }
];

describe('PermissionsComponent', () => {
  const store = {
    users: signal(users),
    roles: signal(roles),
    error: signal<{ kind: string; detail: string } | null>(null),
    load: vi.fn(),
    toggleUserRole: vi.fn(),
    toggleRolePermission: vi.fn()
  };
  const me: Me = { id: 'alice', name: 'Alice', roles: ['ADMIN'], permissions: ['PERMISSIONS_MANAGE'] };

  function render() {
    const fixture = TestBed.createComponent(PermissionsComponent);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  beforeEach(() => {
    store.load.mockReset();
    store.toggleUserRole.mockReset();
    store.toggleRolePermission.mockReset();
    store.error.set(null);
    TestBed.configureTestingModule({
      providers: [
        { provide: PermissionsStore, useValue: store },
        { provide: UserStore, useValue: { me: signal(me) } }
      ]
    });
  });

  it('loads on creation and lists every user and role', () => {
    const el = render();

    expect(store.load).toHaveBeenCalled();
    expect(el.textContent).toContain('Alice Admin');
    expect(el.textContent).toContain('Bob Viewer');
    expect(el.textContent).toContain('PERMISSIONS_MANAGE');
  });

  it('disables the signed-in user\'s own role checkboxes only', () => {
    const el = render();

    const userRows = el.querySelectorAll('section')[1].querySelectorAll('tbody tr');
    expect(userRows[0].querySelector('input')!.disabled).toBe(true);
    expect(userRows[1].querySelector('input')!.disabled).toBe(false);
  });

  it('toggles a user role from the checkbox', () => {
    const el = render();

    const bobRow = el.querySelectorAll('section')[1].querySelectorAll('tbody tr')[1];
    bobRow.querySelector('input')!.dispatchEvent(new Event('change'));

    expect(store.toggleUserRole).toHaveBeenCalledWith(users[1], 'ADMIN');
  });

  it('toggles a role permission from the checkbox', () => {
    const el = render();

    const viewerRow = el.querySelectorAll('section')[0].querySelectorAll('tbody tr')[1];
    viewerRow.querySelectorAll('input')[1].dispatchEvent(new Event('change'));

    expect(store.toggleRolePermission).toHaveBeenCalledWith(roles[1], 'DESTINATION_WRITE');
  });

  it('shows an error alert when the store has one', () => {
    store.error.set({ kind: 'other', detail: 'You cannot change your own roles' });

    expect(render().textContent).toContain('You cannot change your own roles');
  });
});
