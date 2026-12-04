import { Routes } from '@angular/router';
import { guestGuard, signedInGuard } from './core/auth/auth.guards';
import { Shell } from './layout/shell';

/**
 * Navigation map
 *   /login, /register          sign in and create account (guests only)
 *   /tasks                     home: list, search and filters
 *   /tasks/new, /tasks/:id/edit  task form
 *   /categories, /overview, /profile
 *   /help, /help/:topic        help centre (open to everyone)
 *   anything else              "Page not found"
 *
 * Every page is lazy-loaded (`loadComponent`): its code is only downloaded the first time it is opened.
 * Signed-in pages are children of `Shell`, which draws the header and navigation around them.
 */
export const routes: Routes = [
  {
    path: 'login',
    title: 'Sign in · Tasktioner',
    canActivate: [guestGuard],
    loadComponent: () => import('./pages/auth/login-page').then((m) => m.LoginPage),
  },
  {
    path: 'register',
    title: 'Create account · Tasktioner',
    canActivate: [guestGuard],
    loadComponent: () => import('./pages/auth/register-page').then((m) => m.RegisterPage),
  },
  {
    path: '',
    component: Shell,
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'tasks' },
      {
        path: 'tasks',
        title: 'Tasks · Tasktioner',
        canActivate: [signedInGuard],
        loadComponent: () => import('./pages/tasks/tasks-page').then((m) => m.TasksPage),
      },
      {
        path: 'tasks/new',
        title: 'New task · Tasktioner',
        canActivate: [signedInGuard],
        loadComponent: () => import('./pages/tasks/task-form-page').then((m) => m.TaskFormPage),
      },
      {
        path: 'tasks/:id/edit',
        title: 'Edit task · Tasktioner',
        canActivate: [signedInGuard],
        loadComponent: () => import('./pages/tasks/task-form-page').then((m) => m.TaskFormPage),
      },
      {
        path: 'categories',
        title: 'Categories · Tasktioner',
        canActivate: [signedInGuard],
        loadComponent: () => import('./pages/categories/categories-page').then((m) => m.CategoriesPage),
      },
      {
        path: 'overview',
        title: 'Overview · Tasktioner',
        canActivate: [signedInGuard],
        loadComponent: () => import('./pages/overview/overview-page').then((m) => m.OverviewPage),
      },
      {
        path: 'profile',
        title: 'Account · Tasktioner',
        canActivate: [signedInGuard],
        loadComponent: () => import('./pages/profile/profile-page').then((m) => m.ProfilePage),
      },
      {
        path: 'help',
        title: 'Help · Tasktioner',
        loadComponent: () => import('./pages/help/help-page').then((m) => m.HelpPage),
      },
      {
        path: 'help/:topic',
        title: 'Help · Tasktioner',
        loadComponent: () => import('./pages/help/help-page').then((m) => m.HelpPage),
      },
      {
        path: '**',
        title: 'Page not found · Tasktioner',
        loadComponent: () => import('./pages/not-found/not-found-page').then((m) => m.NotFoundPage),
      },
    ],
  },
];
