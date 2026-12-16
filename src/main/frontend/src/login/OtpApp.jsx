import * as React from 'react';
import { Alert, Box, Button, Paper, Stack, TextField, Typography } from '@mui/material';

const ERRORS = {
  incorrect: 'Incorrect code. Please try again.',
  expired: 'Code expired. Request a new code.',
};

// A usable challenge must carry the timing fields the screen renders. Guards
// against a 2xx body that parsed but is missing fields (e.g. a redirected page).
function isChallenge(c) {
  return !!c && c.serverTime != null && c.expiresAt != null && c.resendAt != null;
}

export default function OtpApp() {
  const [view, setView] = React.useState(null);
  const [code, setCode] = React.useState('');
  const [error, setError] = React.useState(() =>
    ERRORS[new URLSearchParams(window.location.search).get('error')] || '');
  const [restart, setRestart] = React.useState(false);
  const [busy, setBusy] = React.useState(false);
  const [now, setNow] = React.useState(Date.now());
  const [offset, setOffset] = React.useState(0);

  const updateClock = (challenge) => {
    const time = new Date(challenge.serverTime).getTime();
    setOffset(time - Date.now());
    setNow(time);
  };

  React.useEffect(() => {
    const controller = new AbortController();
    async function load() {
      try {
        const response = await fetch('/login/otp/challenge', {
          cache: 'no-store', signal: controller.signal,
        });
        if (!response.ok) {
          // Error path only: a non-JSON body (HTML page, empty 401/403/5xx) must
          // not surface a raw parser error, so parse defensively for the message.
          const data = await response.json().catch(() => ({}));
          setRestart(response.status === 401);
          throw new Error(data.message || (response.status === 401
            ? 'Your session has expired. Please sign in again.'
            : 'Unable to load the OTP challenge.'));
        }
        // Success path: a 2xx with a non-JSON or malformed body means we never
        // reached the real challenge (e.g. a redirect to login). Fail friendly
        // instead of crashing the screen on missing challenge fields.
        const data = await response.json().catch(() => null);
        if (!data || !isChallenge(data.challenge) || !data.csrfToken || !data.csrfParameter) {
          setRestart(true);
          throw new Error('Your session has expired. Please sign in again.');
        }
        setView(data);
        updateClock(data.challenge);
      } catch (failure) {
        if (failure.name !== 'AbortError') setError(failure.message);
      }
    }
    load();
    return () => controller.abort();
  }, []);

  React.useEffect(() => {
    const timer = setInterval(() => setNow(Date.now() + offset), 1000);
    return () => clearInterval(timer);
  }, [offset]);

  async function resend() {
    setBusy(true);
    setError('');
    try {
      const response = await fetch('/login/otp/resend', {
        method: 'POST',
        // A URLSearchParams body makes fetch set Content-Type:
        // application/x-www-form-urlencoded automatically, which the CSRF filter expects.
        body: new URLSearchParams({ [view.csrfParameter]: view.csrfToken }),
      });
      if (response.status === 403) throw new Error('Session verification failed. Please sign in again.');
      if (!response.ok) {
        // Error path only: parse defensively so a non-JSON body never leaks a
        // raw parser error; a 401 always routes to the restart guidance.
        const data = await response.json().catch(() => ({}));
        setRestart(response.status === 401);
        throw new Error(data.message || (response.status === 401
          ? 'Your session has expired. Please sign in again.'
          : 'Unable to resend the code.'));
      }
      // Success path: validate the replacement challenge before using it so a
      // 2xx non-JSON/malformed body fails friendly (keeping the current challenge)
      // instead of storing an empty challenge and showing NaN timers.
      const data = await response.json().catch(() => null);
      if (!isChallenge(data)) {
        throw new Error('Unable to resend the code. Please try again.');
      }
      setView((current) => ({ ...current, challenge: data }));
      setCode('');
      updateClock(data);
    } catch (failure) {
      setError(failure.message);
    } finally {
      setBusy(false);
    }
  }

  const remaining = view ? Math.max(0, Math.ceil((new Date(view.challenge.expiresAt).getTime() - now) / 1000)) : 0;
  const cooldown = view ? Math.max(0, Math.ceil((new Date(view.challenge.resendAt).getTime() - now) / 1000)) : 0;
  return (
    <Box sx={{ minHeight: '100dvh', display: 'grid', placeItems: 'center', p: 3, bgcolor: 'background.default' }}>
      <Paper sx={{ width: '100%', maxWidth: 420, p: 4, borderRadius: 5 }} elevation={0}>
        <Stack spacing={2}>
          <Typography variant="h2">Verify your sign-in</Typography>
          <Alert severity="warning">Local demo only - displaying the code here is not real two-factor authentication.</Alert>
          {error && <Alert severity="error">{error}</Alert>}
          {!view && !error && <Typography role="status">Loading your code...</Typography>}
          {view && !restart && (
            <>
              <Box sx={{ p: 2, borderRadius: 2, bgcolor: 'action.hover', textAlign: 'center' }}>
                <Typography variant="body2">Your demo OTP</Typography>
                <Typography sx={{ fontSize: 30, fontWeight: 800, letterSpacing: 6 }}>{view.challenge.code}</Typography>
                <Typography variant="caption" role="status">
                  {remaining ? `Expires in ${remaining}s` : 'Code expired. Request a new code.'}
                </Typography>
              </Box>
              <Box component="form" method="post" action="/login/otp/verify">
                <Stack spacing={2}>
                  <input type="hidden" name={view.csrfParameter} value={view.csrfToken} />
                  <TextField name="code" label="Six-digit code" value={code}
                    onChange={(event) => setCode(event.target.value)} required fullWidth autoFocus
                    autoComplete="one-time-code" inputProps={{ inputMode: 'numeric', pattern: '[0-9]{6}', maxLength: 6 }} />
                  <Typography variant="caption">{view.challenge.attemptsRemaining} attempts remaining</Typography>
                  <Button type="submit" variant="contained" disabled={busy || remaining === 0 || !/^[0-9]{6}$/.test(code)}>
                    Verify and sign in
                  </Button>
                </Stack>
              </Box>
              <Button onClick={resend} disabled={busy || cooldown > 0}>
                {cooldown > 0 ? `Resend in ${cooldown}s` : 'Resend code'}
              </Button>
              <Box component="form" method="post" action="/login/otp/cancel">
                <input type="hidden" name={view.csrfParameter} value={view.csrfToken} />
                <Button type="submit" fullWidth disabled={busy}>Back to login</Button>
              </Box>
            </>
          )}
          {(!view || restart) && error && <Button href="/login">Back to login</Button>}
        </Stack>
      </Paper>
    </Box>
  );
}
