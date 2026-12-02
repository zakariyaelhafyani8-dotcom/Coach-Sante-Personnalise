import { describe, expect, it } from 'vitest';
import { routes } from './app.routes';

describe('application routes', () => {
  it('guards every feature route', () => {
    const featurePaths = [
      'dashboard', 'workout-dashboard', 'analytics', 'workouts', 'exercises', 'profile',
      'coach', 'nutrition', 'lifestyle', 'workout-plans', 'progress',
      'history', 'settings'
    ];

    for (const path of featurePaths) {
      const route = routes.find(item => item.path === path);
      expect(route, `missing route ${path}`).toBeDefined();
      expect(route?.canActivate?.length, `unguarded route ${path}`).toBe(1);
    }
  });

  it('loads settings lazily', () => {
    const settings = routes.find(item => item.path === 'settings');
    expect(settings?.loadComponent).toBeTypeOf('function');
  });
});
