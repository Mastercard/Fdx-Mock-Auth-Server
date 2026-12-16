import * as React from 'react';
import Box from '@mui/material/Box';
import Stack from '@mui/material/Stack';
import Container from '@mui/material/Container';
import Paper from '@mui/material/Paper';
import Typography from '@mui/material/Typography';
import Divider from '@mui/material/Divider';
import Fade from '@mui/material/Fade';
import LinearProgress from '@mui/material/LinearProgress';
import CheckRoundedIcon from '@mui/icons-material/CheckRounded';
import BlockRoundedIcon from '@mui/icons-material/BlockRounded';
import AccountBalanceWalletRoundedIcon from '@mui/icons-material/AccountBalanceWalletRounded';
import CategoryRoundedIcon from '@mui/icons-material/CategoryRounded';
import ScheduleRoundedIcon from '@mui/icons-material/ScheduleRounded';
import LockRoundedIcon from '@mui/icons-material/LockRounded';
import { useTheme, alpha } from '@mui/material/styles';
import FlowStepper from './FlowStepper';

function SummaryRow({ Icon, label, value }) {
  return (
    <Stack direction="row" alignItems="center" spacing={1.5}>
      <Box sx={{
        width: 36, height: 36, borderRadius: 2, flexShrink: 0, display: 'grid', placeItems: 'center',
        color: 'primary.main', bgcolor: (t) => alpha(t.palette.primary.main, 0.1),
      }}>
        <Icon sx={{ fontSize: 20 }} />
      </Box>
      <Typography variant="body2" sx={{ flexGrow: 1, color: 'text.secondary' }}>{label}</Typography>
      <Typography variant="subtitle2" sx={{ color: 'text.primary', textAlign: 'right' }}>{value}</Typography>
    </Stack>
  );
}

// Branded confirmation shown while the decision is submitted. The decision is
// submitted as soon as this screen mounts (the browser then follows the server's
// redirect back to the recipient), so it is recorded even if the user closes the
// tab, and nobody has to click or wait for a timer.
export default function ResultScreen({ kind, recipient, summary, onContinue }) {
  const theme = useTheme();
  const approved = kind === 'approved';
  const color = approved ? theme.palette.success.main : theme.palette.text.secondary;
  const Icon = approved ? CheckRoundedIcon : BlockRoundedIcon;
  const app = recipient || 'the app';

  const done = React.useRef(false);
  React.useEffect(() => {
    if (done.current) return;
    done.current = true;
    onContinue && onContinue();
  }, [onContinue]);

  return (
    <Box sx={{
      minHeight: '100dvh', display: 'grid', placeItems: 'center', bgcolor: 'background.default',
      backgroundImage: (t) =>
        `radial-gradient(1100px 440px at 50% -8%, ${alpha(approved ? t.palette.success.main : t.palette.primary.main, t.palette.mode === 'dark' ? 0.16 : 0.1)}, transparent 60%)`,
    }}>
      <Container maxWidth="xs" sx={{ py: 4 }}>
        <Fade in appear>
          <Paper elevation={0} sx={{ p: { xs: 3, sm: 3.5 }, borderRadius: 5, textAlign: 'center' }}>
            {approved && <FlowStepper activeStep={3} sx={{ mb: 3 }} />}
            <Box sx={{
              width: 84, height: 84, mx: 'auto', borderRadius: '50%', display: 'grid', placeItems: 'center',
              color, bgcolor: alpha(color, 0.12),
              animation: 'pop .5s cubic-bezier(0.22,1,0.36,1)',
              '@keyframes pop': { '0%': { transform: 'scale(0.5)', opacity: 0 }, '100%': { transform: 'scale(1)', opacity: 1 } },
            }}>
              <Icon sx={{ fontSize: 46 }} />
            </Box>

            <Typography variant="h2" sx={{ mt: 2 }}>
              {approved ? "You're connected" : 'Consent declined'}
            </Typography>
            <Typography variant="body2" sx={{ mt: 0.75 }}>
              {approved
                ? <>Your selected accounts are now securely shared with <b>{app}</b>.</>
                : <>No data was shared with <b>{app}</b>.</>}
            </Typography>

            {approved && summary && (
              <Paper variant="outlined" sx={{ mt: 2.5, p: 2, borderRadius: 4, textAlign: 'left', bgcolor: 'transparent' }}>
                <Stack spacing={1.5}>
                  <SummaryRow Icon={AccountBalanceWalletRoundedIcon} label="Accounts shared" value={summary.accounts} />
                  <Divider flexItem />
                  <SummaryRow Icon={CategoryRoundedIcon} label="Data types" value={summary.dataTypes} />
                  <Divider flexItem />
                  <SummaryRow Icon={ScheduleRoundedIcon} label="Sharing period" value={summary.period} />
                </Stack>
              </Paper>
            )}

            <LinearProgress
              aria-label={`Taking you back to ${app}`}
              color={approved ? 'success' : 'primary'}
              sx={{ mt: 2.5, height: 6, borderRadius: 3 }}
            />
            <Typography variant="caption" role="status" aria-live="polite"
              sx={{ display: 'block', mt: 1.25, color: 'text.secondary' }}>
              Taking you back to {app}…
            </Typography>

            {approved && (
              <Stack direction="row" alignItems="center" justifyContent="center" spacing={0.75} sx={{ mt: 2, color: 'text.secondary' }}>
                <LockRoundedIcon sx={{ fontSize: 15, color: 'success.main' }} />
                <Typography variant="caption" sx={{ fontWeight: 600 }}>
                  Encrypted · Revoke anytime from your bank
                </Typography>
              </Stack>
            )}
          </Paper>
        </Fade>
      </Container>
    </Box>
  );
}
