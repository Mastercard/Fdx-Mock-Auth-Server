import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { render, screen, cleanup } from '@testing-library/react';

// Isolate routing by stubbing the three screens, so these tests assert only the
// path/preview decision in AppRoot (not each screen's own side effects).
vi.mock('./consent/ConsentApp', () => ({ default: () => <div>CONSENT_SCREEN</div> }));
vi.mock('./login/LoginApp', () => ({ default: () => <div>LOGIN_SCREEN</div> }));
vi.mock('./home/HomeApp', () => ({ default: () => <div>HOME_SCREEN</div> }));

import AppRoot from './AppRoot';

function nav(path, search = '') {
  window.history.replaceState({}, '', path + search);
}

beforeEach(() => { delete window.__of_seeded; });
afterEach(() => { cleanup(); nav('/'); delete window.__of_seeded; });

test('routes /login to the login screen', () => {
  nav('/login');
  render(<AppRoot />);
  expect(screen.getByText('LOGIN_SCREEN')).toBeInTheDocument();
});

test('routes the root path to the home screen', () => {
  nav('/');
  render(<AppRoot />);
  expect(screen.getByText('HOME_SCREEN')).toBeInTheDocument();
});

test('routes any other path to the consent screen', () => {
  nav('/consent');
  render(<AppRoot />);
  expect(screen.getByText('CONSENT_SCREEN')).toBeInTheDocument();
});

test('preview=login forces the login screen and seeds sample window values', () => {
  nav('/consent', '?preview=login');
  render(<AppRoot />);
  expect(screen.getByText('LOGIN_SCREEN')).toBeInTheDocument();
  expect(window.__of_seeded).toBe(true);
});

test('preview=home forces the home screen', () => {
  nav('/consent', '?preview=home');
  render(<AppRoot />);
  expect(screen.getByText('HOME_SCREEN')).toBeInTheDocument();
});

test('bare preview renders the consent screen and seeds the window once', () => {
  nav('/consent', '?preview');
  render(<AppRoot />);
  expect(screen.getByText('CONSENT_SCREEN')).toBeInTheDocument();
  expect(window.__of_seeded).toBe(true);
});
