import * as React from 'react';
import Box from '@mui/material/Box';
import Stack from '@mui/material/Stack';
import Button from '@mui/material/Button';
import Typography from '@mui/material/Typography';
import CircularProgress from '@mui/material/CircularProgress';
import CheckCircleRoundedIcon from '@mui/icons-material/CheckCircleRounded';

export default function ConsentActions({ count, onApprove, onDeny, busy }) {
  const canApprove = count > 0 && !busy;
  return (
    <Box sx={{ pt: 0.5, pb: 1 }}>
      <Stack spacing={1}>
        <Button
          fullWidth size="large" variant="contained" onClick={onApprove} disabled={!canApprove}
          startIcon={busy ? <CircularProgress size={18} color="inherit" /> : <CheckCircleRoundedIcon />}
        >
          {busy ? 'Securing\u2026' : `Approve & share${count ? ` (${count})` : ''}`}
        </Button>
        <Button fullWidth size="large" variant="outlined" onClick={onDeny} disabled={busy}>
          Deny
        </Button>
        <Typography variant="caption" color="text.secondary" sx={{ textAlign: 'center', mt: 0.5, display: 'block' }}>
          {count > 0
            ? 'By approving, you allow this app to access the selected data for the period shown.'
            : 'Select at least one account to continue.'}
        </Typography>
      </Stack>
    </Box>
  );
}
