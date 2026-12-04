import { EnvironmentInjector } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, type CanMatchFn, type UrlTree } from '@angular/router';
import { beforeEach, describe, expect, it } from 'vitest';
import { routes } from './app.routes';
import { UserStore } from './store/user.store';

describe('permissions route guard', () => {
  let guard: CanMatchFn;
  let userStore: { can: (p: string) => boolean };
  let allowed = false;

  beforeEach(() => {
    allowed = false;
    userStore = { can: (p: string) => allowed && p === 'PERMISSIONS_MANAGE' };
    TestBed.configureTestingModule({
      providers: [{ provide: UserStore, useValue: userStore }]
    });
    const route = routes.find(r => r.path === 'permissions')!;
    guard = route.canMatch![0] as CanMatchFn;
  });

  const run = () =>
    TestBed.inject(EnvironmentInjector).runInContext(() => guard(routes[0], [])) as boolean | UrlTree;

  it('lets a user with PERMISSIONS_MANAGE in', () => {
    allowed = true;
    expect(run()).toBe(true);
  });

  it('redirects everyone else to /home', () => {
    const result = run() as UrlTree;
    expect(TestBed.inject(Router).serializeUrl(result)).toBe('/home');
  });

  it('keeps the guarded route registered with a lazy component', async () => {
    const route = routes.find(r => r.path === 'permissions')!;
    expect(route.loadComponent).toBeTypeOf('function');
  });
});
