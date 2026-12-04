import { Component, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ALL_PERMISSIONS } from '@shared/types';
import { PermissionsStore } from '../store/permissions.store';
import { UserStore } from '../store/user.store';
import { ApiErrorAlertComponent } from '../components/api-error-alert/api-error-alert.component';

@Component({
  selector: 'app-permissions',
  standalone: true,
  imports: [CommonModule, ApiErrorAlertComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="space-y-8">
      <h2 class="text-3xl font-bold">Edit Permissions</h2>

      @if (store.error()) {
        <app-api-error-alert [error]="store.error()!"></app-api-error-alert>
      }

      <section>
        <h3 class="text-xl font-semibold mb-2">Role permissions</h3>
        <table class="border-collapse">
          <thead>
            <tr>
              <th class="text-left p-2">Role</th>
              @for (permission of permissions; track permission) {
                <th class="p-2 text-xs font-medium">{{ permission }}</th>
              }
            </tr>
          </thead>
          <tbody>
            @for (role of store.roles(); track role.name) {
              <tr class="border-t">
                <td class="p-2 font-medium">{{ role.name }}</td>
                @for (permission of permissions; track permission) {
                  <td class="p-2 text-center">
                    <input
                      type="checkbox"
                      [checked]="role.permissions.includes(permission)"
                      (change)="store.toggleRolePermission(role, permission)"
                    />
                  </td>
                }
              </tr>
            }
          </tbody>
        </table>
      </section>

      <section>
        <h3 class="text-xl font-semibold mb-2">User roles</h3>
        <table class="border-collapse">
          <thead>
            <tr>
              <th class="text-left p-2">User</th>
              @for (role of store.roles(); track role.name) {
                <th class="p-2 text-xs font-medium">{{ role.name }}</th>
              }
            </tr>
          </thead>
          <tbody>
            @for (user of store.users(); track user.id) {
              <tr class="border-t">
                <td class="p-2">{{ user.name }} <span class="text-xs text-gray-500">({{ user.id }})</span></td>
                @for (role of store.roles(); track role.name) {
                  <td class="p-2 text-center">
                    <input
                      type="checkbox"
                      [checked]="user.roles.includes(role.name)"
                      [disabled]="user.id === userStore.me()?.id"
                      (change)="store.toggleUserRole(user, role.name)"
                    />
                  </td>
                }
              </tr>
            }
          </tbody>
        </table>
        <p class="text-xs text-gray-500 mt-2">You cannot change your own roles.</p>
      </section>
    </div>
  `
})
export class PermissionsComponent {
  protected readonly store = inject(PermissionsStore);
  protected readonly userStore = inject(UserStore);
  protected readonly permissions = ALL_PERMISSIONS;

  constructor() {
    this.store.load();
  }
}
