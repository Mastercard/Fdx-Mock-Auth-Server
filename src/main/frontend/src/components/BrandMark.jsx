import * as React from 'react';
import Box from '@mui/material/Box';
import { useTheme } from '@mui/material/styles';
import { BRAND } from '../brand';

// Interlocking-circles mark for Mastercard; a soft gradient shield for neutral.
export default function BrandMark({ size = 34 }) {
  const theme = useTheme();
  const brand = theme.custom.brandKey || BRAND;
  if (brand === 'mastercard') {
    const r = size * 0.32;
    const cy = size / 2;
    return (
      <Box aria-hidden sx={{ width: size, height: size, display: 'inline-flex' }}>
        <svg width={size} height={size} viewBox={`0 0 ${size} ${size}`} role="img">
          <circle cx={size * 0.38} cy={cy} r={r} fill="#EB001B" />
          <circle cx={size * 0.62} cy={cy} r={r} fill="#F79E1B" />
          <path
            d={`M ${size / 2} ${cy - r * 0.92}
                A ${r} ${r} 0 0 1 ${size / 2} ${cy + r * 0.92}
                A ${r} ${r} 0 0 1 ${size / 2} ${cy - r * 0.92} Z`}
            fill="#FF5F00"
          />
        </svg>
      </Box>
    );
  }
  return (
    <Box
      aria-hidden
      sx={{
        width: size, height: size, borderRadius: size * 0.28,
        background: theme.custom.gradient, display: 'inline-flex',
      }}
    />
  );
}
