import * as React from 'react';
import Paper from '@mui/material/Paper';
import Stack from '@mui/material/Stack';
import Box from '@mui/material/Box';
import Typography from '@mui/material/Typography';
import ButtonBase from '@mui/material/ButtonBase';
import Button from '@mui/material/Button';
import Collapse from '@mui/material/Collapse';
import Alert from '@mui/material/Alert';
import CheckCircleRoundedIcon from '@mui/icons-material/CheckCircleRounded';
import RadioButtonUncheckedRoundedIcon from '@mui/icons-material/RadioButtonUncheckedRounded';
import { useTheme, alpha } from '@mui/material/styles';
import SectionTitle from './SectionTitle';
import { accountIcon, accountTypeLabel, maskedNumber, money, rawBalance } from '../util/format';

function AccountCard({ acct, selected, onToggle }) {
  const theme = useTheme();
  const Icon = accountIcon(acct);
  const bal = money(acct);
  const raw = rawBalance(acct);
  const mask = maskedNumber(acct);
  const name = acct.nickname || acct.productName || accountTypeLabel(acct);
  const balColor = raw == null ? 'text.primary' : raw < 0 ? 'error.main' : 'success.main';
  return (
    <ButtonBase
      onClick={onToggle}
      role="checkbox"
      aria-checked={selected}
      aria-label={`${name}, ${accountTypeLabel(acct)}${bal ? ', balance ' + bal : ''}`}
      sx={{
        width: '100%', textAlign: 'left', p: 1.25, gap: 1.25, borderRadius: 3,
        border: '1.5px solid',
        borderColor: selected ? 'primary.main' : 'divider',
        bgcolor: selected ? theme.custom.selectedBg : 'transparent',
        boxShadow: selected ? `0 6px 20px -12px ${alpha(theme.palette.primary.main, 0.6)}` : 'none',
        transition: `border-color ${theme.custom.motion.fast} ${theme.custom.motion.easing}, background ${theme.custom.motion.fast}, box-shadow ${theme.custom.motion.base}, transform ${theme.custom.motion.fast}`,
        '&:active': { transform: 'scale(0.992)' },
      }}
    >
      <Box sx={{
        width: 42, height: 42, borderRadius: 2.5, flexShrink: 0, display: 'grid', placeItems: 'center',
        color: selected ? 'primary.main' : 'text.secondary',
        bgcolor: selected ? alpha(theme.palette.primary.main, 0.12) : theme.custom.surfaces.subtle,
        transition: `color ${theme.custom.motion.fast}, background ${theme.custom.motion.fast}`,
      }}>
        <Icon />
      </Box>
      <Box sx={{ flexGrow: 1, minWidth: 0 }}>
        <Typography variant="subtitle2" sx={{ color: 'text.primary' }} noWrap>{name}</Typography>
        <Typography variant="caption" color="text.secondary" noWrap component="div">
          {accountTypeLabel(acct)}{mask ? ` \u00B7 ${mask}` : ''}
        </Typography>
      </Box>
      {bal && (
        <Typography variant="subtitle2" sx={{ color: balColor, whiteSpace: 'nowrap', mr: 0.5 }}>{bal}</Typography>
      )}
      <Box sx={{ flexShrink: 0, display: 'grid', placeItems: 'center', width: 26, height: 26 }}>
        {selected
          ? <CheckCircleRoundedIcon sx={{
              color: 'primary.main',
              animation: 'pop .28s cubic-bezier(0.22,1,0.36,1)',
              '@keyframes pop': { '0%': { transform: 'scale(0.4)', opacity: 0 }, '100%': { transform: 'scale(1)', opacity: 1 } },
            }} />
          : <RadioButtonUncheckedRoundedIcon sx={{ color: 'text.disabled' }} />}
      </Box>
    </ButtonBase>
  );
}

export default function AccountList({ accounts, selected, onChange, error }) {
  const ids = accounts.map((a) => String(a.accountId));
  const allSelected = ids.length > 0 && ids.every((id) => selected.includes(id));

  const toggle = (id) => {
    const next = selected.includes(id) ? selected.filter((x) => x !== id) : [...selected, id];
    onChange(next);
  };
  const toggleAll = () => onChange(allSelected ? [] : ids);

  return (
    <Paper elevation={0} sx={{ p: 2.25, borderRadius: 4 }}>
      <SectionTitle
        title="Choose accounts to share"
        caption="Select one or more accounts. Only what you pick is shared."
        action={
          <Button size="small" onClick={toggleAll} sx={{ flexShrink: 0, mt: 0.5 }}>
            {allSelected ? 'Clear all' : 'Select all'}
          </Button>
        }
      />
      <Stack spacing={1} sx={{ mt: 1.5 }}>
        {accounts.map((a) => {
          const id = String(a.accountId);
          return <AccountCard key={id} acct={a} selected={selected.includes(id)} onToggle={() => toggle(id)} />;
        })}
      </Stack>
      <Collapse in={!!error}>
        <Alert severity="error" variant="outlined" sx={{ mt: 1.5, borderRadius: 3 }}>
          Please select at least one account to continue.
        </Alert>
      </Collapse>
    </Paper>
  );
}
