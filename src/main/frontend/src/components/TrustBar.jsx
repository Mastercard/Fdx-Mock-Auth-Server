import * as React from 'react';
import Stack from '@mui/material/Stack';
import Box from '@mui/material/Box';
import Typography from '@mui/material/Typography';
import LockRoundedIcon from '@mui/icons-material/LockRounded';
import VerifiedUserRoundedIcon from '@mui/icons-material/VerifiedUserRounded';
import ReplayRoundedIcon from '@mui/icons-material/ReplayRounded';

const ITEMS = [
  { Icon: LockRoundedIcon, label: 'Bank-grade encryption' },
  { Icon: ReplayRoundedIcon, label: 'Revoke anytime' },
  { Icon: VerifiedUserRoundedIcon, label: 'FDX / FAPI compliant' },
];

export default function TrustBar() {
  return (
    <Stack
      direction="row"
      justifyContent="center"
      flexWrap="wrap"
      sx={{ gap: 2, px: 2, py: 1.5, color: 'text.secondary' }}
    >
      {ITEMS.map(({ Icon, label }) => (
        <Stack key={label} direction="row" alignItems="center" spacing={0.75}>
          <Icon sx={{ fontSize: 16, color: 'success.main' }} />
          <Typography variant="caption" sx={{ fontWeight: 600 }}>{label}</Typography>
        </Stack>
      ))}
    </Stack>
  );
}
