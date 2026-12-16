import { afterEach, beforeEach, describe, expect, test, vi } from 'vitest';
import { approveConsent, denyConsent } from './consentForm';

// The consent form builder is the integration contract with
// AccountConsentController#registerAccountConsent, so these tests pin the exact
// field names and values the server depends on.

const WIN = {
  clientId: 'client-1',
  state: 'state-1',
  scopes: 'openid fdx:accountbasic:read',
  sharingDuration: 3600,
  prevConsentId: 'prev-1',
};

beforeEach(() => Object.assign(window, WIN));
afterEach(() => {
  Object.keys(WIN).forEach((k) => { delete window[k]; });
  document.body.innerHTML = '';
  vi.restoreAllMocks();
});

describe('preview mode reports the decision without navigating', () => {
  test('approveConsent joins selected ids and clears the cancel flag', () => {
    const onResult = vi.fn();
    approveConsent(['10001', '20001'], { preview: true, onResult });
    expect(onResult).toHaveBeenCalledTimes(1);
    const [status, fields] = onResult.mock.calls[0];
    expect(status).toBe('approved');
    expect(fields).toMatchObject({
      clientId: 'client-1',
      state: 'state-1',
      scopes: 'openid fdx:accountbasic:read',
      consentShareDurationSeconds: 3600,
      prevConsentId: 'prev-1',
      accountIds: '10001,20001',
      cancelConsent: '',
    });
  });

  test('approveConsent treats a missing selection as empty', () => {
    const onResult = vi.fn();
    approveConsent(undefined, { preview: true, onResult });
    expect(onResult.mock.calls[0][1].accountIds).toBe('');
  });

  test('denyConsent clears accounts and sets the FDX cancel reason', () => {
    const onResult = vi.fn();
    denyConsent({ preview: true, onResult });
    const [status, fields] = onResult.mock.calls[0];
    expect(status).toBe('denied');
    expect(fields.accountIds).toBe('');
    expect(fields.cancelConsent).toBe('user_cancelled_consent');
  });
});

describe('real submission posts the exact server contract', () => {
  test('approveConsent builds a hidden POST form to /consent and submits', () => {
    const submit = vi.spyOn(HTMLFormElement.prototype, 'submit').mockImplementation(() => {});
    approveConsent(['10001'], {});
    expect(submit).toHaveBeenCalledTimes(1);
    const form = document.querySelector('form[action="/consent"]');
    expect(form).toBeTruthy();
    expect(form.method).toBe('post');
    const data = Object.fromEntries(
      [...form.querySelectorAll('input[type="hidden"]')].map((i) => [i.name, i.value]),
    );
    expect(data).toMatchObject({
      clientId: 'client-1',
      state: 'state-1',
      scopes: 'openid fdx:accountbasic:read',
      consentShareDurationSeconds: '3600',
      prevConsentId: 'prev-1',
      accountIds: '10001',
      cancelConsent: '',
    });
  });

  test('denyConsent submits the cancellation contract', () => {
    const submit = vi.spyOn(HTMLFormElement.prototype, 'submit').mockImplementation(() => {});
    denyConsent({});
    expect(submit).toHaveBeenCalledTimes(1);
    const form = document.querySelector('form[action="/consent"]');
    const data = Object.fromEntries(
      [...form.querySelectorAll('input[type="hidden"]')].map((i) => [i.name, i.value]),
    );
    expect(data.accountIds).toBe('');
    expect(data.cancelConsent).toBe('user_cancelled_consent');
  });
});

test('missing window values fall back to empty strings', () => {
  Object.keys(WIN).forEach((k) => { delete window[k]; });
  const onResult = vi.fn();
  approveConsent([], { preview: true, onResult });
  const fields = onResult.mock.calls[0][1];
  expect(fields.clientId).toBe('');
  expect(fields.state).toBe('');
  expect(fields.scopes).toBe('');
  expect(fields.prevConsentId).toBe('');
});
