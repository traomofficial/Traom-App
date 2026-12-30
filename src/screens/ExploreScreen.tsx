import React, { useMemo, useState } from 'react';
import {
  Bookmark,
  BookmarkCheck,
  Calculator,
  Calendar,
  MapPin,
  Plane,
  Search,
  Sparkles,
} from 'lucide-react';
import { TraomCard, TraomModal, TraomPrimaryButton, TraomTopBar } from '../components/TraomUI';
import { EXPLORE_CATEGORIES, EXPLORE_DESTINATIONS, ExploreDestination } from '../data/destinations';
import { useTraomStore } from '../store/useTraomStore';
import { AppRoute } from '../types/traom';
import { getDestinationQuickTiers, STAY_TIERS, FOOD_TIERS } from '../utils/budgetEngine';
import { formatCurrency, getCoverImage } from '../utils/formatters';

export const ExploreScreen: React.FC<{
  onBack: () => void;
  onNavigate: (route: AppRoute) => void;
}> = ({ onBack, onNavigate }) => {
  const { state, saveItinerary, removeSavedItinerary } = useTraomStore();
  const [query, setQuery] = useState('');
  const [category, setCategory] = useState<string>('All');
  const [selected, setSelected] = useState<ExploreDestination | null>(null);
  const [stayIdx, setStayIdx] = useState(1);
  const [foodIdx, setFoodIdx] = useState(1);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return EXPLORE_DESTINATIONS.filter((d) => category === 'All' || d.category === category).filter(
      (d) =>
        !q ||
        d.name.toLowerCase().includes(q) ||
        d.region.toLowerCase().includes(q) ||
        d.highlight.toLowerCase().includes(q),
    );
  }, [query, category]);

  const savedMatch = (dest: ExploreDestination) =>
    state.savedItineraries.find((s) => s.placeName.toLowerCase() === dest.name.toLowerCase());

  const handleToggleSave = (dest: ExploreDestination) => {
    const existing = savedMatch(dest);
    if (existing) {
      removeSavedItinerary(existing.id);
    } else {
      saveItinerary({
        placeName: dest.name,
        region: dest.region,
        bestSeason: dest.bestSeason,
        budgetHint: dest.budgetHint,
        highlight: dest.highlight,
        coverKey: dest.coverKey,
        photoUrl: '',
        itinerarySteps: dest.itinerary,
      });
    }
  };

  const quickTiers = selected ? getDestinationQuickTiers(selected.name) : null;

  return (
    <div className="pb-16">
      <TraomTopBar
        title="Explore India"
        subtitle={`${EXPLORE_DESTINATIONS.length} curated circuits & itineraries`}
        onBack={onBack}
      />

      <div className="mx-auto max-w-2xl space-y-4 px-4 pt-2">
        <div className="flex items-center gap-2 rounded-xl border border-[var(--border)] bg-[var(--surface)] px-3 py-2.5">
          <Search className="h-4 w-4 text-[var(--gold)]" />
          <input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search destinations, states, or highlights..."
            className="w-full bg-transparent text-xs text-[var(--text-primary)] outline-none"
          />
        </div>

        <div className="no-scrollbar flex gap-1.5 overflow-x-auto pb-1">
          {EXPLORE_CATEGORIES.map((cat) => (
            <button
              key={cat}
              type="button"
              onClick={() => setCategory(cat)}
              className={`shrink-0 rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
                category === cat
                  ? 'bg-[var(--gold)] text-[var(--on-gold)]'
                  : 'traom-pill text-[var(--text-secondary)]'
              }`}
            >
              {cat}
            </button>
          ))}
        </div>

        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
          {filtered.map((dest) => {
            const isSaved = !!savedMatch(dest);
            return (
              <TraomCard key={dest.id} className="flex flex-col overflow-hidden">
                <button
                  type="button"
                  onClick={() => setSelected(dest)}
                  className="relative h-36 w-full text-left"
                >
                  <img
                    src={getCoverImage(dest.coverKey)}
                    alt={dest.name}
                    className="h-full w-full object-cover"
                  />
                  <div className="absolute inset-0 bg-gradient-to-t from-black/85 via-black/25 to-transparent" />
                  <span className="absolute top-2.5 left-2.5 rounded-full bg-black/55 px-2.5 py-0.5 text-[10px] font-semibold text-[#ffe58f] backdrop-blur">
                    {dest.category}
                  </span>
                  <div className="absolute right-3 bottom-2.5 left-3 text-white">
                    <h3 className="font-display text-lg font-semibold leading-tight">{dest.name}</h3>
                    <p className="flex items-center gap-1 text-[10px] text-white/80">
                      <MapPin className="h-2.5 w-2.5 text-[#f2c14e]" />
                      {dest.region}
                    </p>
                  </div>
                </button>
                <div className="flex flex-1 flex-col justify-between gap-2 p-3">
                  <p className="line-clamp-2 text-[11px] leading-relaxed text-[var(--text-secondary)]">
                    {dest.highlight}
                  </p>
                  <div className="flex items-center justify-between pt-1">
                    <div className="flex items-center gap-2 text-[10px]">
                      <span className="font-bold text-[var(--gold)]">{dest.budgetHint}</span>
                      <span className="text-[var(--text-secondary)]">• {dest.bestSeason}</span>
                    </div>
                    <button
                      type="button"
                      onClick={() => handleToggleSave(dest)}
                      className="traom-icon-well flex h-7 w-7 items-center justify-center rounded-lg text-[var(--gold)]"
                      aria-label="Save itinerary"
                    >
                      {isSaved ? <BookmarkCheck className="h-3.5 w-3.5" /> : <Bookmark className="h-3.5 w-3.5" />}
                    </button>
                  </div>
                </div>
              </TraomCard>
            );
          })}
        </div>
      </div>

      {/* Destination Detail Modal */}
      <TraomModal
        open={!!selected}
        onClose={() => setSelected(null)}
        title={selected?.name}
        subtitle={selected ? `${selected.region} • Best: ${selected.bestSeason} • ${selected.budgetHint}` : ''}
        maxWidth="max-w-lg"
      >
        {selected && quickTiers && (
          <div className="space-y-4">
            <div className="relative h-40 overflow-hidden rounded-2xl">
              <img
                src={getCoverImage(selected.coverKey)}
                alt={selected.name}
                className="h-full w-full object-cover"
              />
              <div className="absolute inset-0 bg-gradient-to-t from-black/70 to-transparent" />
              <span className="absolute bottom-2.5 left-3 inline-flex items-center gap-1 rounded-full bg-black/60 px-2.5 py-1 text-[10px] font-semibold text-[#ffe58f] backdrop-blur">
                <Calendar className="h-3 w-3" />
                {selected.bestSeason}
              </span>
            </div>

            <p className="text-xs leading-relaxed text-[var(--text-secondary)]">{selected.highlight}</p>

            {/* Quick Budget Picker */}
            <div className="space-y-2 rounded-2xl border border-[var(--border)] bg-[var(--surface-inset)] p-3">
              <div className="flex items-center gap-1.5 text-xs font-semibold text-[var(--gold)]">
                <Sparkles className="h-3.5 w-3.5" />
                Quick 3-Day Estimate (Per Person)
              </div>
              <div className="grid grid-cols-2 gap-2">
                <select
                  value={stayIdx}
                  onChange={(e) => setStayIdx(Number(e.target.value))}
                  className="rounded-lg border border-[var(--border)] bg-[var(--surface)] px-2 py-1.5 text-[11px] text-[var(--text-primary)]"
                >
                  {STAY_TIERS.map((s, i) => (
                    <option key={s} value={i}>
                      {s} (~{formatCurrency(quickTiers.stay[i], 'INR')}/n)
                    </option>
                  ))}
                </select>
                <select
                  value={foodIdx}
                  onChange={(e) => setFoodIdx(Number(e.target.value))}
                  className="rounded-lg border border-[var(--border)] bg-[var(--surface)] px-2 py-1.5 text-[11px] text-[var(--text-primary)]"
                >
                  {FOOD_TIERS.map((f, i) => (
                    <option key={f} value={i}>
                      {f} (~{formatCurrency(quickTiers.food[i], 'INR')}/d)
                    </option>
                  ))}
                </select>
              </div>
              <p className="text-xs text-[var(--text-primary)]">
                Stay + Food estimate:{' '}
                <strong className="text-[var(--gold)]">
                  {formatCurrency(quickTiers.stay[stayIdx] * 2 + quickTiers.food[foodIdx] * 3, 'INR')}
                </strong>{' '}
                (excl. transit)
              </p>
            </div>

            {/* Itinerary Steps */}
            <div className="space-y-2">
              <h4 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-secondary)]">
                Suggested Itinerary
              </h4>
              {selected.itinerary.map((step, i) => (
                <div
                  key={i}
                  className="rounded-xl border border-[var(--border)] bg-[var(--surface)] px-3 py-2 text-xs text-[var(--text-primary)]"
                >
                  {step}
                </div>
              ))}
            </div>

            {/* Nearby */}
            {selected.nearbyPlaces.length > 0 && (
              <div className="space-y-1.5">
                <h4 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-secondary)]">
                  Nearby Gems
                </h4>
                <div className="grid grid-cols-1 gap-1.5 sm:grid-cols-2">
                  {selected.nearbyPlaces.map((np, i) => (
                    <div key={i} className="rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] p-2.5 text-[11px]">
                      <div className="flex items-center justify-between gap-2">
                        <span className="font-semibold text-[var(--text-primary)]">{np.name}</span>
                        <span className="text-[10px] text-[var(--gold)]">{np.distance}</span>
                      </div>
                      <p className="mt-0.5 text-[10px] text-[var(--text-secondary)]">{np.description}</p>
                    </div>
                  ))}
                </div>
              </div>
            )}

            <div className="grid grid-cols-2 gap-2 pt-1">
              <TraomPrimaryButton
                onClick={() => {
                  const destName = selected.name;
                  setSelected(null);
                  onNavigate({ name: 'create_group', destination: destName });
                }}
                className="w-full text-xs"
              >
                <Plane className="h-3.5 w-3.5" />
                Plan Crew Trip
              </TraomPrimaryButton>
              <button
                type="button"
                onClick={() => {
                  const destName = selected.name;
                  setSelected(null);
                  onNavigate({ name: 'budget_estimator', destination: destName });
                }}
                className="traom-pill inline-flex w-full items-center justify-center gap-1.5 rounded-xl py-2.5 text-xs font-semibold text-[var(--gold)]"
              >
                <Calculator className="h-3.5 w-3.5" />
                Full Estimate
              </button>
            </div>
          </div>
        )}
      </TraomModal>
    </div>
  );
};
