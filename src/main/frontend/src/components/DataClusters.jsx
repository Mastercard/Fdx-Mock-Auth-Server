import * as React from 'react';
import Paper from '@mui/material/Paper';
import Stack from '@mui/material/Stack';
import Box from '@mui/material/Box';
import Typography from '@mui/material/Typography';
import Collapse from '@mui/material/Collapse';
import ButtonBase from '@mui/material/ButtonBase';
import ExpandMoreRoundedIcon from '@mui/icons-material/ExpandMoreRounded';
import { useTheme, alpha } from '@mui/material/styles';
import SectionTitle from './SectionTitle';
import { parseScopes } from '../scopes';

function ClusterRow({ item, expanded, onToggle }) {
  const theme = useTheme();
  const Icon = item.Icon;
  return (
    <Box sx={{ borderRadius: 3, border: (t) => `1px solid ${t.palette.divider}`, overflow: 'hidden' }}>
      <ButtonBase
        onClick={onToggle}
        aria-expanded={expanded}
        sx={{ width: '100%', justifyContent: 'flex-start', p: 1.25, gap: 1.25 }}
      >
        <Box sx={{
          width: 38, height: 38, borderRadius: 2, flexShrink: 0,
          display: 'grid', placeItems: 'center',
          color: 'primary.main', bgcolor: alpha(theme.palette.primary.main, 0.1),
        }}>
          <Icon fontSize="small" />
        </Box>
        <Box sx={{ flexGrow: 1, textAlign: 'left', minWidth: 0 }}>
          <Typography variant="subtitle2" sx={{ color: 'text.primary' }} noWrap>{item.label}</Typography>
        </Box>
        <ExpandMoreRoundedIcon
          sx={{ color: 'text.secondary', transition: 'transform .2s', transform: expanded ? 'rotate(180deg)' : 'none' }}
        />
      </ButtonBase>
      <Collapse in={expanded} unmountOnExit>
        <Typography variant="body2" sx={{ px: 1.5, pb: 1.5, pl: 7 }}>{item.why}</Typography>
      </Collapse>
    </Box>
  );
}

export default function DataClusters({ scopes }) {
  const { clusters, identity } = React.useMemo(() => parseScopes(scopes), [scopes]);
  const [open, setOpen] = React.useState(-1);
  return (
    <Paper elevation={0} sx={{ p: 2.25, borderRadius: 4 }}>
      <SectionTitle
        title="Data you'll share"
        caption={`${clusters.length} data ${clusters.length === 1 ? 'type' : 'types'}${identity ? ' + sign-in identity' : ''}`}
      />
      <Stack spacing={1} sx={{ mt: 1.5 }}>
        {clusters.map((it, i) => (
          <ClusterRow key={it.key} item={it} expanded={open === i} onToggle={() => setOpen(open === i ? -1 : i)} />
        ))}
      </Stack>
    </Paper>
  );
}
