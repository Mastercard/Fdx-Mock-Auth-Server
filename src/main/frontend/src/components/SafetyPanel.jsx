import * as React from 'react';
import Paper from '@mui/material/Paper';
import Stack from '@mui/material/Stack';
import Box from '@mui/material/Box';
import Typography from '@mui/material/Typography';
import CheckRoundedIcon from '@mui/icons-material/CheckRounded';
import CloseRoundedIcon from '@mui/icons-material/CloseRounded';
import { useTheme, alpha } from '@mui/material/styles';
import SectionTitle from './SectionTitle';

// Reassurance panel: the classic Open Banking "what they can / can't do" list.
// Pure presentation — reinforces data-minimisation so the user trusts the share.
const CAN = [
  'View the account balances you select',
  'See transaction history for those accounts',
  'Read the account details you approve',
];
const CANNOT = [
  'Move, send or withdraw any money',
  'See your banking password or login',
  'Access accounts you did not select',
];

function Row({ ok, text }) {
  const theme = useTheme();
  const color = ok ? theme.palette.success.main : theme.palette.error.main;
  const Icon = ok ? CheckRoundedIcon : CloseRoundedIcon;
  return (
    <Stack direction="row" spacing={1.25} alignItems="center">
      <Box sx={{
        width: 22, height: 22, borderRadius: '50%', flexShrink: 0, display: 'grid', placeItems: 'center',
        color, bgcolor: alpha(color, 0.14),
      }}>
        <Icon sx={{ fontSize: 15 }} />
      </Box>
      <Typography variant="body2" sx={{ color: 'text.primary' }}>{text}</Typography>
    </Stack>
  );
}

export default function SafetyPanel() {
  return (
    <Paper elevation={0} sx={{ p: 2.25, borderRadius: 4 }}>
      <SectionTitle overline="Your protection" title="What they can and can't do" />
      <Stack spacing={1.25} sx={{ mt: 1.75 }}>
        {CAN.map((t) => <Row key={t} ok text={t} />)}
        {CANNOT.map((t) => <Row key={t} ok={false} text={t} />)}
      </Stack>
    </Paper>
  );
}
