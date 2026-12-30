import React, { useMemo, useState } from 'react';
import { Ban, Check, MessageCircle, Search, ShieldAlert, UserMinus, UserPlus, X } from 'lucide-react';
import { CONTENT_REPORT_REASONS, TravelerBadge, Trip, UserFollow } from '../types/traom';
import { formatRelativeTime } from '../utils/formatters';
import { TraomAvatarBadge, TraomModal, TraomPrimaryButton } from './TraomUI';

export const TravelCircleDialog: React.FC<{
  open: boolean;
  initialTab?: 'followers' | 'following' | 'requests' | 'find';
  currentUserId: string;
  travelers: TravelerBadge[];
  follows: UserFollow[];
  onClose: () => void;
  onFollow: (uid: string, name: string) => void;
  onUnfollow: (uid: string) => void;
  onAcceptRequest: (followerUid: string) => void;
  onDeclineRequest: (followerUid: string) => void;
  onMessagePeer: (uid: string, name: string) => void;
  onOpenTraveler?: (uid: string) => void;
}> = ({
  open,
  initialTab = 'find',
  currentUserId,
  travelers,
  follows,
  onClose,
  onFollow,
  onUnfollow,
  onAcceptRequest,
  onDeclineRequest,
  onMessagePeer,
  onOpenTraveler,
}) => {
  const [tab, setTab] = useState<'followers' | 'following' | 'requests' | 'find'>(initialTab);
  const [query, setQuery] = useState('');

  const followers = useMemo(
    () => follows.filter((f) => f.followingUid === currentUserId && f.status === 'accepted'),
    [follows, currentUserId],
  );
  const following = useMemo(
    () => follows.filter((f) => f.followerUid === currentUserId && f.status === 'accepted'),
    [follows, currentUserId],
  );
  const requests = useMemo(
    () => follows.filter((f) => f.followingUid === currentUserId && f.status === 'pending'),
    [follows, currentUserId],
  );

  const followingSet = useMemo(() => new Set(following.map((f) => f.followingUid)), [following]);
  const pendingOutSet = useMemo(
    () => new Set(follows.filter((f) => f.followerUid === currentUserId && f.status === 'pending').map((f) => f.followingUid)),
    [follows, currentUserId],
  );

  const searchResults = useMemo(() => {
    const q = query.trim().toLowerCase();
    return travelers
      .filter((t) => t.uid !== currentUserId && t.discoverable)
      .filter((t) => !q || t.name.toLowerCase().includes(q) || t.traomId.toLowerCase().includes(q));
  }, [travelers, currentUserId, query]);

  const travelerByUid = useMemo(() => {
    const m = new Map<string, TravelerBadge>();
    travelers.forEach((t) => m.set(t.uid, t));
    return m;
  }, [travelers]);

  return (
    <TraomModal open={open} onClose={onClose} title="Travel Circle" subtitle="Followers, crew requests & discovery">
      <div className="mb-4 grid grid-cols-4 gap-1 rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] p-1 text-[11px] font-semibold">
        {(
          [
            ['followers', `Followers (${followers.length})`],
            ['following', `Following (${following.length})`],
            ['requests', `Requests (${requests.length})`],
            ['find', 'Find'],
          ] as const
        ).map(([id, label]) => (
          <button
            key={id}
            type="button"
            onClick={() => setTab(id)}
            className={`truncate rounded-lg py-1.5 transition ${
              tab === id
                ? 'bg-[var(--gold)] text-[var(--on-gold)]'
                : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {tab === 'find' && (
        <div className="space-y-3">
          <div className="flex items-center gap-2 rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2">
            <Search className="h-4 w-4 text-[var(--text-secondary)]" />
            <input
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search name or TRAOM ID (e.g. TBB-02)"
              className="w-full bg-transparent text-xs text-[var(--text-primary)] outline-none"
            />
          </div>
          <div className="max-h-72 space-y-2 overflow-y-auto pr-1">
            {searchResults.map((t) => {
              const isFol = followingSet.has(t.uid);
              const isPend = pendingOutSet.has(t.uid);
              return (
                <div
                  key={t.uid}
                  className="flex items-center justify-between gap-2 rounded-2xl border border-[var(--border)] bg-[var(--surface)] p-2.5"
                >
                  <button
                    type="button"
                    onClick={() => onOpenTraveler?.(t.uid)}
                    className="flex min-w-0 items-center gap-2.5 text-left"
                  >
                    <TraomAvatarBadge
                      name={t.name}
                      initials={t.avatarInitials}
                      photoBase64={t.photoBase64}
                      online={t.isOnline}
                      size="sm"
                    />
                    <div className="min-w-0">
                      <p className="truncate text-xs font-semibold text-[var(--text-primary)]">{t.name}</p>
                      <p className="truncate text-[10px] text-[var(--text-secondary)]">
                        {t.traomId} {t.featuredDestination ? `• ${t.featuredDestination}` : ''}
                      </p>
                    </div>
                  </button>
                  <div className="flex shrink-0 items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() => {
                        onMessagePeer(t.uid, t.name);
                        onClose();
                      }}
                      className="traom-icon-well flex h-8 w-8 items-center justify-center rounded-lg text-[var(--gold)]"
                      aria-label="Message"
                    >
                      <MessageCircle className="h-3.5 w-3.5" />
                    </button>
                    <button
                      type="button"
                      onClick={() => (isFol || isPend ? onUnfollow(t.uid) : onFollow(t.uid, t.name))}
                      className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1.5 text-[11px] font-semibold ${
                        isFol
                          ? 'border border-[var(--border)] text-[var(--text-secondary)]'
                          : 'bg-[var(--gold)] text-[var(--on-gold)]'
                      }`}
                    >
                      {isFol ? <UserMinus className="h-3 w-3" /> : <UserPlus className="h-3 w-3" />}
                      {isFol ? 'Following' : isPend ? 'Requested' : 'Follow'}
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {tab === 'followers' && (
        <div className="max-h-72 space-y-2 overflow-y-auto">
          {followers.length === 0 ? (
            <p className="py-6 text-center text-xs text-[var(--text-secondary)]">No followers yet.</p>
          ) : (
            followers.map((f) => {
              const t = travelerByUid.get(f.followerUid);
              return (
                <div
                  key={f.id}
                  className="flex items-center justify-between rounded-2xl border border-[var(--border)] bg-[var(--surface)] p-2.5"
                >
                  <div className="flex min-w-0 items-center gap-2.5">
                    <TraomAvatarBadge name={f.followerName} photoBase64={t?.photoBase64} size="sm" />
                    <div className="min-w-0">
                      <p className="truncate text-xs font-semibold text-[var(--text-primary)]">{f.followerName}</p>
                      <p className="text-[10px] text-[var(--text-secondary)]">{t?.traomId || 'Traveler'}</p>
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      onMessagePeer(f.followerUid, f.followerName);
                      onClose();
                    }}
                    className="traom-pill inline-flex items-center gap-1 rounded-lg px-3 py-1.5 text-[11px] font-semibold text-[var(--gold)]"
                  >
                    <MessageCircle className="h-3 w-3" />
                    Chat
                  </button>
                </div>
              );
            })
          )}
        </div>
      )}

      {tab === 'following' && (
        <div className="max-h-72 space-y-2 overflow-y-auto">
          {following.length === 0 ? (
            <p className="py-6 text-center text-xs text-[var(--text-secondary)]">You are not following anyone yet.</p>
          ) : (
            following.map((f) => {
              const t = travelerByUid.get(f.followingUid);
              return (
                <div
                  key={f.id}
                  className="flex items-center justify-between rounded-2xl border border-[var(--border)] bg-[var(--surface)] p-2.5"
                >
                  <div className="flex min-w-0 items-center gap-2.5">
                    <TraomAvatarBadge name={f.followingName} photoBase64={t?.photoBase64} size="sm" />
                    <div className="min-w-0">
                      <p className="truncate text-xs font-semibold text-[var(--text-primary)]">{f.followingName}</p>
                      <p className="text-[10px] text-[var(--text-secondary)]">{t?.traomId || 'Traveler'}</p>
                    </div>
                  </div>
                  <div className="flex gap-1.5">
                    <button
                      type="button"
                      onClick={() => {
                        onMessagePeer(f.followingUid, f.followingName);
                        onClose();
                      }}
                      className="traom-icon-well flex h-8 w-8 items-center justify-center rounded-lg text-[var(--gold)]"
                    >
                      <MessageCircle className="h-3.5 w-3.5" />
                    </button>
                    <button
                      type="button"
                      onClick={() => onUnfollow(f.followingUid)}
                      className="rounded-lg border border-[var(--border)] px-2.5 py-1 text-[11px] font-semibold text-[var(--text-secondary)] hover:text-red-400"
                    >
                      Remove
                    </button>
                  </div>
                </div>
              );
            })
          )}
        </div>
      )}

      {tab === 'requests' && (
        <div className="max-h-72 space-y-2 overflow-y-auto">
          {requests.length === 0 ? (
            <p className="py-6 text-center text-xs text-[var(--text-secondary)]">No pending follow requests.</p>
          ) : (
            requests.map((f) => (
              <div
                key={f.id}
                className="flex items-center justify-between rounded-2xl border border-[var(--border)] bg-[var(--surface)] p-2.5"
              >
                <div className="flex min-w-0 items-center gap-2.5">
                  <TraomAvatarBadge name={f.followerName} size="sm" />
                  <div className="min-w-0">
                    <p className="truncate text-xs font-semibold text-[var(--text-primary)]">{f.followerName}</p>
                    <p className="text-[10px] text-[var(--text-secondary)]">{formatRelativeTime(f.createdAt)}</p>
                  </div>
                </div>
                <div className="flex gap-1.5">
                  <button
                    type="button"
                    onClick={() => onAcceptRequest(f.followerUid)}
                    className="flex h-8 w-8 items-center justify-center rounded-lg bg-[var(--gold)] text-[var(--on-gold)]"
                    aria-label="Accept"
                  >
                    <Check className="h-4 w-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => onDeclineRequest(f.followerUid)}
                    className="flex h-8 w-8 items-center justify-center rounded-lg border border-[var(--border)] text-[var(--text-secondary)]"
                    aria-label="Decline"
                  >
                    <X className="h-4 w-4" />
                  </button>
                </div>
              </div>
            ))
          )}
        </div>
      )}
    </TraomModal>
  );
};

export const TravelerMiniProfileDialog: React.FC<{
  traveler: TravelerBadge | null;
  isFollowing: boolean;
  isBlocked: boolean;
  onClose: () => void;
  onFollowToggle: () => void;
  onMessage: () => void;
  onBlockToggle: () => void;
}> = ({ traveler, isFollowing, isBlocked, onClose, onFollowToggle, onMessage, onBlockToggle }) => {
  if (!traveler) return null;
  return (
    <TraomModal open={!!traveler} onClose={onClose} maxWidth="max-w-sm">
      <div className="flex flex-col items-center text-center">
        <TraomAvatarBadge
          name={traveler.name}
          initials={traveler.avatarInitials}
          photoBase64={traveler.photoBase64}
          online={traveler.isOnline}
          ring
          size="xl"
        />
        <h3 className="font-display mt-3 text-xl font-semibold text-[var(--text-primary)]">{traveler.name}</h3>
        <span className="traom-gold-pill mt-1 rounded-full px-2.5 py-0.5 text-[10px] font-semibold">
          {traveler.traomId}
        </span>
        {traveler.status && (
          <p className="mt-2 text-xs leading-relaxed text-[var(--text-secondary)]">{traveler.status}</p>
        )}
        {traveler.featuredDestination && (
          <p className="mt-1.5 text-[11px] text-[var(--gold)]">Featured: {traveler.featuredDestination}</p>
        )}

        <div className="mt-5 grid w-full grid-cols-2 gap-2">
          <TraomPrimaryButton onClick={onFollowToggle} className="w-full py-2 text-xs">
            {isFollowing ? 'Unfollow' : 'Follow'}
          </TraomPrimaryButton>
          <button
            type="button"
            onClick={() => {
              onMessage();
              onClose();
            }}
            className="traom-pill inline-flex w-full items-center justify-center gap-1.5 rounded-xl py-2 text-xs font-semibold text-[var(--text-primary)]"
          >
            <MessageCircle className="h-3.5 w-3.5 text-[var(--gold)]" />
            Message
          </button>
        </div>
        <button
          type="button"
          onClick={() => {
            onBlockToggle();
            onClose();
          }}
          className="mt-3 inline-flex items-center gap-1.5 text-[11px] font-semibold text-[var(--error-text)] hover:underline"
        >
          <Ban className="h-3.5 w-3.5" />
          {isBlocked ? 'Unblock Traveler' : 'Block Traveler'}
        </button>
      </div>
    </TraomModal>
  );
};

export const ExtendTripDatesDialog: React.FC<{
  trip: Trip | null;
  onClose: () => void;
  onSave: (startDate: string, endDate: string) => void;
}> = ({ trip, onClose, onSave }) => {
  const [startDate, setStartDate] = useState(trip?.startDate || '');
  const [endDate, setEndDate] = useState(trip?.endDate || '');
  if (!trip) return null;
  return (
    <TraomModal
      open={!!trip}
      onClose={onClose}
      title="Extend Trip Dates"
      subtitle={trip.name}
      maxWidth="max-w-sm"
    >
      <div className="space-y-3">
        <div>
          <label className="mb-1 block text-[11px] font-semibold text-[var(--text-secondary)]">Start Date</label>
          <input
            value={startDate}
            onChange={(e) => setStartDate(e.target.value)}
            placeholder="e.g. Jan 12"
            className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
          />
        </div>
        <div>
          <label className="mb-1 block text-[11px] font-semibold text-[var(--text-secondary)]">New End Date</label>
          <input
            value={endDate}
            onChange={(e) => setEndDate(e.target.value)}
            placeholder="e.g. Jan 18"
            className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
          />
        </div>
        <TraomPrimaryButton
          onClick={() => {
            onSave(startDate.trim() || trip.startDate, endDate.trim() || trip.endDate);
            onClose();
          }}
          className="w-full"
        >
          Save Dates
        </TraomPrimaryButton>
      </div>
    </TraomModal>
  );
};

export const ReportContentDialog: React.FC<{
  open: boolean;
  targetLabel: string;
  onClose: () => void;
  onSubmit: (reason: string) => void;
}> = ({ open, targetLabel, onClose, onSubmit }) => {
  const [reason, setReason] = useState(CONTENT_REPORT_REASONS[0]);
  return (
    <TraomModal
      open={open}
      onClose={onClose}
      title="Report Content"
      subtitle={targetLabel}
      maxWidth="max-w-sm"
    >
      <div className="space-y-2">
        <div className="mb-2 flex items-center gap-2 rounded-xl bg-[var(--gold-tint-bg)] p-2.5 text-[11px] text-[var(--gold-text)]">
          <ShieldAlert className="h-4 w-4 shrink-0" />
          <span>Reports are queued for safety review in the Command Center.</span>
        </div>
        {CONTENT_REPORT_REASONS.map((item) => (
          <label
            key={item}
            className={`flex cursor-pointer items-center gap-2 rounded-xl border px-3 py-2 text-xs ${
              reason === item
                ? 'border-[var(--gold)] bg-[var(--gold-tint-bg)] text-[var(--text-primary)]'
                : 'border-[var(--border)] text-[var(--text-secondary)]'
            }`}
          >
            <input
              type="radio"
              checked={reason === item}
              onChange={() => setReason(item)}
              className="accent-[#f2c14e]"
            />
            <span>{item}</span>
          </label>
        ))}
        <TraomPrimaryButton
          onClick={() => {
            onSubmit(reason);
            onClose();
          }}
          className="mt-2 w-full"
        >
          Submit Safety Report
        </TraomPrimaryButton>
      </div>
    </TraomModal>
  );
};
