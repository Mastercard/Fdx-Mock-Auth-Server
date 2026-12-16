// Formatting + account helpers. All fields are treated as optional and handled
// gracefully, since /consent/accounts may vary.
import AccountBalanceWalletRoundedIcon from '@mui/icons-material/AccountBalanceWalletRounded';
import SavingsRoundedIcon from '@mui/icons-material/SavingsRounded';
import CreditCardRoundedIcon from '@mui/icons-material/CreditCardRounded';
import TrendingUpRoundedIcon from '@mui/icons-material/TrendingUpRounded';
import HomeWorkRoundedIcon from '@mui/icons-material/HomeWorkRounded';
import AccountBalanceRoundedIcon from '@mui/icons-material/AccountBalanceRounded';

export function accountIcon(acct = {}) {
  const t = `${acct.accountCategory || ''} ${acct.accountType || ''} ${acct.productName || ''}`.toUpperCase();
  if (/LOAN|MORTGAGE/.test(t)) return HomeWorkRoundedIcon;
  if (/CREDIT|CARD/.test(t)) return CreditCardRoundedIcon;
  if (/INVEST|BROKER|SECURIT/.test(t)) return TrendingUpRoundedIcon;
  if (/SAVING/.test(t)) return SavingsRoundedIcon;
  if (/CHECK|DEPOSIT/.test(t)) return AccountBalanceWalletRoundedIcon;
  return AccountBalanceRoundedIcon;
}

export function accountTypeLabel(acct = {}) {
  const t = acct.accountType || acct.accountCategory || '';
  return String(t).replace(/_/g, ' ').replace(/\b\w/g, (c) => c.toUpperCase()) || 'Account';
}

export function maskedNumber(acct = {}) {
  const d = acct.accountNumberDisplay || acct.accountNumber || '';
  const tail = String(d).replace(/\s/g, '').slice(-4);
  return tail ? `•••• ${tail}` : '';
}

export function rawBalance(acct = {}) {
  const bal =
    acct.currentBalance != null ? acct.currentBalance :
    acct.availableBalance != null ? acct.availableBalance :
    (acct.balance && acct.balance.amount != null) ? acct.balance.amount : null;
  return bal == null || isNaN(Number(bal)) ? null : Number(bal);
}

export function money(acct = {}) {
  const bal = rawBalance(acct);
  if (bal == null) return '';
  const cur = (acct.currency && (acct.currency.currencyCode || acct.currency.code)) || acct.currencyCode || 'USD';
  try {
    return new Intl.NumberFormat(undefined, { style: 'currency', currency: cur }).format(bal);
  } catch {
    return `${cur} ${bal.toFixed(2)}`;
  }
}
