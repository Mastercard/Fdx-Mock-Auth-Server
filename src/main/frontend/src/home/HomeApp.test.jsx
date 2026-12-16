import { afterEach, expect, test } from 'vitest';
import { render, screen, cleanup } from '@testing-library/react';
import { ThemeProvider } from '@mui/material/styles';
import { createAppTheme } from '../theme';
import HomeApp from './HomeApp';

afterEach(cleanup);

function renderHome() {
  return render(
    <ThemeProvider theme={createAppTheme('mastercard', 'light')}>
      <HomeApp mode="light" onToggleMode={() => {}} />
    </ThemeProvider>,
  );
}

test('renders the signed-in landing with guidance text', () => {
  renderHome();
  expect(screen.getByText("You're signed in")).toBeInTheDocument();
  expect(screen.getByText(/return to the app that sent you/i)).toBeInTheDocument();
});

test('offers a sign-out that posts to /logout', () => {
  renderHome();
  const button = screen.getByRole('button', { name: /sign out/i });
  const form = button.closest('form');
  expect(form).toHaveAttribute('method', 'post');
  expect(form).toHaveAttribute('action', '/logout');
});
