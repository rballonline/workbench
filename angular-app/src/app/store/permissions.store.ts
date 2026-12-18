import { Injectable, signal, inject } from '@angular/core';
import type { AdminRole, AdminUser, Location, Permission } from '@shared/types';
import { ApiService, type ApiFailure } from '../core/services/api.service';
import { UserStore } from './user.store';

@Injectable({ providedIn: 'root' })
export class PermissionsStore {
  private readonly api = inject(ApiService);
  private readonly userStore = inject(UserStore);

  private readonly _users = signal<AdminUser[]>([]);
  private readonly _roles = signal<AdminRole[]>([]);
  private readonly _locations = signal<Location[]>([]);
  private readonly _error = signal<ApiFailure | null>(null);

  readonly users = this._users.asReadonly();
  readonly roles = this._roles.asReadonly();
  readonly locations = this._locations.asReadonly();
  readonly error = this._error.asReadonly();

  async load(): Promise<void> {
    await this.run(async () => {
      const [users, roles, locations] = await Promise.all([
        this.api.listAdminUsers(),
        this.api.listAdminRoles(),
        this.api.listAdminLocations()
      ]);
      this._users.set(users);
      this._roles.set(roles);
      this._locations.set(locations);
    });
  }

  async toggleUserRole(user: AdminUser, role: string): Promise<void> {
    const roles = user.roles.includes(role) ? user.roles.filter(r => r !== role) : [...user.roles, role];
    if (await this.run(() => this.api.setUserRoles(user.id, roles))) {
      await this.load();
    }
  }

  async toggleUserLocation(user: AdminUser, locationId: number): Promise<void> {
    const current = user.locations.map(l => l.id);
    const next = current.includes(locationId) ? current.filter(id => id !== locationId) : [...current, locationId];
    if (await this.run(() => this.api.setUserLocations(user.id, next))) {
      await this.load();
      await this.userStore.loadMe();
    }
  }

  async toggleRolePermission(role: AdminRole, permission: Permission): Promise<void> {
    const permissions = role.permissions.includes(permission)
      ? role.permissions.filter(p => p !== permission)
      : [...role.permissions, permission];
    if (await this.run(() => this.api.setRolePermissions(role.name, permissions))) {
      await this.load();
      await this.userStore.loadMe();
    }
  }

  private async run(action: () => Promise<unknown>): Promise<boolean> {
    this._error.set(null);
    try {
      await action();
      return true;
    } catch (error) {
      this._error.set(this.api.classifyError(error));
      return false;
    }
  }
}
