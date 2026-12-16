import { expect, test } from 'vitest';
import { accountIcon, accountTypeLabel, maskedNumber, rawBalance, money } from './format';

test('accountTypeLabel title-cases each word and falls back to "Account"', () => {
  expect(accountTypeLabel({ accountType: 'checking' })).toBe('Checking');
  expect(accountTypeLabel({ accountType: 'line_of_credit' })).toBe('Line Of Credit');
  expect(accountTypeLabel({ accountCategory: 'deposit_account' })).toBe('Deposit Account');
  expect(accountTypeLabel({})).toBe('Account');
});

test('accountTypeLabel upper-cases the leading letter of already-capitalised input', () => {
  expect(accountTypeLabel({ accountType: 'LINE_OF_CREDIT' })).toBe('LINE OF CREDIT');
});

test('maskedNumber shows the last four digits or empty', () => {
  expect(maskedNumber({ accountNumberDisplay: '3223' })).toBe('•••• 3223');
  expect(maskedNumber({ accountNumber: '00008000461791' })).toBe('•••• 1791');
  expect(maskedNumber({})).toBe('');
});

test('rawBalance prefers currentBalance, then available, then nested amount', () => {
  expect(rawBalance({ currentBalance: 10 })).toBe(10);
  expect(rawBalance({ availableBalance: 5 })).toBe(5);
  expect(rawBalance({ balance: { amount: 7 } })).toBe(7);
});

test('rawBalance returns null for missing or non-numeric balances', () => {
  expect(rawBalance({})).toBeNull();
  expect(rawBalance({ currentBalance: 'nope' })).toBeNull();
});

test('money formats when a balance exists and is empty otherwise', () => {
  expect(money({ currentBalance: 1000, currencyCode: 'USD' })).not.toBe('');
  expect(money({ currentBalance: 1000 })).toMatch(/1[.,]?000/);
  expect(money({})).toBe('');
});

test('accountIcon maps categories to distinct components with a fallback', () => {
  const loan = accountIcon({ accountType: 'LOAN' });
  const credit = accountIcon({ accountType: 'CREDIT CARD' });
  const invest = accountIcon({ accountCategory: 'INVESTMENT_ACCOUNT' });
  const fallback = accountIcon({});
  expect(loan).toBeTruthy();
  expect(credit).toBeTruthy();
  expect(invest).toBeTruthy();
  expect(fallback).toBeTruthy();
  expect(loan).not.toBe(credit);
  expect(loan).not.toBe(fallback);
});
