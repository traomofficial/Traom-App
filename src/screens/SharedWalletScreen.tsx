import React, { useMemo, useState } from 'react';
import {
  ArrowRight,
  CheckCircle2,
  Image as ImageIcon,
  Plus,
  Printer,
  Receipt,
  Search,
  Sparkles,
  Trash2,
  Wallet,
} from 'lucide-react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { TraomCard, TraomModal, TraomPrimaryButton, TraomTopBar } from '../components/TraomUI';
import { useTraomStore } from '../store/useTraomStore';
import {
  EXPENSE_CATEGORIES,
  ExpenseCategory,
  SHARED_WALLET_COMING_SOON,
  SuggestedTransfer,
} from '../types/traom';
import {
  computeSimplifiedTransfers,
  computeTripSettlements,
  formatCurrency,
  formatRelativeTime,
  readFileAsDataUrl,
} from '../utils/formatters';

export const SharedWalletScreen: React.FC<{
  tripId: string;
  initialExpensesMode?: boolean;
  onBack: () => void;
}> = ({ tripId, initialExpensesMode = true, onBack }) => {
  const { state, addExpense, deleteExpense, addWalletTransaction, showToast } = useTraomStore();
  const trip = state.trips.find((t) => t.id === tripId);

  const [mode, setMode] = useState<'expenses' | 'wallet'>(initialExpensesMode ? 'expenses' : 'wallet');
  const [search, setSearch] = useState('');
  const [catFilter, setCatFilter] = useState<string>('All');
  const [addOpen, setAddOpen] = useState(false);
  const [topUpOpen, setTopUpOpen] = useState(false);
  const [receiptPreview, setReceiptPreview] = useState<string | null>(null);

  // Add Expense form
  const [title, setTitle] = useState('');
  const [category, setCategory] = useState<ExpenseCategory>('Food');
  const [amount, setAmount] = useState('');
  const [paidByUid, setPaidByUid] = useState(state.currentUserId || trip?.memberUids[0] || 'uid_arjun');
  const [splitAmong, setSplitAmong] = useState<string[]>(trip?.memberUids || []);
  const [receiptBase64, setReceiptBase64] = useState('');

  // Top-up form
  const [topUpAmt, setTopUpAmt] = useState('2000');
  const [topUpNote, setTopUpNote] = useState('Crew pool deposit');

  const tripExpenses = useMemo(() => state.expenses.filter((e) => e.tripId === tripId), [state.expenses, tripId]);
  const tripTxs = useMemo(
    () => state.walletTransactions.filter((w) => w.tripId === tripId),
    [state.walletTransactions, tripId],
  );

  const memberUpiMap = useMemo(() => {
    const m: Record<string, string> = {};
    Object.values(state.profiles).forEach((p) => {
      if (p.upiId) m[p.uid] = p.upiId;
    });
    return m;
  }, [state.profiles]);

  const settlements = useMemo(() => {
    if (!trip) return [];
    return computeTripSettlements(
      trip,
      tripExpenses,
      tripTxs,
      state.travelers,
      state.currentUserId || 'uid_arjun',
      memberUpiMap,
    );
  }, [trip, tripExpenses, tripTxs, state.travelers, state.currentUserId, memberUpiMap]);

  const simplifiedTransfers = useMemo(() => computeSimplifiedTransfers(settlements), [settlements]);

  if (!trip) {
    return (
      <div className="p-6 text-center">
        <p className="text-sm text-[var(--text-secondary)]">Trip not found.</p>
        <TraomPrimaryButton onClick={onBack} className="mt-3">
          Back
        </TraomPrimaryButton>
      </div>
    );
  }

  const totalSpent = tripExpenses.reduce((sum, e) => sum + e.amount, 0);
  const mySettlement = settlements.find((s) => s.uid === (state.currentUserId || 'uid_arjun'));
  const poolBalance = tripTxs.reduce((acc, tx) => {
    if (tx.txType === 'TOP_UP') return acc + tx.amount;
    if (tx.txType === 'WALLET_PAY') return acc - tx.amount;
    return acc;
  }, 0);

  const filteredExpenses = tripExpenses
    .filter((e) => catFilter === 'All' || e.category === catFilter)
    .filter((e) => !search.trim() || e.title.toLowerCase().includes(search.toLowerCase()) || e.paidByName.toLowerCase().includes(search.toLowerCase()));

  const paidChartData = trip.memberUids.map((uid) => {
    const traveler = state.travelers.find((t) => t.uid === uid);
    const paid = tripExpenses
      .filter((e) => e.paidByUid === uid)
      .reduce((sum, e) => sum + e.amount, 0);
    return {
      name: uid === state.currentUserId ? 'You' : (traveler?.name || 'Member').split(' ')[0],
      paid: Math.round(paid),
    };
  });

  const handleAddExpense = (e: React.FormEvent) => {
    e.preventDefault();
    const numeric = Number(amount);
    if (!title.trim() || !numeric || numeric <= 0) {
      showToast('Enter a valid expense title and amount');
      return;
    }
    const payer = state.travelers.find((t) => t.uid === paidByUid);
    addExpense({
      tripId: trip.id,
      title: title.trim(),
      category,
      amount: numeric,
      currency: trip.currency,
      paidByUid,
      paidByName: payer?.name || 'Traveler',
      splitAmongUids: splitAmong.length > 0 ? splitAmong : trip.memberUids,
      receiptBase64,
    });
    setTitle('');
    setAmount('');
    setReceiptBase64('');
    setAddOpen(false);
  };

  const handleRecordSettlement = (tr: SuggestedTransfer) => {
    addWalletTransaction({
      tripId: trip.id,
      txType: 'SETTLEMENT',
      paymentChannel: 'UPI_GATEWAY',
      title: `Split settlement: ${tr.fromName} → ${tr.toName}`,
      category: 'Settlement',
      amount: Math.round(tr.amount),
      currency: trip.currency,
      actorUid: tr.fromUid,
      actorName: tr.fromName === 'You' ? state.profiles[tr.fromUid]?.name || 'You' : tr.fromName,
      payeeName: tr.toName,
      payeeUpiId: tr.toUpiId,
      counterpartyUid: tr.toUid,
    });
    showToast(`Recorded ${formatCurrency(tr.amount, trip.currency)} settlement`);
  };

  const handleTopUp = (e: React.FormEvent) => {
    e.preventDefault();
    const amt = Number(topUpAmt);
    if (!amt || amt <= 0) return;
    const uid = state.currentUserId || 'uid_arjun';
    addWalletTransaction({
      tripId: trip.id,
      txType: 'TOP_UP',
      paymentChannel: 'SHARED_POOL',
      title: topUpNote.trim() || 'Pool deposit',
      category: 'Pool',
      amount: amt,
      currency: trip.currency,
      actorUid: uid,
      actorName: state.profiles[uid]?.name || 'You',
      payeeName: 'Crew Pool',
      payeeUpiId: '',
      counterpartyUid: '',
    });
    setTopUpOpen(false);
  };

  const handleReceiptUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const url = await readFileAsDataUrl(file, 900, 0.78);
      setReceiptBase64(url);
    } catch {
      showToast('Could not read receipt');
    }
  };

  return (
    <div className="pb-16">
      <TraomTopBar
        title={mode === 'expenses' ? 'Trip Expenses' : 'Shared Wallet'}
        subtitle={trip.name}
        onBack={onBack}
        right={
          <button
            type="button"
            onClick={() => window.print()}
            className="traom-icon-well flex h-9 w-9 items-center justify-center rounded-xl text-[var(--gold)]"
            aria-label="Print summary"
          >
            <Printer className="h-4 w-4" />
          </button>
        }
      />

      <div className="mx-auto max-w-2xl space-y-4 px-4 pt-2">
        {/* Mode switcher */}
        <div className="no-print grid grid-cols-2 gap-1 rounded-2xl border border-[var(--border)] bg-[var(--surface-inset)] p-1 text-xs font-semibold">
          <button
            type="button"
            onClick={() => setMode('expenses')}
            className={`inline-flex items-center justify-center gap-1.5 rounded-xl py-2 transition ${
              mode === 'expenses'
                ? 'bg-[var(--gold)] text-[var(--on-gold)]'
                : 'text-[var(--text-secondary)]'
            }`}
          >
            <Receipt className="h-3.5 w-3.5" />
            Expenses
          </button>
          <button
            type="button"
            onClick={() => setMode('wallet')}
            className={`inline-flex items-center justify-center gap-1.5 rounded-xl py-2 transition ${
              mode === 'wallet'
                ? 'bg-[var(--gold)] text-[var(--on-gold)]'
                : 'text-[var(--text-secondary)]'
            }`}
          >
            <Wallet className="h-3.5 w-3.5" />
            Shared Wallet
            {SHARED_WALLET_COMING_SOON && (
              <span className="rounded bg-black/25 px-1 text-[8px] font-bold">SOON</span>
            )}
          </button>
        </div>

        {/* Hero Summary */}
        <TraomCard gold className="p-5">
          <div className="grid grid-cols-2 gap-4">
            <div>
              <p className="text-[10px] font-semibold uppercase tracking-widest text-[var(--text-secondary)]">
                {mode === 'expenses' ? 'Total Crew Spend' : 'Demo Pool Balance'}
              </p>
              <p className="font-display mt-1 text-3xl font-semibold text-[var(--text-primary)]">
                {formatCurrency(mode === 'expenses' ? totalSpent : poolBalance, trip.currency)}
              </p>
              <p className="mt-1 text-[11px] text-[var(--text-secondary)]">
                {tripExpenses.length} bills across {trip.memberUids.length} members
              </p>
            </div>
            <div className="flex flex-col items-end justify-between text-right">
              <div>
                <p className="text-[10px] font-semibold uppercase tracking-widest text-[var(--text-secondary)]">
                  Your Net Balance
                </p>
                <p
                  className={`mt-1 text-xl font-bold ${
                    (mySettlement?.netBalance || 0) >= 0 ? 'text-[var(--green-accent)]' : 'text-[var(--error-text)]'
                  }`}
                >
                  {(mySettlement?.netBalance || 0) >= 0 ? '+' : ''}
                  {formatCurrency(mySettlement?.netBalance || 0, trip.currency)}
                </p>
              </div>
              <TraomPrimaryButton
                onClick={() => (mode === 'expenses' ? setAddOpen(true) : setTopUpOpen(true))}
                className="no-print px-3.5 py-2 text-xs"
              >
                <Plus className="h-3.5 w-3.5" />
                {mode === 'expenses' ? 'Add Expense' : 'Log Deposit'}
              </TraomPrimaryButton>
            </div>
          </div>
        </TraomCard>

        {mode === 'expenses' ? (
          <>
            {/* Crew Payment Breakdown Chart */}
            <TraomCard className="p-4">
              <h2 className="mb-3 text-sm font-semibold text-[var(--text-primary)]">Who Paid What</h2>
              <div className="h-44 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={paidChartData} margin={{ top: 4, right: 6, left: -12, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="rgba(242,193,78,0.12)" />
                    <XAxis dataKey="name" tick={{ fill: '#a29a88', fontSize: 11 }} axisLine={false} tickLine={false} />
                    <YAxis tick={{ fill: '#a29a88', fontSize: 10 }} axisLine={false} tickLine={false} />
                    <Tooltip
                      contentStyle={{
                        background: '#14120d',
                        border: '1px solid #f2c14e',
                        borderRadius: 12,
                        fontSize: 12,
                        color: '#f8f5ee',
                      }}
                    />
                    <Bar dataKey="paid" fill="#f2c14e" radius={[8, 8, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </TraomCard>

            {/* Member Net Balances & Simplified Transfers */}
            <TraomCard className="space-y-3 p-4">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">Smart Settlement Plan</h2>
              <div className="grid grid-cols-2 gap-2">
                {settlements.map((s) => (
                  <div
                    key={s.uid}
                    className="flex items-center justify-between rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs"
                  >
                    <span className="truncate font-medium text-[var(--text-primary)]">{s.name}</span>
                    <span
                      className={`font-bold ${
                        s.netBalance >= 0 ? 'text-[var(--green-accent)]' : 'text-[var(--error-text)]'
                      }`}
                    >
                      {s.netBalance >= 0 ? '+' : ''}
                      {formatCurrency(s.netBalance, trip.currency)}
                    </span>
                  </div>
                ))}
              </div>

              {simplifiedTransfers.length === 0 ? (
                <div className="flex items-center gap-2 rounded-xl bg-[var(--green-tint-bg)] px-3 py-2.5 text-xs font-semibold text-[var(--green-accent)]">
                  <CheckCircle2 className="h-4 w-4" />
                  All crew balances are settled up!
                </div>
              ) : (
                <div className="space-y-2 pt-1">
                  <p className="text-[11px] font-semibold uppercase tracking-wider text-[var(--text-secondary)]">
                    Suggested Transfers ({simplifiedTransfers.length})
                  </p>
                  {simplifiedTransfers.map((tr, i) => (
                    <div
                      key={i}
                      className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-[var(--liquid-spec-muted)] bg-[var(--surface)] px-3 py-2.5"
                    >
                      <div className="flex items-center gap-2 text-xs">
                        <span className="font-semibold text-[var(--text-primary)]">{tr.fromName}</span>
                        <ArrowRight className="h-3.5 w-3.5 text-[var(--gold)]" />
                        <span className="font-semibold text-[var(--text-primary)]">{tr.toName}</span>
                        <span className="font-bold text-[var(--gold)]">
                          {formatCurrency(tr.amount, trip.currency)}
                        </span>
                      </div>
                      <button
                        type="button"
                        onClick={() => handleRecordSettlement(tr)}
                        className="no-print traom-gold-pill rounded-lg px-2.5 py-1 text-[10px] font-semibold hover:brightness-110"
                      >
                        Record Settlement
                      </button>
                    </div>
                  ))}
                </div>
              )}
            </TraomCard>

            {/* Search & Category Filter */}
            <div className="no-print space-y-2">
              <div className="flex items-center gap-2 rounded-xl border border-[var(--border)] bg-[var(--surface)] px-3 py-2">
                <Search className="h-4 w-4 text-[var(--text-secondary)]" />
                <input
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  placeholder="Search bills or payer..."
                  className="w-full bg-transparent text-xs text-[var(--text-primary)] outline-none"
                />
              </div>
              <div className="no-scrollbar flex gap-1.5 overflow-x-auto pb-1">
                {['All', ...EXPENSE_CATEGORIES].map((cat) => (
                  <button
                    key={cat}
                    type="button"
                    onClick={() => setCatFilter(cat)}
                    className={`shrink-0 rounded-full px-3 py-1 text-[11px] font-semibold ${
                      catFilter === cat
                        ? 'bg-[var(--gold)] text-[var(--on-gold)]'
                        : 'traom-pill text-[var(--text-secondary)]'
                    }`}
                  >
                    {cat}
                  </button>
                ))}
              </div>
            </div>

            {/* Expense List */}
            <div className="space-y-2">
              {filteredExpenses.map((exp) => (
                <TraomCard key={exp.id} className="flex items-center justify-between gap-3 p-3.5">
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <span className="traom-gold-pill rounded-md px-1.5 py-0.5 text-[9px] font-bold uppercase">
                        {exp.category}
                      </span>
                      <p className="truncate text-sm font-semibold text-[var(--text-primary)]">{exp.title}</p>
                    </div>
                    <p className="mt-1 text-[11px] text-[var(--text-secondary)]">
                      Paid by <span className="text-[var(--text-primary)]">{exp.paidByName}</span> • Split{' '}
                      {exp.splitAmongUids.length} ways • {formatRelativeTime(exp.createdAt)}
                    </p>
                  </div>
                  <div className="flex shrink-0 items-center gap-2">
                    <div className="text-right">
                      <p className="text-sm font-bold text-[var(--gold)]">
                        {formatCurrency(exp.amount, exp.currency)}
                      </p>
                      {exp.receiptBase64 && (
                        <button
                          type="button"
                          onClick={() => setReceiptPreview(exp.receiptBase64)}
                          className="text-[10px] font-semibold text-[var(--gold-text)] underline"
                        >
                          Receipt
                        </button>
                      )}
                    </div>
                    <button
                      type="button"
                      onClick={() => deleteExpense(exp.id)}
                      className="no-print text-[var(--text-secondary)] hover:text-[var(--error-text)]"
                      aria-label="Delete expense"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </TraomCard>
              ))}
            </div>
          </>
        ) : (
          <div className="space-y-3">
            {SHARED_WALLET_COMING_SOON && (
              <TraomCard gold className="flex items-start gap-3 p-4">
                <Sparkles className="mt-0.5 h-5 w-5 shrink-0 text-[var(--gold)]" />
                <div>
                  <p className="text-sm font-semibold text-[var(--text-primary)]">
                    Shared Wallet UPI Gateway — Coming Soon
                  </p>
                  <p className="mt-0.5 text-xs leading-relaxed text-[var(--text-secondary)]">
                    Real-money pool transfers are coming in a future update. Below is your local demo pool ledger so you
                    can preview deposits and recorded settlements.
                  </p>
                </div>
              </TraomCard>
            )}

            <TraomCard className="space-y-2.5 p-4">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">Pool &amp; Settlement Ledger</h2>
              {tripTxs.length === 0 ? (
                <p className="py-6 text-center text-xs text-[var(--text-secondary)]">No ledger entries yet.</p>
              ) : (
                tripTxs.map((tx) => (
                  <div
                    key={tx.id}
                    className="flex items-center justify-between gap-2 rounded-xl border border-[var(--border)] bg-[var(--surface)] px-3 py-2.5 text-xs"
                  >
                    <div className="min-w-0">
                      <p className="truncate font-semibold text-[var(--text-primary)]">{tx.title}</p>
                      <p className="text-[10px] text-[var(--text-secondary)]">
                        {tx.actorName} • {tx.referenceCode} • {formatRelativeTime(tx.createdAt)}
                      </p>
                    </div>
                    <span className="shrink-0 font-bold text-[var(--gold)]">
                      {formatCurrency(tx.amount, tx.currency)}
                    </span>
                  </div>
                ))
              )}
            </TraomCard>
          </div>
        )}
      </div>

      {/* Add Expense Modal */}
      <TraomModal open={addOpen} onClose={() => setAddOpen(false)} title="Add Trip Expense" maxWidth="max-w-md">
        <form onSubmit={handleAddExpense} className="space-y-3">
          <input
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="Title (e.g. Riverfront Dinner)"
            className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3.5 py-2.5 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
          />
          <div className="grid grid-cols-2 gap-2.5">
            <input
              type="number"
              min={1}
              value={amount}
              onChange={(e) => setAmount(e.target.value)}
              placeholder={`Amount (${trip.currency})`}
              className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2.5 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
            />
            <select
              value={category}
              onChange={(e) => setCategory(e.target.value as ExpenseCategory)}
              className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2.5 text-xs text-[var(--text-primary)]"
            >
              {EXPENSE_CATEGORIES.map((c) => (
                <option key={c} value={c}>
                  {c}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="mb-1 block text-[11px] font-semibold text-[var(--text-secondary)]">Paid By</label>
            <select
              value={paidByUid}
              onChange={(e) => setPaidByUid(e.target.value)}
              className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)]"
            >
              {trip.memberUids.map((uid) => {
                const t = state.travelers.find((m) => m.uid === uid);
                return (
                  <option key={uid} value={uid}>
                    {uid === state.currentUserId ? 'You' : t?.name || uid}
                  </option>
                );
              })}
            </select>
          </div>

          <div>
            <label className="mb-1.5 block text-[11px] font-semibold text-[var(--text-secondary)]">
              Split Among ({splitAmong.length} selected)
            </label>
            <div className="flex flex-wrap gap-1.5">
              {trip.memberUids.map((uid) => {
                const t = state.travelers.find((m) => m.uid === uid);
                const active = splitAmong.includes(uid);
                return (
                  <button
                    key={uid}
                    type="button"
                    onClick={() =>
                      setSplitAmong((prev) => (prev.includes(uid) ? prev.filter((x) => x !== uid) : [...prev, uid]))
                    }
                    className={`rounded-full px-3 py-1 text-[11px] font-semibold ${
                      active
                        ? 'bg-[var(--gold)] text-[var(--on-gold)]'
                        : 'border border-[var(--border)] text-[var(--text-secondary)]'
                    }`}
                  >
                    {uid === state.currentUserId ? 'You' : (t?.name || 'Member').split(' ')[0]}
                  </button>
                );
              })}
            </div>
          </div>

          <label className="flex cursor-pointer items-center justify-center gap-2 rounded-xl border border-dashed border-[var(--border)] py-2.5 text-xs font-semibold text-[var(--gold)]">
            <ImageIcon className="h-4 w-4" />
            {receiptBase64 ? 'Receipt Attached (Replace)' : 'Attach Receipt Photo'}
            <input type="file" accept="image/*" className="hidden" onChange={handleReceiptUpload} />
          </label>

          <TraomPrimaryButton type="submit" className="w-full">
            Save Expense
          </TraomPrimaryButton>
        </form>
      </TraomModal>

      {/* Top-up Modal */}
      <TraomModal open={topUpOpen} onClose={() => setTopUpOpen(false)} title="Log Demo Pool Deposit" maxWidth="max-w-sm">
        <form onSubmit={handleTopUp} className="space-y-3">
          <input
            type="number"
            min={1}
            value={topUpAmt}
            onChange={(e) => setTopUpAmt(e.target.value)}
            className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3.5 py-2.5 text-sm font-bold text-[var(--gold)] outline-none"
          />
          <input
            value={topUpNote}
            onChange={(e) => setTopUpNote(e.target.value)}
            placeholder="Note"
            className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3.5 py-2.5 text-xs text-[var(--text-primary)] outline-none"
          />
          <TraomPrimaryButton type="submit" className="w-full">
            Record Demo Deposit
          </TraomPrimaryButton>
        </form>
      </TraomModal>

      <TraomModal open={!!receiptPreview} onClose={() => setReceiptPreview(null)} title="Expense Receipt">
        {receiptPreview && <img src={receiptPreview} alt="Receipt" className="w-full rounded-2xl object-contain" />}
      </TraomModal>
    </div>
  );
};
