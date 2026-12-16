import * as React from 'react';
import Box from '@mui/material/Box';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';

export default function SectionTitle({ overline, title, caption, action }) {
  return (
    <Stack direction="row" alignItems="flex-start" justifyContent="space-between" spacing={1}>
      <Box sx={{ minWidth: 0 }}>
        {overline && (
          <Typography variant="overline" sx={{ color: 'primary.main', display: 'block', lineHeight: 1.4 }}>
            {overline}
          </Typography>
        )}
        <Typography variant="h3" component="h2">{title}</Typography>
        {caption && <Typography variant="body2" sx={{ mt: 0.25 }}>{caption}</Typography>}
      </Box>
      {action}
    </Stack>
  );
}
