import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  Bell,
  Check,
  CheckCheck,
  MapPin,
  MessageCircle,
  Sparkles,
  UserPlus,
  X,
} from 'lucide-react';
import { TraomCard, TraomEmptyState, TraomTopBar } from '../components/TraomUI';
import { useTraomStore } from '../store/useTraomStore';
import { AppRoute } from '../types/traom';
import { formatRelativeTime, getOverdueBadgeLabel, isTripPastEndDate } from '../utils/formatters';

export const NotificationsCenterScreen: React.FC<{
  onBack: () => void;
  onNavigate: (route: AppRoute) => void;
}> = ({ onBack, onNavigate }) => {
  const {
    state,
    acceptInvite,
    declineInvite,
    acceptFollowRequest,
    declineFollowRequest,
    markNotificationSeen,
    markAllNotificationsSeen,
  } = useTraomStore();

  const [tab, setTab] = useState<'all' | 'requests' | 'activity'>('all');
  const myUid = state.currentUserId || 'uid_arjun';
  const seenSet = useMemo(() => new Set(state.seenNotificationIds), [state.seenNotificationIds]);

  const items = useMemo(() => {
    const out: Array<{
      id: string;
      kind: 'invite' | 'follow' | 'dm' | 'story' | 'overdue' | 'location';
      bucket: 'requests' | 'activity';
      title: string;
      subtitle: string;
      time: number;
      unread: boolean;
      refId: string;
      peerName?: string;
    }> = [];

    state.pendingInvites
      .filter((i) => i.status === 'pending' && i.recipientUid === myUid)
      .forEach((inv) => {
        out.push({
          id: `inv_${inv.id}`,
          kind: 'invite',
          bucket: 'requests',
          title: `Trip invite: ${inv.tripName}`,
          subtitle: `${inv.senderName} invited you to ${inv.destination}`,
          time: inv.createdAt,
          unread: !seenSet.has(`inv_${inv.id}`),
          refId: inv.id,
        });
      });

    state.follows
      .filter((f) => f.followingUid === myUid && f.status === 'pending')
      .forEach((f) => {
        out.push({
          id: `fol_${f.id}`,
          kind: 'follow',
          bucket: 'requests',
          title: `${f.followerName} wants to follow you`,
          subtitle: 'Travel Circle request',
          time: f.createdAt,
          unread: !seenSet.has(`fol_${f.id}`),
          refId: f.followerUid,
        });
      });

    state.directThreads
      .filter((t) => t.participantUids.includes(myUid) && t.unreadByUids.includes(myUid))
      .forEach((t) => {
        const peerUid = t.participantUids.find((p) => p !== myUid) || t.participantUids[0];
        const peerName = t.participantNames[peerUid] || 'Traveler';
        out.push({
          id: `dm_${t.id}_${t.lastMessageAt}`,
          kind: 'dm',
          bucket: 'activity',
          title: `New message from ${peerName}`,
          subtitle: t.lastMessage,
          time: t.lastMessageAt,
          unread: true,
          refId: peerUid,
          peerName,
        });
      });

    state.trips
      .filter((t) => t.memberUids.includes(myUid) && isTripPastEndDate(t))
      .forEach((t) => {
        out.push({
          id: `ovd_${t.id}`,
          kind: 'overdue',
          bucket: 'activity',
          title: `${t.name} • ${getOverdueBadgeLabel(t)}`,
          subtitle: 'Tap to mark complete or extend return dates',
          time: t.updatedAt,
          unread: !seenSet.has(`ovd_${t.id}`),
          refId: t.id,
        });
      });

    state.stories
      .filter((s) => s.authorId !== myUid && s.expiresAt > Date.now())
      .slice(0, 3)
      .forEach((s) => {
        out.push({
          id: `st_${s.id}`,
          kind: 'story',
          bucket: 'activity',
          title: `${s.authorName} posted a story`,
          subtitle: `${s.location} — ${s.caption}`,
          time: s.createdAt,
          unread: !s.viewedByUids.includes(myUid) && !seenSet.has(`st_${s.id}`),
          refId: s.id,
        });
      });

    state.locationRequests
      .filter((r) => r.targetUid === myUid)
      .forEach((r) => {
        out.push({
          id: `loc_${r.id}`,
          kind: 'location',
          bucket: 'requests',
          title: `${r.requesterName} pinged your location`,
          subtitle: `For trip: ${r.tripName}`,
          time: r.createdAt,
          unread: !seenSet.has(`loc_${r.id}`),
          refId: r.tripId,
        });
      });

    return out.sort((a, b) => b.time - a.time);
  }, [state, myUid, seenSet]);

  const visible = tab === 'all' ? items : items.filter((i) => i.bucket === tab);

  return (
    <div className="pb-16">
      <TraomTopBar
        title="Notifications"
        subtitle={`${items.filter((i) => i.unread).length} unread alerts`}
        onBack={onBack}
        right={
          items.length > 0 && (
            <button
              type="button"
              onClick={() => markAllNotificationsSeen(items.map((i) => i.id))}
              className="traom-pill inline-flex items-center gap-1 rounded-xl px-2.5 py-1.5 text-[10px] font-semibold text-[var(--gold)]"
            >
              <CheckCheck className="h-3.5 w-3.5" />
              Mark read
            </button>
          )
        }
      />

      <div className="mx-auto max-w-2xl space-y-3 px-4 pt-2">
        <div className="grid grid-cols-3 gap-1 rounded-2xl border border-[var(--border)] bg-[var(--surface-inset)] p-1 text-xs font-semibold">
          {(['all', 'requests', 'activity'] as const).map((t) => (
            <button
              key={t}
              type="button"
              onClick={() => setTab(t)}
              className={`rounded-xl py-2 capitalize transition ${
                tab === t ? 'bg-[var(--gold)] text-[var(--on-gold)]' : 'text-[var(--text-secondary)]'
              }`}
            >
              {t}
            </button>
          ))}
        </div>

        {visible.length === 0 ? (
          <TraomEmptyState
            icon={<Bell className="h-6 w-6" />}
            title="All caught up"
            description="New trip invites, follow requests, messages, and alerts will appear here."
          />
        ) : (
          <div className="space-y-2">
            {visible.map((n) => {
              const Icon =
                n.kind === 'invite'
                  ? Sparkles
                  : n.kind === 'follow'
                    ? UserPlus
                    : n.kind === 'dm'
                      ? MessageCircle
                      : n.kind === 'overdue'
                        ? AlertTriangle
                        : MapPin;

              return (
                <TraomCard key={n.id} gold={n.unread} className="p-3.5">
                  <div className="flex items-start gap-3">
                    <div className="traom-icon-well flex h-9 w-9 shrink-0 items-center justify-center rounded-xl text-[var(--gold)]">
                      <Icon className="h-4 w-4" />
                    </div>
                    <div className="min-w-0 flex-1">
                      <button
                        type="button"
                        onClick={() => {
                          markNotificationSeen(n.id);
                          if (n.kind === 'dm' && n.peerName) {
                            onNavigate({ name: 'direct_chat', peerUid: n.refId, peerName: n.peerName });
                          } else if (n.kind === 'overdue') {
                            onNavigate({ name: 'trip_details', tripId: n.refId });
                          } else if (n.kind === 'location') {
                            onNavigate({ name: 'live_location', tripId: n.refId });
                          } else if (n.kind === 'story') {
                            onNavigate({ name: 'home' });
                          }
                        }}
                        className="w-full text-left"
                      >
                        <p className="text-xs font-semibold text-[var(--text-primary)]">{n.title}</p>
                        <p className="mt-0.5 line-clamp-2 text-[11px] text-[var(--text-secondary)]">
                          {n.subtitle}
                        </p>
                        <p className="mt-1 text-[9px] text-[var(--text-secondary)]">
                          {formatRelativeTime(n.time)}
                        </p>
                      </button>

                      {n.kind === 'invite' && (
                        <div className="mt-2 flex gap-2">
                          <button
                            type="button"
                            onClick={() => acceptInvite(n.refId)}
                            className="inline-flex items-center gap-1 rounded-lg bg-[var(--gold)] px-3 py-1 text-[10px] font-semibold text-[var(--on-gold)]"
                          >
                            <Check className="h-3 w-3" />
                            Accept
                          </button>
                          <button
                            type="button"
                            onClick={() => declineInvite(n.refId)}
                            className="traom-pill inline-flex items-center gap-1 rounded-lg px-3 py-1 text-[10px] font-semibold text-[var(--text-secondary)]"
                          >
                            <X className="h-3 w-3" />
                            Decline
                          </button>
                        </div>
                      )}

                      {n.kind === 'follow' && (
                        <div className="mt-2 flex gap-2">
                          <button
                            type="button"
                            onClick={() => acceptFollowRequest(n.refId)}
                            className="inline-flex items-center gap-1 rounded-lg bg-[var(--gold)] px-3 py-1 text-[10px] font-semibold text-[var(--on-gold)]"
                          >
                            <Check className="h-3 w-3" />
                            Confirm
                          </button>
                          <button
                            type="button"
                            onClick={() => declineFollowRequest(n.refId)}
                            className="traom-pill inline-flex items-center gap-1 rounded-lg px-3 py-1 text-[10px] font-semibold text-[var(--text-secondary)]"
                          >
                            <X className="h-3 w-3" />
                            Remove
                          </button>
                        </div>
                      )}
                    </div>
                  </div>
                </TraomCard>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
};
