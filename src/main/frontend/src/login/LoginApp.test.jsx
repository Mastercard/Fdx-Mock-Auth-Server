import { afterEach, expect, test } from 'vitest';
import { render, screen, cleanup } from '@testing-library/react';
import { ThemeProvider } from '@mui/material/styles';
import { createAppTheme } from '../theme';
import LoginApp from './LoginApp';

afterEach(() => {
  cleanup();
  window.history.replaceState({}, '', '/');
});

function renderLogin() {
  return render(
    <ThemeProvider theme={createAppTheme('mastercard', 'light')}>
      <LoginApp mode="light" onToggleMode={() => {}} preview={false} />
    </ThemeProvider>,
  );
}

test('renders the sign-in form posting to /login', () => {
  window.history.replaceState({}, '', '/login');
  renderLogin();
  expect(screen.getByText('Sign in to continue')).toBeInTheDocument();
  const submit = screen.getByRole('button', { name: /sign in/i });
  const form = submit.closest('form');
  expect(form).toHaveAttribute('method', 'post');
  expect(form).toHaveAttribute('action', '/login');
});

test('shows the OTP restart notice when ?otp=restart is present', () => {
  window.history.replaceState({}, '', '/login?otp=restart');
  renderLogin();
  expect(screen.getByText(/OTP verification ended or the session expired/i)).toBeInTheDocument();
});

test('no OTP restart notice on a normal login page', () => {
  window.history.replaceState({}, '', '/login');
  renderLogin();
  expect(screen.queryByText(/OTP verification ended/i)).not.toBeInTheDocument();
});

test('shows the credentials error alert when ?error is present', () => {
  window.history.replaceState({}, '', '/login?error');
  renderLogin();
  expect(screen.getByText(/Incorrect username or password/i)).toBeInTheDocument();
});
