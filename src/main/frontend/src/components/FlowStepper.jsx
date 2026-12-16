import * as React from 'react';
import Box from '@mui/material/Box';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import CheckRoundedIcon from '@mui/icons-material/CheckRounded';
import { useTheme, alpha } from '@mui/material/styles';

const STEPS = ['Sign in', 'Choose', 'Confirm', 'Done'];

// Compact, brand-styled progress indicator shown across the flow:
//   0 Sign in · 1 Choose · 2 Confirm · 3 Done
function Dot({ index, active, complete }) {
  const theme = useTheme();
  const on = active || complete;
  return (
    <Stack alignItems="center" spacing={0.6} sx={{ minWidth: 0, flexShrink: 0 }}>
      <Box
        aria-current={active ? 'step' : undefined}
        sx={{
          width: 28, height: 28, borderRadius: '50%', display: 'grid', placeItems: 'center',
          fontSize: 13, fontWeight: 800, transition: 'all .3s ease',
          color: on ? '#fff' : theme.palette.text.secondary,
          background: on ? theme.custom.gradient : 'transparent',
          border: on ? 'none' : `1.5px solid ${theme.palette.divider}`,
          boxShadow: active ? `0 0 0 4px ${alpha(theme.palette.primary.main, 0.16)}` : 'none',
        }}
      >
        {complete ? <CheckRoundedIcon sx={{ fontSize: 17 }} /> : index + 1}
      </Box>
      <Typography
        variant="caption"
        sx={{
          fontWeight: active ? 700 : 600, lineHeight: 1,
          color: active ? 'text.primary' : 'text.secondary',
          display: { xs: active ? 'block' : 'none', sm: 'block' },
        }}
      >
        {STEPS[index]}
      </Typography>
    </Stack>
  );
}

export default function FlowStepper({ activeStep = 0, sx }) {
  const theme = useTheme();
  return (
    <Stack
      direction="row"
      alignItems="flex-start"
      justifyContent="center"
      aria-label="Progress"
      sx={{ width: '100%', maxWidth: 420, mx: 'auto', px: 1, ...sx }}
    >
      {STEPS.map((_, i) => (
        <React.Fragment key={i}>
          <Dot index={i} active={i === activeStep} complete={i < activeStep} />
          {i < STEPS.length - 1 && (
            <Box
              sx={{
                flexGrow: 1, height: 2, mt: '13px', mx: 0.75, borderRadius: 1,
                transition: 'background .3s ease',
                background: i < activeStep
                  ? theme.custom.gradient
                  : theme.palette.divider,
              }}
            />
          )}
        </React.Fragment>
      ))}
    </Stack>
  );
}
