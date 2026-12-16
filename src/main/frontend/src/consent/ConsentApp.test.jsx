import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { render, screen, fireEvent, cleanup } from '@testing-library/react';
import { ThemeProvider } from '@mui/material/styles';
import { createAppTheme } from '../theme';
import ConsentApp from './ConsentApp';

// Integration-style coverage of the orchestration layer: load accounts, select,
// approve/deny, and fire the exact server POST contract. Complements the unit
// tests for the form builder in util/consentForm.test.js.

const ACCOUNTS = [
  { accountId: '10001', nickname: 'My Checking', accountType: 'CHECKING', accountNumberDisplay: '3223', currentBalance: 100, currencyCode: 'USD' },
  { accountId: '20001', nickname: 'My Loan', accountType: 'LOAN', accountNumberDisplay: '9979', currentBalance: 200, currencyCode: 'USD' },
];

const WIN = {
  clientId: 'demo-client',
  state: 'state-xyz',
  scopes: 'openid fdx:accountbasic:read',
  sharingDuration: 3600,
  prevConsentId: '',
};

function renderConsent() {
  return render(
    <ThemeProvider theme={createAppTheme('mastercard', 'light')}>
      <ConsentApp mode="light" onToggleMode={() => {}} preview={false} />
    </ThemeProvider>,
  );
}

function postedFields() {
  const form = document.querySelector('form[action="/consent"]');
  return Object.fromEntries(
    [...form.querySelectorAll('input[type="hidden"]')].map((i) => [i.name, i.value]),
  );
}

beforeEach(() => {
  Object.assign(window, WIN);
  vi.stubGlobal('fetch', vi.fn(() =>
    Promise.resolve({ ok: true, json: () => Promise.resolve([{ accounts: ACCOUNTS }]) })));
});

afterEach(() => {
  cleanup();
  Object.keys(WIN).forEach((k) => { delete window[k]; });
  document.body.innerHTML = '';
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
});

test('loads accounts, selects one, approves, and posts the server consent contract', async () => {
  const submit = vi.spyOn(HTMLFormElement.prototype, 'submit').mockImplementation(() => {});
  renderConsent();

  const checkboxes = await screen.findAllByRole('checkbox');
  expect(checkboxes.length).toBeGreaterThanOrEqual(2);

  // Approve is disabled until at least one account is selected.
  expect(screen.getByRole('button', { name: /Approve & share/ })).toBeDisabled();

  fireEvent.click(checkboxes[0]);
  const approve = screen.getByRole('button', { name: /Approve & share/ });
  expect(approve).toBeEnabled();
  fireEvent.click(approve);

  // The decision is posted straight away: no extra click and no timer.
  await screen.findByText("You're connected");
  expect(submit).toHaveBeenCalledTimes(1);
  expect(postedFields()).toMatchObject({
    clientId: 'demo-client',
    state: 'state-xyz',
    scopes: 'openid fdx:accountbasic:read',
    consentShareDurationSeconds: '3600',
    accountIds: '10001',
    cancelConsent: '',
  });
});

test('deny posts the cancellation contract with no accounts', async () => {
  const submit = vi.spyOn(HTMLFormElement.prototype, 'submit').mockImplementation(() => {});
  renderConsent();
  await screen.findAllByRole('checkbox');

  fireEvent.click(screen.getByRole('button', { name: /^Deny$/ }));
  await screen.findByText('Consent declined');
  expect(submit).toHaveBeenCalledTimes(1);
  const data = postedFields();
  expect(data.accountIds).toBe('');
  expect(data.cancelConsent).toBe('user_cancelled_consent');
});

test('surfaces an error when the accounts fetch fails', async () => {
  fetch.mockImplementationOnce(() => Promise.resolve({ ok: false, status: 500 }));
  renderConsent();
  expect(await screen.findByText(/couldn't load your accounts/i)).toBeInTheDocument();
});

test('warns in the console when required request context is missing', async () => {
  delete window.scopes;
  const warn = vi.spyOn(console, 'warn').mockImplementation(() => {});
  renderConsent();
  await screen.findAllByRole('checkbox');
  expect(warn).toHaveBeenCalledWith(expect.stringContaining('scopes'));
});
