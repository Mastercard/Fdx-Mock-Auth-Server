import { expect, test } from 'vitest';
import { parseScopes } from './scopes';

test('maps known scopes to clusters and detects the openid identity flag', () => {
  const r = parseScopes('openid fdx:accountbasic:read fdx:transactions:read');
  expect(r.identity).toBe(true);
  expect(r.count).toBe(2);
  expect(r.clusters.map((c) => c.label)).toEqual(['Account summary', 'Transaction history']);
});

test('accepts space- or comma-separated scopes and dedupes repeats', () => {
  const r = parseScopes('fdx:bills:read, fdx:bills:read  fdx:tax:read');
  expect(r.count).toBe(2);
  expect(r.clusters.map((c) => c.key)).toEqual(['fdx:bills:read', 'fdx:tax:read']);
});

test('unknown scopes fall back to a title-cased cluster', () => {
  const r = parseScopes('fdx:somethingnew:read');
  expect(r.count).toBe(1);
  expect(r.clusters[0].label).toBe('Somethingnew');
  expect(r.clusters[0].why).toBe('Additional data');
});

test('openid alone yields identity with no shared-data clusters', () => {
  const r = parseScopes('openid');
  expect(r.identity).toBe(true);
  expect(r.count).toBe(0);
});

test('empty or missing scope strings yield no clusters and no identity', () => {
  expect(parseScopes('').count).toBe(0);
  expect(parseScopes(undefined).identity).toBe(false);
  expect(parseScopes(null).clusters).toEqual([]);
});

test('every cluster carries a renderable icon', () => {
  const r = parseScopes('fdx:investments:read fdx:unknownthing:read');
  expect(r.clusters).toHaveLength(2);
  r.clusters.forEach((c) => expect(c.Icon).toBeTruthy());
});
