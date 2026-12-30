import React, { useMemo, useState } from 'react';
import {
  Backpack,
  CalendarClock,
  Camera,
  Check,
  CheckCircle2,
  Copy,
  Link2,
  LogOut,
  MapPin,
  MessageCircle,
  Plus,
  Receipt,
  Shield,
  Sparkles,
  Trash2,
  UserPlus,
  Wallet,
} from 'lucide-react';
import { ExtendTripDatesDialog } from '../components/TravelDialogs';
import {
  ConfirmDialog,
  TraomAvatarBadge,
  TraomCard,
  TraomModal,
  TraomPrimaryButton,
  TraomTopBar,
} from '../components/TraomUI';
import { useTraomStore } from '../store/useTraomStore';
import {
  AppRoute,
  MAX_TRIP_MEMORIES,
  PACKING_CATEGORIES,
  SHARED_WALLET_COMING_SOON,
} from '../types/traom';
import {
  formatCurrency,
  formatRelativeTime,
  getCoverImage,
  isTripAdmin,
  readFileAsDataUrl,
} from '../utils/formatters';

export const TripDetailsScreen: React.FC<{
  tripId: string;
  onBack: () => void;
  onNavigate: (route: AppRoute) => void;
}> = ({ tripId, onBack, onNavigate }) => {
  const {
    state,
    updateTrip,
    deleteTrip,
    leaveTrip,
    sendTripInvite,
    addPackingItem,
    togglePackingItem,
    deletePackingItem,
    seedStarterPacking,
    addTripMemory,
    deleteTripMemory,
    showToast,
  } = useTraomStore();

  const trip = state.trips.find((t) => t.id === tripId);
  const [tab, setTab] = useState<'itinerary' | 'packing' | 'memories'>('itinerary');
  const [newStep, setNewStep] = useState('');
  const [newItemTitle, setNewItemTitle] = useState('');
  const [newItemCat, setNewItemCat] = useState(PACKING_CATEGORIES[0]);
  const [packingFilter, setPackingFilter] = useState<string>('All');
  const [memoryCaption, setMemoryCaption] = useState('');
  const [albumInput, setAlbumInput] = useState(trip?.sharedAlbumUrl || '');
  const [addMemberOpen, setAddMemberOpen] = useState(false);
  const [extendOpen, setExtendOpen] = useState(false);
  const [deleteOpen, setDeleteOpen] = useState(false);
  const [leaveOpen, setLeaveOpen] = useState(false);

  const packing = useMemo(() => state.packingItems.filter((p) => p.tripId === tripId), [state.packingItems, tripId]);
  const memories = useMemo(() => state.tripMemories.filter((m) => m.tripId === tripId), [state.tripMemories, tripId]);
  const tripExpenses = useMemo(() => state.expenses.filter((e) => e.tripId === tripId), [state.expenses, tripId]);

  if (!trip) {
    return (
      <div className="p-6 text-center">
        <p className="text-sm text-[var(--text-secondary)]">Trip not found.</p>
        <TraomPrimaryButton onClick={onBack} className="mt-3">
          Back to Trips
        </TraomPrimaryButton>
      </div>
    );
  }

  const admin = isTripAdmin(trip, state.currentUserId || '');
  const members = trip.memberUids.map((uid) => state.travelers.find((t) => t.uid === uid) || { uid, name: `Traveler ${uid.slice(-4)}`, avatarInitials: 'TR', traomId: 'TBB', photoBase64: '', isOnline: false });
  const invitable = state.travelers.filter((t) => !trip.memberUids.includes(t.uid));
  const totalSpend = tripExpenses.reduce((acc, e) => acc + e.amount, 0);
  const packedCount = packing.filter((p) => p.packed).length;
  const visiblePacking = packingFilter === 'All' ? packing : packing.filter((p) => p.category === packingFilter);

  const handleCopyCode = () => {
    try {
      navigator.clipboard?.writeText(trip.inviteCode);
    } catch {
      // ignore
    }
    showToast(`Invite code ${trip.inviteCode} copied`);
  };

  const handleAddStep = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newStep.trim()) return;
    updateTrip(trip.id, { pinnedItinerarySteps: [...trip.pinnedItinerarySteps, newStep.trim()] });
    setNewStep('');
  };

  const handleAddPacking = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newItemTitle.trim()) return;
    addPackingItem(trip.id, newItemTitle.trim(), newItemCat);
    setNewItemTitle('');
  };

  const handleUploadMemory = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (memories.length >= MAX_TRIP_MEMORIES) {
      showToast(`Memory limit reached (${MAX_TRIP_MEMORIES} photos per trip)`);
      return;
    }
    try {
      const url = await readFileAsDataUrl(file, 960, 0.78);
      addTripMemory(trip.id, url, memoryCaption.trim() || 'Shared trip moment');
      setMemoryCaption('');
    } catch {
      showToast('Could not upload photo');
    }
  };

  return (
    <div className="pb-16">
      <TraomTopBar
        title={trip.name}
        subtitle={`${trip.destination} • ${trip.startDate} – ${trip.endDate}`}
        onBack={onBack}
        right={
          <button
            type="button"
            onClick={handleCopyCode}
            className="traom-gold-pill inline-flex items-center gap-1 rounded-xl px-2.5 py-1.5 text-[10px] font-bold tracking-widest"
          >
            <Copy className="h-3 w-3" />
            {trip.inviteCode}
          </button>
        }
      />

      <div className="mx-auto max-w-2xl space-y-4 px-4 pt-2">
        {/* Hero Cover */}
        <div className="traom-glass-gold relative h-48 overflow-hidden rounded-3xl">
          <img
            src={getCoverImage(trip.coverKey, trip.photoBase64)}
            alt={trip.name}
            className="h-full w-full object-cover"
          />
          <div className="absolute inset-0 bg-gradient-to-t from-black/85 via-black/30 to-transparent" />
          <div className="absolute top-3 left-3 flex items-center gap-2">
            <span className="rounded-full bg-black/55 px-2.5 py-1 text-[10px] font-semibold capitalize text-[#ffe58f] backdrop-blur">
              {trip.status}
            </span>
            <span className="rounded-full bg-black/55 px-2.5 py-1 text-[10px] font-semibold capitalize text-white backdrop-blur">
              {trip.tripType}
            </span>
          </div>
          <div className="absolute right-4 bottom-3 left-4 flex items-end justify-between text-white">
            <div>
              <p className="text-[10px] uppercase tracking-widest text-[#f2c14e]">Logged Expenses</p>
              <p className="font-display text-2xl font-semibold">{formatCurrency(totalSpend, trip.currency)}</p>
            </div>
            {trip.estimatedBudget > 0 && (
              <div className="text-right text-[11px] text-white/80">
                <p>Target</p>
                <p className="font-semibold">{formatCurrency(trip.estimatedBudget, trip.currency)}</p>
              </div>
            )}
          </div>
        </div>

        {/* Quick Actions */}
        <div className="grid grid-cols-4 gap-2">
          <TraomCard
            onClick={() => onNavigate({ name: 'trip_chat', tripId: trip.id })}
            className="flex flex-col items-center gap-1.5 py-3 text-center"
          >
            <MessageCircle className="h-4.5 w-4.5 text-[var(--gold)]" />
            <span className="text-[11px] font-semibold text-[var(--text-primary)]">Chat</span>
          </TraomCard>
          <TraomCard
            onClick={() => onNavigate({ name: 'shared_wallet', tripId: trip.id, expensesMode: true })}
            className="flex flex-col items-center gap-1.5 py-3 text-center"
          >
            <Receipt className="h-4.5 w-4.5 text-[var(--gold)]" />
            <span className="text-[11px] font-semibold text-[var(--text-primary)]">Expenses</span>
          </TraomCard>
          <TraomCard
            onClick={() => onNavigate({ name: 'live_location', tripId: trip.id })}
            className="flex flex-col items-center gap-1.5 py-3 text-center"
          >
            <MapPin className="h-4.5 w-4.5 text-[var(--gold)]" />
            <span className="text-[11px] font-semibold text-[var(--text-primary)]">Live Map</span>
          </TraomCard>
          <TraomCard
            onClick={() => onNavigate({ name: 'shared_wallet', tripId: trip.id, expensesMode: false })}
            className="relative flex flex-col items-center gap-1.5 py-3 text-center"
          >
            {SHARED_WALLET_COMING_SOON && (
              <span className="absolute top-1 right-1 rounded bg-[var(--gold)] px-1 text-[7px] font-bold text-[var(--on-gold)]">
                SOON
              </span>
            )}
            <Wallet className="h-4.5 w-4.5 text-[var(--gold)]" />
            <span className="text-[11px] font-semibold text-[var(--text-primary)]">Wallet</span>
          </TraomCard>
        </div>

        {/* Crew Roster */}
        <TraomCard className="space-y-3 p-4">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-[var(--text-primary)]">
              Crew Roster ({members.length})
            </h2>
            <button
              type="button"
              onClick={() => setAddMemberOpen(true)}
              className="traom-pill inline-flex items-center gap-1 rounded-full px-3 py-1 text-[11px] font-semibold text-[var(--gold)]"
            >
              <UserPlus className="h-3.5 w-3.5" />
              Add Member
            </button>
          </div>
          <div className="no-scrollbar flex gap-3 overflow-x-auto pb-1">
            {members.map((m) => (
              <div key={m.uid} className="flex shrink-0 flex-col items-center gap-1">
                <TraomAvatarBadge
                  name={m.name}
                  initials={m.avatarInitials}
                  photoBase64={m.photoBase64}
                  online={m.isOnline}
                  ring={trip.adminUids.includes(m.uid)}
                  size="md"
                />
                <span className="max-w-[68px] truncate text-[10px] font-medium text-[var(--text-primary)]">
                  {m.name.split(' ')[0]}
                </span>
                {trip.adminUids.includes(m.uid) && (
                  <span className="text-[8px] font-bold uppercase tracking-wider text-[var(--gold)]">Admin</span>
                )}
              </div>
            ))}
          </div>
        </TraomCard>

        {/* Admin Settings */}
        {admin && (
          <TraomCard className="space-y-2.5 p-4">
            <div className="flex items-center gap-1.5 text-xs font-semibold text-[var(--gold)]">
              <Shield className="h-3.5 w-3.5" />
              Trip Admin Controls
            </div>
            <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
              <label className="flex cursor-pointer items-center justify-between rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs">
                <span>Live Location Sharing</span>
                <input
                  type="checkbox"
                  checked={trip.shareLiveLocation}
                  onChange={(e) => updateTrip(trip.id, { shareLiveLocation: e.target.checked })}
                  className="h-4 w-4 accent-[#f2c14e]"
                />
              </label>
              <label className="flex cursor-pointer items-center justify-between rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs">
                <span>Admin-Only Chat Mode</span>
                <input
                  type="checkbox"
                  checked={trip.adminOnlyChat}
                  onChange={(e) => updateTrip(trip.id, { adminOnlyChat: e.target.checked })}
                  className="h-4 w-4 accent-[#f2c14e]"
                />
              </label>
            </div>
            <div className="flex flex-wrap gap-2 pt-1">
              <button
                type="button"
                onClick={() => setExtendOpen(true)}
                className="traom-pill inline-flex items-center gap-1 rounded-xl px-3 py-1.5 text-[11px] font-semibold text-[var(--text-primary)]"
              >
                <CalendarClock className="h-3.5 w-3.5 text-[var(--gold)]" />
                Extend Dates
              </button>
              <button
                type="button"
                onClick={() => updateTrip(trip.id, { status: trip.status === 'active' ? 'completed' : 'active' })}
                className="traom-pill inline-flex items-center gap-1 rounded-xl px-3 py-1.5 text-[11px] font-semibold text-[var(--green-accent)]"
              >
                <CheckCircle2 className="h-3.5 w-3.5" />
                {trip.status === 'active' ? 'Mark Completed' : 'Reopen Trip'}
              </button>
              <button
                type="button"
                onClick={() => setLeaveOpen(true)}
                className="traom-pill inline-flex items-center gap-1 rounded-xl px-3 py-1.5 text-[11px] font-semibold text-[var(--text-secondary)]"
              >
                <LogOut className="h-3.5 w-3.5" />
                Leave
              </button>
              <button
                type="button"
                onClick={() => setDeleteOpen(true)}
                className="inline-flex items-center gap-1 rounded-xl border border-red-500/40 bg-[var(--red-tint-bg)] px-3 py-1.5 text-[11px] font-semibold text-[var(--error-text)]"
              >
                <Trash2 className="h-3.5 w-3.5" />
                Delete Trip
              </button>
            </div>
          </TraomCard>
        )}

        {/* Section Tabs */}
        <div className="grid grid-cols-3 gap-1 rounded-2xl border border-[var(--border)] bg-[var(--surface-inset)] p-1 text-xs font-semibold">
          {(
            [
              ['itinerary', `Itinerary (${trip.pinnedItinerarySteps.length})`],
              ['packing', `Packing (${packedCount}/${packing.length})`],
              ['memories', `Memories (${memories.length})`],
            ] as const
          ).map(([id, label]) => (
            <button
              key={id}
              type="button"
              onClick={() => setTab(id)}
              className={`rounded-xl py-2 transition ${
                tab === id
                  ? 'bg-[var(--gold)] text-[var(--on-gold)]'
                  : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              {label}
            </button>
          ))}
        </div>

        {/* Tab: Itinerary */}
        {tab === 'itinerary' && (
          <TraomCard className="space-y-3 p-4">
            <form onSubmit={handleAddStep} className="flex gap-2">
              <input
                value={newStep}
                onChange={(e) => setNewStep(e.target.value)}
                placeholder="Pin a day plan or stop (e.g. Day 4 • Rohtang Pass)"
                className="flex-1 rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
              />
              <TraomPrimaryButton type="submit" className="px-3 py-2 text-xs">
                <Plus className="h-4 w-4" />
              </TraomPrimaryButton>
            </form>
            {trip.pinnedItinerarySteps.length === 0 ? (
              <p className="py-4 text-center text-xs text-[var(--text-secondary)]">
                No pinned itinerary steps yet. Add your first stop above.
              </p>
            ) : (
              <div className="space-y-2">
                {trip.pinnedItinerarySteps.map((step, i) => (
                  <div
                    key={i}
                    className="flex items-start justify-between gap-2 rounded-xl border border-[var(--border)] bg-[var(--surface)] px-3 py-2.5 text-xs"
                  >
                    <div className="flex items-start gap-2.5">
                      <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-[var(--gold-tint-bg)] text-[10px] font-bold text-[var(--gold)]">
                        {i + 1}
                      </span>
                      <span className="leading-relaxed text-[var(--text-primary)]">{step}</span>
                    </div>
                    <button
                      type="button"
                      onClick={() =>
                        updateTrip(trip.id, {
                          pinnedItinerarySteps: trip.pinnedItinerarySteps.filter((_, idx) => idx !== i),
                        })
                      }
                      className="text-[var(--text-secondary)] hover:text-[var(--error-text)]"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                ))}
              </div>
            )}
          </TraomCard>
        )}

        {/* Tab: Packing */}
        {tab === 'packing' && (
          <TraomCard className="space-y-3 p-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-1.5 text-xs font-semibold text-[var(--text-primary)]">
                <Backpack className="h-4 w-4 text-[var(--gold)]" />
                Checklist Progress: {packedCount}/{packing.length}
              </div>
              <button
                type="button"
                onClick={() => seedStarterPacking(trip.id)}
                className="traom-gold-pill inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-[10px] font-semibold"
              >
                <Sparkles className="h-3 w-3" />
                Load Starter Pack
              </button>
            </div>

            <form onSubmit={handleAddPacking} className="flex flex-wrap gap-2">
              <input
                value={newItemTitle}
                onChange={(e) => setNewItemTitle(e.target.value)}
                placeholder="Add item..."
                className="min-w-[140px] flex-1 rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
              />
              <select
                value={newItemCat}
                onChange={(e) => setNewItemCat(e.target.value)}
                className="rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-2.5 py-2 text-xs text-[var(--text-primary)]"
              >
                {PACKING_CATEGORIES.map((c) => (
                  <option key={c} value={c}>
                    {c}
                  </option>
                ))}
              </select>
              <TraomPrimaryButton type="submit" className="px-3 py-2 text-xs">
                Add
              </TraomPrimaryButton>
            </form>

            <div className="no-scrollbar flex gap-1.5 overflow-x-auto pb-1">
              {['All', ...PACKING_CATEGORIES].map((cat) => (
                <button
                  key={cat}
                  type="button"
                  onClick={() => setPackingFilter(cat)}
                  className={`shrink-0 rounded-full px-2.5 py-1 text-[10px] font-semibold ${
                    packingFilter === cat
                      ? 'bg-[var(--gold)] text-[var(--on-gold)]'
                      : 'border border-[var(--border)] text-[var(--text-secondary)]'
                  }`}
                >
                  {cat}
                </button>
              ))}
            </div>

            <div className="space-y-1.5">
              {visiblePacking.map((item) => (
                <div
                  key={item.id}
                  className="flex items-center justify-between gap-2 rounded-xl border border-[var(--border)] bg-[var(--surface)] px-3 py-2"
                >
                  <button
                    type="button"
                    onClick={() => togglePackingItem(item.id)}
                    className="flex min-w-0 flex-1 items-center gap-2.5 text-left"
                  >
                    <span
                      className={`flex h-5 w-5 shrink-0 items-center justify-center rounded-md border ${
                        item.packed
                          ? 'border-[var(--gold)] bg-[var(--gold)] text-[var(--on-gold)]'
                          : 'border-[var(--border)]'
                      }`}
                    >
                      {item.packed && <Check className="h-3.5 w-3.5" />}
                    </span>
                    <div className="min-w-0">
                      <p
                        className={`truncate text-xs font-medium ${
                          item.packed ? 'line-through text-[var(--text-secondary)]' : 'text-[var(--text-primary)]'
                        }`}
                      >
                        {item.title}
                      </p>
                      <p className="text-[10px] text-[var(--text-secondary)]">
                        {item.category} • {item.assignedToName}
                      </p>
                    </div>
                  </button>
                  <button
                    type="button"
                    onClick={() => deletePackingItem(item.id)}
                    className="text-[var(--text-secondary)] hover:text-[var(--error-text)]"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              ))}
            </div>
          </TraomCard>
        )}

        {/* Tab: Memories */}
        {tab === 'memories' && (
          <TraomCard className="space-y-3 p-4">
            <div className="flex flex-wrap items-center gap-2">
              <input
                value={memoryCaption}
                onChange={(e) => setMemoryCaption(e.target.value)}
                placeholder="Caption for your photo..."
                className="flex-1 rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
              />
              <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-xl bg-[var(--gold)] px-3 py-2 text-xs font-semibold text-[var(--on-gold)]">
                <Camera className="h-4 w-4" />
                Upload ({memories.length}/{MAX_TRIP_MEMORIES})
                <input type="file" accept="image/*" className="hidden" onChange={handleUploadMemory} />
              </label>
            </div>

            <div className="flex items-center gap-2 rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2">
              <Link2 className="h-3.5 w-3.5 shrink-0 text-[var(--gold)]" />
              <input
                value={albumInput}
                onChange={(e) => setAlbumInput(e.target.value)}
                placeholder="Shared Google Photos / Drive album link"
                className="flex-1 bg-transparent text-xs text-[var(--text-primary)] outline-none"
              />
              <button
                type="button"
                onClick={() => updateTrip(trip.id, { sharedAlbumUrl: albumInput.trim() })}
                className="text-[11px] font-semibold text-[var(--gold)]"
              >
                Save
              </button>
            </div>

            <div className="grid grid-cols-2 gap-2.5">
              {memories.map((mem) => (
                <div
                  key={mem.id}
                  className="group relative overflow-hidden rounded-2xl border border-[var(--border)] bg-[var(--surface)]"
                >
                  <img
                    src={getCoverImage(trip.coverKey, mem.photoBase64)}
                    alt={mem.caption}
                    className="h-36 w-full object-cover"
                  />
                  <div className="p-2">
                    <p className="truncate text-xs font-medium text-[var(--text-primary)]">{mem.caption}</p>
                    <p className="text-[10px] text-[var(--text-secondary)]">
                      {mem.uploaderName} • {formatRelativeTime(mem.createdAt)}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => deleteTripMemory(mem.id)}
                    className="absolute top-2 right-2 flex h-7 w-7 items-center justify-center rounded-full bg-black/60 text-red-300 backdrop-blur"
                    aria-label="Delete memory"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              ))}
            </div>
          </TraomCard>
        )}
      </div>

      {/* Add Member Modal */}
      <TraomModal
        open={addMemberOpen}
        onClose={() => setAddMemberOpen(false)}
        title="Add Crew Member"
        subtitle="Select travelers from your circle"
        maxWidth="max-w-sm"
      >
        {invitable.length === 0 ? (
          <p className="py-4 text-center text-xs text-[var(--text-secondary)]">
            Everyone in your directory is already on this trip.
          </p>
        ) : (
          <div className="space-y-2">
            {invitable.map((t) => (
              <div
                key={t.uid}
                className="flex items-center justify-between rounded-xl border border-[var(--border)] bg-[var(--surface)] p-2.5"
              >
                <div className="flex items-center gap-2.5">
                  <TraomAvatarBadge name={t.name} initials={t.avatarInitials} size="sm" />
                  <div>
                    <p className="text-xs font-semibold text-[var(--text-primary)]">{t.name}</p>
                    <p className="text-[10px] text-[var(--text-secondary)]">{t.traomId}</p>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => sendTripInvite(trip.id, t.uid, t.name)}
                  className="rounded-lg bg-[var(--gold)] px-3 py-1 text-[11px] font-semibold text-[var(--on-gold)]"
                >
                  Add
                </button>
              </div>
            ))}
          </div>
        )}
      </TraomModal>

      <ExtendTripDatesDialog
        trip={extendOpen ? trip : null}
        onClose={() => setExtendOpen(false)}
        onSave={(startDate, endDate) => updateTrip(trip.id, { startDate, endDate })}
      />

      <ConfirmDialog
        open={deleteOpen}
        title="Delete Trip?"
        message={`Permanently remove "${trip.name}" and its messages, expenses, and checklist?`}
        confirmLabel="Delete"
        danger
        onConfirm={() => {
          deleteTrip(trip.id);
          onBack();
        }}
        onClose={() => setDeleteOpen(false)}
      />

      <ConfirmDialog
        open={leaveOpen}
        title="Leave Trip Group?"
        message={`You will be removed from "${trip.name}" crew roster.`}
        confirmLabel="Leave"
        danger
        onConfirm={() => {
          leaveTrip(trip.id);
          onBack();
        }}
        onClose={() => setLeaveOpen(false)}
      />
    </div>
  );
};
