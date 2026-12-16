// Design tokens + MUI theme factory for the Mastercard Open Finance consent UI.
// Two brands (A = Mastercard, B = neutral) x two modes (light/dark), all from tokens.
// No external fonts / network calls (privacy-safe for a bank consent page).
import { createTheme, alpha } from '@mui/material/styles';

// System font stack — clean, professional, zero external requests.
const FONT =
  '"Inter", -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif';

// ---- Brand accent palettes --------------------------------------------------
const BRANDS = {
  mastercard: {
    // Mastercard signature colours.
    primary: '#FF5F00', // orange
    primaryDark: '#EB001B', // red
    highlight: '#F79E1B', // yellow
    gradient: 'linear-gradient(135deg, #F79E1B 0%, #FF5F00 45%, #EB001B 100%)',
    ring: '#FF5F00',
  },
  neutral: {
    primary: '#4F46E5', // indigo
    primaryDark: '#3730A3',
    highlight: '#06B6D4',
    gradient: 'linear-gradient(135deg, #6366F1 0%, #4F46E5 60%, #3730A3 100%)',
    ring: '#4F46E5',
  },
};

// ---- Mode surfaces ----------------------------------------------------------
const SURFACES = {
  light: {
    mode: 'light',
    bg: '#F4F5F7',
    bgElevated: '#FFFFFF',
    paper: '#FFFFFF',
    text: '#141413',
    textMuted: '#5B6168',
    border: '#E4E7EC',
    subtle: '#F7F8FA',
    success: '#0E7C4A',
    danger: '#C0392B',
  },
  dark: {
    mode: 'dark',
    bg: '#0E1116',
    bgElevated: '#171B21',
    paper: '#171B21',
    text: '#F3F5F7',
    textMuted: '#9BA3AD',
    border: '#272C34',
    subtle: '#1E242B',
    success: '#38C786',
    danger: '#FF6B5E',
  },
};

export const MOTION = {
  fast: '140ms',
  base: '220ms',
  slow: '360ms',
  easing: 'cubic-bezier(0.22, 1, 0.36, 1)', // soft ease-out-back-ish
};

export function createAppTheme(brandKey = 'mastercard', mode = 'light') {
  const b = BRANDS[brandKey] || BRANDS.mastercard;
  const s = SURFACES[mode] || SURFACES.light;

  return createTheme({
    palette: {
      mode: s.mode,
      primary: { main: b.primary, dark: b.primaryDark, contrastText: '#FFFFFF' },
      secondary: { main: b.highlight },
      success: { main: s.success },
      error: { main: s.danger },
      background: { default: s.bg, paper: s.paper },
      text: { primary: s.text, secondary: s.textMuted },
      divider: s.border,
    },
    shape: { borderRadius: 16 },
    typography: {
      fontFamily: FONT,
      h1: { fontSize: 'clamp(1.6rem, 1.2rem + 1.6vw, 2.1rem)', fontWeight: 800, letterSpacing: '-0.02em' },
      h2: { fontSize: 'clamp(1.3rem, 1.1rem + 1vw, 1.6rem)', fontWeight: 800, letterSpacing: '-0.01em' },
      h3: { fontSize: '1.15rem', fontWeight: 700 },
      h6: { fontWeight: 700, letterSpacing: '-0.01em' },
      subtitle1: { fontWeight: 600 },
      subtitle2: { fontWeight: 600, color: s.textMuted },
      body2: { color: s.textMuted, lineHeight: 1.55 },
      button: { fontWeight: 700, textTransform: 'none', letterSpacing: 0 },
      overline: { fontWeight: 700, letterSpacing: '0.12em' },
    },
    custom: {
      brandKey,
      gradient: b.gradient,
      highlight: b.highlight,
      ring: b.ring,
      surfaces: s,
      selectedBg: alpha(b.primary, mode === 'dark' ? 0.18 : 0.08),
      selectedBorder: b.primary,
      motion: MOTION,
    },
    components: {
      MuiCssBaseline: {
        styleOverrides: {
          body: { background: s.bg, color: s.text },
          '*': { scrollbarWidth: 'thin' },
          '@media (prefers-reduced-motion: reduce)': {
            '*': { animationDuration: '0.001ms !important', transitionDuration: '0.001ms !important' },
          },
        },
      },
      MuiPaper: {
        styleOverrides: {
          root: { backgroundImage: 'none', border: `1px solid ${s.border}` },
        },
      },
      MuiButton: {
        defaultProps: { disableElevation: true },
        styleOverrides: {
          root: { borderRadius: 12, paddingTop: 11, paddingBottom: 11, fontSize: '0.975rem' },
          containedPrimary: {
            background: b.gradient,
            transition: `transform ${MOTION.fast} ${MOTION.easing}, filter ${MOTION.fast} ${MOTION.easing}`,
            '&:hover': { background: b.gradient, filter: 'brightness(1.05)' },
            '&:active': { transform: 'translateY(1px) scale(0.995)' },
          },
          outlined: { borderColor: s.border, color: s.text, '&:hover': { borderColor: s.textMuted, background: s.subtle } },
        },
      },
      MuiChip: { styleOverrides: { root: { fontWeight: 600, borderRadius: 10 } } },
    },
  });
}

export const FOCUS_RING = (theme) => `0 0 0 3px ${alpha(theme.custom.ring, 0.45)}`;
