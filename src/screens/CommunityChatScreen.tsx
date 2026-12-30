import React, { useEffect, useMemo, useState } from 'react';
import {
  Ban,
  Clock,
  Edit3,
  Flag,
  MapPin,
  Reply,
  Send,
  ShieldAlert,
  Trash2,
  X,
} from 'lucide-react';
import { ReportContentDialog } from '../components/TravelDialogs';
import { TraomAvatarBadge, TraomCard, TraomTopBar } from '../components/TraomUI';
import { useTraomStore } from '../store/useTraomStore';
import { CommunityPost } from '../types/traom';
import { formatRelativeTime, formatTtlRemaining } from '../utils/formatters';
import { formatBanCountdown } from '../utils/moderation';

const TAGS = ['All', 'Manali', 'Goa', 'Rishikesh', 'Udaipur', 'Leh', 'Varanasi'];

export const CommunityChatScreen: React.FC<{
  onOpenTraveler: (uid: string) => void;
}> = ({ onOpenTraveler }) => {
  const {
    state,
    currentProfile,
    postCommunityMessage,
    editCommunityPost,
    deleteCommunityPost,
    reportContent,
    blockUser,
  } = useTraomStore();

  const [filterTag, setFilterTag] = useState('All');
  const [composeTag, setComposeTag] = useState('Manali');
  const [content, setContent] = useState('');
  const [replyTo, setReplyTo] = useState<CommunityPost | null>(null);
  const [editing, setEditing] = useState<CommunityPost | null>(null);
  const [reportTarget, setReportTarget] = useState<CommunityPost | null>(null);
  const [modError, setModError] = useState('');
  const [tick, setTick] = useState(0);

  const banUntil = currentProfile?.communityBanUntilMillis || 0;
  const isBanned = banUntil > Date.now();

  useEffect(() => {
    if (!isBanned) return;
    const t = window.setInterval(() => setTick((v) => v + 1), 1000);
    return () => window.clearInterval(t);
  }, [isBanned]);

  const blockedSet = useMemo(() => new Set(currentProfile?.blockedUids || []), [currentProfile?.blockedUids]);

  const visiblePosts = useMemo(
    () =>
      state.communityPosts
        .filter((p) => p.expiresAt > Date.now() && !blockedSet.has(p.authorId))
        .filter((p) => filterTag === 'All' || p.destinationTag.toLowerCase() === filterTag.toLowerCase())
        .sort((a, b) => b.createdAt - a.createdAt),
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [state.communityPosts, blockedSet, filterTag, tick],
  );

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!content.trim()) return;
    if (editing) {
      editCommunityPost(editing.id, content.trim());
      setEditing(null);
      setContent('');
      setModError('');
      return;
    }
    const res = postCommunityMessage(composeTag, content.trim(), replyTo || undefined);
    if (!res.ok) {
      setModError(res.reason || 'Message blocked by community safety filter.');
      return;
    }
    setModError('');
    setContent('');
    setReplyTo(null);
  };

  return (
    <div className="pb-28">
      <TraomTopBar
        title="Community Lounge"
        subtitle="Real-time tips & updates • Auto-expires in 24h"
      />

      <div className="mx-auto max-w-2xl space-y-4 px-4 pt-2">
        {!state.runtimeControls.communityLoungeEnabled && (
          <TraomCard gold className="p-4 text-center text-xs text-[var(--gold-text)]">
            Community Lounge is currently paused by administrators.
          </TraomCard>
        )}

        {/* Filter Tags */}
        <div className="no-scrollbar flex gap-1.5 overflow-x-auto pb-1">
          {TAGS.map((tag) => (
            <button
              key={tag}
              type="button"
              onClick={() => setFilterTag(tag)}
              className={`shrink-0 rounded-full px-3 py-1 text-[11px] font-semibold ${
                filterTag === tag
                  ? 'bg-[var(--gold)] text-[var(--on-gold)]'
                  : 'traom-pill text-[var(--text-secondary)]'
              }`}
            >
              {tag === 'All' ? 'All India' : `#${tag}`}
            </button>
          ))}
        </div>

        {/* Moderation Cooldown Banner */}
        {isBanned && (
          <div className="flex items-center gap-2.5 rounded-2xl border border-amber-500/50 bg-[var(--red-tint-bg)] px-4 py-3 text-xs text-[var(--error-text)]">
            <ShieldAlert className="h-4.5 w-4.5 shrink-0" />
            <span>
              Safety cooldown active. You can post again in{' '}
              <strong className="text-[var(--gold)]">{formatBanCountdown(banUntil)}</strong>.
            </span>
          </div>
        )}

        {/* Composer */}
        <TraomCard gold className="space-y-2.5 p-3.5">
          {(replyTo || editing) && (
            <div className="flex items-center justify-between rounded-xl bg-[var(--surface-inset)] px-3 py-1.5 text-[11px]">
              <span className="truncate text-[var(--text-secondary)]">
                {editing ? 'Editing post' : `Replying to ${replyTo?.authorName}`}
              </span>
              <button
                type="button"
                onClick={() => {
                  setReplyTo(null);
                  setEditing(null);
                  setContent('');
                }}
              >
                <X className="h-3.5 w-3.5 text-[var(--gold)]" />
              </button>
            </div>
          )}

          <div className="flex items-center gap-2">
            <select
              value={composeTag}
              onChange={(e) => setComposeTag(e.target.value)}
              className="rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-2.5 py-2 text-[11px] font-semibold text-[var(--gold)]"
            >
              {TAGS.filter((t) => t !== 'All').map((t) => (
                <option key={t} value={t}>
                  #{t}
                </option>
              ))}
            </select>
            <span className="inline-flex items-center gap-1 text-[10px] text-[var(--text-secondary)]">
              <Clock className="h-3 w-3 text-[var(--gold)]" />
              24h auto-expire
            </span>
          </div>

          <form onSubmit={handleSubmit} className="flex gap-2">
            <input
              value={content}
              onChange={(e) => {
                setContent(e.target.value);
                setModError('');
              }}
              disabled={isBanned || !state.runtimeControls.communityLoungeEnabled}
              placeholder="Share road conditions, cafe tips, or look for travel buddies..."
              className="flex-1 rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3.5 py-2.5 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)] disabled:opacity-50"
            />
            <button
              type="submit"
              disabled={isBanned || !content.trim() || !state.runtimeControls.communityLoungeEnabled}
              className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-[var(--gold)] text-[var(--on-gold)] disabled:opacity-40"
              aria-label="Post"
            >
              <Send className="h-4 w-4" />
            </button>
          </form>

          {modError && <p className="text-[11px] font-medium text-[var(--error-text)]">{modError}</p>}
        </TraomCard>

        {/* Posts Feed */}
        <div className="space-y-2.5">
          {visiblePosts.map((post) => {
            const isOwn = post.authorId === state.currentUserId;
            return (
              <TraomCard key={post.id} className="space-y-2 p-4">
                <div className="flex items-start justify-between gap-2">
                  <button
                    type="button"
                    onClick={() => !isOwn && onOpenTraveler(post.authorId)}
                    className="flex min-w-0 items-center gap-2.5 text-left"
                  >
                    <TraomAvatarBadge name={post.authorName} initials={post.authorInitials} size="sm" />
                    <div className="min-w-0">
                      <p className="truncate text-xs font-semibold text-[var(--text-primary)]">
                        {post.authorName}
                      </p>
                      <p className="flex items-center gap-1.5 text-[10px] text-[var(--text-secondary)]">
                        <span className="inline-flex items-center gap-0.5 text-[var(--gold)]">
                          <MapPin className="h-2.5 w-2.5" />#{post.destinationTag}
                        </span>
                        <span>• {formatRelativeTime(post.createdAt)}</span>
                      </p>
                    </div>
                  </button>
                  <span className="traom-pill inline-flex shrink-0 items-center gap-1 rounded-full px-2 py-0.5 text-[9px] font-semibold text-[var(--gold-text)]">
                    <Clock className="h-2.5 w-2.5" />
                    {formatTtlRemaining(post.expiresAt)}
                  </span>
                </div>

                {post.replyToContent && (
                  <div className="rounded-lg border-l-2 border-[var(--gold)] bg-[var(--surface-inset)] px-2.5 py-1 text-[10px] text-[var(--text-secondary)]">
                    <span className="font-semibold text-[var(--text-primary)]">{post.replyToAuthorName}: </span>
                    {post.replyToContent}
                  </div>
                )}

                <p className="text-xs leading-relaxed text-[var(--text-primary)]">
                  {post.content}
                  {post.edited && (
                    <span className="ml-1.5 text-[10px] italic text-[var(--text-secondary)]">(edited)</span>
                  )}
                </p>

                <div className="flex items-center gap-3 border-t border-[var(--border)] pt-2 text-[11px] text-[var(--text-secondary)]">
                  <button
                    type="button"
                    onClick={() => setReplyTo(post)}
                    className="inline-flex items-center gap-1 hover:text-[var(--gold)]"
                  >
                    <Reply className="h-3.5 w-3.5" />
                    Reply
                  </button>
                  {isOwn ? (
                    <>
                      <button
                        type="button"
                        onClick={() => {
                          setEditing(post);
                          setContent(post.content);
                        }}
                        className="inline-flex items-center gap-1 hover:text-[var(--gold)]"
                      >
                        <Edit3 className="h-3.5 w-3.5" />
                        Edit
                      </button>
                      <button
                        type="button"
                        onClick={() => deleteCommunityPost(post.id)}
                        className="inline-flex items-center gap-1 hover:text-[var(--error-text)]"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                        Delete
                      </button>
                    </>
                  ) : (
                    <>
                      <button
                        type="button"
                        onClick={() => setReportTarget(post)}
                        className="inline-flex items-center gap-1 hover:text-[var(--warning)]"
                      >
                        <Flag className="h-3.5 w-3.5" />
                        Report
                      </button>
                      <button
                        type="button"
                        onClick={() => blockUser(post.authorId)}
                        className="inline-flex items-center gap-1 hover:text-[var(--error-text)]"
                      >
                        <Ban className="h-3.5 w-3.5" />
                        Block
                      </button>
                    </>
                  )}
                </div>
              </TraomCard>
            );
          })}
        </div>
      </div>

      <ReportContentDialog
        open={!!reportTarget}
        targetLabel={reportTarget ? `Post by ${reportTarget.authorName}` : ''}
        onClose={() => setReportTarget(null)}
        onSubmit={(reason) => {
          if (reportTarget) {
            reportContent(
              'community_post',
              reportTarget.id,
              reportTarget.authorId,
              reportTarget.authorName,
              reason,
              reportTarget.content,
            );
          }
        }}
      />
    </div>
  );
};
