import * as React from 'react';
import Paper from '@mui/material/Paper';
import Stack from '@mui/material/Stack';
import Skeleton from '@mui/material/Skeleton';

function Card({ rows = 3 }) {
  return (
    <Paper elevation={0} sx={{ p: 2.25, borderRadius: 4 }}>
      <Skeleton width="40%" height={18} />
      <Skeleton width="65%" height={26} sx={{ mb: 1.5 }} />
      <Stack spacing={1}>
        {Array.from({ length: rows }).map((_, i) => (
          <Skeleton key={i} variant="rounded" height={58} sx={{ borderRadius: 3 }} />
        ))}
      </Stack>
    </Paper>
  );
}

export default function ConsentSkeleton() {
  return (
    <Stack spacing={2}>
      <Paper elevation={0} sx={{ p: 2.5, borderRadius: 4 }}>
        <Stack alignItems="center" spacing={1.5}>
          <Skeleton variant="circular" width={48} height={48} />
          <Skeleton width="60%" height={30} />
          <Skeleton width="80%" height={18} />
        </Stack>
      </Paper>
      <Card rows={2} />
      <Card rows={3} />
    </Stack>
  );
}
