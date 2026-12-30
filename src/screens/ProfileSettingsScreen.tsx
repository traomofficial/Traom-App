import React, { useMemo, useState } from 'react';
import {
  Camera,
  Edit3,
  FileText,
  LogOut,
  MessageSquareHeart,
  Moon,
  RotateCcw,
  Shield,
  Sun,
  Trash2,
  UserCheck,
} from 'lucide-react';
import { LegalDocumentDialog } from '../components/LegalConsentGate';
import {
  ConfirmDialog,
  TraomAvatarBadge,
  TraomCard,
  TraomModal,
  TraomPrimaryButton,
} from '../components/TraomUI';
import { useTraomStore } from '../store/useTraomStore';
import { AppRoute } from '../types/traom';
import { formatCurrency, getCoverImage, readFileAsDataUrl } from '../utils/formatters';

export const ProfileSettingsScreen: React.FC<{
  onNavigate: (route: AppRoute) => void;
  onOpenCircle: (tab: 'followers' | 'following' | 'requests' | 'find') => void;
}> = ({ onNavigate, onOpenCircle }) => {
  const {
    state,
    currentProfile,
    currentDisplayName,
    adminRole,
    setThemeDark,
    updateProfile,
    removeSavedItinerary,
    deleteBudgetEstimate,
    deleteStory,
    unblockUser,
    signOut,
    deleteCurrentAccount,
    resetDemoData,
    showToast,
  } = useTraomStore();

  const [tab, setTab] = useState<'stories' | 'saved' | 'estimates'>('stories');
  const [editOpen, setEditOpen] = useState(false);
  const [legalOpen, setLegalOpen] = useState(false);
  const [resetOpen, setResetOpen] = useState(false);
  const [deleteOpen, setDeleteOpen] = useState(false);
  const [deleteConfirmText, setDeleteConfirmText] = useState('');

  // Edit profile form
  const [name, setName] = useState(currentProfile?.name || '');
  const [status, setStatus] = useState(currentProfile?.status || '');
  const [phone, setPhone] = useState(currentProfile?.phone || '');
  const [age, setAge] = useState(currentProfile?.age || '');
  const [gender, setGender] = useState(currentProfile?.gender || '');
  const [upiId, setUpiId] = useState(currentProfile?.upiId || '');
  const [emergencyContact, setEmergencyContact] = useState(currentProfile?.emergencyContact || '');
  const [featuredDestination, setFeaturedDestination] = useState(currentProfile?.featuredDestination || '');

  const myUid = state.currentUserId || 'uid_arjun';
  const myTrips = useMemo(() => state.trips.filter((t) => t.memberUids.includes(myUid)), [state.trips, myUid]);
  const completedCount = myTrips.filter((t) => t.status === 'completed').length;
  const followersCount = state.follows.filter((f) => f.followingUid === myUid && f.status === 'accepted').length;
  const followingCount = state.follows.filter((f) => f.followerUid === myUid && f.status === 'accepted').length;
  const myStories = state.stories.filter((s) => s.authorId === myUid);

  const openEdit = () => {
    setName(currentProfile?.name || '');
    setStatus(currentProfile?.status || '');
    setPhone(currentProfile?.phone || '');
    setAge(currentProfile?.age || '');
    setGender(currentProfile?.gender || '');
    setUpiId(currentProfile?.upiId || '');
    setEmergencyContact(currentProfile?.emergencyContact || '');
    setFeaturedDestination(currentProfile?.featuredDestination || '');
    setEditOpen(true);
  };

  const handleUploadPhoto = async (field: 'photoBase64' | 'coverPhotoBase64', e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const url = await readFileAsDataUrl(file, field === 'coverPhotoBase64' ? 1200 : 512, 0.8);
      updateProfile({ [field]: url });
    } catch {
      showToast('Could not read photo');
    }
  };

  const handleSaveEdit = (e: React.FormEvent) => {
    e.preventDefault();
    updateProfile({
      name: name.trim() || currentProfile?.name,
      status: status.trim(),
      phone: phone.trim(),
      age: age.trim(),
      gender: gender.trim(),
      upiId: upiId.trim(),
      emergencyContact: emergencyContact.trim(),
      featuredDestination: featuredDestination.trim(),
    });
    setEditOpen(false);
  };

  const blockedUsers = (currentProfile?.blockedUids || []).map((uid) => ({
    uid,
    name: state.travelers.find((t) => t.uid === uid)?.name || `Traveler ${uid.slice(-4)}`,
  }));

  return (
    <div className="mx-auto max-w-2xl space-y-4 px-4 pt-3 pb-28">
      {/* Cover & Identity */}
      <TraomCard gold className="overflow-hidden">
        <div className="relative h-36">
          <img
            src={getCoverImage('hero', currentProfile?.coverPhotoBase64)}
            alt="Profile cover"
            className="h-full w-full object-cover"
          />
          <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-black/25 to-transparent" />
          <label className="traom-pill absolute top-3 right-3 inline-flex cursor-pointer items-center gap-1.5 rounded-full px-3 py-1 text-[10px] font-semibold text-white">
            <Camera className="h-3 w-3 text-[#f2c14e]" />
            Cover
            <input type="file" accept="image/*" className="hidden" onChange={(e) => handleUploadPhoto('coverPhotoBase64', e)} />
          </label>
        </div>

        <div className="relative px-4 pb-4">
          <div className="-mt-10 flex items-end justify-between gap-3">
            <div className="relative">
              <TraomAvatarBadge
                name={currentDisplayName}
                initials={currentProfile?.avatarInitials}
                photoBase64={currentProfile?.photoBase64}
                size="xl"
                ring
              />
              <label className="absolute right-0 bottom-0 flex h-7 w-7 cursor-pointer items-center justify-center rounded-full border-2 border-[var(--bg)] bg-[var(--gold)] text-[var(--on-gold)]">
                <Camera className="h-3.5 w-3.5" />
                <input type="file" accept="image/*" className="hidden" onChange={(e) => handleUploadPhoto('photoBase64', e)} />
              </label>
            </div>
            <button
              type="button"
              onClick={openEdit}
              className="traom-pill inline-flex items-center gap-1.5 rounded-xl px-3 py-1.5 text-xs font-semibold text-[var(--gold)]"
            >
              <Edit3 className="h-3.5 w-3.5" />
              Edit Profile
            </button>
          </div>

          <div className="mt-3">
            <div className="flex flex-wrap items-center gap-2">
              <h1 className="font-display text-2xl font-semibold text-[var(--text-primary)]">
                {currentDisplayName}
              </h1>
              <span className="traom-gold-pill rounded-full px-2.5 py-0.5 text-[10px] font-bold">
                {currentProfile?.traomId || 'TBB-01'}
              </span>
            </div>
            <p className="mt-0.5 text-xs text-[var(--text-secondary)]">{currentProfile?.email}</p>
            {currentProfile?.status && (
              <p className="mt-1.5 text-xs leading-relaxed text-[var(--text-primary)]">{currentProfile.status}</p>
            )}
          </div>

          {/* Stats Row */}
          <div className="mt-4 grid grid-cols-4 gap-2 border-t border-[var(--border)] pt-3 text-center">
            <div>
              <p className="text-base font-bold text-[var(--gold)]">{myTrips.length}</p>
              <p className="text-[10px] text-[var(--text-secondary)]">Trips</p>
            </div>
            <div>
              <p className="text-base font-bold text-[var(--text-primary)]">{completedCount}</p>
              <p className="text-[10px] text-[var(--text-secondary)]">Done</p>
            </div>
            <button type="button" onClick={() => onOpenCircle('followers')}>
              <p className="text-base font-bold text-[var(--text-primary)]">{followersCount}</p>
              <p className="text-[10px] text-[var(--text-secondary)]">Followers</p>
            </button>
            <button type="button" onClick={() => onOpenCircle('following')}>
              <p className="text-base font-bold text-[var(--text-primary)]">{followingCount}</p>
              <p className="text-[10px] text-[var(--text-secondary)]">Following</p>
            </button>
          </div>
        </div>
      </TraomCard>

      {/* Tabs: Stories / Saved / Estimates */}
      <div className="grid grid-cols-3 gap-1 rounded-2xl border border-[var(--border)] bg-[var(--surface-inset)] p-1 text-xs font-semibold">
        {(
          [
            ['stories', `Stories (${myStories.length})`],
            ['saved', `Saved (${state.savedItineraries.length})`],
            ['estimates', `Estimates (${state.budgetEstimates.length})`],
          ] as const
        ).map(([id, label]) => (
          <button
            key={id}
            type="button"
            onClick={() => setTab(id)}
            className={`rounded-xl py-2 transition ${
              tab === id ? 'bg-[var(--gold)] text-[var(--on-gold)]' : 'text-[var(--text-secondary)]'
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {tab === 'stories' && (
        <TraomCard className="p-4">
          {myStories.length === 0 ? (
            <p className="py-4 text-center text-xs text-[var(--text-secondary)]">
              You haven&apos;t posted a 24h travel story yet.
            </p>
          ) : (
            <div className="grid grid-cols-2 gap-2.5">
              {myStories.map((st) => (
                <div key={st.id} className="relative overflow-hidden rounded-2xl border border-[var(--border)]">
                  <img
                    src={getCoverImage(st.coverKey, st.photoBase64)}
                    alt={st.caption}
                    className="h-32 w-full object-cover"
                  />
                  <div className="p-2 text-[11px]">
                    <p className="truncate font-semibold text-[var(--text-primary)]">{st.location}</p>
                    <p className="truncate text-[10px] text-[var(--text-secondary)]">{st.caption}</p>
                  </div>
                  <button
                    type="button"
                    onClick={() => deleteStory(st.id)}
                    className="absolute top-2 right-2 flex h-7 w-7 items-center justify-center rounded-full bg-black/60 text-red-300"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              ))}
            </div>
          )}
        </TraomCard>
      )}

      {tab === 'saved' && (
        <TraomCard className="space-y-2 p-4">
          {state.savedItineraries.length === 0 ? (
            <p className="py-4 text-center text-xs text-[var(--text-secondary)]">
              Bookmark destinations from Explore to see them here.
            </p>
          ) : (
            state.savedItineraries.map((item) => (
              <div
                key={item.id}
                className="flex items-center justify-between gap-2 rounded-xl border border-[var(--border)] bg-[var(--surface)] p-2.5"
              >
                <div className="flex min-w-0 items-center gap-2.5">
                  <img
                    src={getCoverImage(item.coverKey, item.photoUrl)}
                    alt={item.placeName}
                    className="h-11 w-11 rounded-lg object-cover"
                  />
                  <div className="min-w-0">
                    <p className="truncate text-xs font-semibold text-[var(--text-primary)]">{item.placeName}</p>
                    <p className="text-[10px] text-[var(--text-secondary)]">
                      {item.region} • {item.budgetHint}
                    </p>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => removeSavedItinerary(item.id)}
                  className="text-[var(--text-secondary)] hover:text-[var(--error-text)]"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
            ))
          )}
        </TraomCard>
      )}

      {tab === 'estimates' && (
        <TraomCard className="space-y-2 p-4">
          {state.budgetEstimates.length === 0 ? (
            <p className="py-4 text-center text-xs text-[var(--text-secondary)]">No saved budget estimates yet.</p>
          ) : (
            state.budgetEstimates.map((est) => (
              <div
                key={est.id}
                className="flex items-center justify-between rounded-xl border border-[var(--border)] bg-[var(--surface)] p-3 text-xs"
              >
                <div>
                  <p className="font-semibold text-[var(--text-primary)]">{est.title}</p>
                  <p className="text-[10px] text-[var(--text-secondary)]">
                    {est.days}D • {est.travelersCount} travelers
                  </p>
                </div>
                <div className="flex items-center gap-2">
                  <span className="font-bold text-[var(--gold)]">
                    {formatCurrency(est.totalCost, est.currency)}
                  </span>
                  <button
                    type="button"
                    onClick={() => deleteBudgetEstimate(est.id)}
                    className="text-[var(--text-secondary)] hover:text-[var(--error-text)]"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>
            ))
          )}
        </TraomCard>
      )}

      {/* Preferences & Settings */}
      <TraomCard className="space-y-3 p-4">
        <h2 className="text-sm font-semibold text-[var(--text-primary)]">Preferences &amp; Controls</h2>

        <div className="flex items-center justify-between rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3.5 py-2.5">
          <div className="flex items-center gap-2.5 text-xs">
            {state.isDark ? (
              <Moon className="h-4 w-4 text-[var(--gold)]" />
            ) : (
              <Sun className="h-4 w-4 text-[var(--gold)]" />
            )}
            <div>
              <p className="font-semibold text-[var(--text-primary)]">
                {state.isDark ? 'Obsidian Dark Mode' : 'Warm Luxury Cream Mode'}
              </p>
              <p className="text-[10px] text-[var(--text-secondary)]">Switch between signature TRAOM palettes</p>
            </div>
          </div>
          <button
            type="button"
            onClick={() => setThemeDark(!state.isDark)}
            className="traom-gold-pill rounded-full px-3 py-1 text-[11px] font-semibold"
          >
            {state.isDark ? 'Light' : 'Dark'}
          </button>
        </div>

        <label className="flex cursor-pointer items-center justify-between rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3.5 py-2.5 text-xs">
          <div className="flex items-center gap-2.5">
            <UserCheck className="h-4 w-4 text-[var(--gold)]" />
            <div>
              <p className="font-semibold text-[var(--text-primary)]">Discoverable in Travel Circle</p>
              <p className="text-[10px] text-[var(--text-secondary)]">Allow travelers to find your TRAOM ID</p>
            </div>
          </div>
          <input
            type="checkbox"
            checked={currentProfile?.discoverable ?? true}
            onChange={(e) => updateProfile({ discoverable: e.target.checked })}
            className="h-4 w-4 accent-[#f2c14e]"
          />
        </label>

        {blockedUsers.length > 0 && (
          <div className="space-y-1.5 rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] p-3">
            <p className="text-[11px] font-semibold text-[var(--text-secondary)]">Blocked Travelers</p>
            {blockedUsers.map((b) => (
              <div key={b.uid} className="flex items-center justify-between text-xs">
                <span className="text-[var(--text-primary)]">{b.name}</span>
                <button
                  type="button"
                  onClick={() => unblockUser(b.uid)}
                  className="text-[11px] font-semibold text-[var(--gold)]"
                >
                  Unblock
                </button>
              </div>
            ))}
          </div>
        )}

        <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
          <button
            type="button"
            onClick={() => onNavigate({ name: 'feedback' })}
            className="traom-pill flex items-center justify-center gap-2 rounded-xl py-2.5 text-xs font-semibold text-[var(--text-primary)]"
          >
            <MessageSquareHeart className="h-4 w-4 text-[var(--gold)]" />
            Feedback &amp; Reviews
          </button>
          <button
            type="button"
            onClick={() => setLegalOpen(true)}
            className="traom-pill flex items-center justify-center gap-2 rounded-xl py-2.5 text-xs font-semibold text-[var(--text-primary)]"
          >
            <FileText className="h-4 w-4 text-[var(--gold)]" />
            Privacy &amp; Terms
          </button>
        </div>

        {adminRole !== 'NONE' && (
          <button
            type="button"
            onClick={() => onNavigate({ name: 'owner_command_center' })}
            className="flex w-full items-center justify-center gap-2 rounded-xl border border-[var(--liquid-spec-gold)] bg-[var(--gold-tint-bg)] py-2.5 text-xs font-semibold text-[var(--gold)] hover:brightness-110"
          >
            <Shield className="h-4 w-4" />
            Owner Command Center ({adminRole})
          </button>
        )}

        <div className="flex flex-wrap gap-2 border-t border-[var(--border)] pt-3">
          <button
            type="button"
            onClick={signOut}
            className="traom-pill inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl py-2 text-xs font-semibold text-[var(--text-primary)]"
          >
            <LogOut className="h-3.5 w-3.5" />
            Sign Out
          </button>
          <button
            type="button"
            onClick={() => setResetOpen(true)}
            className="traom-pill inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl py-2 text-xs font-semibold text-[var(--warning)]"
          >
            <RotateCcw className="h-3.5 w-3.5" />
            Reset Demo
          </button>
          <button
            type="button"
            onClick={() => setDeleteOpen(true)}
            className="inline-flex w-full items-center justify-center gap-1.5 rounded-xl border border-red-500/40 bg-[var(--red-tint-bg)] py-2 text-xs font-semibold text-[var(--error-text)]"
          >
            <Trash2 className="h-3.5 w-3.5" />
            Delete Account
          </button>
        </div>
      </TraomCard>

      {/* Edit Profile Modal */}
      <TraomModal open={editOpen} onClose={() => setEditOpen(false)} title="Edit Profile" maxWidth="max-w-md">
        <form onSubmit={handleSaveEdit} className="space-y-3">
          <input value={name} onChange={(e) => setName(e.target.value)} placeholder="Display Name" className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]" />
          <input value={status} onChange={(e) => setStatus(e.target.value)} placeholder="Bio / Travel Status" className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]" />
          <input value={featuredDestination} onChange={(e) => setFeaturedDestination(e.target.value)} placeholder="Featured Destination" className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]" />
          <div className="grid grid-cols-2 gap-2">
            <input value={phone} onChange={(e) => setPhone(e.target.value)} placeholder="Phone" className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]" />
            <input value={upiId} onChange={(e) => setUpiId(e.target.value)} placeholder="UPI ID (name@bank)" className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]" />
            <input value={age} onChange={(e) => setAge(e.target.value)} placeholder="Age" className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]" />
            <input value={gender} onChange={(e) => setGender(e.target.value)} placeholder="Gender" className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]" />
          </div>
          <input value={emergencyContact} onChange={(e) => setEmergencyContact(e.target.value)} placeholder="Emergency Contact" className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]" />
          <TraomPrimaryButton type="submit" className="w-full">
            Save Changes
          </TraomPrimaryButton>
        </form>
      </TraomModal>

      <LegalDocumentDialog open={legalOpen} onClose={() => setLegalOpen(false)} />

      <ConfirmDialog
        open={resetOpen}
        title="Reset Demo Data?"
        message="This restores the default sample trips, stories, chats, and expenses in your browser."
        confirmLabel="Reset"
        onConfirm={resetDemoData}
        onClose={() => setResetOpen(false)}
      />

      <TraomModal open={deleteOpen} onClose={() => setDeleteOpen(false)} title="Delete Account" maxWidth="max-w-sm">
        <p className="text-xs leading-relaxed text-[var(--text-secondary)]">
          Type <strong className="text-[var(--error-text)]">DELETE</strong> to permanently remove your local profile
          from this device.
        </p>
        <input
          value={deleteConfirmText}
          onChange={(e) => setDeleteConfirmText(e.target.value)}
          placeholder="Type DELETE"
          className="mt-3 w-full rounded-xl border border-red-500/40 bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]"
        />
        <button
          type="button"
          disabled={deleteConfirmText.trim().toUpperCase() !== 'DELETE'}
          onClick={() => {
            deleteCurrentAccount();
            setDeleteOpen(false);
            setDeleteConfirmText('');
          }}
          className="mt-3 w-full rounded-xl bg-red-600 py-2.5 text-xs font-semibold text-white disabled:opacity-40"
        >
          Confirm Delete Account
        </button>
      </TraomModal>
    </div>
  );
};
