import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  CalendarClock,
  Check,
  CheckCircle2,
  Compass,
  KeyRound,
  MapPin,
  Plus,
  Trash2,
  Users,
  X,
} from 'lucide-react';
import { ExtendTripDatesDialog } from '../components/TravelDialogs';
import {
  ConfirmDialog,
  TraomCard,
  TraomEmptyState,
  TraomModal,
  TraomPrimaryButton,
  TraomTopBar,
} from '../components/TraomUI';
import { useTraomStore } from '../store/useTraomStore';
import { AppRoute, Trip } from '../types/traom';
import {
  formatCurrency,
  getCoverImage,
  getOverdueBadgeLabel,
  getTripSchedulePhase,
  getUpcomingBadgeLabel,
  isTripPastEndDate,
} from '../utils/formatters';

export const TripsScreen: React.FC<{
  onNavigate: (route: AppRoute) => void;
}> = ({ onNavigate }) => {
  const { state, joinTripByCode, updateTrip, deleteTrip, acceptInvite, declineInvite, showToast } = useTraomStore();
  const [filter, setFilter] = useState<'ALL' | 'ACTIVE' | 'UPCOMING' | 'COMPLETED'>('ALL');
  const [joinOpen, setJoinOpen] = useState(false);
  const [joinCode, setJoinCode] = useState('');
  const [joinErr, setJoinErr] = useState('');
  const [extendTarget, setExtendTarget] = useState<Trip | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<Trip | null>(null);

  const myTrips = useMemo(
    () => state.trips.filter((t) => !state.currentUserId || t.memberUids.includes(state.currentUserId)),
    [state.trips, state.currentUserId],
  );

  const filteredTrips = useMemo(() => {
    if (filter === 'ALL') return myTrips;
    return myTrips.filter((t) => getTripSchedulePhase(t) === filter);
  }, [myTrips, filter]);

  const myInvites = useMemo(
    () =>
      state.pendingInvites.filter(
        (i) => i.status === 'pending' && (!state.currentUserId || i.recipientUid === state.currentUserId),
      ),
    [state.pendingInvites, state.currentUserId],
  );

  const handleJoin = (e: React.FormEvent) => {
    e.preventDefault();
    const res = joinTripByCode(joinCode);
    if (!res.ok) {
      setJoinErr(res.message);
      return;
    }
    setJoinErr('');
    setJoinCode('');
    setJoinOpen(false);
    if (res.tripId) onNavigate({ name: 'trip_details', tripId: res.tripId });
  };

  return (
    <div className="pb-28">
      <TraomTopBar
        title="My Trips"
        subtitle={`${myTrips.length} group plans & departures`}
        right={
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => setJoinOpen(true)}
              className="traom-pill inline-flex items-center gap-1 rounded-xl px-2.5 py-1.5 text-[11px] font-semibold text-[var(--gold)]"
            >
              <KeyRound className="h-3.5 w-3.5" />
              Join
            </button>
            <button
              type="button"
              onClick={() => onNavigate({ name: 'create_group' })}
              className="inline-flex items-center gap-1 rounded-xl bg-[var(--gold)] px-2.5 py-1.5 text-[11px] font-semibold text-[var(--on-gold)]"
            >
              <Plus className="h-3.5 w-3.5" />
              New
            </button>
          </div>
        }
      />

      <div className="mx-auto max-w-2xl space-y-4 px-4 pt-2">
        {/* Filter chips */}
        <div className="no-scrollbar flex gap-2 overflow-x-auto pb-1">
          {(['ALL', 'ACTIVE', 'UPCOMING', 'COMPLETED'] as const).map((key) => {
            const count =
              key === 'ALL' ? myTrips.length : myTrips.filter((t) => getTripSchedulePhase(t) === key).length;
            return (
              <button
                key={key}
                type="button"
                onClick={() => setFilter(key)}
                className={`shrink-0 rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
                  filter === key
                    ? 'bg-[var(--gold)] text-[var(--on-gold)]'
                    : 'traom-pill text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                }`}
              >
                {key.charAt(0) + key.slice(1).toLowerCase()} ({count})
              </button>
            );
          })}
        </div>

        {/* Pending Invites */}
        {myInvites.length > 0 && (
          <div className="space-y-2">
            {myInvites.map((inv) => (
              <TraomCard key={inv.id} gold className="flex items-center justify-between gap-3 p-3.5">
                <div className="min-w-0">
                  <p className="text-[10px] font-bold uppercase tracking-wider text-[var(--gold)]">Pending Invite</p>
                  <p className="truncate text-sm font-semibold text-[var(--text-primary)]">{inv.tripName}</p>
                  <p className="truncate text-[11px] text-[var(--text-secondary)]">
                    From {inv.senderName} • {inv.destination}
                  </p>
                </div>
                <div className="flex shrink-0 gap-1.5">
                  <button
                    type="button"
                    onClick={() => acceptInvite(inv.id)}
                    className="flex h-8 w-8 items-center justify-center rounded-lg bg-[var(--gold)] text-[var(--on-gold)]"
                  >
                    <Check className="h-4 w-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => declineInvite(inv.id)}
                    className="traom-pill flex h-8 w-8 items-center justify-center rounded-lg text-[var(--text-secondary)]"
                  >
                    <X className="h-4 w-4" />
                  </button>
                </div>
              </TraomCard>
            ))}
          </div>
        )}

        {/* Trip List */}
        {filteredTrips.length === 0 ? (
          <TraomEmptyState
            icon={<Compass className="h-6 w-6" />}
            title="No trips in this view"
            description="Create a new crew itinerary or join an existing trip using its 6-character invite code."
            action={
              <TraomPrimaryButton onClick={() => onNavigate({ name: 'create_group' })}>
                <Plus className="h-4 w-4" />
                Create Group Trip
              </TraomPrimaryButton>
            }
          />
        ) : (
          <div className="space-y-3">
            {filteredTrips.map((trip) => {
              const phase = getTripSchedulePhase(trip);
              const overdue = isTripPastEndDate(trip);
              const logged = state.expenses
                .filter((e) => e.tripId === trip.id)
                .reduce((sum, e) => sum + e.amount, 0);

              return (
                <div
                  key={trip.id}
                  className="traom-glass traom-boarding-pass overflow-hidden rounded-3xl"
                >
                  <button
                    type="button"
                    onClick={() => onNavigate({ name: 'trip_details', tripId: trip.id })}
                    className="relative block h-36 w-full text-left"
                  >
                    <img
                      src={getCoverImage(trip.coverKey, trip.photoBase64)}
                      alt={trip.name}
                      className="h-full w-full object-cover"
                    />
                    <div className="absolute inset-0 bg-gradient-to-t from-black/85 via-black/35 to-transparent" />
                    <div className="absolute top-3 right-3 left-3 flex items-center justify-between gap-2">
                      <span
                        className={`rounded-full px-2.5 py-0.5 text-[10px] font-semibold backdrop-blur ${
                          phase === 'COMPLETED'
                            ? 'bg-emerald-500/30 text-emerald-200'
                            : overdue
                              ? 'bg-amber-500/40 text-amber-100'
                              : 'bg-black/55 text-[#ffe58f]'
                        }`}
                      >
                        {phase === 'COMPLETED'
                          ? 'Completed'
                          : overdue
                            ? getOverdueBadgeLabel(trip)
                            : phase === 'UPCOMING'
                              ? getUpcomingBadgeLabel(trip)
                              : 'Active'}
                      </span>
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          try {
                            navigator.clipboard?.writeText(trip.inviteCode);
                          } catch {
                            // ignore
                          }
                          showToast(`Copied invite code ${trip.inviteCode}`);
                        }}
                        className="rounded-full border border-[#f2c14e]/50 bg-black/60 px-2.5 py-0.5 text-[10px] font-bold tracking-widest text-[#f2c14e] backdrop-blur"
                      >
                        {trip.inviteCode}
                      </button>
                    </div>
                    <div className="absolute right-4 bottom-3 left-4 text-white">
                      <h3 className="font-display text-lg font-semibold leading-tight">{trip.name}</h3>
                      <div className="mt-1 flex flex-wrap items-center gap-2.5 text-[11px] text-white/85">
                        <span className="inline-flex items-center gap-1">
                          <MapPin className="h-3 w-3 text-[#f2c14e]" />
                          {trip.destination}
                        </span>
                        <span>• {trip.startDate} – {trip.endDate}</span>
                        <span className="inline-flex items-center gap-1">
                          <Users className="h-3 w-3 text-[#f2c14e]" />
                          {trip.memberUids.length}
                        </span>
                      </div>
                    </div>
                  </button>

                  <div className="flex flex-wrap items-center justify-between gap-2 border-t border-dashed border-[var(--border)] px-4 py-2.5">
                    <div className="text-[11px] text-[var(--text-secondary)]">
                      Spent:{' '}
                      <span className="font-semibold text-[var(--gold)]">
                        {formatCurrency(logged, trip.currency)}
                      </span>
                      {trip.estimatedBudget > 0 && (
                        <span> / {formatCurrency(trip.estimatedBudget, trip.currency)}</span>
                      )}
                    </div>

                    <div className="flex items-center gap-1.5">
                      {overdue && (
                        <button
                          type="button"
                          onClick={() => setExtendTarget(trip)}
                          className="traom-pill inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-[10px] font-semibold text-[var(--warning)]"
                        >
                          <CalendarClock className="h-3 w-3" />
                          Extend
                        </button>
                      )}
                      {trip.status === 'active' ? (
                        <button
                          type="button"
                          onClick={() => updateTrip(trip.id, { status: 'completed' })}
                          className="traom-pill inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-[10px] font-semibold text-[var(--green-accent)]"
                        >
                          <CheckCircle2 className="h-3 w-3" />
                          Complete
                        </button>
                      ) : (
                        <button
                          type="button"
                          onClick={() => updateTrip(trip.id, { status: 'active' })}
                          className="traom-pill inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-[10px] font-semibold text-[var(--gold)]"
                        >
                          <AlertTriangle className="h-3 w-3" />
                          Reopen
                        </button>
                      )}
                      <button
                        type="button"
                        onClick={() => setDeleteTarget(trip)}
                        className="traom-icon-well flex h-7 w-7 items-center justify-center rounded-lg text-[var(--error-text)]"
                        aria-label="Delete trip"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>

      {/* Join by Code Modal */}
      <TraomModal
        open={joinOpen}
        onClose={() => setJoinOpen(false)}
        title="Join Trip by Code"
        subtitle="Try sample codes like MNL84K or GOA29X"
        maxWidth="max-w-sm"
      >
        <form onSubmit={handleJoin} className="space-y-3">
          <input
            value={joinCode}
            onChange={(e) => {
              setJoinCode(e.target.value.toUpperCase());
              setJoinErr('');
            }}
            maxLength={8}
            placeholder="ENTER 6-CHAR CODE"
            className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-4 py-3 text-center text-sm font-bold tracking-[0.25em] text-[var(--gold)] outline-none focus:border-[var(--gold)]"
          />
          {joinErr && <p className="text-xs text-[var(--error-text)]">{joinErr}</p>}
          <TraomPrimaryButton type="submit" className="w-full">
            Join Crew
          </TraomPrimaryButton>
        </form>
      </TraomModal>

      <ExtendTripDatesDialog
        trip={extendTarget}
        onClose={() => setExtendTarget(null)}
        onSave={(startDate, endDate) => {
          if (extendTarget) updateTrip(extendTarget.id, { startDate, endDate });
        }}
      />

      <ConfirmDialog
        open={!!deleteTarget}
        title="Delete Trip?"
        message={`This permanently removes "${deleteTarget?.name || ''}" along with its chat, expenses, and packing list from this browser.`}
        confirmLabel="Delete"
        danger
        onConfirm={() => deleteTarget && deleteTrip(deleteTarget.id)}
        onClose={() => setDeleteTarget(null)}
      />
    </div>
  );
};
