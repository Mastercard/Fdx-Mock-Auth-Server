import * as React from 'react';
import Box from '@mui/material/Box';
import Stack from '@mui/material/Stack';
import Paper from '@mui/material/Paper';
import Typography from '@mui/material/Typography';
import Button from '@mui/material/Button';
import CheckCircleRoundedIcon from '@mui/icons-material/CheckCircleRounded';
import { useTheme, alpha } from '@mui/material/styles';
import BrandHeader from '../components/BrandHeader';
import TrustBar from '../components/TrustBar';
import { brandContent } from '../brand';

// Neutral "you're signed in" landing shown at the root path (e.g. after a direct
// sign-in that had no pending authorization request). Avoids a raw error page.
export default function HomeApp({ mode, onToggleMode }) {
  const theme = useTheme();
  const c = brandContent(theme.custom.brandKey);
  return (
    <Box sx={{
      minHeight: '100dvh', bgcolor: 'background.default',
      backgroundImage: (t) =>
        `radial-gradient(1100px 440px at 50% -8%, ${alpha(t.palette.primary.main, t.palette.mode === 'dark' ? 0.16 : 0.1)}, transparent 60%)`,
    }}>
      <BrandHeader mode={mode} onToggleMode={onToggleMode} />
      <Box sx={{ display: 'grid', placeItems: 'center', px: 2, py: 6 }}>
        <Paper elevation={0} sx={{ maxWidth: 440, width: '100%', p: { xs: 3, sm: 4 }, borderRadius: 5, textAlign: 'center' }}>
          <Stack spacing={2} alignItems="center">
            <Box sx={{
              width: 72, height: 72, borderRadius: '50%', display: 'grid', placeItems: 'center',
              color: 'success.main', bgcolor: alpha(theme.palette.success.main, 0.12),
            }}>
              <CheckCircleRoundedIcon sx={{ fontSize: 40 }} />
            </Box>
            <Typography variant="h2">You're signed in</Typography>
            <Typography variant="body2" sx={{ maxWidth: 340 }}>
              You're securely signed in to {c.bankName}. There's nothing to do here —
              return to the app that sent you to continue connecting your accounts.
            </Typography>
            <Box component="form" method="post" action="/logout" sx={{ mt: 1 }}>
              <Button type="submit" variant="outlined" size="large">Sign out</Button>
            </Box>
          </Stack>
        </Paper>
        <Box sx={{ mt: 2 }}><TrustBar /></Box>
      </Box>
    </Box>
  );
}
