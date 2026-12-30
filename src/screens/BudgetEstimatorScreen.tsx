import React, { useMemo, useState } from 'react';
import {
  BookmarkPlus,
  Minus,
  Plane,
  Plus,
  Printer,
  Trash2,
  TrendingUp,
} from 'lucide-react';
import { Cell, Pie, PieChart, ResponsiveContainer, Tooltip } from 'recharts';
import { TraomCard, TraomPrimaryButton, TraomTopBar } from '../components/TraomUI';
import { EXPLORE_DESTINATIONS, POPULAR_ORIGIN_CITIES } from '../data/destinations';
import { useTraomStore } from '../store/useTraomStore';
import { AppRoute, CurrencyCode } from '../types/traom';
import {
  BUS_COACHES,
  BusCoachType,
  computeSmartBudgetEstimate,
  FOOD_TIERS,
  IRCTC_CLASSES,
  IrctcTrainClass,
  SEASON_TIERS,
  STAY_TIERS,
  TransportPreference,
  TRAVEL_STYLE_TIERS,
  TravelStyleTier,
  TripSeasonTier,
} from '../utils/budgetEngine';
import { formatCurrency } from '../utils/formatters';

const CHART_COLORS = ['#f2c14e', '#d99b26', '#34d399', '#60a5fa'];

export const BudgetEstimatorScreen: React.FC<{
  initialDestination?: string;
  onBack: () => void;
  onNavigate: (route: AppRoute) => void;
}> = ({ initialDestination, onBack, onNavigate }) => {
  const { state, saveBudgetEstimate, deleteBudgetEstimate } = useTraomStore();

  const [origin, setOrigin] = useState('Delhi');
  const [destination, setDestination] = useState(initialDestination || 'Manali & Solang');
  const [days, setDays] = useState(4);
  const [travelers, setTravelers] = useState(4);
  const [currency, setCurrency] = useState<CurrencyCode>('INR');
  const [style, setStyle] = useState<TravelStyleTier>('BUDGET');
  const [transportMode, setTransportMode] = useState<TransportPreference>('BUS');
  const [irctcClass, setIrctcClass] = useState<IrctcTrainClass>('3A');
  const [busCoachType, setBusCoachType] = useState<BusCoachType>('VOLVO_SLEEPER');
  const [season, setSeason] = useState<TripSeasonTier>('NORMAL');
  const [stayTierIdx, setStayTierIdx] = useState<number>(1);
  const [foodTierIdx, setFoodTierIdx] = useState<number>(1);

  const breakdown = useMemo(
    () =>
      computeSmartBudgetEstimate({
        origin,
        destination,
        days,
        travelers,
        style,
        transportMode,
        currency,
        irctcClass,
        busCoachType,
        season,
        stayTierIdx,
        foodTierIdx,
      }),
    [origin, destination, days, travelers, style, transportMode, currency, irctcClass, busCoachType, season, stayTierIdx, foodTierIdx],
  );

  const nights = Math.max(1, days - 1);
  const pieData = [
    { name: 'Transport', value: Math.round(breakdown.transportTotal) },
    { name: 'Stay', value: Math.round(breakdown.stayPerNight * nights) },
    { name: 'Food', value: Math.round(breakdown.foodPerPersonDay * days * travelers) },
    { name: 'Activities', value: Math.round(breakdown.activitiesTotal) },
  ];

  const handleSave = () => {
    saveBudgetEstimate({
      title: `${destination.split('&')[0].trim()} (${origin} • ${days}D)`,
      destination,
      days,
      travelersCount: travelers,
      transportCost: breakdown.transportTotal,
      stayPerNight: breakdown.stayPerNight,
      foodPerDay: breakdown.foodPerPersonDay,
      activitiesCost: breakdown.activitiesTotal,
      bufferPercent: breakdown.bufferPercent,
      currency,
      totalCost: breakdown.totalCost,
      perPersonCost: breakdown.perPersonCost,
    });
  };

  return (
    <div className="pb-16">
      <TraomTopBar
        title="Smart Budget Estimator"
        subtitle="All-India route & tier calculator"
        onBack={onBack}
        right={
          <button
            type="button"
            onClick={() => window.print()}
            className="traom-icon-well flex h-9 w-9 items-center justify-center rounded-xl text-[var(--gold)]"
            aria-label="Print estimate"
          >
            <Printer className="h-4 w-4" />
          </button>
        }
      />

      <div className="mx-auto max-w-2xl space-y-4 px-4 pt-2">
        {/* Live Total Hero */}
        <TraomCard gold className="p-5">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div>
              <span className="traom-gold-pill inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[10px] font-bold uppercase tracking-wider">
                <TrendingUp className="h-3 w-3" />
                {breakdown.routeDistanceKm} km est. road route
              </span>
              <p className="font-display mt-2 text-3xl font-semibold text-[var(--text-primary)]">
                {formatCurrency(breakdown.totalCost, currency)}
              </p>
              <p className="mt-0.5 text-xs text-[var(--text-secondary)]">
                <span className="font-semibold text-[var(--gold)]">
                  {formatCurrency(breakdown.perPersonCost, currency)}
                </span>{' '}
                per person • {days} days / {travelers} travelers (+{breakdown.bufferPercent}% buffer)
              </p>
            </div>
            <div className="h-28 w-28 shrink-0">
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie data={pieData} dataKey="value" innerRadius={28} outerRadius={48} paddingAngle={3}>
                    {pieData.map((_, i) => (
                      <Cell key={i} fill={CHART_COLORS[i % CHART_COLORS.length]} />
                    ))}
                  </Pie>
                  <Tooltip
                    formatter={(v: number) => formatCurrency(v, currency)}
                    contentStyle={{ background: '#14120d', border: '1px solid #f2c14e', borderRadius: 10, fontSize: 11, color: '#f8f5ee' }}
                  />
                </PieChart>
              </ResponsiveContainer>
            </div>
          </div>

          <div className="mt-4 grid grid-cols-2 gap-2 border-t border-[var(--border)] pt-3 sm:grid-cols-4">
            {pieData.map((row, i) => (
              <div key={row.name} className="rounded-xl bg-[var(--surface-inset)] p-2">
                <div className="flex items-center gap-1.5 text-[10px] text-[var(--text-secondary)]">
                  <span className="h-2 w-2 rounded-full" style={{ background: CHART_COLORS[i] }} />
                  {row.name}
                </div>
                <p className="mt-0.5 text-xs font-bold text-[var(--text-primary)]">
                  {formatCurrency(row.value, currency)}
                </p>
              </div>
            ))}
          </div>

          <div className="no-print mt-4 flex flex-wrap gap-2">
            <TraomPrimaryButton onClick={handleSave} className="flex-1 text-xs">
              <BookmarkPlus className="h-4 w-4" />
              Save Estimate
            </TraomPrimaryButton>
            <button
              type="button"
              onClick={() =>
                onNavigate({
                  name: 'create_group',
                  destination,
                  budget: breakdown.totalCost,
                  currency,
                  days,
                })
              }
              className="traom-pill inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl px-4 py-2.5 text-xs font-semibold text-[var(--gold)]"
            >
              <Plane className="h-4 w-4" />
              Convert to Trip
            </button>
          </div>
        </TraomCard>

        {/* Route & Travelers */}
        <TraomCard className="space-y-3 p-4">
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-[11px] font-semibold text-[var(--text-secondary)]">Origin City</label>
              <input
                value={origin}
                onChange={(e) => setOrigin(e.target.value)}
                list="traom-origins"
                className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
              />
              <datalist id="traom-origins">
                {POPULAR_ORIGIN_CITIES.map((c) => (
                  <option key={c} value={c} />
                ))}
              </datalist>
            </div>
            <div>
              <label className="mb-1 block text-[11px] font-semibold text-[var(--text-secondary)]">Destination</label>
              <input
                value={destination}
                onChange={(e) => setDestination(e.target.value)}
                list="traom-destinations"
                className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
              />
              <datalist id="traom-destinations">
                {EXPLORE_DESTINATIONS.map((d) => (
                  <option key={d.id} value={d.name} />
                ))}
              </datalist>
            </div>
          </div>

          <div className="no-scrollbar flex gap-1.5 overflow-x-auto pb-0.5">
            {POPULAR_ORIGIN_CITIES.map((c) => (
              <button
                key={c}
                type="button"
                onClick={() => setOrigin(c)}
                className={`shrink-0 rounded-full px-2.5 py-1 text-[10px] font-semibold ${
                  origin === c
                    ? 'bg-[var(--gold)] text-[var(--on-gold)]'
                    : 'border border-[var(--border)] text-[var(--text-secondary)]'
                }`}
              >
                {c}
              </button>
            ))}
          </div>

          <div className="grid grid-cols-3 gap-2">
            <div className="rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] p-2.5">
              <p className="text-[10px] font-semibold text-[var(--text-secondary)]">Days</p>
              <div className="mt-1 flex items-center justify-between">
                <button type="button" onClick={() => setDays((d) => Math.max(1, d - 1))} className="text-[var(--gold)]">
                  <Minus className="h-3.5 w-3.5" />
                </button>
                <span className="text-sm font-bold text-[var(--text-primary)]">{days}</span>
                <button type="button" onClick={() => setDays((d) => Math.min(30, d + 1))} className="text-[var(--gold)]">
                  <Plus className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>
            <div className="rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] p-2.5">
              <p className="text-[10px] font-semibold text-[var(--text-secondary)]">Travelers</p>
              <div className="mt-1 flex items-center justify-between">
                <button type="button" onClick={() => setTravelers((t) => Math.max(1, t - 1))} className="text-[var(--gold)]">
                  <Minus className="h-3.5 w-3.5" />
                </button>
                <span className="text-sm font-bold text-[var(--text-primary)]">{travelers}</span>
                <button type="button" onClick={() => setTravelers((t) => Math.min(25, t + 1))} className="text-[var(--gold)]">
                  <Plus className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>
            <div className="rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] p-2.5">
              <p className="text-[10px] font-semibold text-[var(--text-secondary)]">Currency</p>
              <select
                value={currency}
                onChange={(e) => setCurrency(e.target.value as CurrencyCode)}
                className="mt-1 w-full bg-transparent text-xs font-bold text-[var(--text-primary)] outline-none"
              >
                <option value="INR">INR (₹)</option>
                <option value="USD">USD ($)</option>
                <option value="EUR">EUR (€)</option>
              </select>
            </div>
          </div>
        </TraomCard>

        {/* Style, Transport & Season */}
        <TraomCard className="space-y-4 p-4">
          <div>
            <p className="mb-2 text-xs font-semibold text-[var(--text-primary)]">Travel Style</p>
            <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
              {TRAVEL_STYLE_TIERS.map((tier) => (
                <button
                  key={tier.id}
                  type="button"
                  onClick={() => setStyle(tier.id)}
                  className={`rounded-xl border p-2.5 text-left transition ${
                    style === tier.id
                      ? 'border-[var(--gold)] bg-[var(--gold-tint-bg)]'
                      : 'border-[var(--border)] bg-[var(--surface-inset)]'
                  }`}
                >
                  <p className="text-xs font-semibold text-[var(--text-primary)]">{tier.label}</p>
                  <p className="text-[10px] text-[var(--text-secondary)]">{tier.subtitle}</p>
                </button>
              ))}
            </div>
          </div>

          <div>
            <p className="mb-2 text-xs font-semibold text-[var(--text-primary)]">Transport Mode</p>
            <div className="flex flex-wrap gap-1.5">
              {(['BIKE', 'CAR', 'BUS', 'TRAIN', 'FLIGHT'] as TransportPreference[]).map((mode) => (
                <button
                  key={mode}
                  type="button"
                  onClick={() => setTransportMode(mode)}
                  className={`rounded-full px-3.5 py-1.5 text-xs font-semibold ${
                    transportMode === mode
                      ? 'bg-[var(--gold)] text-[var(--on-gold)]'
                      : 'traom-pill text-[var(--text-secondary)]'
                  }`}
                >
                  {mode}
                </button>
              ))}
            </div>

            {transportMode === 'TRAIN' && (
              <div className="mt-2.5 flex flex-wrap gap-1.5">
                {IRCTC_CLASSES.map((cls) => (
                  <button
                    key={cls.id}
                    type="button"
                    onClick={() => setIrctcClass(cls.id)}
                    className={`rounded-lg px-2.5 py-1 text-[10px] font-semibold ${
                      irctcClass === cls.id
                        ? 'bg-[var(--gold-tint-bg)] text-[var(--gold)] border border-[var(--gold)]'
                        : 'border border-[var(--border)] text-[var(--text-secondary)]'
                    }`}
                  >
                    {cls.label}
                  </button>
                ))}
              </div>
            )}

            {transportMode === 'BUS' && (
              <div className="mt-2.5 flex flex-wrap gap-1.5">
                {BUS_COACHES.map((bc) => (
                  <button
                    key={bc.id}
                    type="button"
                    onClick={() => setBusCoachType(bc.id)}
                    className={`rounded-lg px-2.5 py-1 text-[10px] font-semibold ${
                      busCoachType === bc.id
                        ? 'bg-[var(--gold-tint-bg)] text-[var(--gold)] border border-[var(--gold)]'
                        : 'border border-[var(--border)] text-[var(--text-secondary)]'
                    }`}
                  >
                    {bc.label}
                  </button>
                ))}
              </div>
            )}
          </div>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
            <div>
              <p className="mb-1.5 text-[11px] font-semibold text-[var(--text-secondary)]">Season</p>
              <div className="flex flex-col gap-1">
                {SEASON_TIERS.map((s) => (
                  <button
                    key={s.id}
                    type="button"
                    onClick={() => setSeason(s.id)}
                    className={`flex items-center justify-between rounded-lg border px-2.5 py-1.5 text-[11px] font-medium ${
                      season === s.id
                        ? 'border-[var(--gold)] bg-[var(--gold-tint-bg)] text-[var(--gold)]'
                        : 'border-[var(--border)] text-[var(--text-secondary)]'
                    }`}
                  >
                    <span>{s.label}</span>
                    <span className="text-[10px]">{s.badge}</span>
                  </button>
                ))}
              </div>
            </div>
            <div>
              <p className="mb-1.5 text-[11px] font-semibold text-[var(--text-secondary)]">Stay Tier</p>
              <select
                value={stayTierIdx}
                onChange={(e) => setStayTierIdx(Number(e.target.value))}
                className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]"
              >
                {STAY_TIERS.map((st, idx) => (
                  <option key={st} value={idx}>
                    {st}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <p className="mb-1.5 text-[11px] font-semibold text-[var(--text-secondary)]">Food Tier</p>
              <select
                value={foodTierIdx}
                onChange={(e) => setFoodTierIdx(Number(e.target.value))}
                className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]"
              >
                {FOOD_TIERS.map((fd, idx) => (
                  <option key={fd} value={idx}>
                    {fd}
                  </option>
                ))}
              </select>
            </div>
          </div>
          <p className="text-[11px] text-[var(--text-secondary)]">{breakdown.summaryNote}</p>
        </TraomCard>

        {/* Saved Estimates */}
        <TraomCard className="space-y-2.5 p-4 no-print">
          <h2 className="text-sm font-semibold text-[var(--text-primary)]">
            Saved Estimates ({state.budgetEstimates.length})
          </h2>
          {state.budgetEstimates.length === 0 ? (
            <p className="py-4 text-center text-xs text-[var(--text-secondary)]">
              Save an estimate above to compare options later.
            </p>
          ) : (
            state.budgetEstimates.map((est) => (
              <div
                key={est.id}
                className="flex items-center justify-between gap-2 rounded-xl border border-[var(--border)] bg-[var(--surface)] px-3 py-2.5"
              >
                <div className="min-w-0">
                  <p className="truncate text-xs font-semibold text-[var(--text-primary)]">{est.title}</p>
                  <p className="text-[10px] text-[var(--text-secondary)]">
                    {est.days}D • {est.travelersCount} travelers • {formatCurrency(est.perPersonCost, est.currency)}/person
                  </p>
                </div>
                <div className="flex shrink-0 items-center gap-2">
                  <span className="text-xs font-bold text-[var(--gold)]">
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
      </div>
    </div>
  );
};
