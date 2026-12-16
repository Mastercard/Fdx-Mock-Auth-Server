// Duration helpers: turn FDX durationType + sharingDuration (seconds) into plain
// language + an exact expiry date.
export function expiryDate(sharingDurationSeconds) {
  const secs = Number(sharingDurationSeconds);
  if (!secs || isNaN(secs)) return null;
  return new Date(Date.now() + secs * 1000);
}

export function formatDate(d) {
  if (!d) return '';
  try {
    return d.toLocaleDateString(undefined, { weekday: 'short', year: 'numeric', month: 'short', day: 'numeric' });
  } catch {
    return d.toDateString();
  }
}

// Returns { kind, title, detail, chip } for the DurationBadge.
export function durationInfo(durationType, sharingDurationSeconds) {
  const d = expiryDate(sharingDurationSeconds);
  switch (durationType) {
    case 'ONE_TIME':
      return {
        kind: 'one_time',
        title: 'One-time access',
        detail: 'A single share now. No ongoing access and no refresh token is issued.',
        chip: 'One-time',
      };
    case 'PERSISTENT':
      return {
        kind: 'persistent',
        title: 'Ongoing access',
        detail: 'Access continues until you revoke it from your bank at any time.',
        chip: 'Ongoing',
      };
    case 'TIME_BOUND':
    default:
      return {
        kind: 'time_bound',
        title: d ? `Access until ${formatDate(d)}` : 'Time-limited access',
        detail: 'Access automatically ends on this date. You can revoke it sooner at any time.',
        chip: d ? `Until ${formatDate(d)}` : 'Time-limited',
      };
  }
}
