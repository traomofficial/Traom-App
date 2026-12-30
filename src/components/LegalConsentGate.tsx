import React, { useState } from 'react';
import { Check, Copy, FileText, ShieldCheck, Sparkles } from 'lucide-react';
import { LEGAL_POLICY_VERSION, TRAOM_SUPPORT_EMAIL } from '../types/traom';
import { AmbientBackdrop, TraomCard, TraomModal, TraomPrimaryButton } from './TraomUI';

export const LegalDocumentDialog: React.FC<{
  open: boolean;
  initialTab?: 'privacy' | 'terms';
  onClose: () => void;
  onCopyEmail?: () => void;
}> = ({ open, initialTab = 'privacy', onClose, onCopyEmail }) => {
  const [tab, setTab] = useState<'privacy' | 'terms'>(initialTab);
  const [copied, setCopied] = useState(false);

  const handleCopy = () => {
    try {
      navigator.clipboard?.writeText(TRAOM_SUPPORT_EMAIL);
    } catch {
      // ignore clipboard errors
    }
    setCopied(true);
    onCopyEmail?.();
    window.setTimeout(() => setCopied(false), 1800);
  };

  return (
    <TraomModal
      open={open}
      onClose={onClose}
      title="Legal & Safety Documents"
      subtitle={`Policy Version ${LEGAL_POLICY_VERSION} • TRAOM`}
      maxWidth="max-w-xl"
    >
      <div className="mb-4 flex gap-2 rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] p-1">
        <button
          type="button"
          onClick={() => setTab('privacy')}
          className={`flex flex-1 items-center justify-center gap-1.5 rounded-lg py-2 text-xs font-semibold transition ${
            tab === 'privacy'
              ? 'bg-[var(--gold)] text-[var(--on-gold)]'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          <ShieldCheck className="h-3.5 w-3.5" />
          Privacy Policy
        </button>
        <button
          type="button"
          onClick={() => setTab('terms')}
          className={`flex flex-1 items-center justify-center gap-1.5 rounded-lg py-2 text-xs font-semibold transition ${
            tab === 'terms'
              ? 'bg-[var(--gold)] text-[var(--on-gold)]'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          <FileText className="h-3.5 w-3.5" />
          Terms of Use
        </button>
      </div>

      {tab === 'privacy' ? (
        <div className="space-y-3 text-xs leading-relaxed text-[var(--text-secondary)]">
          <p className="text-[var(--text-primary)] font-semibold">1. Local Web Storage & Data</p>
          <p>
            In this web app, your profile, trips, chat messages, expenses, travel stories, and preferences are persisted
            locally inside your browser&apos;s storage so you can explore every TRAOM feature smoothly without external
            server credentials.
          </p>
          <p className="text-[var(--text-primary)] font-semibold">2. Location Sharing Control</p>
          <p>
            Live crew location sharing is strictly opt-in. Your browser geolocation is requested only when you tap
            &ldquo;Share My Location&rdquo; inside a trip&apos;s Live Map screen, and you can stop sharing at any time.
          </p>
          <p className="text-[var(--text-primary)] font-semibold">3. Ephemeral Content & Safety</p>
          <p>
            Travel stories and community lounge messages automatically expire after 24 hours. Abusive language triggers a
            temporary 2-minute posting cooldown to keep the community welcoming.
          </p>
          <p className="text-[var(--text-primary)] font-semibold">4. Account Deletion</p>
          <p>
            You can remove your account or reset all demo data at any time from Profile &amp; Settings.
          </p>
        </div>
      ) : (
        <div className="space-y-3 text-xs leading-relaxed text-[var(--text-secondary)]">
          <p className="text-[var(--text-primary)] font-semibold">1. Respectful Community Conduct</p>
          <p>
            Travelers agree not to share harassment, hate speech, spam, scam links, or explicit material inside Trip
            Chats, Direct Messages, Community Lounge, or Travel Stories.
          </p>
          <p className="text-[var(--text-primary)] font-semibold">2. Expense & Budget Estimates</p>
          <p>
            Smart budget estimates and split-bill settlements are planning aids based on curated route models and
            member-entered receipts. Always verify final fares with official rail, airline, or bus carriers.
          </p>
          <p className="text-[var(--text-primary)] font-semibold">3. Shared Wallet Preview</p>
          <p>
            The Shared Wallet pool gateway is currently shown as a coming-soon preview with a local demo ledger; no real
            money is collected or transferred inside this app.
          </p>
          <p className="text-[var(--text-primary)] font-semibold">4. Safety Reporting</p>
          <p>
            You may report any story or community message directly in-app or block travelers to hide their content
            immediately.
          </p>
        </div>
      )}

      <div className="mt-5 flex flex-wrap items-center justify-between gap-2 border-t border-[var(--border)] pt-3">
        <button
          type="button"
          onClick={handleCopy}
          className="traom-pill inline-flex items-center gap-1.5 rounded-xl px-3 py-1.5 text-[11px] font-semibold text-[var(--gold)]"
        >
          {copied ? <Check className="h-3.5 w-3.5" /> : <Copy className="h-3.5 w-3.5" />}
          {copied ? 'Copied' : TRAOM_SUPPORT_EMAIL}
        </button>
        <TraomPrimaryButton onClick={onClose} className="px-4 py-1.5 text-xs">
          Done
        </TraomPrimaryButton>
      </div>
    </TraomModal>
  );
};

export const LegalConsentGate: React.FC<{
  onAccept: () => void;
  onCopyEmail?: () => void;
}> = ({ onAccept, onCopyEmail }) => {
  const [checked, setChecked] = useState(true);
  const [docTab, setDocTab] = useState<'privacy' | 'terms' | null>(null);

  return (
    <div className="relative flex min-h-screen items-center justify-center p-4">
      <AmbientBackdrop />
      <TraomCard gold className="relative z-10 w-full max-w-md p-6 sm:p-7">
        <div className="mb-5 flex flex-col items-center text-center">
          <div className="mb-3 h-16 w-16 overflow-hidden rounded-2xl border border-[var(--liquid-spec-gold)] shadow-lg">
            <img src="/images/traom_brand_logo.jpg" alt="TRAOM" className="h-full w-full object-cover" />
          </div>
          <span className="traom-gold-pill inline-flex items-center gap-1 rounded-full px-3 py-1 text-[10px] font-semibold uppercase tracking-widest">
            <Sparkles className="h-3 w-3" />
            Policy {LEGAL_POLICY_VERSION}
          </span>
          <h1 className="font-display mt-3 text-2xl font-semibold text-[var(--text-primary)]">
            Welcome to TRAOM
          </h1>
          <p className="mt-1.5 text-xs leading-relaxed text-[var(--text-secondary)]">
            Your luxury group travel companion. Please review our privacy &amp; community safety guidelines before you
            begin.
          </p>
        </div>

        <div className="mb-4 space-y-2.5 rounded-2xl border border-[var(--border)] bg-[var(--surface-inset)] p-4 text-xs text-[var(--text-secondary)]">
          <div className="flex items-start gap-2.5">
            <ShieldCheck className="mt-0.5 h-4 w-4 shrink-0 text-[var(--gold)]" />
            <p>
              <span className="font-semibold text-[var(--text-primary)]">Opt-in Location &amp; Data:</span> Shared maps
              and uploads are controlled strictly by you and stored locally in this web demo.
            </p>
          </div>
          <div className="flex items-start gap-2.5">
            <FileText className="mt-0.5 h-4 w-4 shrink-0 text-[var(--gold)]" />
            <p>
              <span className="font-semibold text-[var(--text-primary)]">Safe Community:</span> Stories &amp; lounge
              posts auto-expire in 24h with active moderation cooldowns.
            </p>
          </div>
        </div>

        <div className="mb-4 flex items-center justify-center gap-3 text-xs">
          <button
            type="button"
            onClick={() => setDocTab('privacy')}
            className="font-semibold text-[var(--gold)] underline underline-offset-4 hover:brightness-110"
          >
            Read Privacy Policy
          </button>
          <span className="text-[var(--text-secondary)]">•</span>
          <button
            type="button"
            onClick={() => setDocTab('terms')}
            className="font-semibold text-[var(--gold)] underline underline-offset-4 hover:brightness-110"
          >
            Read Terms of Use
          </button>
        </div>

        <label className="mb-5 flex cursor-pointer items-center gap-2.5 rounded-xl border border-[var(--border)] bg-[var(--surface)] px-3.5 py-2.5 text-xs text-[var(--text-primary)]">
          <input
            type="checkbox"
            checked={checked}
            onChange={(e) => setChecked(e.target.checked)}
            className="h-4 w-4 accent-[#f2c14e]"
          />
          <span>I agree to the Privacy Policy and Terms of Use</span>
        </label>

        <TraomPrimaryButton onClick={onAccept} disabled={!checked} className="w-full py-3">
          Agree &amp; Continue
        </TraomPrimaryButton>
      </TraomCard>

      <LegalDocumentDialog
        open={docTab !== null}
        initialTab={docTab || 'privacy'}
        onClose={() => setDocTab(null)}
        onCopyEmail={onCopyEmail}
      />
    </div>
  );
};
