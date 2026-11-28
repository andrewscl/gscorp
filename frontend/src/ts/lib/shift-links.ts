// lib/shifts-links.ts
const localDate = (d: Date) =>
  `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;

export function shiftsListUrl(p: {
  from: Date; to: Date; siteExternalId: string; status?: string;
}) {
  const q = new URLSearchParams({
    from: localDate(p.from),
    to: localDate(p.to),
    siteId: p.siteExternalId,
    zoneId: Intl.DateTimeFormat().resolvedOptions().timeZone,
  });
  if (p.status) q.set('status', p.status);
  return `/private/shifts/list?${q}`;
}

