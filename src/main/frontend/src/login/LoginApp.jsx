import * as React from 'react';
import Box from '@mui/material/Box';
import Stack from '@mui/material/Stack';
import Paper from '@mui/material/Paper';
import Typography from '@mui/material/Typography';
import TextField from '@mui/material/TextField';
import Button from '@mui/material/Button';
import InputAdornment from '@mui/material/InputAdornment';
import IconButton from '@mui/material/IconButton';
import Alert from '@mui/material/Alert';
import Chip from '@mui/material/Chip';
import Fade from '@mui/material/Fade';
import Tooltip from '@mui/material/Tooltip';
import Visibility from '@mui/icons-material/VisibilityRounded';
import VisibilityOff from '@mui/icons-material/VisibilityOffRounded';
import LockRoundedIcon from '@mui/icons-material/LockRounded';
import LightModeRoundedIcon from '@mui/icons-material/LightModeRounded';
import DarkModeRoundedIcon from '@mui/icons-material/DarkModeRounded';
import { useTheme } from '@mui/material/styles';

import BrandMark from '../components/BrandMark';
import FlowStepper from '../components/FlowStepper';
import { brandContent } from '../brand';

export default function LoginApp({ mode, onToggleMode, preview }) {
  const theme = useTheme();
  const c = brandContent(theme.custom.brandKey);
  const [showPw, setShowPw] = React.useState(false);
  const hasError = !preview && /[?&]error/.test(typeof window !== 'undefined' ? window.location.search : '');
  const restartOtp = !preview && /[?&]otp=restart(?:&|$)/.test(typeof window !== 'undefined' ? window.location.search : '');

  return (
    <Box sx={{ minHeight: '100dvh', display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1.05fr 1fr' } }}>
      {/* Brand panel */}
      <Box sx={{
        position: 'relative', display: { xs: 'none', md: 'flex' }, flexDirection: 'column',
        justifyContent: 'space-between', p: 6, color: '#fff', overflow: 'hidden',
        background: theme.custom.gradient,
      }}>
        <Box sx={{ position: 'absolute', inset: 0, opacity: 0.16,
          background: 'radial-gradient(900px 500px at 10% 0%, #fff, transparent 60%)' }} />
        <Stack direction="row" spacing={1.5} alignItems="center" sx={{ position: 'relative' }}>
          <Box sx={{ bgcolor: 'rgba(255,255,255,0.18)', p: 0.75, borderRadius: 2, display: 'inline-flex' }}>
            <BrandMark size={26} />
          </Box>
          <Typography sx={{ fontWeight: 800 }}>{c.platform}</Typography>
        </Stack>
        <Box sx={{ position: 'relative' }}>
          <Typography variant="h1" sx={{ color: '#fff', maxWidth: 420 }}>{c.tagline}</Typography>
          <Typography sx={{ mt: 1.5, opacity: 0.92, maxWidth: 400 }}>
            Sign in to review and approve what you share — with bank-grade security and full control.
          </Typography>
          <Stack direction="row" spacing={1} sx={{ mt: 3 }}>
            <Chip label="Encrypted" size="small" sx={{ bgcolor: 'rgba(255,255,255,0.18)', color: '#fff', fontWeight: 600 }} />
            <Chip label="FDX / FAPI" size="small" sx={{ bgcolor: 'rgba(255,255,255,0.18)', color: '#fff', fontWeight: 600 }} />
            <Chip label="Revoke anytime" size="small" sx={{ bgcolor: 'rgba(255,255,255,0.18)', color: '#fff', fontWeight: 600 }} />
          </Stack>
        </Box>
        <Typography variant="caption" sx={{ position: 'relative', opacity: 0.8 }}>Demo environment</Typography>
      </Box>

      {/* Sign-in card */}
      <Box sx={{ position: 'relative', display: 'grid', placeItems: 'center', p: { xs: 2.5, sm: 4 }, bgcolor: 'background.default' }}>
        <Box sx={{ position: 'absolute', top: 12, right: 12 }}>
          <Tooltip title={mode === 'dark' ? 'Light mode' : 'Dark mode'}>
            <IconButton onClick={onToggleMode} aria-label="Toggle colour mode">
              {mode === 'dark' ? <LightModeRoundedIcon /> : <DarkModeRoundedIcon />}
            </IconButton>
          </Tooltip>
        </Box>
        <Fade in appear>
          <Paper elevation={0} sx={{ width: '100%', maxWidth: 400, p: { xs: 2.5, sm: 4 }, borderRadius: 5 }}>
            <Stack spacing={0.5} sx={{ mb: 3 }}>
              <Box sx={{ display: { md: 'none' }, mb: 1 }}><BrandMark size={32} /></Box>
              <Typography variant="h2">Sign in to continue</Typography>
              <Typography variant="body2">Access your {c.bankName} accounts securely.</Typography>
            </Stack>

            <FlowStepper activeStep={0} sx={{ mb: 3 }} />

            {restartOtp && (
              <Alert severity="warning" sx={{ mb: 2 }}>
                OTP verification ended or the session expired. Please sign in again.
              </Alert>
            )}
            {hasError && (
              <Alert severity="error" variant="outlined" sx={{ mb: 2, borderRadius: 3 }}>
                Incorrect username or password. Please try again.
              </Alert>
            )}

            <Box component="form" method="post" action="/login" noValidate>
              <Stack spacing={2}>
                <TextField name="username" label="Username" autoComplete="username" autoFocus required fullWidth
                  defaultValue={preview ? 'fdxuser' : undefined} />
                <TextField
                  name="password" label="Password" type={showPw ? 'text' : 'password'}
                  autoComplete="current-password" required fullWidth
                  InputProps={{
                    endAdornment: (
                      <InputAdornment position="end">
                        <IconButton onClick={() => setShowPw((s) => !s)} edge="end"
                          aria-label={showPw ? 'Hide password' : 'Show password'}>
                          {showPw ? <VisibilityOff /> : <Visibility />}
                        </IconButton>
                      </InputAdornment>
                    ),
                  }}
                />
                <Button type="submit" variant="contained" size="large" fullWidth>Sign in</Button>
              </Stack>
            </Box>

            <Stack direction="row" alignItems="center" justifyContent="center" spacing={0.75}
              sx={{ mt: 3, color: 'text.secondary' }}>
              <LockRoundedIcon sx={{ fontSize: 15, color: 'success.main' }} />
              <Typography variant="caption" sx={{ fontWeight: 600 }}>Secure sign-in · bank-grade encryption</Typography>
            </Stack>
          </Paper>
        </Fade>
      </Box>
    </Box>
  );
}
