import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  Bell,
  Calculator,
  CalendarClock,
  Check,
  Compass,
  MapPin,
  MessageCircle,
  MessageSquareHeart,
  Plane,
  Plus,
  Receipt,
  Sparkles,
  Users,
  Wallet,
  X,
} from 'lucide-react';
import { useTraomStore } from '../store/useTraomStore';
import { AppRoute, SHARED_WALLET_COMING_SOON, Trip } from '../types/traom';
import {
  formatCurrency,
  getCoverImage,
  getOverdueBadgeLabel,
  getTripSchedulePhase,
  getUpcomingBadgeLabel,
  isTripPastEndDate,
} from '../utils/formatters';
import { TraomAvatarBadge, TraomCard, TraomModal } from '../components/TraomUI';

export const HomeDashboardScreen: React.FC<{
  unreadNotifications: number;
  storyGroups: Array<{ authorId: string; authorName: string; authorInitials: string; hasUnseen: boolean }>;
  onNavigate: (route: AppRoute) => void;
  onOpenAddStory: () => void;
}> = ({ unreadNotifications, storyGroups, onNavigate, onOpenAddStory }) => {
  const { state, currentProfile, currentDisplayName, acceptInvite, declineInvite, showToast } = useTraomStore();
  const [tripPickerFor, setTripPickerFor] = useState<null | 'expenses' | 'wallet' | 'location' | 'chat'>(null);

  const myTrips = useMemo(
    () => state.trips.filter((t) => !state.currentUserId || t.memberUids.includes(state.currentUserId)),
    [state.trips, state.currentUserId],
  );
  const activeTrips = useMemo(() => myTrips.filter((t) => t.status === 'active'), [myTrips]);
  const overdueTrips = useMemo(() => activeTrips.filter((t) => isTripPastEndDate(t)), [activeTrips]);
  const myInvites = useMemo(
    () =>
      state.pendingInvites.filter(
        (i) => i.status === 'pending' && (!state.currentUserId || i.recipientUid === state.currentUserId),
      ),
    [state.pendingInvites, state.currentUserId],
  );

  const launchTripScoped = (target: 'expenses' | 'wallet' | 'location' | 'chat') => {
    if (activeTrips.length === 0) {
      showToast('Create or join an active trip first');
      onNavigate({ name: 'create_group' });
      return;
    }
    if (activeTrips.length === 1) {
      openTripTarget(activeTrips[0], target);
      return;
    }
    setTripPickerFor(target);
  };

  const openTripTarget = (trip: Trip, target: 'expenses' | 'wallet' | 'location' | 'chat') => {
    setTripPickerFor(null);
    if (target === 'expenses') onNavigate({ name: 'shared_wallet', tripId: trip.id, expensesMode: true });
    else if (target === 'wallet') onNavigate({ name: 'shared_wallet', tripId: trip.id, expensesMode: false });
    else if (target === 'location') onNavigate({ name: 'live_location', tripId: trip.id });
    else onNavigate({ name: 'trip_chat', tripId: trip.id });
  };

  const tools: Array<{
    title: string;
    subtitle: string;
    icon: React.ReactNode;
    badge?: string;
    onClick: () => void;
  }> = [
    {
      title: 'Create group',
      subtitle: 'Plan a new crew trip',
      icon: <Plus className="h-4.5 w-4.5" />,
      onClick: () => onNavigate({ name: 'create_group' }),
    },
    {
      title: 'My trips',
      subtitle: `${myTrips.length} total plans`,
      icon: <Plane className="h-4.5 w-4.5" />,
      onClick: () => onNavigate({ name: 'trips' }),
    },
    {
      title: 'Expenses',
      subtitle: 'Split & settle bills',
      icon: <Receipt className="h-4.5 w-4.5" />,
      onClick: () => launchTripScoped('expenses'),
    },
    {
      title: 'Shared wallet',
      subtitle: 'Crew pool ledger',
      icon: <Wallet className="h-4.5 w-4.5" />,
      badge: SHARED_WALLET_COMING_SOON ? 'SOON' : undefined,
      onClick: () => launchTripScoped('wallet'),
    },
    {
      title: 'Budget estimator',
      subtitle: 'All-India route math',
      icon: <Calculator className="h-4.5 w-4.5" />,
      onClick: () => onNavigate({ name: 'budget_estimator' }),
    },
    {
      title: 'Live location',
      subtitle: 'Track crew on map',
      icon: <MapPin className="h-4.5 w-4.5" />,
      onClick: () => launchTripScoped('location'),
    },
    {
      title: 'Explore',
      subtitle: 'Curated destinations',
      icon: <Compass className="h-4.5 w-4.5" />,
      onClick: () => onNavigate({ name: 'explore' }),
    },
    {
      title: 'Trip chat',
      subtitle: 'Messages & crew polls',
      icon: <MessageCircle className="h-4.5 w-4.5" />,
      onClick: () => launchTripScoped('chat'),
    },
    {
      title: 'Community',
      subtitle: '24h traveler lounge',
      icon: <Users className="h-4.5 w-4.5" />,
      onClick: () => onNavigate({ name: 'community' }),
    },
    {
      title: 'Feedback',
      subtitle: 'Share ideas & reviews',
      icon: <MessageSquareHeart className="h-4.5 w-4.5" />,
      onClick: () => onNavigate({ name: 'feedback' }),
    },
  ];

  return (
    <div className="mx-auto max-w-2xl space-y-5 px-4 pt-3 pb-28">
      {/* Header */}
      <header className="flex items-center justify-between gap-3">
        <div className="flex min-w-0 items-center gap-3">
          <div className="h-11 w-11 shrink-0 overflow-hidden rounded-2xl border border-[var(--liquid-spec-gold)] shadow-md">
            <img src="/images/traom_brand_logo.jpg" alt="TRAOM" className="h-full w-full object-cover" />
          </div>
          <div className="min-w-0">
            <div className="flex items-center gap-2">
              <h1 className="font-display text-xl font-semibold tracking-wider text-[var(--text-primary)]">
                TRAOM
              </h1>
              <span className="traom-gold-pill rounded-full px-2 py-0.5 text-[9px] font-bold uppercase tracking-widest">
                {currentProfile?.traomId || 'TBB-01'}
              </span>
            </div>
            <div className="w-44 overflow-hidden sm:w-64">
              <div className="traom-marquee-track text-[11px] text-[var(--text-secondary)]">
                <span className="pr-8">
                  Welcome back, {currentDisplayName} • {activeTrips.length} active crew trip
                  {activeTrips.length === 1 ? '' : 's'} • Ready for your next departure
                </span>
                <span className="pr-8">
                  Welcome back, {currentDisplayName} • {activeTrips.length} active crew trip
                  {activeTrips.length === 1 ? '' : 's'} • Ready for your next departure
                </span>
              </div>
            </div>
          </div>
        </div>

        <div className="flex shrink-0 items-center gap-2">
          <button
            type="button"
            onClick={() => onNavigate({ name: 'notifications' })}
            className="traom-icon-well relative flex h-10 w-10 items-center justify-center rounded-2xl text-[var(--gold)] transition hover:brightness-110"
            aria-label="Notifications"
          >
            <Bell className="h-4.5 w-4.5" />
            {unreadNotifications > 0 && (
              <span className="absolute -top-1 -right-1 flex h-4.5 min-w-[18px] items-center justify-center rounded-full bg-[var(--gold)] px-1 text-[9px] font-bold text-[var(--on-gold)]">
                {unreadNotifications > 9 ? '9+' : unreadNotifications}
              </span>
            )}
          </button>
          <button type="button" onClick={() => onNavigate({ name: 'profile' })} aria-label="Open profile">
            <TraomAvatarBadge
              name={currentDisplayName}
              initials={currentProfile?.avatarInitials}
              photoBase64={currentProfile?.photoBase64}
              size="sm"
              ring
            />
          </button>
        </div>
      </header>

      {/* Stories Horizontal Row */}
      {state.runtimeControls.storiesEnabled && (
        <section>
          <div className="no-scrollbar flex items-start gap-3.5 overflow-x-auto pb-1">
            <button
              type="button"
              onClick={onOpenAddStory}
              className="flex shrink-0 flex-col items-center gap-1.5"
            >
              <div className="relative flex h-16 w-16 items-center justify-center rounded-full border border-dashed border-[var(--gold)] bg-[var(--surface-elevated)]">
                <TraomAvatarBadge
                  name={currentDisplayName}
                  photoBase64={currentProfile?.photoBase64}
                  size="lg"
                />
                <span className="absolute -right-0.5 -bottom-0.5 flex h-6 w-6 items-center justify-center rounded-full border-2 border-[var(--bg)] bg-[var(--gold)] text-[var(--on-gold)]">
                  <Plus className="h-3.5 w-3.5" />
                </span>
              </div>
              <span className="max-w-[68px] truncate text-[10px] font-medium text-[var(--text-secondary)]">
                Your story
              </span>
            </button>

            {storyGroups.map((grp, idx) => (
              <button
                key={grp.authorId}
                type="button"
                onClick={() => onNavigate({ name: 'story_viewer', authorGroupIndex: idx })}
                className="flex shrink-0 flex-col items-center gap-1.5"
              >
                <div
                  className={`rounded-full p-[2.5px] ${
                    grp.hasUnseen ? 'traom-story-ring' : 'bg-[var(--border)]'
                  }`}
                >
                  <div className="rounded-full border-2 border-[var(--bg)] bg-[var(--surface)]">
                    <TraomAvatarBadge name={grp.authorName} initials={grp.authorInitials} size="lg" />
                  </div>
                </div>
                <span className="max-w-[68px] truncate text-[10px] font-medium text-[var(--text-primary)]">
                  {grp.authorName.split(' ')[0]}
                </span>
              </button>
            ))}
          </div>
        </section>
      )}

      {/* Pending Trip Invites */}
      {myInvites.length > 0 && (
        <section className="space-y-2">
          {myInvites.map((inv) => (
            <TraomCard key={inv.id} gold className="flex items-center justify-between gap-3 p-3.5">
              <div className="min-w-0">
                <span className="traom-gold-pill inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-[9px] font-bold uppercase tracking-wider">
                  <Sparkles className="h-2.5 w-2.5" />
                  Trip Invite
                </span>
                <p className="mt-1 truncate text-sm font-semibold text-[var(--text-primary)]">{inv.tripName}</p>
                <p className="truncate text-[11px] text-[var(--text-secondary)]">
                  {inv.senderName} invited you • {inv.destination} ({inv.startDate} – {inv.endDate})
                </p>
              </div>
              <div className="flex shrink-0 gap-1.5">
                <button
                  type="button"
                  onClick={() => acceptInvite(inv.id)}
                  className="flex h-9 w-9 items-center justify-center rounded-xl bg-[var(--gold)] text-[var(--on-gold)]"
                  aria-label="Accept invite"
                >
                  <Check className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  onClick={() => declineInvite(inv.id)}
                  className="traom-pill flex h-9 w-9 items-center justify-center rounded-xl text-[var(--text-secondary)]"
                  aria-label="Decline invite"
                >
                  <X className="h-4 w-4" />
                </button>
              </div>
            </TraomCard>
          ))}
        </section>
      )}

      {/* Overdue Alerts */}
      {overdueTrips.length > 0 && (
        <section className="space-y-2">
          {overdueTrips.map((trip) => (
            <button
              key={trip.id}
              type="button"
              onClick={() => onNavigate({ name: 'trip_details', tripId: trip.id })}
              className="flex w-full items-center justify-between gap-3 rounded-2xl border border-amber-500/40 bg-[var(--red-tint-bg)] px-4 py-3 text-left"
            >
              <div className="flex min-w-0 items-center gap-2.5">
                <AlertTriangle className="h-4 w-4 shrink-0 text-[var(--warning)]" />
                <div className="min-w-0">
                  <p className="truncate text-xs font-semibold text-[var(--text-primary)]">
                    {trip.name} • {getOverdueBadgeLabel(trip)}
                  </p>
                  <p className="text-[10px] text-[var(--text-secondary)]">
                    Tap to mark complete or extend return dates
                  </p>
                </div>
              </div>
              <CalendarClock className="h-4 w-4 shrink-0 text-[var(--gold)]" />
            </button>
          ))}
        </section>
      )}

      {/* Active Trip Hero Boarding Passes */}
      <section className="space-y-3">
        <div className="flex items-center justify-between">
          <h2 className="font-display text-lg font-semibold text-[var(--text-primary)]">Active Trips</h2>
          <button
            type="button"
            onClick={() => onNavigate({ name: 'trips' })}
            className="text-xs font-semibold text-[var(--gold)] hover:underline"
          >
            View all
          </button>
        </div>

        {activeTrips.length === 0 ? (
          <TraomCard className="p-5 text-center">
            <p className="text-sm font-semibold text-[var(--text-primary)]">No active departures yet</p>
            <p className="mt-1 text-xs text-[var(--text-secondary)]">
              Create your first group trip or explore curated destinations across India.
            </p>
            <button
              type="button"
              onClick={() => onNavigate({ name: 'create_group' })}
              className="mt-3 rounded-xl bg-[var(--gold)] px-4 py-2 text-xs font-semibold text-[var(--on-gold)]"
            >
              Create Trip
            </button>
          </TraomCard>
        ) : (
          <div className="space-y-3">
            {activeTrips.slice(0, 2).map((trip) => {
              const phase = getTripSchedulePhase(trip);
              const tripSpend = state.expenses
                .filter((e) => e.tripId === trip.id)
                .reduce((acc, e) => acc + e.amount, 0);
              return (
                <div
                  key={trip.id}
                  className="traom-glass-gold traom-boarding-pass overflow-hidden rounded-3xl"
                >
                  <button
                    type="button"
                    onClick={() => onNavigate({ name: 'trip_details', tripId: trip.id })}
                    className="relative block h-40 w-full text-left"
                  >
                    <img
                      src={getCoverImage(trip.coverKey, trip.photoBase64)}
                      alt={trip.name}
                      className="h-full w-full object-cover"
                    />
                    <div className="absolute inset-0 bg-gradient-to-t from-black/85 via-black/35 to-black/15" />
                    <div className="absolute top-3 right-3 left-3 flex items-center justify-between">
                      <span className="rounded-full bg-black/55 px-2.5 py-1 text-[10px] font-semibold text-[#ffe58f] backdrop-blur">
                        {phase === 'UPCOMING' ? getUpcomingBadgeLabel(trip) : 'Boarding Now'}
                      </span>
                      <span className="rounded-full border border-[#f2c14e]/50 bg-black/55 px-2.5 py-1 text-[10px] font-bold tracking-widest text-[#f2c14e] backdrop-blur">
                        {trip.inviteCode}
                      </span>
                    </div>
                    <div className="absolute right-4 bottom-3 left-4 text-white">
                      <h3 className="font-display text-xl font-semibold leading-tight">{trip.name}</h3>
                      <div className="mt-1 flex flex-wrap items-center gap-3 text-[11px] text-white/85">
                        <span className="inline-flex items-center gap-1">
                          <MapPin className="h-3 w-3 text-[#f2c14e]" />
                          {trip.destination}
                        </span>
                        <span>• {trip.startDate} – {trip.endDate}</span>
                        <span>• {trip.memberUids.length} travelers</span>
                      </div>
                    </div>
                  </button>

                  <div className="flex items-center justify-between gap-2 border-t border-dashed border-[var(--border)] px-4 py-2.5">
                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => openTripTarget(trip, 'chat')}
                        className="traom-pill inline-flex items-center gap-1 rounded-full px-3 py-1.5 text-[11px] font-semibold text-[var(--text-primary)] hover:border-[var(--gold)]"
                      >
                        <MessageCircle className="h-3 w-3 text-[var(--gold)]" />
                        Chat
                      </button>
                      <button
                        type="button"
                        onClick={() => openTripTarget(trip, 'expenses')}
                        className="traom-pill inline-flex items-center gap-1 rounded-full px-3 py-1.5 text-[11px] font-semibold text-[var(--text-primary)] hover:border-[var(--gold)]"
                      >
                        <Receipt className="h-3 w-3 text-[var(--gold)]" />
                        Expenses
                      </button>
                      <button
                        type="button"
                        onClick={() => openTripTarget(trip, 'location')}
                        className="traom-pill inline-flex items-center gap-1 rounded-full px-3 py-1.5 text-[11px] font-semibold text-[var(--text-primary)] hover:border-[var(--gold)]"
                      >
                        <MapPin className="h-3 w-3 text-[var(--gold)]" />
                        Map
                      </button>
                    </div>
                    <div className="text-right">
                      <p className="text-[9px] uppercase tracking-wider text-[var(--text-secondary)]">Logged</p>
                      <p className="text-xs font-bold text-[var(--gold)]">
                        {formatCurrency(tripSpend, trip.currency)}
                      </p>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </section>

      {/* Travel Tools 2-column Bento Grid */}
      <section className="space-y-3">
        <div className="flex items-center justify-between">
          <h2 className="font-display text-lg font-semibold text-[var(--text-primary)]">Travel Tools</h2>
          <span className="text-[11px] text-[var(--text-secondary)]">10 smart utilities</span>
        </div>

        <div className="grid grid-cols-2 gap-3">
          {tools.map((tool) => (
            <TraomCard
              key={tool.title}
              onClick={tool.onClick}
              className="flex flex-col justify-between gap-3 p-4"
            >
              <div className="flex items-start justify-between">
                <div className="traom-icon-well flex h-10 w-10 items-center justify-center rounded-xl text-[var(--gold)]">
                  {tool.icon}
                </div>
                {tool.badge && (
                  <span className="traom-gold-pill rounded-full px-2 py-0.5 text-[9px] font-bold tracking-wider">
                    {tool.badge}
                  </span>
                )}
              </div>
              <div>
                <p className="text-sm font-semibold text-[var(--text-primary)]">{tool.title}</p>
                <p className="mt-0.5 text-[11px] text-[var(--text-secondary)]">{tool.subtitle}</p>
              </div>
            </TraomCard>
          ))}
        </div>
      </section>

      {/* Trip Selector Modal for Trip-Scoped Tools */}
      <TraomModal
        open={tripPickerFor !== null}
        onClose={() => setTripPickerFor(null)}
        title="Select Active Trip"
        subtitle="Choose which crew trip to open"
        maxWidth="max-w-sm"
      >
        <div className="space-y-2">
          {activeTrips.map((trip) => (
            <button
              key={trip.id}
              type="button"
              onClick={() => tripPickerFor && openTripTarget(trip, tripPickerFor)}
              className="flex w-full items-center gap-3 rounded-2xl border border-[var(--border)] bg-[var(--surface)] p-2.5 text-left transition hover:border-[var(--gold)]"
            >
              <img
                src={getCoverImage(trip.coverKey, trip.photoBase64)}
                alt={trip.name}
                className="h-12 w-12 rounded-xl object-cover"
              />
              <div className="min-w-0">
                <p className="truncate text-sm font-semibold text-[var(--text-primary)]">{trip.name}</p>
                <p className="truncate text-[11px] text-[var(--text-secondary)]">
                  {trip.destination} • {trip.startDate}
                </p>
              </div>
            </button>
          ))}
        </div>
      </TraomModal>
    </div>
  );
};
