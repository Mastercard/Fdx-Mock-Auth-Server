// Maps raw FDX scopes (fdx:*) to human-readable data clusters with an icon and a
// one-line "why". Unknown scopes fall back to a title-cased chip. `openid` is
// treated as sign-in identity (shown subtly, not as shared financial data).
import AccountBalanceWalletRoundedIcon from '@mui/icons-material/AccountBalanceWalletRounded';
import ReceiptLongRoundedIcon from '@mui/icons-material/ReceiptLongRounded';
import DescriptionRoundedIcon from '@mui/icons-material/DescriptionRounded';
import PersonRoundedIcon from '@mui/icons-material/PersonRounded';
import ContactMailRoundedIcon from '@mui/icons-material/ContactMailRounded';
import PaymentsRoundedIcon from '@mui/icons-material/PaymentsRounded';
import TrendingUpRoundedIcon from '@mui/icons-material/TrendingUpRounded';
import SupportAgentRoundedIcon from '@mui/icons-material/SupportAgentRounded';
import RequestQuoteRoundedIcon from '@mui/icons-material/RequestQuoteRounded';
import ImageRoundedIcon from '@mui/icons-material/ImageRounded';
import RedeemRoundedIcon from '@mui/icons-material/RedeemRounded';
import AccountBalanceRoundedIcon from '@mui/icons-material/AccountBalanceRounded';
import BadgeRoundedIcon from '@mui/icons-material/BadgeRounded';
import ShieldRoundedIcon from '@mui/icons-material/ShieldRounded';
import ReceiptRoundedIcon from '@mui/icons-material/ReceiptRounded';

const MAP = {
  'fdx:accountbasic:read': { label: 'Account summary', why: 'Account type, status and balances', Icon: AccountBalanceWalletRoundedIcon },
  'fdx:accountdetailed:read': { label: 'Detailed account info', why: 'Rates, terms and account numbers', Icon: AccountBalanceRoundedIcon },
  'fdx:transactions:read': { label: 'Transaction history', why: 'Your payments, deposits and purchases', Icon: ReceiptLongRoundedIcon },
  'fdx:statements:read': { label: 'Statements', why: 'Your account statements', Icon: DescriptionRoundedIcon },
  'fdx:customerpersonal:read': { label: 'Personal information', why: 'Your name and personal details', Icon: PersonRoundedIcon },
  'fdx:customercontact:read': { label: 'Contact information', why: 'Your email, phone and address', Icon: ContactMailRoundedIcon },
  'fdx:accountpayments:read': { label: 'Payment details', why: 'Payment networks and routing', Icon: PaymentsRoundedIcon },
  'fdx:investments:read': { label: 'Investment holdings', why: 'Your securities and positions', Icon: TrendingUpRoundedIcon },
  'fdx:paymentsupport:read': { label: 'Payment support', why: 'Supporting payment data', Icon: SupportAgentRoundedIcon },
  'fdx:bills:read': { label: 'Bills', why: 'Upcoming and past bills', Icon: RequestQuoteRoundedIcon },
  'fdx:images:read': { label: 'Document images', why: 'Images of statements and documents', Icon: ImageRoundedIcon },
  'fdx:rewards:read': { label: 'Rewards', why: 'Your rewards and points', Icon: RedeemRoundedIcon },
  'fdx:tax:read': { label: 'Tax documents', why: 'Your tax forms', Icon: ReceiptRoundedIcon },
};

function titleCase(scope) {
  const tail = String(scope).split(':').filter(Boolean).slice(-2, -1)[0] || scope;
  return tail.replace(/[-_]/g, ' ').replace(/\b\w/g, (c) => c.toUpperCase());
}

export function parseScopes(scopeString) {
  const raw = String(scopeString || '')
    .split(/[\s,]+/)
    .map((s) => s.trim())
    .filter(Boolean);
  const seen = new Set();
  const clusters = [];
  let identity = false;
  for (const sc of raw) {
    if (sc === 'openid') { identity = true; continue; }
    if (seen.has(sc)) continue;
    seen.add(sc);
    const m = MAP[sc];
    clusters.push(m ? { key: sc, ...m } : { key: sc, label: titleCase(sc), why: 'Additional data', Icon: ShieldRoundedIcon });
  }
  return { clusters, identity, IdentityIcon: BadgeRoundedIcon, count: clusters.length };
}
