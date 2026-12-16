// Brand configuration + copy. Flip BRAND to 'neutral' for the white-label look,
// or 'mastercard' for the Mastercard Open Finance co-brand. MODE_DEFAULT controls
// the initial light/dark before the user toggles (which also follows the OS).
export const BRAND = 'mastercard'; // 'mastercard' | 'neutral'
export const MODE_DEFAULT = 'light'; // 'light' | 'dark'

export const BRAND_CONTENT = {
  mastercard: {
    bankName: 'FDX Mock Bank',
    platform: 'Mastercard Open Finance',
    poweredBy: 'Powered by Mastercard Open Finance',
    tagline: 'Securely connect your financial data',
  },
  neutral: {
    bankName: 'FDX Mock Bank',
    platform: 'Open Finance',
    poweredBy: 'Secured by Open Finance',
    tagline: 'Securely connect your financial data',
  },
};

export function brandContent(brand = BRAND) {
  return BRAND_CONTENT[brand] || BRAND_CONTENT.mastercard;
}

// Friendly display names for known Data Recipient client ids — used ONLY as a
// fallback when the server did not provide window.clientName (the registered
// client_name). Prefer the real registered name; fall back to id.
// Optional per-recipient display-name overrides, keyed by client_id. Empty by
// default: the server now resolves the registered client_name and seeds it as
// window.clientName (used first by recipientName below). This map remains a
// future extension point for offline/cached name lookups without a server round-trip.
const RECIPIENTS = {};
export function recipientName(clientId) {
  if (typeof window !== 'undefined' && window.clientName && String(window.clientName).trim()) {
    return String(window.clientName).trim();
  }
  if (!clientId) return 'A third-party app';
  return RECIPIENTS[clientId] || clientId;
}
export function recipientInitials(name) {
  const n = (name || '').trim();
  if (!n) return 'AP';
  const parts = n.split(/\s+/);
  return (parts[0][0] + (parts[1] ? parts[1][0] : '')).toUpperCase();
}
