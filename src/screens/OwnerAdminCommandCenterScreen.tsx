import React, { useMemo, useState } from 'react';
import {
  Activity,
  BarChart3,
  Check,
  Database,
  ShieldAlert,
  ShieldCheck,
  Sliders,
  Trash2,
  UserPlus,
  Users,
} from 'lucide-react';
import {
  Area,
  AreaChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { TraomCard, TraomPrimaryButton, TraomTopBar } from '../components/TraomUI';
import { useTraomStore } from '../store/useTraomStore';
import { AdminTeamMember } from '../types/traom';
import { formatBytes, formatRelativeTime } from '../utils/formatters';

type AdminTab = 'dashboard' | 'features' | 'team' | 'analytics' | 'safety' | 'settings';

export const OwnerAdminCommandCenterScreen: React.FC<{
  onBack: () => void;
}> = ({ onBack }) => {
  const {
    state,
    adminRole,
    updateRuntimeControls,
    updateDataPolicy,
    updateReportStatus,
    runCleanupSweep,
    addTeamMember,
    removeTeamMember,
    publishAppRelease,
  } = useTraomStore();

  const [tab, setTab] = useState<AdminTab>('dashboard');
  const [teamEmail, setTeamEmail] = useState('');
  const [teamName, setTeamName] = useState('');
  const [teamRole, setTeamRole] = useState<AdminTeamMember['role']>('MODERATOR');

  const [bTitle, setBTitle] = useState(state.runtimeControls.broadcastTitle);
  const [bMsg, setBMsg] = useState(state.runtimeControls.broadcastMessage);
  const [bLevel, setBLevel] = useState(state.runtimeControls.broadcastLevel);

  const [policySummary, setPolicySummary] = useState(state.dataPolicy.policySummary);
  const [relVersion, setRelVersion] = useState(state.appReleaseConfig.latestVersionName);
  const [relNotes, setRelNotes] = useState(state.appReleaseConfig.whatsNew);

  const trafficSeries = useMemo(
    () => [
      { day: 'Mon', trips: 14, active: 38 },
      { day: 'Tue', trips: 18, active: 45 },
      { day: 'Wed', trips: 21, active: 52 },
      { day: 'Thu', trips: 19, active: 49 },
      { day: 'Fri', trips: 29, active: 74 },
      { day: 'Sat', trips: 36, active: 91 },
      { day: 'Sun', trips: 33, active: 84 },
    ],
    [],
  );

  const storageBytes = useMemo(() => {
    try {
      return new Blob([JSON.stringify(state)]).size;
    } catch {
      return 0;
    }
  }, [state]);

  const tabs: Array<{ id: AdminTab; label: string; icon: React.ReactNode }> = [
    { id: 'dashboard', label: 'Dashboard', icon: <Activity className="h-3.5 w-3.5" /> },
    { id: 'features', label: 'Features', icon: <Sliders className="h-3.5 w-3.5" /> },
    { id: 'team', label: 'Team', icon: <Users className="h-3.5 w-3.5" /> },
    { id: 'analytics', label: 'Analytics', icon: <BarChart3 className="h-3.5 w-3.5" /> },
    { id: 'safety', label: 'Safety', icon: <ShieldAlert className="h-3.5 w-3.5" /> },
    { id: 'settings', label: 'Policy & Ops', icon: <Database className="h-3.5 w-3.5" /> },
  ];

  const openReports = state.safetyReports.filter((r) => r.status === 'open').length;

  return (
    <div className="pb-16">
      <TraomTopBar
        title="Owner Command Center"
        subtitle={`Role: ${adminRole} • Platform Governance & Telemetry`}
        onBack={onBack}
      />

      <div className="mx-auto max-w-5xl space-y-4 px-4 pt-2">
        <div className="no-scrollbar flex gap-1.5 overflow-x-auto pb-1">
          {tabs.map((t) => (
            <button
              key={t.id}
              type="button"
              onClick={() => setTab(t.id)}
              className={`inline-flex shrink-0 items-center gap-1.5 rounded-full px-3.5 py-2 text-xs font-semibold transition ${
                tab === t.id
                  ? 'bg-[var(--gold)] text-[var(--on-gold)]'
                  : 'traom-pill text-[var(--text-secondary)]'
              }`}
            >
              {t.icon}
              {t.label}
              {t.id === 'safety' && openReports > 0 && (
                <span className="rounded-full bg-red-500 px-1.5 text-[9px] text-white">{openReports}</span>
              )}
            </button>
          ))}
        </div>

        {/* Dashboard */}
        {tab === 'dashboard' && (
          <div className="space-y-4">
            <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
              {[
                { label: 'Travelers', value: state.travelers.length, note: `${state.travelers.filter((t) => t.isOnline).length} online` },
                { label: 'Total Trips', value: state.trips.length, note: `${state.trips.filter((t) => t.status === 'active').length} active` },
                { label: 'Open Reports', value: openReports, note: `${state.safetyReports.length} logged` },
                { label: 'Local Footprint', value: formatBytes(storageBytes), note: 'Browser store' },
              ].map((kpi) => (
                <TraomCard key={kpi.label} gold className="p-4">
                  <p className="text-[10px] font-semibold uppercase tracking-widest text-[var(--text-secondary)]">
                    {kpi.label}
                  </p>
                  <p className="font-display mt-1 text-2xl font-semibold text-[var(--text-primary)]">{kpi.value}</p>
                  <p className="mt-0.5 text-[10px] text-[var(--gold)]">{kpi.note}</p>
                </TraomCard>
              ))}
            </div>

            <TraomCard className="p-4">
              <h2 className="mb-3 text-sm font-semibold text-[var(--text-primary)]">Weekly Activity Pulse</h2>
              <div className="h-56 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <AreaChart data={trafficSeries} margin={{ top: 4, right: 8, left: -18, bottom: 0 }}>
                    <defs>
                      <linearGradient id="traomGoldGrad" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="5%" stopColor="#f2c14e" stopOpacity={0.45} />
                        <stop offset="95%" stopColor="#f2c14e" stopOpacity={0.02} />
                      </linearGradient>
                    </defs>
                    <CartesianGrid strokeDasharray="3 3" stroke="rgba(242,193,78,0.12)" />
                    <XAxis dataKey="day" tick={{ fill: '#a29a88', fontSize: 11 }} axisLine={false} tickLine={false} />
                    <YAxis tick={{ fill: '#a29a88', fontSize: 10 }} axisLine={false} tickLine={false} />
                    <Tooltip
                      contentStyle={{ background: '#14120d', border: '1px solid #f2c14e', borderRadius: 12, fontSize: 12, color: '#f8f5ee' }}
                    />
                    <Area type="monotone" dataKey="active" stroke="#f2c14e" strokeWidth={2} fill="url(#traomGoldGrad)" />
                    <Area type="monotone" dataKey="trips" stroke="#34d399" strokeWidth={2} fill="transparent" />
                  </AreaChart>
                </ResponsiveContainer>
              </div>
            </TraomCard>
          </div>
        )}

        {/* Features ON/OFF */}
        {tab === 'features' && (
          <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
            <TraomCard className="space-y-2.5 p-4">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">Runtime Feature Controls</h2>
              {(
                [
                  ['storiesEnabled', 'Travel Stories (24h)'],
                  ['communityLoungeEnabled', 'Community Lounge'],
                  ['directChatEnabled', 'Direct Messages'],
                  ['newTripsEnabled', 'New Trip Creation'],
                  ['maintenanceMode', 'Maintenance Mode Lock'],
                ] as const
              ).map(([key, label]) => (
                <label
                  key={key}
                  className="flex cursor-pointer items-center justify-between rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3.5 py-2.5 text-xs"
                >
                  <span className="font-medium text-[var(--text-primary)]">{label}</span>
                  <input
                    type="checkbox"
                    checked={state.runtimeControls[key]}
                    onChange={(e) => updateRuntimeControls({ [key]: e.target.checked })}
                    className="h-4 w-4 accent-[#f2c14e]"
                  />
                </label>
              ))}
            </TraomCard>

            <TraomCard className="space-y-3 p-4">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">Global Broadcast Banner</h2>
              <label className="flex cursor-pointer items-center justify-between rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs">
                <span>Show Broadcast Banner</span>
                <input
                  type="checkbox"
                  checked={state.runtimeControls.broadcastEnabled}
                  onChange={(e) => updateRuntimeControls({ broadcastEnabled: e.target.checked })}
                  className="h-4 w-4 accent-[#f2c14e]"
                />
              </label>
              <select
                value={bLevel}
                onChange={(e) => setBLevel(e.target.value as typeof bLevel)}
                className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]"
              >
                <option value="info">Info</option>
                <option value="feature">Feature Highlight</option>
                <option value="warning">Warning Alert</option>
                <option value="promo">Announcement</option>
              </select>
              <input
                value={bTitle}
                onChange={(e) => setBTitle(e.target.value)}
                placeholder="Banner title"
                className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]"
              />
              <textarea
                value={bMsg}
                onChange={(e) => setBMsg(e.target.value)}
                rows={2}
                placeholder="Banner message..."
                className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]"
              />
              <TraomPrimaryButton
                onClick={() =>
                  updateRuntimeControls({
                    broadcastEnabled: true,
                    broadcastLevel: bLevel,
                    broadcastTitle: bTitle.trim(),
                    broadcastMessage: bMsg.trim(),
                  })
                }
                className="w-full text-xs"
              >
                Publish Broadcast
              </TraomPrimaryButton>
            </TraomCard>
          </div>
        )}

        {/* Team & Roles */}
        {tab === 'team' && (
          <div className="space-y-4">
            <TraomCard className="space-y-3 p-4">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">Grant Team Access</h2>
              <div className="grid grid-cols-1 gap-2 sm:grid-cols-4">
                <input
                  value={teamName}
                  onChange={(e) => setTeamName(e.target.value)}
                  placeholder="Display name"
                  className="rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]"
                />
                <input
                  value={teamEmail}
                  onChange={(e) => setTeamEmail(e.target.value)}
                  placeholder="email@traom.in"
                  className="rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]"
                />
                <select
                  value={teamRole}
                  onChange={(e) => setTeamRole(e.target.value as AdminTeamMember['role'])}
                  className="rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]"
                >
                  <option value="ANALYST">Analyst</option>
                  <option value="MODERATOR">Moderator</option>
                  <option value="CO_ADMIN">Co-Admin</option>
                </select>
                <TraomPrimaryButton
                  onClick={() => {
                    if (!teamEmail.trim()) return;
                    addTeamMember(teamEmail.trim(), teamName.trim() || 'TRAOM Staff', teamRole);
                    setTeamEmail('');
                    setTeamName('');
                  }}
                  className="text-xs"
                >
                  <UserPlus className="h-3.5 w-3.5" />
                  Add
                </TraomPrimaryButton>
              </div>
            </TraomCard>

            <TraomCard className="space-y-2 p-4">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                Active Team ({state.teamMembers.length})
              </h2>
              {state.teamMembers.map((m) => (
                <div
                  key={m.id}
                  className="flex items-center justify-between rounded-xl border border-[var(--border)] bg-[var(--surface)] px-3 py-2.5 text-xs"
                >
                  <div>
                    <p className="font-semibold text-[var(--text-primary)]">
                      {m.displayName}{' '}
                      <span className="traom-gold-pill ml-1 rounded-full px-2 py-0.5 text-[9px]">{m.role}</span>
                    </p>
                    <p className="text-[10px] text-[var(--text-secondary)]">{m.email}</p>
                  </div>
                  <button
                    type="button"
                    onClick={() => removeTeamMember(m.id)}
                    className="text-[var(--error-text)] hover:opacity-80"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              ))}
            </TraomCard>
          </div>
        )}

        {/* Analytics */}
        {tab === 'analytics' && (
          <TraomCard className="space-y-3 p-4">
            <h2 className="text-sm font-semibold text-[var(--text-primary)]">Collection Footprint & Funnel</h2>
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
              {[
                ['Trips', state.trips.length],
                ['Trip Messages', state.tripMessages.length],
                ['Expenses', state.expenses.length],
                ['Travel Stories', state.stories.length],
                ['Community Posts', state.communityPosts.length],
                ['DM Messages', state.directMessages.length],
                ['Saved Itineraries', state.savedItineraries.length],
                ['Budget Estimates', state.budgetEstimates.length],
                ['Feedback Entries', state.feedbackList.length],
              ].map(([label, val]) => (
                <div key={String(label)} className="rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] p-3">
                  <p className="text-[10px] text-[var(--text-secondary)]">{label}</p>
                  <p className="mt-0.5 text-lg font-bold text-[var(--gold)]">{val}</p>
                </div>
              ))}
            </div>
          </TraomCard>
        )}

        {/* Safety & Users */}
        {tab === 'safety' && (
          <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
            <TraomCard className="space-y-2.5 p-4">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                Safety Reports ({state.safetyReports.length})
              </h2>
              {state.safetyReports.length === 0 ? (
                <div className="flex items-center gap-2 rounded-xl bg-[var(--green-tint-bg)] p-3 text-xs text-[var(--green-accent)]">
                  <ShieldCheck className="h-4 w-4" />
                  No open safety reports right now.
                </div>
              ) : (
                state.safetyReports.map((rep) => (
                  <div key={rep.id} className="space-y-1.5 rounded-xl border border-[var(--border)] bg-[var(--surface)] p-3 text-xs">
                    <div className="flex items-center justify-between">
                      <span className="font-semibold text-[var(--text-primary)]">{rep.reason}</span>
                      <span className="traom-gold-pill rounded-full px-2 py-0.5 text-[9px] uppercase">
                        {rep.status}
                      </span>
                    </div>
                    <p className="text-[11px] text-[var(--text-secondary)]">
                      Target: {rep.targetAuthorName} — &ldquo;{rep.targetPreview}&rdquo;
                    </p>
                    <div className="flex gap-2 pt-1">
                      <button
                        type="button"
                        onClick={() => updateReportStatus(rep.id, 'resolved')}
                        className="inline-flex items-center gap-1 rounded-lg bg-[var(--gold)] px-2.5 py-1 text-[10px] font-semibold text-[var(--on-gold)]"
                      >
                        <Check className="h-3 w-3" />
                        Resolve
                      </button>
                      <button
                        type="button"
                        onClick={() => updateReportStatus(rep.id, 'reviewed')}
                        className="traom-pill rounded-lg px-2.5 py-1 text-[10px] font-semibold text-[var(--text-secondary)]"
                      >
                        Mark Reviewed
                      </button>
                    </div>
                  </div>
                ))
              )}
            </TraomCard>

            <TraomCard className="space-y-2 p-4">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                Traveler Directory ({state.travelers.length})
              </h2>
              {state.travelers.map((t) => (
                <div
                  key={t.uid}
                  className="flex items-center justify-between rounded-xl border border-[var(--border)] bg-[var(--surface)] px-3 py-2 text-xs"
                >
                  <div>
                    <p className="font-semibold text-[var(--text-primary)]">{t.name}</p>
                    <p className="text-[10px] text-[var(--text-secondary)]">
                      {t.traomId} • {t.featuredDestination || 'Explorer'}
                    </p>
                  </div>
                  <span className={t.isOnline ? 'text-[10px] font-semibold text-[var(--green-accent)]' : 'text-[10px] text-[var(--text-secondary)]'}>
                    {t.isOnline ? 'Online' : formatRelativeTime(t.lastActiveAt)}
                  </span>
                </div>
              ))}
            </TraomCard>
          </div>
        )}

        {/* Policy, Cleanup, Release & Audit Log */}
        {tab === 'settings' && (
          <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
            <TraomCard className="space-y-3 p-4">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">Data Store Policy</h2>
              <textarea
                value={policySummary}
                onChange={(e) => setPolicySummary(e.target.value)}
                rows={3}
                className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]"
              />
              <div className="flex gap-2">
                <TraomPrimaryButton
                  onClick={() => updateDataPolicy({ policySummary: policySummary.trim() })}
                  className="flex-1 text-xs"
                >
                  Save Policy
                </TraomPrimaryButton>
                <button
                  type="button"
                  onClick={() => runCleanupSweep()}
                  className="traom-pill rounded-xl px-4 py-2 text-xs font-semibold text-[var(--gold)]"
                >
                  Run Cleanup Sweep
                </button>
              </div>
            </TraomCard>

            <TraomCard className="space-y-3 p-4">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">App Release Config</h2>
              <input
                value={relVersion}
                onChange={(e) => setRelVersion(e.target.value)}
                placeholder="Version (e.g. 1.0.7)"
                className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]"
              />
              <textarea
                value={relNotes}
                onChange={(e) => setRelNotes(e.target.value)}
                rows={3}
                className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]"
              />
              <TraomPrimaryButton
                onClick={() => publishAppRelease({ latestVersionName: relVersion.trim(), whatsNew: relNotes.trim() })}
                className="w-full text-xs"
              >
                Publish Release Config
              </TraomPrimaryButton>
            </TraomCard>

            <TraomCard className="space-y-2 p-4 lg:col-span-2">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                Audit Log ({state.auditLogs.length})
              </h2>
              <div className="max-h-56 space-y-1.5 overflow-y-auto pr-1">
                {state.auditLogs.map((log) => (
                  <div
                    key={log.id}
                    className="flex items-start justify-between gap-2 rounded-xl border border-[var(--border)] bg-[var(--surface)] px-3 py-2 text-xs"
                  >
                    <div>
                      <p className="font-semibold text-[var(--text-primary)]">{log.title}</p>
                      <p className="text-[10px] text-[var(--text-secondary)]">
                        {log.details} • by {log.actorAlias}
                      </p>
                    </div>
                    <span className="shrink-0 text-[9px] text-[var(--text-secondary)]">
                      {formatRelativeTime(log.createdAt)}
                    </span>
                  </div>
                ))}
              </div>
            </TraomCard>
          </div>
        )}
      </div>
    </div>
  );
};
