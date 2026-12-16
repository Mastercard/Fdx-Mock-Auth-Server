import { afterEach, expect, test, vi } from 'vitest';
import { expiryDate, formatDate, durationInfo } from './duration';

afterEach(() => vi.useRealTimers());

test('expiryDate returns null for zero, non-numeric or missing input', () => {
  expect(expiryDate(0)).toBeNull();
  expect(expiryDate('abc')).toBeNull();
  expect(expiryDate(undefined)).toBeNull();
  expect(expiryDate(null)).toBeNull();
});

test('expiryDate adds the given seconds to now', () => {
  vi.useFakeTimers();
  vi.setSystemTime(new Date('2026-01-01T00:00:00.000Z'));
  expect(expiryDate(3600).toISOString()).toBe('2026-01-01T01:00:00.000Z');
});

test('formatDate returns empty string for null', () => {
  expect(formatDate(null)).toBe('');
});

test('formatDate renders a human date for a real Date', () => {
  const out = formatDate(new Date('2027-10-27T00:00:00.000Z'));
  expect(out).toMatch(/2027/);
});

test('durationInfo: ONE_TIME', () => {
  const info = durationInfo('ONE_TIME', 3600);
  expect(info.kind).toBe('one_time');
  expect(info.chip).toBe('One-time');
  expect(info.title).toMatch(/One-time/);
});

test('durationInfo: PERSISTENT', () => {
  const info = durationInfo('PERSISTENT', 3600);
  expect(info.kind).toBe('persistent');
  expect(info.chip).toBe('Ongoing');
});

test('durationInfo: TIME_BOUND with a date produces an "Until ..." chip', () => {
  const info = durationInfo('TIME_BOUND', 3600);
  expect(info.kind).toBe('time_bound');
  expect(info.chip).toMatch(/^Until /);
  expect(info.title).toMatch(/^Access until /);
});

test('durationInfo: TIME_BOUND without a usable date falls back to generic copy', () => {
  const info = durationInfo('TIME_BOUND', 0);
  expect(info.chip).toBe('Time-limited');
  expect(info.title).toBe('Time-limited access');
});

test('durationInfo: unknown type defaults to time_bound', () => {
  expect(durationInfo('SOMETHING_ELSE', 0).kind).toBe('time_bound');
});
