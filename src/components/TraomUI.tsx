import React from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  Compass,
  Home,
  Megaphone,
  MessageCircle,
  Sparkles,
  User,
  Users,
  Wrench,
  X,
} from 'lucide-react';
import { AdminRuntimeControls, BottomNavTab } from '../types/traom';
import { getInitials } from '../utils/formatters';

export const AmbientBackdrop: React.FC = () => (
  <div className="pointer-events-none fixed inset-0 overflow-hidden z-0 no-print" aria-hidden="true">
    <div
      className="traom-orb absolute -top-24 -left-20 h-72 w-72 rounded-full blur-[90px]"
      style={{ background: 'var(--orb-gold)' }}
    />
    <div
      className="traom-orb-slow absolute top-[38%] -right-24 h-80 w-80 rounded-full blur-[110px]"
      style={{ background: 'var(--orb-amber)' }}
    />
    <div
      className="traom-orb absolute -bottom-24 left-[22%] h-72 w-72 rounded-full blur-[100px]"
      style={{ background: 'var(--orb-champagne)' }}
    />
  </div>
);

export const TraomCard: React.FC<{
  children: React.ReactNode;
  className?: string;
  gold?: boolean;
  onClick?: () => void;
}> = ({ children, className = '', gold = false, onClick }) => {
  const base = gold ? 'traom-glass-gold' : 'traom-glass';
  if (onClick) {
    return (
      <button
        type="button"
        onClick={onClick}
        className={`${base} rounded-2xl text-left transition-transform duration-150 active:scale-[0.985] hover:border-[var(--liquid-spec-bright)] ${className}`}
      >
        {children}
      </button>
    );
  }
  return <div className={`${base} rounded-2xl ${className}`}>{children}</div>;
};

export const TraomTopBar: React.FC<{
  title: string;
  subtitle?: string;
  onBack?: () => void;
  right?: React.ReactNode;
}> = ({ title, subtitle, onBack, right }) => (
  <header className="sticky top-0 z-30 no-print px-4 pt-3 pb-2">
    <div className="traom-glass mx-auto flex max-w-2xl items-center justify-between gap-3 rounded-2xl px-3 py-2.5">
      <div className="flex min-w-0 items-center gap-2.5">
        {onBack && (
          <button
            type="button"
            onClick={onBack}
            className="traom-icon-well flex h-9 w-9 shrink-0 items-center justify-center rounded-xl text-[var(--gold)] transition hover:brightness-110"
            aria-label="Go back"
          >
            <ArrowLeft className="h-4.5 w-4.5" />
          </button>
        )}
        <div className="min-w-0">
          <h1 className="font-display truncate text-lg font-semibold leading-tight text-[var(--text-primary)]">
            {title}
          </h1>
          {subtitle && (
            <p className="truncate text-[11px] font-medium text-[var(--text-secondary)]">
              {subtitle}
            </p>
          )}
        </div>
      </div>
      {right && <div className="flex shrink-0 items-center gap-2">{right}</div>}
    </div>
  </header>
);

export const TraomPrimaryButton: React.FC<{
  children: React.ReactNode;
  onClick?: () => void;
  type?: 'button' | 'submit';
  disabled?: boolean;
  className?: string;
}> = ({ children, onClick, type = 'button', disabled = false, className = '' }) => (
  <button
    type={type}
    disabled={disabled}
    onClick={onClick}
    className={`inline-flex items-center justify-center gap-2 rounded-xl px-4 py-2.5 text-sm font-semibold transition active:scale-[0.98] ${
      disabled
        ? 'cursor-not-allowed bg-[var(--disabled-fill)] text-[var(--disabled-text)]'
        : 'bg-[var(--gold)] text-[var(--on-gold)] shadow-md hover:brightness-105'
    } ${className}`}
  >
    {children}
  </button>
);

export const TraomAvatarBadge: React.FC<{
  name: string;
  initials?: string;
  photoBase64?: string;
  size?: 'xs' | 'sm' | 'md' | 'lg' | 'xl';
  ring?: boolean;
  online?: boolean;
  className?: string;
}> = ({ name, initials, photoBase64, size = 'md', ring = false, online = false, className = '' }) => {
  const sizeClass =
    size === 'xs'
      ? 'h-7 w-7 text-[10px]'
      : size === 'sm'
        ? 'h-9 w-9 text-xs'
        : size === 'lg'
          ? 'h-14 w-14 text-base'
          : size === 'xl'
            ? 'h-20 w-20 text-xl'
            : 'h-11 w-11 text-sm';

  const label = initials || getInitials(name);
  return (
    <div className={`relative inline-flex shrink-0 ${className}`}>
      <div
        className={`${sizeClass} ${
          ring ? 'ring-2 ring-[var(--gold)] ring-offset-2 ring-offset-[var(--bg)]' : 'border border-[var(--liquid-spec-muted)]'
        } flex items-center justify-center overflow-hidden rounded-full bg-[var(--gold-tint-bg)] font-semibold text-[var(--gold-text-bright)]`}
      >
        {photoBase64 && photoBase64.startsWith('data:') ? (
          <img src={photoBase64} alt={name} className="h-full w-full object-cover" />
        ) : (
          <span>{label}</span>
        )}
      </div>
      {online && (
        <span
          className="absolute right-0 bottom-0 h-2.5 w-2.5 rounded-full border-2 border-[var(--bg)] bg-[var(--green-accent)]"
          title="Online"
        />
      )}
    </div>
  );
};

export const TraomEmptyState: React.FC<{
  icon: React.ReactNode;
  title: string;
  description: string;
  action?: React.ReactNode;
}> = ({ icon, title, description, action }) => (
  <TraomCard className="flex flex-col items-center justify-center gap-3 px-6 py-10 text-center">
    <div className="traom-icon-well flex h-12 w-12 items-center justify-center rounded-2xl text-[var(--gold)]">
      {icon}
    </div>
    <div className="space-y-1">
      <h3 className="font-display text-lg font-semibold text-[var(--text-primary)]">{title}</h3>
      <p className="mx-auto max-w-xs text-xs leading-relaxed text-[var(--text-secondary)]">{description}</p>
    </div>
    {action && <div className="pt-1">{action}</div>}
  </TraomCard>
);

export const TraomFloatingBottomBar: React.FC<{
  activeTab: BottomNavTab;
  onSelect: (tab: BottomNavTab) => void;
  unreadChats?: number;
}> = ({ activeTab, onSelect, unreadChats = 0 }) => {
  const items: Array<{ tab: BottomNavTab; label: string; icon: React.ReactNode; badge?: number }> = [
    { tab: 'HOME', label: 'Home', icon: <Home className="h-4.5 w-4.5" /> },
    { tab: 'TRIPS', label: 'Trips', icon: <Compass className="h-4.5 w-4.5" /> },
    { tab: 'CHATS', label: 'Chats', icon: <MessageCircle className="h-4.5 w-4.5" />, badge: unreadChats },
    { tab: 'COMMUNITY', label: 'Lounge', icon: <Users className="h-4.5 w-4.5" /> },
    { tab: 'PROFILE', label: 'Profile', icon: <User className="h-4.5 w-4.5" /> },
  ];

  return (
    <nav className="no-print fixed right-0 bottom-3 left-0 z-40 px-4">
      <div className="traom-nav-bar mx-auto flex max-w-md items-center justify-between gap-1 rounded-[26px] p-1.5">
        {items.map((item) => {
          const active = item.tab === activeTab;
          return (
            <button
              key={item.tab}
              type="button"
              onClick={() => onSelect(item.tab)}
              className={`relative flex flex-1 flex-col items-center justify-center gap-0.5 rounded-[20px] py-2 text-[10px] font-semibold tracking-wide transition ${
                active
                  ? 'border border-[var(--liquid-spec-gold)] text-[var(--gold)]'
                  : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
              style={
                active
                  ? { background: 'linear-gradient(180deg, var(--liquid-active-top), var(--liquid-active-bottom))' }
                  : undefined
              }
            >
              <span className="relative">
                {item.icon}
                {item.badge && item.badge > 0 ? (
                  <span className="absolute -top-1.5 -right-2 flex h-4 min-w-[16px] items-center justify-center rounded-full bg-[var(--gold)] px-1 text-[9px] font-bold text-[var(--on-gold)]">
                    {item.badge > 9 ? '9+' : item.badge}
                  </span>
                ) : null}
              </span>
              <span>{item.label}</span>
            </button>
          );
        })}
      </div>
    </nav>
  );
};

export const TraomModal: React.FC<{
  open: boolean;
  onClose: () => void;
  title?: string;
  subtitle?: string;
  maxWidth?: string;
  children: React.ReactNode;
}> = ({ open, onClose, title, subtitle, maxWidth = 'max-w-lg', children }) => {
  if (!open) return null;
  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/65 p-3 backdrop-blur-sm sm:items-center no-print"
      onClick={onClose}
    >
      <div
        className={`traom-glass-gold max-h-[90vh] w-full ${maxWidth} overflow-y-auto rounded-3xl p-5`}
        onClick={(e) => e.stopPropagation()}
      >
        {(title || subtitle) && (
          <div className="mb-4 flex items-start justify-between gap-3 border-b border-[var(--border)] pb-3">
            <div className="min-w-0">
              {title && (
                <h2 className="font-display text-lg font-semibold text-[var(--text-primary)]">{title}</h2>
              )}
              {subtitle && <p className="mt-0.5 text-xs text-[var(--text-secondary)]">{subtitle}</p>}
            </div>
            <button
              type="button"
              onClick={onClose}
              className="traom-icon-well flex h-8 w-8 shrink-0 items-center justify-center rounded-full text-[var(--text-secondary)] hover:text-[var(--gold)]"
              aria-label="Close"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        )}
        {children}
      </div>
    </div>
  );
};

export const ConfirmDialog: React.FC<{
  open: boolean;
  title: string;
  message: string;
  confirmLabel?: string;
  danger?: boolean;
  onConfirm: () => void;
  onClose: () => void;
}> = ({ open, title, message, confirmLabel = 'Confirm', danger = false, onConfirm, onClose }) => (
  <TraomModal open={open} onClose={onClose} title={title} maxWidth="max-w-sm">
    <p className="text-sm leading-relaxed text-[var(--text-secondary)]">{message}</p>
    <div className="mt-5 flex justify-end gap-2">
      <button
        type="button"
        onClick={onClose}
        className="traom-pill rounded-xl px-4 py-2 text-xs font-semibold text-[var(--text-primary)]"
      >
        Cancel
      </button>
      <button
        type="button"
        onClick={() => {
          onConfirm();
          onClose();
        }}
        className={`rounded-xl px-4 py-2 text-xs font-semibold transition ${
          danger
            ? 'bg-red-600 text-white hover:bg-red-500'
            : 'bg-[var(--gold)] text-[var(--on-gold)] hover:brightness-105'
        }`}
      >
        {confirmLabel}
      </button>
    </div>
  </TraomModal>
);

export const TraomToast: React.FC<{ message: string | null }> = ({ message }) => {
  if (!message) return null;
  return (
    <div className="pointer-events-none fixed top-4 right-0 left-0 z-[70] flex justify-center px-4 no-print">
      <div className="traom-glass-gold flex items-center gap-2 rounded-full px-4 py-2 text-xs font-semibold text-[var(--text-primary)] shadow-2xl">
        <Sparkles className="h-3.5 w-3.5 text-[var(--gold)]" />
        <span>{message}</span>
      </div>
    </div>
  );
};

export const BroadcastBanner: React.FC<{ controls: AdminRuntimeControls }> = ({ controls }) => {
  if (!controls.broadcastEnabled || (!controls.broadcastTitle && !controls.broadcastMessage)) return null;
  const isWarn = controls.broadcastLevel === 'warning';
  const Icon = isWarn ? AlertTriangle : controls.broadcastLevel === 'feature' ? Sparkles : Megaphone;
  return (
    <div className="mx-auto max-w-2xl px-4 pt-2 no-print">
      <div
        className={`flex items-start gap-2.5 rounded-2xl border px-3.5 py-2.5 text-xs ${
          isWarn
            ? 'border-amber-500/50 bg-[var(--red-tint-bg)] text-[var(--error-text)]'
            : 'border-[var(--liquid-spec-gold)] bg-[var(--gold-tint-bg)] text-[var(--gold-text)]'
        }`}
      >
        <Icon className="mt-0.5 h-4 w-4 shrink-0" />
        <div className="min-w-0">
          {controls.broadcastTitle && <p className="font-semibold">{controls.broadcastTitle}</p>}
          {controls.broadcastMessage && <p className="opacity-90">{controls.broadcastMessage}</p>}
        </div>
      </div>
    </div>
  );
};

export const MaintenanceScreen: React.FC<{
  message: string;
  canBypass: boolean;
  onOpenAdmin: () => void;
}> = ({ message, canBypass, onOpenAdmin }) => (
  <div className="relative z-10 flex min-h-screen items-center justify-center p-6">
    <TraomCard gold className="max-w-md p-7 text-center">
      <div className="traom-icon-well mx-auto mb-4 flex h-14 w-14 items-center justify-center rounded-2xl text-[var(--gold)]">
        <Wrench className="h-7 w-7" />
      </div>
      <h1 className="font-display text-2xl font-semibold text-[var(--text-primary)]">
        Scheduled Optimization
      </h1>
      <p className="mt-2 text-sm leading-relaxed text-[var(--text-secondary)]">
        {message || 'TRAOM is undergoing scheduled maintenance. Please check back shortly.'}
      </p>
      {canBypass && (
        <div className="mt-6">
          <TraomPrimaryButton onClick={onOpenAdmin} className="w-full">
            Open Command Center
          </TraomPrimaryButton>
        </div>
      )}
    </TraomCard>
  </div>
);
