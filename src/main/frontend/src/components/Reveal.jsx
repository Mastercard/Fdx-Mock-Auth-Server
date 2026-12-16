import * as React from 'react';
import Box from '@mui/material/Box';

// Staggered slide-up + fade reveal. Honours prefers-reduced-motion (renders static).
export default function Reveal({ children, delay = 0, y = 14 }) {
  const reduce = typeof window !== 'undefined' && window.matchMedia
    ? window.matchMedia('(prefers-reduced-motion: reduce)').matches : false;
  const [shown, setShown] = React.useState(reduce);
  React.useEffect(() => {
    if (reduce) return;
    const id = setTimeout(() => setShown(true), delay);
    return () => clearTimeout(id);
  }, [delay, reduce]);
  return (
    <Box
      sx={{
        opacity: shown ? 1 : 0,
        transform: shown ? 'none' : `translateY(${y}px)`,
        transition: (t) => `opacity 420ms ${t.custom.motion.easing}, transform 420ms ${t.custom.motion.easing}`,
        willChange: 'opacity, transform',
      }}
    >
      {children}
    </Box>
  );
}
