import * as React from 'react';
import Paper from '@mui/material/Paper';
import Stack from '@mui/material/Stack';
import Box from '@mui/material/Box';
import Typography from '@mui/material/Typography';
import Chip from '@mui/material/Chip';
import Alert from '@mui/material/Alert';
import ScheduleRoundedIcon from '@mui/icons-material/ScheduleRounded';
import AutorenewRoundedIcon from '@mui/icons-material/AutorenewRounded';
import BoltRoundedIcon from '@mui/icons-material/BoltRounded';
import { useTheme, alpha } from '@mui/material/styles';
import SectionTitle from './SectionTitle';
import { durationInfo } from '../util/duration';

const ICONS = { one_time: BoltRoundedIcon, persistent: AutorenewRoundedIcon, time_bound: ScheduleRoundedIcon };

export default function DurationBadge({ durationType, sharingDuration, amend, prevConsentId }) {
  const theme = useTheme();
  const info = durationInfo(durationType, sharingDuration);
  const Icon = ICONS[info.kind] || ScheduleRoundedIcon;
  return (
    <Paper elevation={0} sx={{ p: 2.25, borderRadius: 4 }}>
      <SectionTitle title="Sharing period" />
      <Stack direction="row" spacing={1.5} alignItems="center" sx={{ mt: 1.5 }}>
        <Box sx={{
          width: 42, height: 42, borderRadius: 2.5, flexShrink: 0, display: 'grid', placeItems: 'center',
          color: 'primary.main', bgcolor: alpha(theme.palette.primary.main, 0.1),
        }}>
          <Icon />
        </Box>
        <Box sx={{ flexGrow: 1, minWidth: 0 }}>
          <Typography variant="subtitle2" sx={{ color: 'text.primary' }}>{info.title}</Typography>
          <Typography variant="body2">{info.detail}</Typography>
        </Box>
        <Chip label={info.chip} size="small" color="primary" variant="outlined" sx={{ flexShrink: 0 }} />
      </Stack>
      {amend && (
        <Alert severity="info" variant="outlined" sx={{ mt: 1.5, borderRadius: 3 }}>
          You're updating an existing consent{prevConsentId ? ` (ID ${prevConsentId})` : ''}.
        </Alert>
      )}
    </Paper>
  );
}
