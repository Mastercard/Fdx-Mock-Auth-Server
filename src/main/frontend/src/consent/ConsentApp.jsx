import * as React from 'react';
import Box from '@mui/material/Box';
import Stack from '@mui/material/Stack';
import Container from '@mui/material/Container';
import Alert from '@mui/material/Alert';
import { alpha } from '@mui/material/styles';

import BrandHeader from '../components/BrandHeader';
import RequestBanner from '../components/RequestBanner';
import DataClusters from '../components/DataClusters';
import SafetyPanel from '../components/SafetyPanel';
import AccountList from '../components/AccountList';
import DurationBadge from '../components/DurationBadge';
import SelectionSummary from '../components/SelectionSummary';
import TrustBar from '../components/TrustBar';
import ConsentActions from '../components/ConsentActions';
import ResultScreen from '../components/ResultScreen';
import ConsentSkeleton from '../components/ConsentSkeleton';
import FlowStepper from '../components/FlowStepper';
import Reveal from '../components/Reveal';

import { approveConsent, denyConsent } from '../util/consentForm';
import { parseScopes } from '../scopes';
import { durationInfo } from '../util/duration';
import { recipientName } from '../brand';
import { SAMPLE_ACCOUNTS } from '../sample';

export default function ConsentApp({ mode, onToggleMode, preview }) {
  const w = typeof window !== 'undefined' ? window : {};
  const [accounts, setAccounts] = React.useState(preview ? SAMPLE_ACCOUNTS : null);
  const [loading, setLoading] = React.useState(!preview);
  const [loadError, setLoadError] = React.useState(false);
  const [selected, setSelected] = React.useState(() =>
    (w.prevAccountIds || '').split(',').map((s) => s.trim()).filter(Boolean));
  const [selError, setSelError] = React.useState(false);
  const [result, setResult] = React.useState(null);

  React.useEffect(() => {
    if (preview) return;
    let active = true;
    fetch('/consent/accounts', { headers: { 'Content-Type': 'application/json' } })
      .then((r) => (r.ok ? r.json() : Promise.reject(r.status)))
      .then((data) => {
        if (!active) return;
        setAccounts((data && data[0] && data[0].accounts) || []);
        setLoading(false);
      })
      .catch(() => {
        if (active) {
          setLoadError(true);
          setLoading(false);
        }
      });
    return () => { active = false; };
  }, [preview]);

  // Dev-time guard: the consent screen depends on request context the server seeds
  // on `window` at page render. If any is missing (e.g. a template change), surface
  // it in the console rather than failing silently. Skipped in preview/mockup mode.
  React.useEffect(() => {
    if (preview) return;
    const missing = ['clientId', 'state', 'scopes'].filter((k) => !w[k]);
    if (missing.length) {
      // eslint-disable-next-line no-console
      console.warn('Consent page missing expected request context: ' + missing.join(', '));
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [preview]);

  // These read page-load request context seeded on `window` (scopes, duration,
  // client id). That context is set once when the consent page is served and is
  // stable for the lifetime of the flow, so memoising on the primitive values is
  // safe even though `w` itself is re-created each render. If any of these ever
  // became mutable mid-session, the memo deps would need to track that explicitly.
  const dataCount = React.useMemo(() => parseScopes(w.scopes).count, [w.scopes]);
  const durChip = React.useMemo(() => durationInfo(w.durationType, w.sharingDuration).chip, [w.durationType, w.sharingDuration]);
  const recipient = React.useMemo(() => recipientName(w.clientId), [w.clientId]);

  const onApprove = () => {
    if (!selected.length) { setSelError(true); return; }
    setResult({ kind: 'approved', submit: () => approveConsent(selected, { preview, onResult: () => {} }) });
  };
  const onDeny = () => {
    setResult({ kind: 'denied', submit: () => denyConsent({ preview, onResult: () => {} }) });
  };

  if (result) {
    return (
      <ResultScreen
        kind={result.kind}
        recipient={recipient}
        summary={result.kind === 'approved'
          ? { accounts: `${selected.length} of ${(accounts || []).length}`, dataTypes: dataCount, period: durChip }
          : null}
        onContinue={result.submit}
      />
    );
  }

  return (
    <Box sx={{
      minHeight: '100dvh', bgcolor: 'background.default',
      backgroundImage: (t) =>
        `radial-gradient(1100px 420px at 50% -8%, ${alpha(t.palette.primary.main, t.palette.mode === 'dark' ? 0.16 : 0.10)}, transparent 60%)`,
    }}>
      <BrandHeader mode={mode} onToggleMode={onToggleMode} />
      <Container maxWidth="sm" sx={{ px: { xs: 1.5, sm: 2 }, py: 2 }}>
        {loading && <ConsentSkeleton />}
        {!loading && loadError && (
          <Alert severity="error" variant="outlined" sx={{ borderRadius: 3, mt: 2 }}>
            We couldn't load your accounts. Please go back and try again.
          </Alert>
        )}
        {!loading && !loadError && accounts && (
          <Stack spacing={2}>
            <FlowStepper activeStep={selected.length ? 2 : 1} sx={{ mt: 1, mb: 0.5 }} />
            <Reveal delay={0}><RequestBanner clientId={w.clientId} /></Reveal>
            <Reveal delay={70}><DataClusters scopes={w.scopes} /></Reveal>
            <Reveal delay={110}><SafetyPanel /></Reveal>
            <Reveal delay={140}>
              <AccountList
                accounts={accounts}
                selected={selected}
                onChange={(s) => { setSelected(s); if (s.length) setSelError(false); }}
                error={selError}
              />
            </Reveal>
            <Reveal delay={210}>
              <DurationBadge
                durationType={w.durationType}
                sharingDuration={w.sharingDuration}
                amend={w.amendConsent}
                prevConsentId={w.prevConsentId}
              />
            </Reveal>
            <Reveal delay={280}>
              <SelectionSummary
                selectedCount={selected.length}
                totalAccounts={accounts.length}
                dataCount={dataCount}
                durationChip={durChip}
              />
            </Reveal>
            <TrustBar />
            <ConsentActions count={selected.length} onApprove={onApprove} onDeny={onDeny} busy={false} />
          </Stack>
        )}
      </Container>
    </Box>
  );
}
