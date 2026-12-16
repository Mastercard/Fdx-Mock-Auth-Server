import * as React from 'react';
import Paper from '@mui/material/Paper';
import Stack from '@mui/material/Stack';
import Box from '@mui/material/Box';
import Avatar from '@mui/material/Avatar';
import Typography from '@mui/material/Typography';
import Chip from '@mui/material/Chip';
import SyncAltRoundedIcon from '@mui/icons-material/SyncAltRounded';
import VerifiedRoundedIcon from '@mui/icons-material/VerifiedRounded';
import { useTheme } from '@mui/material/styles';
import BrandMark from './BrandMark';
import { recipientName, recipientInitials, brandContent } from '../brand';

export default function RequestBanner({ clientId }) {
  const theme = useTheme();
  const name = recipientName(clientId);
  const c = brandContent(theme.custom.brandKey);
  return (
    <Paper elevation={0} sx={{ p: 2.5, borderRadius: 4, overflow: 'hidden', position: 'relative' }}>
      <Box sx={{ position: 'absolute', inset: 0, opacity: 0.06, background: theme.custom.gradient }} />
      <Stack spacing={2} sx={{ position: 'relative' }}>
        <Stack direction="row" alignItems="center" justifyContent="center" spacing={1.5}>
          <Avatar sx={{ width: 48, height: 48, fontWeight: 800, background: theme.custom.gradient, color: '#fff' }}>
            {recipientInitials(name)}
          </Avatar>
          <SyncAltRoundedIcon sx={{ color: 'text.secondary' }} />
          <Avatar variant="rounded" sx={{ width: 48, height: 48, bgcolor: 'background.default', border: (t) => `1px solid ${t.palette.divider}` }}>
            <BrandMark size={26} />
          </Avatar>
        </Stack>
        <Box sx={{ textAlign: 'center' }}>
          <Typography variant="h2" component="h1">
            Connect <Box component="span" sx={{ color: 'primary.main' }}>{name}</Box>
          </Typography>
          <Stack direction="row" spacing={0.75} alignItems="center" justifyContent="center" sx={{ mt: 1 }}>
            <Chip
              size="small"
              color="success"
              variant="outlined"
              icon={<VerifiedRoundedIcon />}
              label="Verified"
              sx={{ fontWeight: 700, '& .MuiChip-icon': { fontSize: 16 } }}
            />
            <Typography variant="caption" sx={{ color: 'text.secondary', fontWeight: 600 }}>
              Regulated recipient · FDX certified
            </Typography>
          </Stack>
          <Typography variant="body2" sx={{ mt: 0.75 }}>
            {name} wants to securely access your {c.bankName} data. Review what you're sharing and choose your accounts.
          </Typography>
        </Box>
      </Stack>
    </Paper>
  );
}
