import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { ApiError, ApiService } from './api.service';

describe('ApiService access endpoints', () => {
  let api: ApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    api = TestBed.inject(ApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('getMe reads /api/me', async () => {
    const result = api.getMe();
    const req = http.expectOne('/api/me');
    req.flush({ id: 'alice' });
    expect(await result).toEqual({ id: 'alice' });
  });

  it('lists admin users and roles', async () => {
    const users = api.listAdminUsers();
    http.expectOne('/api/admin/users').flush([{ id: 'bob' }]);
    expect(await users).toEqual([{ id: 'bob' }]);

    const roles = api.listAdminRoles();
    http.expectOne('/api/admin/roles').flush([{ name: 'VIEWER' }]);
    expect(await roles).toEqual([{ name: 'VIEWER' }]);
  });

  it('setUserRoles PUTs the roles with the card id url-encoded', async () => {
    const result = api.setUserRoles('a/b', ['EDITOR']);
    const req = http.expectOne('/api/admin/users/a%2Fb/roles');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({ roles: ['EDITOR'] });
    req.flush(null);
    await result;
  });

  it('lists admin locations', async () => {
    const locations = api.listAdminLocations();
    http.expectOne('/api/admin/locations').flush([{ id: 1, name: 'Europe' }]);
    expect(await locations).toEqual([{ id: 1, name: 'Europe' }]);
  });

  it('setUserLocations PUTs the location ids with the card id url-encoded', async () => {
    const result = api.setUserLocations('a/b', [1, 2]);
    const req = http.expectOne('/api/admin/users/a%2Fb/locations');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({ locationIds: [1, 2] });
    req.flush(null);
    await result;
  });

  it('setRolePermissions PUTs the permissions', async () => {
    const result = api.setRolePermissions('VIEWER', ['DESTINATION_READ']);
    const req = http.expectOne('/api/admin/roles/VIEWER/permissions');
    expect(req.request.body).toEqual({ permissions: ['DESTINATION_READ'] });
    req.flush(null);
    await result;
  });

  it('surfaces a 403 problem detail as an ApiError', async () => {
    const result = api.listAdminUsers();
    http
      .expectOne('/api/admin/users')
      .flush({ detail: 'Access denied' }, { status: 403, statusText: 'Forbidden' });

    await expect(result).rejects.toMatchObject({ status: 403, message: 'Access denied' });
    await expect(result).rejects.toBeInstanceOf(ApiError);
  });

  it('classifies failures for the UI', () => {
    expect(api.classifyError(new ApiError(0, 'x')).kind).toBe('unreachable');
    expect(api.classifyError(new ApiError(404, 'x')).kind).toBe('notFound');
    expect(api.classifyError(new ApiError(403, 'nope'))).toEqual({ kind: 'other', detail: 'nope' });
  });
});
