import * as React from 'react';
import { ThemeProvider } from '@mui/material/styles';
import CssBaseline from '@mui/material/CssBaseline';

import { createAppTheme } from './theme';
import { BRAND, MODE_DEFAULT } from './brand';
import ConsentApp from './consent/ConsentApp';
import LoginApp from './login/LoginApp';
import OtpApp from './login/OtpApp';
import HomeApp from './home/HomeApp';
import { SAMPLE_WINDOW } from './sample';

function initialMode() {
  try {
    const saved = localStorage.getItem('of_mode');
    if (saved === 'light' || saved === 'dark') return saved;
  } catch (e) { /* ignore */ }
  if (typeof window !== 'undefined' && window.matchMedia) {
    return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : MODE_DEFAULT;
  }
  return MODE_DEFAULT;
}

function query() {
  try { return new URLSearchParams(window.location.search); } catch (e) { return new URLSearchParams(); }
}

export default function AppRoot() {
  const q = query();
  const previewParam = q.get('preview');
  const preview = previewParam != null;
  const brand = q.get('brand') || BRAND; // allow ?brand=neutral for mockups

  // In preview mode, seed window.* with sample values so screens render standalone.
  if (preview && typeof window !== 'undefined' && !window.__of_seeded) {
    Object.assign(window, SAMPLE_WINDOW);
    window.__of_seeded = true;
  }

  const [mode, setMode] = React.useState(initialMode);
  const toggleMode = () => setMode((m) => {
    const next = m === 'dark' ? 'light' : 'dark';
    try { localStorage.setItem('of_mode', next); } catch (e) { /* ignore */ }
    return next;
  });

  const theme = React.useMemo(() => createAppTheme(brand, mode), [brand, mode]);

  // Route by path/preview: /login/otp -> OtpApp, /login -> LoginApp,
  // root (/) -> HomeApp, else ConsentApp.
  const path = typeof window !== 'undefined' ? window.location.pathname : '/consent';
  const isLogin = previewParam === 'login' || /\/login\b/.test(path);
  const isHome = previewParam === 'home' || (!preview && (path === '/' || path === ''));

  let screen;
  if (path === '/login/otp') screen = <OtpApp />;
  else if (isLogin) screen = <LoginApp mode={mode} onToggleMode={toggleMode} preview={preview} />;
  else if (isHome) screen = <HomeApp mode={mode} onToggleMode={toggleMode} />;
  else screen = <ConsentApp mode={mode} onToggleMode={toggleMode} preview={preview} />;

  return (
    <ThemeProvider theme={theme}>
      <CssBaseline />
      {screen}
    </ThemeProvider>
  );
}
