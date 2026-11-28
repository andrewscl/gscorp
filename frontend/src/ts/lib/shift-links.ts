
export function shiftsListUrl(p: { from: Date; to: Date; siteExternalId: string; status?: string }) {
  const q = new URLSearchParams({
    fromTs: p.from.toISOString(),
    toTs: p.to.toISOString(),
    siteExternalId: p.siteExternalId,
    zoneId: Intl.DateTimeFormat().resolvedOptions().timeZone,
  });
  if (p.status) q.set('status', p.status);
  return `/private/shifts/list?${q}`;
}
