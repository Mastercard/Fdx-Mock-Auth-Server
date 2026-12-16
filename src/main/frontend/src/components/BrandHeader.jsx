import * as React from 'react';
import Box from '@mui/material/Box';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import IconButton from '@mui/material/IconButton';
import Tooltip from '@mui/material/Tooltip';
import LightModeRoundedIcon from '@mui/icons-material/LightModeRounded';
import DarkModeRoundedIcon from '@mui/icons-material/DarkModeRounded';
import LockRoundedIcon from '@mui/icons-material/LockRounded';
import { useTheme } from '@mui/material/styles';
import BrandMark from './BrandMark';
import { brandContent } from '../brand';

export default function BrandHeader({ mode, onToggleMode }) {
  const theme = useTheme();
  const c = brandContent(theme.custom.brandKey);
  return (
    <Box
      component="header"
      sx={{
        position: 'sticky', top: 0, zIndex: 10,
        backdropFilter: 'saturate(1.2) blur(8px)',
        background: (t) => (t.palette.mode === 'dark' ? 'rgba(14,17,22,0.72)' : 'rgba(255,255,255,0.78)'),
        borderBottom: (t) => `1px solid ${t.palette.divider}`,
      }}
    >
      <Stack direction="row" alignItems="center" spacing={1.5}
        sx={{ maxWidth: 560, mx: 'auto', px: 2.5, py: 1.25 }}>
        <BrandMark size={30} />
        <Box sx={{ flexGrow: 1, minWidth: 0 }}>
          <Typography variant="subtitle1" sx={{ lineHeight: 1.1 }} noWrap>{c.bankName}</Typography>
          <Typography variant="caption" color="text.secondary" noWrap>{c.poweredBy}</Typography>
        </Box>
        <Stack direction="row" alignItems="center" spacing={0.5}
          sx={{ color: 'text.secondary', mr: 0.5 }}>
          <LockRoundedIcon sx={{ fontSize: 15 }} />
          <Typography variant="caption" sx={{ fontWeight: 600 }}>Secure</Typography>
        </Stack>
        <Tooltip title={mode === 'dark' ? 'Light mode' : 'Dark mode'}>
          <IconButton size="small" onClick={onToggleMode} aria-label="Toggle colour mode">
            {mode === 'dark' ? <LightModeRoundedIcon fontSize="small" /> : <DarkModeRoundedIcon fontSize="small" />}
          </IconButton>
        </Tooltip>
      </Stack>
    </Box>
  );
}
