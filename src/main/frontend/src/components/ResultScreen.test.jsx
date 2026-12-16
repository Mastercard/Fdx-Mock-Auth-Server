import { afterEach, expect, test, vi } from 'vitest';
import { render, screen, cleanup, act } from '@testing-library/react';
import { ThemeProvider } from '@mui/material/styles';
import { createAppTheme } from '../theme';
import ResultScreen from './ResultScreen';

function renderResult(props = {}) {
  return render(
    <ThemeProvider theme={createAppTheme('mastercard', 'light')}>
      <ResultScreen
        kind="approved"
        recipient="Acme"
        summary={{ accounts: '1 of 2', dataTypes: 2, period: 'Until Wed' }}
        {...props}
      />
    </ThemeProvider>,
  );
}

afterEach(() => {
  cleanup();
  vi.useRealTimers();
});

test('submits the decision immediately on mount, exactly once', () => {
  vi.useFakeTimers();
  const onContinue = vi.fn();
  const { rerender } = renderResult({ onContinue });
  expect(onContinue).toHaveBeenCalledTimes(1);
  act(() => { vi.advanceTimersByTime(10000); });
  rerender(
    <ThemeProvider theme={createAppTheme('mastercard', 'light')}>
      <ResultScreen kind="approved" recipient="Acme" summary={null} onContinue={onContinue} />
    </ThemeProvider>,
  );
  expect(onContinue).toHaveBeenCalledTimes(1);
});

test('shows progress instead of a continue button while redirecting', () => {
  renderResult({ onContinue: vi.fn() });
  expect(screen.getByText("You're connected")).toBeInTheDocument();
  expect(screen.getByRole('status')).toHaveTextContent('Taking you back to Acme');
  expect(screen.getByRole('progressbar')).toBeInTheDocument();
  expect(screen.queryByRole('button')).not.toBeInTheDocument();
});

test('declined result shows no shared-accounts summary and redirects too', () => {
  const onContinue = vi.fn();
  renderResult({ kind: 'denied', summary: null, onContinue });
  expect(screen.getByText('Consent declined')).toBeInTheDocument();
  expect(screen.getByRole('status')).toHaveTextContent('Taking you back to Acme');
  expect(screen.queryByText('Accounts shared')).not.toBeInTheDocument();
  expect(onContinue).toHaveBeenCalledTimes(1);
});
