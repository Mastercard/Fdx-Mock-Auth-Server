// Submits the consent decision using the EXACT same contract as the original
// List.js: a form POST to /consent with the fields the server expects. Building
// the form dynamically keeps the contract independent of the React tree.
//
//   Approve: clientId, state, scopes, accountIds (comma-separated selected ids),
//            consentShareDurationSeconds (= window.sharingDuration), prevConsentId,
//            cancelConsent = "" (empty)
//   Deny:    same, but accountIds = "" and cancelConsent = "user_cancelled_consent"
//
// Nothing here may change without a matching server change — it is the integration
// contract with AccountConsentController#registerAccountConsent.

function win(name, fallback = '') {
  const v = typeof window !== 'undefined' ? window[name] : undefined;
  return v == null ? fallback : v;
}

function postConsent(fields) {
  const form = document.createElement('form');
  form.method = 'post';
  form.action = '/consent';
  form.style.display = 'none';
  Object.entries(fields).forEach(([k, v]) => {
    const input = document.createElement('input');
    input.type = 'hidden';
    input.name = k;
    input.value = v == null ? '' : String(v);
    form.appendChild(input);
  });
  document.body.appendChild(form);
  form.submit();
}

function baseFields() {
  return {
    clientId: win('clientId'),
    state: win('state'),
    scopes: win('scopes'),
    consentShareDurationSeconds: win('sharingDuration'),
    prevConsentId: win('prevConsentId'),
  };
}

export function approveConsent(selectedAccountIds, { preview, onResult } = {}) {
  const fields = { ...baseFields(), accountIds: (selectedAccountIds || []).join(','), cancelConsent: '' };
  if (preview) { onResult && onResult('approved', fields); return; }
  postConsent(fields);
}

export function denyConsent({ preview, onResult } = {}) {
  const fields = { ...baseFields(), accountIds: '', cancelConsent: 'user_cancelled_consent' };
  if (preview) { onResult && onResult('denied', fields); return; }
  postConsent(fields);
}
