import React, { useState } from 'react';
import { Send, Star, Trash2 } from 'lucide-react';
import { TraomCard, TraomPrimaryButton, TraomTopBar } from '../components/TraomUI';
import { useTraomStore } from '../store/useTraomStore';
import { UserFeedback } from '../types/traom';
import { formatRelativeTime } from '../utils/formatters';

const CATEGORIES: UserFeedback['category'][] = [
  'UI & Design',
  'Trip Tools',
  'Chat & Sync',
  'Feature Request',
  'Bug Report',
];

export const FeedbackScreen: React.FC<{
  onBack: () => void;
}> = ({ onBack }) => {
  const { state, adminRole, submitFeedback, replyFeedback, deleteFeedback } = useTraomStore();
  const [rating, setRating] = useState(5);
  const [category, setCategory] = useState<UserFeedback['category']>('Trip Tools');
  const [message, setMessage] = useState('');
  const [replyDrafts, setReplyDrafts] = useState<Record<string, string>>({});
  const [replyStatuses, setReplyStatuses] = useState<Record<string, UserFeedback['ownerReplyStatus']>>({});

  const canReply = adminRole === 'OWNER' || adminRole === 'CO_ADMIN' || adminRole === 'MODERATOR';

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!message.trim()) return;
    submitFeedback(rating, category, message.trim());
    setMessage('');
  };

  return (
    <div className="pb-16">
      <TraomTopBar title="Feedback & Reviews" subtitle="Help shape the next TRAOM release" onBack={onBack} />

      <div className="mx-auto max-w-2xl space-y-4 px-4 pt-2">
        <TraomCard gold className="p-4">
          <form onSubmit={handleSubmit} className="space-y-3">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-[var(--text-primary)]">Rate your experience</span>
              <div className="flex gap-1">
                {[1, 2, 3, 4, 5].map((n) => (
                  <button
                    key={n}
                    type="button"
                    onClick={() => setRating(n)}
                    className="p-0.5 transition hover:scale-110"
                    aria-label={`Rate ${n} stars`}
                  >
                    <Star
                      className={`h-5 w-5 ${
                        n <= rating ? 'fill-[#f2c14e] text-[#f2c14e]' : 'text-[var(--text-secondary)]'
                      }`}
                    />
                  </button>
                ))}
              </div>
            </div>

            <div className="no-scrollbar flex gap-1.5 overflow-x-auto pb-1">
              {CATEGORIES.map((c) => (
                <button
                  key={c}
                  type="button"
                  onClick={() => setCategory(c)}
                  className={`shrink-0 rounded-full px-3 py-1 text-[10px] font-semibold ${
                    category === c
                      ? 'bg-[var(--gold)] text-[var(--on-gold)]'
                      : 'border border-[var(--border)] text-[var(--text-secondary)]'
                  }`}
                >
                  {c}
                </button>
              ))}
            </div>

            <textarea
              value={message}
              onChange={(e) => setMessage(e.target.value)}
              rows={3}
              placeholder="Tell us what you love or what we should improve..."
              className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3.5 py-2.5 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
            />

            <TraomPrimaryButton type="submit" disabled={!message.trim()} className="w-full">
              <Send className="h-4 w-4" />
              Submit Review
            </TraomPrimaryButton>
          </form>
        </TraomCard>

        <div className="space-y-3">
          <h2 className="font-display text-lg font-semibold text-[var(--text-primary)]">
            Community Reviews ({state.feedbackList.length})
          </h2>

          {state.feedbackList.map((fb) => {
            const isOwn = fb.userId === state.currentUserId;
            return (
              <TraomCard key={fb.id} className="space-y-2.5 p-4">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <p className="text-xs font-semibold text-[var(--text-primary)]">{fb.userName}</p>
                    <p className="text-[10px] text-[var(--text-secondary)]">
                      {fb.category} • {formatRelativeTime(fb.createdAt)}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <div className="flex">
                      {[1, 2, 3, 4, 5].map((s) => (
                        <Star
                          key={s}
                          className={`h-3.5 w-3.5 ${
                            s <= fb.rating ? 'fill-[#f2c14e] text-[#f2c14e]' : 'text-[var(--border)]'
                          }`}
                        />
                      ))}
                    </div>
                    {(isOwn || canReply) && (
                      <button
                        type="button"
                        onClick={() => deleteFeedback(fb.id)}
                        className="text-[var(--text-secondary)] hover:text-[var(--error-text)]"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    )}
                  </div>
                </div>

                <p className="text-xs leading-relaxed text-[var(--text-primary)]">{fb.message}</p>

                {fb.ownerReply && (
                  <div className="rounded-xl border border-[var(--liquid-spec-gold)] bg-[var(--gold-tint-bg)] p-3 text-xs">
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-bold text-[var(--gold)]">{fb.ownerReplyAuthor || 'TRAOM Team'}</span>
                      {fb.ownerReplyStatus && (
                        <span className="rounded-full bg-[var(--surface)] px-2 py-0.5 text-[9px] font-semibold text-[var(--gold-text)]">
                          {fb.ownerReplyStatus}
                        </span>
                      )}
                    </div>
                    <p className="mt-1 text-[var(--text-primary)]">{fb.ownerReply}</p>
                  </div>
                )}

                {canReply && (
                  <div className="space-y-2 border-t border-[var(--border)] pt-2">
                    <div className="flex gap-2">
                      <input
                        value={replyDrafts[fb.id] || ''}
                        onChange={(e) => setReplyDrafts((prev) => ({ ...prev, [fb.id]: e.target.value }))}
                        placeholder="Write official team reply..."
                        className="flex-1 rounded-lg border border-[var(--border)] bg-[var(--surface-inset)] px-2.5 py-1.5 text-[11px] text-[var(--text-primary)]"
                      />
                      <select
                        value={replyStatuses[fb.id] || 'Resolved'}
                        onChange={(e) =>
                          setReplyStatuses((prev) => ({
                            ...prev,
                            [fb.id]: e.target.value as UserFeedback['ownerReplyStatus'],
                          }))
                        }
                        className="rounded-lg border border-[var(--border)] bg-[var(--surface-inset)] px-2 py-1.5 text-[10px] text-[var(--text-primary)]"
                      >
                        <option value="Pending">Pending</option>
                        <option value="In Progress">In Progress</option>
                        <option value="Resolved">Resolved</option>
                      </select>
                      <button
                        type="button"
                        onClick={() => {
                          const txt = (replyDrafts[fb.id] || '').trim();
                          if (!txt) return;
                          replyFeedback(fb.id, txt, replyStatuses[fb.id] || 'Resolved');
                          setReplyDrafts((prev) => ({ ...prev, [fb.id]: '' }));
                        }}
                        className="rounded-lg bg-[var(--gold)] px-3 py-1.5 text-[10px] font-semibold text-[var(--on-gold)]"
                      >
                        Reply
                      </button>
                    </div>
                  </div>
                )}
              </TraomCard>
            );
          })}
        </div>
      </div>
    </div>
  );
};
