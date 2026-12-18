import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import type { AdminRole, AdminUser, Location, Me } from '@shared/types';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { PermissionsStore } from '../store/permissions.store';
import { UserStore } from '../store/user.store';
import { PermissionsComponent } from './permissions.component';

const users: AdminUser[] = [
  { id: 'alice', name: 'Alice Admin', roles: ['ADMIN'], locations: [{ id: 1, name: 'Europe' }] },
  { id: 'bob', name: 'Bob Viewer', roles: ['VIEWER'], locations: [] }
];
const locations: Location[] = [
  { id: 1, name: 'Europe' },
  { id: 2, name: 'Asia' }
];
const roles: AdminRole[] = [
  { name: 'ADMIN', permissions: ['DESTINATION_READ', 'PERMISSIONS_MANAGE'] },
  { name: 'VIEWER', permissions: ['DESTINATION_READ'] }
];

describe('PermissionsComponent', () => {
  const store = {
    users: signal(users),
    roles: signal(roles),
    locations: signal(locations),
    error: signal<{ kind: string; detail: string } | null>(null),
    load: vi.fn(),
    toggleUserRole: vi.fn(),
    toggleUserLocation: vi.fn(),
    toggleRolePermission: vi.fn()
  };
  const me: Me = { id: 'alice', name: 'Alice', roles: ['ADMIN'], permissions: ['PERMISSIONS_MANAGE'], locationIds: [1] };

  function render() {
    const fixture = TestBed.createComponent(PermissionsComponent);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  beforeEach(() => {
    store.load.mockReset();
    store.toggleUserRole.mockReset();
    store.toggleUserLocation.mockReset();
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

  it('shows each user\'s assigned locations as checked', () => {
    const el = render();

    const rows = el.querySelectorAll('section')[2].querySelectorAll('tbody tr');
    expect(rows[0].querySelectorAll('input')[0].checked).toBe(true);
    expect(rows[0].querySelectorAll('input')[1].checked).toBe(false);
    expect(rows[1].querySelectorAll('input')[0].checked).toBe(false);
  });

  it('toggles a user location from the checkbox, even for the signed-in user', () => {
    const el = render();

    const aliceRow = el.querySelectorAll('section')[2].querySelectorAll('tbody tr')[0];
    const input = aliceRow.querySelectorAll('input')[1];
    expect(input.disabled).toBe(false);
    input.dispatchEvent(new Event('change'));

    expect(store.toggleUserLocation).toHaveBeenCalledWith(users[0], 2);
  });

  it('shows an error alert when the store has one', () => {
    store.error.set({ kind: 'other', detail: 'You cannot change your own roles' });

    expect(render().textContent).toContain('You cannot change your own roles');
  });
});
