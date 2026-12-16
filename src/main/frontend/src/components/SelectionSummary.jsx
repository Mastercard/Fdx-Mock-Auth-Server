import * as React from 'react';
import Paper from '@mui/material/Paper';
import Stack from '@mui/material/Stack';
import Box from '@mui/material/Box';
import Typography from '@mui/material/Typography';
import AccountBalanceWalletRoundedIcon from '@mui/icons-material/AccountBalanceWalletRounded';
import DatasetRoundedIcon from '@mui/icons-material/DatasetRounded';
import ScheduleRoundedIcon from '@mui/icons-material/ScheduleRounded';
import { useTheme, alpha } from '@mui/material/styles';

function Stat({ Icon, value, label }) {
  const theme = useTheme();
  return (
    <Stack direction="row" spacing={1} alignItems="center" sx={{ minWidth: 0 }}>
      <Box sx={{
        width: 30, height: 30, borderRadius: 2, flexShrink: 0, display: 'grid', placeItems: 'center',
        color: 'primary.main', bgcolor: alpha(theme.palette.primary.main, 0.1),
      }}>
        <Icon sx={{ fontSize: 17 }} />
      </Box>
      <Box sx={{ minWidth: 0 }}>
        <Typography variant="subtitle2" sx={{ color: 'text.primary', lineHeight: 1.1 }} noWrap>{value}</Typography>
        <Typography variant="caption" color="text.secondary" noWrap component="div">{label}</Typography>
      </Box>
    </Stack>
  );
}

// Live, at-a-glance summary of the consent decision — a hallmark of good consent UX.
export default function SelectionSummary({ selectedCount, totalAccounts, dataCount, durationChip }) {
  return (
    <Paper
      elevation={0}
      aria-live="polite"
      sx={{
        p: 1.5, borderRadius: 4,
        background: (t) => `linear-gradient(0deg, ${alpha(t.palette.primary.main, 0.05)}, ${alpha(t.palette.primary.main, 0.05)})`,
        borderColor: (t) => alpha(t.palette.primary.main, 0.25),
      }}
    >
      <Stack direction="row" spacing={2} justifyContent="space-around" alignItems="center" flexWrap="wrap">
        <Stat Icon={AccountBalanceWalletRoundedIcon} value={`${selectedCount} of ${totalAccounts}`} label="accounts" />
        <Box sx={{ width: '1px', alignSelf: 'stretch', bgcolor: 'divider', display: { xs: 'none', sm: 'block' } }} />
        <Stat Icon={DatasetRoundedIcon} value={dataCount} label={`data ${dataCount === 1 ? 'type' : 'types'}`} />
        <Box sx={{ width: '1px', alignSelf: 'stretch', bgcolor: 'divider', display: { xs: 'none', sm: 'block' } }} />
        <Stat Icon={ScheduleRoundedIcon} value={durationChip} label="period" />
      </Stack>
    </Paper>
  );
}
