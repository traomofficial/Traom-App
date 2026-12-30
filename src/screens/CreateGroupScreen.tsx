import React, { useMemo, useState } from 'react';
import { Image as ImageIcon, MapPin, ShieldCheck, Users } from 'lucide-react';
import { TraomAvatarBadge, TraomCard, TraomPrimaryButton, TraomTopBar } from '../components/TraomUI';
import { EXPLORE_DESTINATIONS } from '../data/destinations';
import { useTraomStore } from '../store/useTraomStore';
import { CoverKey, CurrencyCode, TripType } from '../types/traom';
import {
  formatShortDate,
  getCoverImage,
  readFileAsDataUrl,
  validateNewTripDates,
} from '../utils/formatters';

export const CreateGroupScreen: React.FC<{
  prefill?: { destination?: string; budget?: number; currency?: CurrencyCode; days?: number; vibe?: string };
  onBack: () => void;
  onCreated: (tripId: string) => void;
}> = ({ prefill, onBack, onCreated }) => {
  const { state, createTrip, showToast } = useTraomStore();

  const todayIso = new Date().toISOString().slice(0, 10);
  const endDefault = new Date(Date.now() + (prefill?.days ? Math.max(1, prefill.days - 1) : 3) * 86400000)
    .toISOString()
    .slice(0, 10);

  const [name, setName] = useState(prefill?.destination ? `${prefill.destination.split(' ')[0]} Crew Trip` : '');
  const [destination, setDestination] = useState(prefill?.destination || '');
  const [startDate, setStartDate] = useState(todayIso);
  const [endDate, setEndDate] = useState(endDefault);
  const [tripType, setTripType] = useState<TripType>('mountains');
  const [currency, setCurrency] = useState<CurrencyCode>(prefill?.currency || 'INR');
  const [coverKey, setCoverKey] = useState<CoverKey>('mountains');
  const [photoBase64, setPhotoBase64] = useState('');
  const [estimatedBudget, setEstimatedBudget] = useState(prefill?.budget ? String(Math.round(prefill.budget)) : '25000');
  const [shareLiveLocation, setShareLiveLocation] = useState(true);
  const [invitedUids, setInvitedUids] = useState<string[]>([]);
  const [error, setError] = useState('');

  const destSuggestions = useMemo(() => {
    const q = destination.trim().toLowerCase();
    if (!q || q.length < 2) return [];
    return EXPLORE_DESTINATIONS.filter(
      (d) => d.name.toLowerCase().includes(q) || d.region.toLowerCase().includes(q),
    ).slice(0, 5);
  }, [destination]);

  const invitableTravelers = useMemo(
    () => state.travelers.filter((t) => t.uid !== state.currentUserId),
    [state.travelers, state.currentUserId],
  );

  const toggleInvite = (uid: string) => {
    setInvitedUids((prev) => (prev.includes(uid) ? prev.filter((x) => x !== uid) : [...prev, uid]));
  };

  const handlePhotoUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const url = await readFileAsDataUrl(file, 960, 0.8);
      setPhotoBase64(url);
    } catch {
      showToast('Could not read image');
    }
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) {
      setError('Please enter a trip name.');
      return;
    }
    if (!destination.trim()) {
      setError('Please enter a destination.');
      return;
    }
    const dateError = validateNewTripDates(startDate, endDate);
    if (dateError) {
      setError(dateError);
      return;
    }
    setError('');
    const created = createTrip({
      name: name.trim(),
      destination: destination.trim(),
      startDate: formatShortDate(startDate),
      endDate: formatShortDate(endDate),
      tripType,
      currency,
      coverKey,
      photoBase64,
      estimatedBudget: Number(estimatedBudget) || 0,
      shareLiveLocation,
      invitedUids,
    });
    onCreated(created.id);
  };

  return (
    <div className="pb-14">
      <TraomTopBar title="Create Trip Group" subtitle="Invite your crew & lock your dates" onBack={onBack} />

      <form onSubmit={handleSubmit} className="mx-auto max-w-2xl space-y-4 px-4 pt-2">
        {/* Cover preview & selector */}
        <TraomCard className="overflow-hidden">
          <div className="relative h-44">
            <img
              src={getCoverImage(coverKey, photoBase64)}
              alt="Trip cover"
              className="h-full w-full object-cover"
            />
            <div className="absolute inset-0 bg-gradient-to-t from-black/75 via-transparent to-black/25" />
            <div className="absolute bottom-3 left-3 flex gap-1.5">
              {(['mountains', 'coast', 'hero'] as CoverKey[]).map((key) => (
                <button
                  key={key}
                  type="button"
                  onClick={() => {
                    setCoverKey(key);
                    setPhotoBase64('');
                  }}
                  className={`rounded-full px-3 py-1 text-[10px] font-semibold capitalize backdrop-blur ${
                    !photoBase64 && coverKey === key
                      ? 'bg-[var(--gold)] text-[var(--on-gold)]'
                      : 'bg-black/50 text-white'
                  }`}
                >
                  {key}
                </button>
              ))}
            </div>
            <label className="traom-pill absolute right-3 bottom-3 inline-flex cursor-pointer items-center gap-1.5 rounded-full px-3 py-1.5 text-[11px] font-semibold text-white">
              <ImageIcon className="h-3.5 w-3.5 text-[var(--gold)]" />
              Upload Cover
              <input type="file" accept="image/*" className="hidden" onChange={handlePhotoUpload} />
            </label>
          </div>
        </TraomCard>

        <TraomCard className="space-y-3.5 p-4">
          <div>
            <label className="mb-1 block text-[11px] font-semibold text-[var(--text-secondary)]">Trip Name</label>
            <input
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="e.g. Spiti Valley Roadtrip"
              className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3.5 py-2.5 text-sm text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
            />
          </div>

          <div className="relative">
            <label className="mb-1 block text-[11px] font-semibold text-[var(--text-secondary)]">Destination</label>
            <div className="flex items-center gap-2 rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3.5 py-2.5 focus-within:border-[var(--gold)]">
              <MapPin className="h-4 w-4 text-[var(--gold)]" />
              <input
                value={destination}
                onChange={(e) => setDestination(e.target.value)}
                placeholder="Search India destinations..."
                className="w-full bg-transparent text-sm text-[var(--text-primary)] outline-none"
              />
            </div>
            {destSuggestions.length > 0 && destination !== destSuggestions[0].name && (
              <div className="mt-1 rounded-xl border border-[var(--border)] bg-[var(--surface-elevated)] p-1">
                {destSuggestions.map((d) => (
                  <button
                    key={d.id}
                    type="button"
                    onClick={() => {
                      setDestination(d.name);
                      setCoverKey(d.coverKey);
                      setTripType(
                        d.category === 'Coast'
                          ? 'coast'
                          : d.category === 'Mountains'
                            ? 'mountains'
                            : d.category === 'Adventure'
                              ? 'adventure'
                              : 'city',
                      );
                    }}
                    className="flex w-full items-center justify-between rounded-lg px-3 py-2 text-left text-xs hover:bg-[var(--gold-soft)]"
                  >
                    <span className="font-semibold text-[var(--text-primary)]">{d.name}</span>
                    <span className="text-[10px] text-[var(--text-secondary)]">{d.region}</span>
                  </button>
                ))}
              </div>
            )}
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-[11px] font-semibold text-[var(--text-secondary)]">Start Date</label>
              <input
                type="date"
                value={startDate}
                onChange={(e) => setStartDate(e.target.value)}
                className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
              />
            </div>
            <div>
              <label className="mb-1 block text-[11px] font-semibold text-[var(--text-secondary)]">End Date</label>
              <input
                type="date"
                value={endDate}
                onChange={(e) => setEndDate(e.target.value)}
                className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
              />
            </div>
          </div>

          <div className="grid grid-cols-3 gap-2">
            <div>
              <label className="mb-1 block text-[11px] font-semibold text-[var(--text-secondary)]">Vibe</label>
              <select
                value={tripType}
                onChange={(e) => setTripType(e.target.value as TripType)}
                className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-2.5 py-2 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
              >
                <option value="mountains">Mountains</option>
                <option value="coast">Coast</option>
                <option value="adventure">Adventure</option>
                <option value="city">City &amp; Heritage</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-[11px] font-semibold text-[var(--text-secondary)]">Currency</label>
              <select
                value={currency}
                onChange={(e) => setCurrency(e.target.value as CurrencyCode)}
                className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-2.5 py-2 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
              >
                <option value="INR">INR (₹)</option>
                <option value="USD">USD ($)</option>
                <option value="EUR">EUR (€)</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-[11px] font-semibold text-[var(--text-secondary)]">Budget Target</label>
              <input
                type="number"
                min={0}
                value={estimatedBudget}
                onChange={(e) => setEstimatedBudget(e.target.value)}
                className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-2.5 py-2 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
              />
            </div>
          </div>

          <label className="flex cursor-pointer items-center justify-between gap-3 rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3.5 py-2.5">
            <div className="flex items-center gap-2.5">
              <ShieldCheck className="h-4 w-4 text-[var(--gold)]" />
              <div>
                <p className="text-xs font-semibold text-[var(--text-primary)]">Enable Live Crew Location</p>
                <p className="text-[10px] text-[var(--text-secondary)]">Opt-in map pins for members during the trip</p>
              </div>
            </div>
            <input
              type="checkbox"
              checked={shareLiveLocation}
              onChange={(e) => setShareLiveLocation(e.target.checked)}
              className="h-4 w-4 accent-[#f2c14e]"
            />
          </label>
        </TraomCard>

        {/* Invite Travel Circle */}
        <TraomCard className="space-y-3 p-4">
          <div className="flex items-center justify-between">
            <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-[var(--text-primary)]">
              <Users className="h-4 w-4 text-[var(--gold)]" />
              Invite Travel Circle ({invitedUids.length} selected)
            </span>
          </div>
          <div className="flex flex-wrap gap-2">
            {invitableTravelers.map((t) => {
              const selected = invitedUids.includes(t.uid);
              return (
                <button
                  key={t.uid}
                  type="button"
                  onClick={() => toggleInvite(t.uid)}
                  className={`flex items-center gap-2 rounded-full border px-2.5 py-1.5 text-xs font-medium transition ${
                    selected
                      ? 'border-[var(--gold)] bg-[var(--gold-tint-bg)] text-[var(--gold)]'
                      : 'border-[var(--border)] text-[var(--text-secondary)]'
                  }`}
                >
                  <TraomAvatarBadge name={t.name} initials={t.avatarInitials} size="xs" />
                  <span>{t.name.split(' ')[0]}</span>
                </button>
              );
            })}
          </div>
        </TraomCard>

        {error && (
          <div className="rounded-xl border border-red-500/40 bg-[var(--red-tint-bg)] px-3.5 py-2 text-xs text-[var(--error-text)]">
            {error}
          </div>
        )}

        <TraomPrimaryButton type="submit" className="w-full py-3">
          Create Trip &amp; Generate Invite Code
        </TraomPrimaryButton>
      </form>
    </div>
  );
};
