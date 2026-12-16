import * as React from 'react';
import { fireEvent, render, screen, waitFor, cleanup } from '@testing-library/react';
import { vi } from 'vitest';
import OtpApp from './OtpApp';
import AppRoot from '../AppRoot';

function challenge(overrides = {}) {
  const now = new Date();
  return {
    code: '000012',
    expiresAt: new Date(now.getTime() + 120000).toISOString(),
    resendAt: new Date(now.getTime() + 30000).toISOString(),
    attemptsRemaining: 5,
    serverTime: now.toISOString(),
    ...overrides,
  };
}

function response(data, status = 200) {
  return Promise.resolve({ ok: status < 400, status, json: () => Promise.resolve(data) });
}

beforeEach(() => {
  window.history.replaceState({}, '', '/login/otp');
  vi.stubGlobal('fetch', vi.fn(() => response({
    challenge: challenge(), csrfParameter: '_csrf', csrfToken: 'test-csrf-token',
  })));
});

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
  window.history.replaceState({}, '', '/');
});

test('displays demo code, warning and limits; preserves leading zeroes in form', async () => {
  render(<OtpApp />);
  expect(await screen.findByText('000012')).toBeInTheDocument();
  expect(screen.getByText(/not real two-factor authentication/)).toBeInTheDocument();
  const input = screen.getByLabelText(/Six-digit code/);
  fireEvent.change(input, { target: { value: '000012' } });
  expect(input).toHaveValue('000012');
  const submit = screen.getByRole('button', { name: 'Verify and sign in' });
  expect(submit).toBeEnabled();
  expect(submit.closest('form')).toHaveAttribute('method', 'post');
  expect(submit.closest('form')).toHaveAttribute('action', '/login/otp/verify');
  expect(submit.closest('form').querySelector('[name="_csrf"]')).toHaveValue('test-csrf-token');
  expect(screen.getByRole('button', { name: /Resend in/ })).toBeDisabled();
  expect(screen.getByText('5 attempts remaining')).toBeInTheDocument();
});

test('expired code cannot be submitted and resend clears the previous input', async () => {
  const old = challenge({ expiresAt: new Date(0).toISOString(), resendAt: new Date(0).toISOString() });
  fetch.mockImplementationOnce(() => response({ challenge: old, csrfParameter: '_csrf', csrfToken: 'token' }));
  fetch.mockImplementationOnce(() => response(challenge({ code: '000034', attemptsRemaining: 4 })));
  render(<OtpApp />);
  await screen.findByText('000012');
  fireEvent.change(screen.getByLabelText(/Six-digit code/), { target: { value: '000012' } });
  expect(screen.getByRole('button', { name: 'Verify and sign in' })).toBeDisabled();
  fireEvent.click(screen.getByRole('button', { name: 'Resend code' }));
  expect(await screen.findByText('000034')).toBeInTheDocument();
  expect(screen.getByLabelText(/Six-digit code/)).toHaveValue('');
  expect(screen.getByText('4 attempts remaining')).toBeInTheDocument();
  expect(fetch.mock.calls[1][1].body.get('_csrf')).toBe('token');
});

test('missing session shows an explicit restart action', async () => {
  fetch.mockImplementationOnce(() => response({ message: 'Please sign in again.' }, 401));
  render(<OtpApp />);
  expect(await screen.findByText('Please sign in again.')).toBeInTheDocument();
  expect(screen.getByRole('link', { name: 'Back to login' })).toHaveAttribute('href', '/login');
  expect(screen.queryByLabelText(/Six-digit code/)).not.toBeInTheDocument();
});

test('a non-JSON 401 body still triggers restart with a friendly message', async () => {
  fetch.mockImplementationOnce(() => Promise.resolve({
    ok: false, status: 401, json: () => Promise.reject(new SyntaxError("Unexpected token '<'")),
  }));
  render(<OtpApp />);
  expect(await screen.findByText(/session has expired/i)).toBeInTheDocument();
  expect(screen.getByRole('link', { name: 'Back to login' })).toHaveAttribute('href', '/login');
  // the raw parser error must never leak to the user
  expect(screen.queryByText(/Unexpected token/)).not.toBeInTheDocument();
});

test('a non-JSON 2xx challenge body fails friendly instead of crashing the screen', async () => {
  fetch.mockImplementationOnce(() => Promise.resolve({
    ok: true, status: 200, json: () => Promise.reject(new SyntaxError("Unexpected token '<'")),
  }));
  render(<OtpApp />);
  expect(await screen.findByText(/session has expired/i)).toBeInTheDocument();
  expect(screen.getByRole('link', { name: 'Back to login' })).toHaveAttribute('href', '/login');
  // no stale/empty challenge rendered, no crash
  expect(screen.queryByLabelText(/Six-digit code/)).not.toBeInTheDocument();
  expect(screen.queryByText(/Unexpected token/)).not.toBeInTheDocument();
});

test('a non-JSON 2xx resend body shows an error and keeps the current challenge', async () => {
  fetch.mockImplementationOnce(() => response({
    challenge: challenge({ resendAt: new Date(0).toISOString() }), csrfParameter: '_csrf', csrfToken: 'token',
  }));
  fetch.mockImplementationOnce(() => Promise.resolve({
    ok: true, status: 200, json: () => Promise.reject(new SyntaxError("Unexpected token '<'")),
  }));
  render(<OtpApp />);
  await screen.findByText('000012');
  fireEvent.click(screen.getByRole('button', { name: 'Resend code' }));
  expect(await screen.findByText(/Unable to resend the code/i)).toBeInTheDocument();
  // the original challenge is still shown (no NaN timers, no crash)
  expect(screen.getByText('000012')).toBeInTheDocument();
});

test('verification errors are displayed after a server redirect', async () => {
  window.history.replaceState({}, '', '/login/otp?error=incorrect');
  render(<OtpApp />);
  await screen.findByText('000012');
  expect(screen.getByText('Incorrect code. Please try again.')).toBeInTheDocument();
});

test('resend network errors are visible and do not replace the challenge', async () => {
  fetch.mockImplementationOnce(() => response({
    challenge: challenge({ resendAt: new Date(0).toISOString() }), csrfParameter: '_csrf', csrfToken: 'token',
  }));
  fetch.mockRejectedValueOnce(new Error('Network unavailable'));
  render(<OtpApp />);
  await screen.findByText('000012');
  fireEvent.click(screen.getByRole('button', { name: 'Resend code' }));
  expect(await screen.findByText('Network unavailable')).toBeInTheDocument();
  expect(screen.getByText('000012')).toBeInTheDocument();
  await waitFor(() => expect(screen.getByRole('button', { name: 'Resend code' })).toBeEnabled());
});

test('application routes /login/otp to the OTP screen rather than login or consent', async () => {
  render(<AppRoot />);
  expect(await screen.findByText('000012')).toBeInTheDocument();
  expect(screen.getByText('Verify your sign-in')).toBeInTheDocument();
  expect(screen.queryByLabelText('Username')).not.toBeInTheDocument();
});
