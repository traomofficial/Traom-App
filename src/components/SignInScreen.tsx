import React, { useState } from 'react';
import { Compass, MapPin, MessageSquareHeart, ShieldCheck, Sparkles, Wallet } from 'lucide-react';
import { LegalDocumentDialog } from './LegalConsentGate';
import { AmbientBackdrop, TraomCard, TraomPrimaryButton } from './TraomUI';

export const SignInScreen: React.FC<{
  onSignIn: (name: string, email: string) => void;
  onCopyEmail?: () => void;
}> = ({ onSignIn, onCopyEmail }) => {
  const [showCustom, setShowCustom] = useState(false);
  const [name, setName] = useState('Arjun Verma');
  const [email, setEmail] = useState('arjun.verma@traom.in');
  const [legalOpen, setLegalOpen] = useState<'privacy' | 'terms' | null>(null);

  const handleCustomSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    onSignIn(name.trim() || 'TRAOM Explorer', email.trim() || 'arjun.verma@traom.in');
  };

  return (
    <div className="relative flex min-h-screen items-center justify-center overflow-hidden p-4 sm:p-6">
      <div
        className="pointer-events-none absolute inset-0 bg-cover bg-center opacity-20"
        style={{ backgroundImage: "url('/images/img_traom_hero.jpg')" }}
      />
      <div className="pointer-events-none absolute inset-0 bg-gradient-to-b from-[var(--bg)]/75 via-[var(--bg)]/90 to-[var(--bg)]" />
      <AmbientBackdrop />

      <div className="relative z-10 w-full max-w-md space-y-5">
        <div className="flex flex-col items-center text-center">
          <div className="traom-story-ring mb-4 rounded-3xl p-[2px] shadow-2xl">
            <div className="h-20 w-20 overflow-hidden rounded-[22px] bg-[var(--surface)]">
              <img src="/images/traom_brand_logo.jpg" alt="TRAOM" className="h-full w-full object-cover" />
            </div>
          </div>
          <h1 className="font-display text-4xl font-semibold tracking-wider text-[var(--text-primary)]">
            TRAOM
          </h1>
          <p className="mt-1 text-xs font-medium uppercase tracking-[0.26em] text-[var(--gold)]">
            Luxury Group Travel Companion
          </p>
        </div>

        <TraomCard gold className="space-y-4 p-5">
          <div className="grid grid-cols-1 gap-3">
            <div className="flex items-start gap-3">
              <div className="traom-icon-well flex h-9 w-9 shrink-0 items-center justify-center rounded-xl text-[var(--gold)]">
                <MessageSquareHeart className="h-4 w-4" />
              </div>
              <div>
                <p className="text-xs font-semibold text-[var(--text-primary)]">Group Trips &amp; Live Chat</p>
                <p className="text-[11px] text-[var(--text-secondary)]">
                  Coordinate plans, polls, packing lists, and travel stories in one place.
                </p>
              </div>
            </div>
            <div className="flex items-start gap-3">
              <div className="traom-icon-well flex h-9 w-9 shrink-0 items-center justify-center rounded-xl text-[var(--gold)]">
                <Wallet className="h-4 w-4" />
              </div>
              <div>
                <p className="text-xs font-semibold text-[var(--text-primary)]">Expenses &amp; Smart Estimator</p>
                <p className="text-[11px] text-[var(--text-secondary)]">
                  Split bills fairly with simplified transfers and All-India route budgeting.
                </p>
              </div>
            </div>
            <div className="flex items-start gap-3">
              <div className="traom-icon-well flex h-9 w-9 shrink-0 items-center justify-center rounded-xl text-[var(--gold)]">
                <MapPin className="h-4 w-4" />
              </div>
              <div>
                <p className="text-xs font-semibold text-[var(--text-primary)]">Live Crew Map &amp; Safety</p>
                <p className="text-[11px] text-[var(--text-secondary)]">
                  Opt-in live locations, safety pings, and curated India destinations.
                </p>
              </div>
            </div>
          </div>

          <div className="border-t border-[var(--border)] pt-4 space-y-2.5">
            <TraomPrimaryButton
              onClick={() => onSignIn('Arjun Verma', 'arjun.verma@traom.in')}
              className="w-full py-3"
            >
              <Sparkles className="h-4 w-4" />
              Continue as Arjun Verma (Demo)
            </TraomPrimaryButton>

            <button
              type="button"
              onClick={() => setShowCustom((v) => !v)}
              className="traom-pill flex w-full items-center justify-center gap-2 rounded-xl py-2.5 text-xs font-semibold text-[var(--text-primary)] hover:border-[var(--liquid-spec-gold)]"
            >
              <Compass className="h-3.5 w-3.5 text-[var(--gold)]" />
              {showCustom ? 'Hide Custom Profile' : 'Sign in with Custom Name / Email'}
            </button>

            {showCustom && (
              <form onSubmit={handleCustomSubmit} className="space-y-2.5 pt-2">
                <input
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="Your display name"
                  className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3.5 py-2.5 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
                />
                <input
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  type="email"
                  placeholder="you@example.com"
                  className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3.5 py-2.5 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
                />
                <button
                  type="submit"
                  className="w-full rounded-xl border border-[var(--liquid-spec-gold)] bg-[var(--gold-tint-bg)] py-2.5 text-xs font-semibold text-[var(--gold)] hover:brightness-110"
                >
                  Enter TRAOM
                </button>
              </form>
            )}
          </div>
        </TraomCard>

        <div className="flex flex-col items-center gap-1.5 text-center text-[11px] text-[var(--text-secondary)]">
          <div className="flex items-center gap-1">
            <ShieldCheck className="h-3.5 w-3.5 text-[var(--gold)]" />
            <span>Local-only browser session • No external auth required</span>
          </div>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => setLegalOpen('privacy')}
              className="hover:text-[var(--gold)] underline underline-offset-2"
            >
              Privacy Policy
            </button>
            <span>•</span>
            <button
              type="button"
              onClick={() => setLegalOpen('terms')}
              className="hover:text-[var(--gold)] underline underline-offset-2"
            >
              Terms of Use
            </button>
          </div>
        </div>
      </div>

      <LegalDocumentDialog
        open={legalOpen !== null}
        initialTab={legalOpen || 'privacy'}
        onClose={() => setLegalOpen(null)}
        onCopyEmail={onCopyEmail}
      />
    </div>
  );
};
