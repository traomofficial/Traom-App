import React, { useMemo, useState } from 'react';
import {
  BarChart3,
  CheckCheck,
  Edit3,
  Lock,
  Plus,
  Reply,
  Search,
  Send,
  Trash2,
  X,
} from 'lucide-react';
import { TraomCard, TraomModal, TraomPrimaryButton, TraomTopBar } from '../components/TraomUI';
import { useTraomStore } from '../store/useTraomStore';
import { TripMessage } from '../types/traom';
import { formatTimeLabel, isTripAdmin, parsePollVotesMap } from '../utils/formatters';

export const TripGroupChatScreen: React.FC<{
  tripId: string;
  onBack: () => void;
}> = ({ tripId, onBack }) => {
  const { state, sendTripMessage, voteTripPoll, editTripMessage, deleteTripMessage } = useTraomStore();
  const trip = state.trips.find((t) => t.id === tripId);

  const [query, setQuery] = useState('');
  const [text, setText] = useState('');
  const [replyTo, setReplyTo] = useState<TripMessage | null>(null);
  const [editing, setEditing] = useState<TripMessage | null>(null);
  const [pollOpen, setPollOpen] = useState(false);
  const [pollQuestion, setPollQuestion] = useState('');
  const [pollOptions, setPollOptions] = useState(['', '']);

  const messages = useMemo(() => {
    const list = state.tripMessages.filter((m) => m.tripId === tripId);
    const q = query.trim().toLowerCase();
    if (!q) return list;
    return list.filter((m) => m.content.toLowerCase().includes(q) || m.senderName.toLowerCase().includes(q));
  }, [state.tripMessages, tripId, query]);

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

  const canPost = !trip.adminOnlyChat || isTripAdmin(trip, state.currentUserId || '');

  const handleSend = (e: React.FormEvent) => {
    e.preventDefault();
    if (!text.trim() || !canPost) return;
    if (editing) {
      editTripMessage(editing.id, text.trim());
      setEditing(null);
    } else {
      sendTripMessage(tripId, text.trim(), { replyTo: replyTo || undefined });
      setReplyTo(null);
    }
    setText('');
  };

  const handleCreatePoll = (e: React.FormEvent) => {
    e.preventDefault();
    const validOpts = pollOptions.map((o) => o.trim()).filter(Boolean);
    if (!pollQuestion.trim() || validOpts.length < 2) return;
    sendTripMessage(tripId, pollQuestion.trim(), { pollOptions: validOpts });
    setPollQuestion('');
    setPollOptions(['', '']);
    setPollOpen(false);
  };

  return (
    <div className="flex min-h-screen flex-col">
      <TraomTopBar
        title={trip.name}
        subtitle={`${trip.memberUids.length} crew members • Group Chat`}
        onBack={onBack}
        right={
          <button
            type="button"
            onClick={() => setPollOpen(true)}
            className="traom-pill inline-flex items-center gap-1 rounded-xl px-2.5 py-1.5 text-[11px] font-semibold text-[var(--gold)]"
          >
            <BarChart3 className="h-3.5 w-3.5" />
            Poll
          </button>
        }
      />

      <div className="mx-auto flex w-full max-w-2xl flex-1 flex-col gap-3 px-4 pt-2 pb-28">
        <div className="flex items-center gap-2 rounded-xl border border-[var(--border)] bg-[var(--surface)] px-3 py-2">
          <Search className="h-4 w-4 text-[var(--text-secondary)]" />
          <input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search messages or member..."
            className="w-full bg-transparent text-xs text-[var(--text-primary)] outline-none"
          />
        </div>

        {trip.adminOnlyChat && (
          <div className="flex items-center gap-2 rounded-xl border border-[var(--liquid-spec-gold)] bg-[var(--gold-tint-bg)] px-3 py-2 text-[11px] text-[var(--gold-text)]">
            <Lock className="h-3.5 w-3.5 shrink-0" />
            <span>Admin-only chat mode is active for this trip.</span>
          </div>
        )}

        <div className="flex-1 space-y-2.5">
          {messages.map((msg) => {
            if (msg.messageType === 'system') {
              return (
                <div key={msg.id} className="py-1 text-center">
                  <span className="rounded-full border border-[var(--border)] bg-[var(--surface)] px-3 py-1 text-[10px] text-[var(--text-secondary)]">
                    {msg.content}
                  </span>
                </div>
              );
            }

            const isOwn = msg.senderId === state.currentUserId;
            const pollMap = msg.pollOptions ? parsePollVotesMap(msg.pollVotes, msg.pollOptions.length) : null;
            const totalVotes = pollMap ? pollMap.size : 0;

            return (
              <div key={msg.id} className={`flex flex-col ${isOwn ? 'items-end' : 'items-start'}`}>
                <TraomCard
                  gold={isOwn}
                  className={`max-w-[86%] space-y-1.5 px-3.5 py-2.5 ${
                    isOwn ? 'rounded-br-md' : 'rounded-bl-md'
                  }`}
                >
                  {!isOwn && (
                    <p className="text-[10px] font-bold text-[var(--gold)]">{msg.senderName}</p>
                  )}

                  {msg.replyToContent && (
                    <div className="rounded-lg border-l-2 border-[var(--gold)] bg-[var(--surface-inset)] px-2.5 py-1 text-[10px] text-[var(--text-secondary)]">
                      <span className="font-semibold text-[var(--text-primary)]">{msg.replyToSenderName}: </span>
                      <span className="line-clamp-1">{msg.replyToContent}</span>
                    </div>
                  )}

                  <p className="text-xs leading-relaxed text-[var(--text-primary)]">{msg.content}</p>

                  {msg.messageType === 'poll' && msg.pollOptions && pollMap && (
                    <div className="space-y-1.5 pt-1">
                      {msg.pollOptions.map((opt, idx) => {
                        const count = Array.from(pollMap.values()).filter((v) => v === idx).length;
                        const pct = totalVotes > 0 ? Math.round((count / totalVotes) * 100) : 0;
                        const voted = pollMap.get(state.currentUserId || '') === idx;
                        return (
                          <button
                            key={idx}
                            type="button"
                            onClick={() => voteTripPoll(msg.id, idx)}
                            className={`relative w-full overflow-hidden rounded-xl border px-3 py-2 text-left text-[11px] transition ${
                              voted ? 'border-[var(--gold)]' : 'border-[var(--border)]'
                            }`}
                          >
                            <div
                              className="absolute inset-y-0 left-0 bg-[var(--gold-soft)] transition-all"
                              style={{ width: `${pct}%` }}
                            />
                            <div className="relative flex items-center justify-between gap-2">
                              <span className="font-semibold text-[var(--text-primary)]">{opt}</span>
                              <span className="text-[10px] font-bold text-[var(--gold)]">
                                {count} ({pct}%)
                              </span>
                            </div>
                          </button>
                        );
                      })}
                      <p className="text-[9px] text-[var(--text-secondary)]">{totalVotes} total votes</p>
                    </div>
                  )}

                  <div className="flex items-center justify-end gap-2 pt-0.5 text-[9px] text-[var(--text-secondary)]">
                    {msg.edited && <span>edited</span>}
                    <span>{formatTimeLabel(msg.createdAt)}</span>
                    {isOwn && <CheckCheck className="h-3 w-3 text-[var(--gold)]" />}
                    <button
                      type="button"
                      onClick={() => {
                        setReplyTo(msg);
                        setEditing(null);
                      }}
                      className="hover:text-[var(--gold)]"
                      aria-label="Reply"
                    >
                      <Reply className="h-3 w-3" />
                    </button>
                    {isOwn && msg.messageType === 'text' && (
                      <button
                        type="button"
                        onClick={() => {
                          setEditing(msg);
                          setText(msg.content);
                          setReplyTo(null);
                        }}
                        className="hover:text-[var(--gold)]"
                        aria-label="Edit"
                      >
                        <Edit3 className="h-3 w-3" />
                      </button>
                    )}
                    {isOwn && (
                      <button
                        type="button"
                        onClick={() => deleteTripMessage(msg.id)}
                        className="hover:text-[var(--error-text)]"
                        aria-label="Delete"
                      >
                        <Trash2 className="h-3 w-3" />
                      </button>
                    )}
                  </div>
                </TraomCard>
              </div>
            );
          })}
        </div>
      </div>

      {/* Composer */}
      <div className="fixed right-0 bottom-0 left-0 z-30 border-t border-[var(--border)] bg-[var(--bg)]/95 px-4 py-3 backdrop-blur-md">
        <div className="mx-auto max-w-2xl space-y-2">
          {(replyTo || editing) && (
            <div className="flex items-center justify-between rounded-xl border border-[var(--border)] bg-[var(--surface)] px-3 py-1.5 text-[11px]">
              <span className="truncate text-[var(--text-secondary)]">
                {editing ? 'Editing message' : `Replying to ${replyTo?.senderName}: ${replyTo?.content}`}
              </span>
              <button
                type="button"
                onClick={() => {
                  setReplyTo(null);
                  setEditing(null);
                  setText('');
                }}
              >
                <X className="h-3.5 w-3.5 text-[var(--gold)]" />
              </button>
            </div>
          )}
          <form onSubmit={handleSend} className="flex items-center gap-2">
            <input
              value={text}
              onChange={(e) => setText(e.target.value)}
              disabled={!canPost}
              placeholder={canPost ? 'Message the crew...' : 'Only trip admins can post'}
              className="flex-1 rounded-full border border-[var(--border)] bg-[var(--surface)] px-4 py-2.5 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)] disabled:opacity-50"
            />
            <button
              type="submit"
              disabled={!canPost || !text.trim()}
              className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-[var(--gold)] text-[var(--on-gold)] disabled:opacity-40"
              aria-label="Send"
            >
              <Send className="h-4 w-4" />
            </button>
          </form>
        </div>
      </div>

      {/* Create Poll Modal */}
      <TraomModal open={pollOpen} onClose={() => setPollOpen(false)} title="Create Crew Poll" maxWidth="max-w-sm">
        <form onSubmit={handleCreatePoll} className="space-y-3">
          <input
            value={pollQuestion}
            onChange={(e) => setPollQuestion(e.target.value)}
            placeholder="Ask the crew a question..."
            className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2.5 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
          />
          {pollOptions.map((opt, idx) => (
            <input
              key={idx}
              value={opt}
              onChange={(e) =>
                setPollOptions((prev) => prev.map((v, i) => (i === idx ? e.target.value : v)))
              }
              placeholder={`Option ${idx + 1}`}
              className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
            />
          ))}
          {pollOptions.length < 4 && (
            <button
              type="button"
              onClick={() => setPollOptions((prev) => [...prev, ''])}
              className="inline-flex items-center gap-1 text-[11px] font-semibold text-[var(--gold)]"
            >
              <Plus className="h-3.5 w-3.5" />
              Add Option
            </button>
          )}
          <TraomPrimaryButton type="submit" className="w-full">
            Post Poll
          </TraomPrimaryButton>
        </form>
      </TraomModal>
    </div>
  );
};
