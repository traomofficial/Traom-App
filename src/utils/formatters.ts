import {
  CurrencyCode,
  MemberSettlement,
  SuggestedTransfer,
  Trip,
  TripExpense,
  TripSchedulePhase,
  TravelerBadge,
  WalletTransaction,
  APP_OWNER_EMAIL,
  APP_OWNER_PUBLIC_ALIAS,
  CoverKey,
} from '../types/traom';

export const COVER_IMAGE_MAP: Record<CoverKey, string> = {
  mountains: '/images/img_trip_mountains.jpg',
  coast: '/images/img_trip_coast.jpg',
  hero: '/images/img_traom_hero.jpg',
};

export function getCoverImage(coverKey: CoverKey = 'mountains', photoBase64?: string): string {
  if (photoBase64 && photoBase64.startsWith('data:')) return photoBase64;
  return COVER_IMAGE_MAP[coverKey] || COVER_IMAGE_MAP.mountains;
}

export function formatCurrency(amount: number, currency: CurrencyCode = 'INR'): string {
  const safe = Number.isFinite(amount) ? amount : 0;
  try {
    return new Intl.NumberFormat(currency === 'INR' ? 'en-IN' : 'en-US', {
      style: 'currency',
      currency,
      maximumFractionDigits: 0,
    }).format(Math.round(safe));
  } catch {
    const sym = currency === 'USD' ? '$' : currency === 'EUR' ? '€' : '₹';
    return `${sym}${Math.round(safe).toLocaleString()}`;
  }
}

export function getInitials(name: string): string {
  const parts = (name || 'TR').trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return 'TR';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[1][0]).toUpperCase();
}

export function isAppOwnerEmail(email?: string | null): boolean {
  return (email || '').trim().toLowerCase() === APP_OWNER_EMAIL;
}

export function resolveDisplayName(email: string | undefined, rawName: string): string {
  if (isAppOwnerEmail(email)) return APP_OWNER_PUBLIC_ALIAS;
  return rawName.trim() || 'TRAOM Explorer';
}

export function formatRelativeTime(timestampMs: number): string {
  const diff = Math.max(0, Date.now() - timestampMs);
  const mins = Math.floor(diff / 60000);
  if (mins < 1) return 'Just now';
  if (mins < 60) return `${mins}m ago`;
  const hrs = Math.floor(mins / 60);
  if (hrs < 24) return `${hrs}h ago`;
  const days = Math.floor(hrs / 24);
  if (days < 7) return `${days}d ago`;
  return new Date(timestampMs).toLocaleDateString('en-IN', { day: 'numeric', month: 'short' });
}

export function formatTimeLabel(timestampMs: number): string {
  return new Date(timestampMs).toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' });
}

export function formatTtlRemaining(expiresAtMs: number): string {
  const rem = expiresAtMs - Date.now();
  if (rem <= 0) return 'Expired';
  if (rem < 60000) return '<1m';
  if (rem < 3600000) return `${Math.floor(rem / 60000)}m`;
  if (rem >= 23 * 3600000 + 58 * 60000) return '24h';
  return `${Math.floor(rem / 3600000)}h`;
}

export function generateInviteCode(length = 6): string {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  let out = '';
  for (let i = 0; i < length; i++) {
    out += chars[Math.floor(Math.random() * chars.length)];
  }
  return out;
}

export function parseTripDateStartOfDay(rawDate: string): number | null {
  const cleaned = (rawDate || '').trim();
  if (!cleaned || cleaned.toLowerCase() === 'tbd') return null;
  const iso = Date.parse(cleaned);
  if (!Number.isNaN(iso)) {
    const d = new Date(iso);
    d.setHours(0, 0, 0, 0);
    return d.getTime();
  }
  const now = new Date();
  const withYear = Date.parse(`${cleaned} ${now.getFullYear()}`);
  if (!Number.isNaN(withYear)) {
    const d = new Date(withYear);
    d.setHours(0, 0, 0, 0);
    return d.getTime();
  }
  return null;
}

function startOfTodayMs(): number {
  const d = new Date();
  d.setHours(0, 0, 0, 0);
  return d.getTime();
}

export function getTripSchedulePhase(trip: Trip): TripSchedulePhase {
  if (trip.status !== 'active') return 'COMPLETED';
  const startMs = parseTripDateStartOfDay(trip.startDate);
  if (startMs === null) return 'ACTIVE';
  return startMs > startOfTodayMs() ? 'UPCOMING' : 'ACTIVE';
}

export function getDaysUntilStart(trip: Trip): number | null {
  if (getTripSchedulePhase(trip) !== 'UPCOMING') return null;
  const startMs = parseTripDateStartOfDay(trip.startDate);
  if (startMs === null) return null;
  return Math.max(1, Math.round((startMs - startOfTodayMs()) / 86400000));
}

export function getDaysPastEndDate(trip: Trip): number | null {
  if (trip.status !== 'active') return null;
  const endMs = parseTripDateStartOfDay(trip.endDate);
  if (endMs === null) return null;
  const today = startOfTodayMs();
  if (today <= endMs) return null;
  return Math.max(1, Math.round((today - endMs) / 86400000));
}

export function isTripPastEndDate(trip: Trip): boolean {
  return getDaysPastEndDate(trip) !== null;
}

export function getOverdueBadgeLabel(trip: Trip): string {
  const days = getDaysPastEndDate(trip);
  if (!days) return 'Trip Ended';
  return days === 1 ? 'Ended Yesterday' : `Ended ${days}d ago`;
}

export function getUpcomingBadgeLabel(trip: Trip): string {
  const days = getDaysUntilStart(trip);
  if (!days) return 'Upcoming';
  return days === 1 ? 'Upcoming • Tomorrow' : `Upcoming • In ${days} days`;
}

export function isTripAdmin(trip: Trip, uid: string): boolean {
  return !!uid && (trip.createdBy === uid || trip.adminUids.includes(uid));
}

export function validateNewTripDates(startDate: string, endDate: string): string | null {
  const today = startOfTodayMs();
  const s = parseTripDateStartOfDay(startDate);
  const e = parseTripDateStartOfDay(endDate);
  if (s !== null && s < today) return 'Start date cannot be in the past. Choose today or a future date.';
  if (e !== null && e < today) return 'End date cannot be in the past. Choose today or a future date.';
  if (s !== null && e !== null && e < s) return 'End date must be on or after the start date.';
  return null;
}

export function formatShortDate(isoOrDate: string): string {
  if (!isoOrDate) return '';
  const d = new Date(isoOrDate);
  if (Number.isNaN(d.getTime())) return isoOrDate;
  return d.toLocaleDateString('en-US', { month: 'short', day: 'numeric' });
}

export function buildDirectChatId(uidA: string, uidB: string): string {
  const a = uidA.trim();
  const b = uidB.trim();
  return a < b ? `dm_${a}_${b}` : `dm_${b}_${a}`;
}

export function parsePollVotesMap(pollVotes: string[] = [], optionCount: number): Map<string, number> {
  const map = new Map<string, number>();
  for (const raw of pollVotes) {
    const idx = raw.lastIndexOf('::');
    if (idx > 0) {
      const uid = raw.slice(0, idx).trim();
      const opt = Number.parseInt(raw.slice(idx + 2).trim(), 10);
      if (uid && Number.isFinite(opt) && opt >= 0 && opt < optionCount) {
        map.set(uid, opt);
      }
    }
  }
  return map;
}

export function buildUpdatedPollVotes(
  existing: string[] = [],
  voterUid: string,
  optionIndex: number,
  optionCount: number,
): string[] {
  const map = parsePollVotesMap(existing, optionCount);
  if (map.get(voterUid) === optionIndex) {
    map.delete(voterUid);
  } else {
    map.set(voterUid, optionIndex);
  }
  return Array.from(map.entries()).map(([u, o]) => `${u}::${o}`);
}

/**
 * Exact port of TripDetailViewModel.kt computeTripSettlements
 */
export function computeTripSettlements(
  trip: Trip,
  expenses: TripExpense[],
  walletTransactions: WalletTransaction[],
  travelers: TravelerBadge[],
  currentUserId: string,
  memberUpiMap: Record<string, string> = {},
): MemberSettlement[] {
  const nameMap = new Map<string, string>();
  for (const t of travelers) nameMap.set(t.uid, t.name);
  for (const e of expenses) {
    if (e.paidByUid && e.paidByUid !== 'SHARED_WALLET' && e.paidByName && !nameMap.has(e.paidByUid)) {
      nameMap.set(e.paidByUid, e.paidByName);
    }
  }
  for (const tx of walletTransactions) {
    if (tx.actorUid && tx.actorName && !nameMap.has(tx.actorUid)) {
      nameMap.set(tx.actorUid, tx.actorName);
    }
  }

  const balances = new Map<string, number>();
  for (const uid of trip.memberUids) balances.set(uid, 0);

  for (const tx of walletTransactions) {
    if (tx.status !== 'COMPLETED') continue;
    if (tx.txType === 'TOP_UP') {
      balances.set(tx.actorUid, (balances.get(tx.actorUid) || 0) + tx.amount);
    } else if (tx.txType === 'SETTLEMENT') {
      balances.set(tx.actorUid, (balances.get(tx.actorUid) || 0) + tx.amount);
      if (tx.counterpartyUid) {
        balances.set(tx.counterpartyUid, (balances.get(tx.counterpartyUid) || 0) - tx.amount);
      }
    }
  }

  for (const expense of expenses) {
    const participants = expense.splitAmongUids.length > 0 ? expense.splitAmongUids : trip.memberUids;
    if (participants.length === 0) continue;
    const share = expense.amount / participants.length;
    const isSharedPool = expense.paidByUid === 'SHARED_WALLET';
    if (!isSharedPool) {
      balances.set(expense.paidByUid, (balances.get(expense.paidByUid) || 0) + expense.amount);
    }
    for (const memberUid of participants) {
      balances.set(memberUid, (balances.get(memberUid) || 0) - share);
      if (!isSharedPool && memberUid !== expense.paidByUid && expense.settledByUids.includes(memberUid)) {
        balances.set(memberUid, (balances.get(memberUid) || 0) + share);
        balances.set(expense.paidByUid, (balances.get(expense.paidByUid) || 0) - share);
      }
    }
  }

  return Array.from(balances.entries()).map(([uid, netBalance]) => ({
    uid,
    name: uid === currentUserId ? 'You' : nameMap.get(uid) || `Member ${uid.slice(0, 4)}`,
    netBalance,
    upiId: memberUpiMap[uid] || '',
  }));
}

/**
 * Exact port of WalletSmartComponents.kt computeSimplifiedTransfers
 */
export function computeSimplifiedTransfers(settlements: MemberSettlement[]): SuggestedTransfer[] {
  if (settlements.length < 2) return [];
  const debtors = settlements
    .filter((s) => s.netBalance < -0.5)
    .map((s) => ({ ...s, remaining: -s.netBalance }))
    .sort((a, b) => b.remaining - a.remaining);
  const creditors = settlements
    .filter((s) => s.netBalance > 0.5)
    .map((s) => ({ ...s, remaining: s.netBalance }))
    .sort((a, b) => b.remaining - a.remaining);

  const transfers: SuggestedTransfer[] = [];
  let d = 0;
  let c = 0;
  while (d < debtors.length && c < creditors.length) {
    const debtor = debtors[d];
    const creditor = creditors[c];
    const pay = Math.min(debtor.remaining, creditor.remaining);
    if (pay >= 0.5) {
      transfers.push({
        fromUid: debtor.uid,
        fromName: debtor.name,
        toUid: creditor.uid,
        toName: creditor.name,
        toUpiId: creditor.upiId,
        amount: pay,
      });
    }
    debtor.remaining -= pay;
    creditor.remaining -= pay;
    if (debtor.remaining < 0.5) d++;
    if (creditor.remaining < 0.5) c++;
  }
  return transfers;
}

export function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

export function readFileAsDataUrl(file: File, maxDim = 960, quality = 0.78): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error('Could not read file'));
    reader.onload = () => {
      const result = String(reader.result || '');
      if (!file.type.startsWith('image/')) {
        resolve(result);
        return;
      }
      const img = new Image();
      img.onload = () => {
        const scale = Math.min(1, maxDim / Math.max(img.width, img.height));
        const w = Math.max(1, Math.round(img.width * scale));
        const h = Math.max(1, Math.round(img.height * scale));
        const canvas = document.createElement('canvas');
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext('2d');
        if (!ctx) {
          resolve(result);
          return;
        }
        ctx.drawImage(img, 0, 0, w, h);
        resolve(canvas.toDataURL('image/jpeg', quality));
      };
      img.onerror = () => resolve(result);
      img.src = result;
    };
    reader.readAsDataURL(file);
  });
}
