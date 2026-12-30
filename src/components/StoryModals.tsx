import React, { useEffect, useMemo, useState } from 'react';
import {
  Disc3,
  Flag,
  Heart,
  Image as ImageIcon,
  MapPin,
  Music,
  Send,
  Trash2,
  X,
} from 'lucide-react';
import { MUSIC_CATEGORIES, STORY_MUSIC_CATALOG, StoryMusicTrack } from '../data/musicCatalog';
import {
  CoverKey,
  STORY_QUICK_EMOJIS,
  StoryMoodTag,
  StoryMusicStyle,
  TravelStory,
} from '../types/traom';
import { formatRelativeTime, getCoverImage, readFileAsDataUrl } from '../utils/formatters';
import { TraomAvatarBadge, TraomModal, TraomPrimaryButton } from './TraomUI';

const MOOD_TAGS: StoryMoodTag[] = ['Adventure', 'Scenic', 'Food', 'Roadtrip', 'Culture'];
const MUSIC_STYLES: Array<{ id: StoryMusicStyle; label: string }> = [
  { id: 'pill', label: 'Pill' },
  { id: 'vinyl', label: 'Vinyl' },
  { id: 'card', label: 'Card' },
  { id: 'lyrics', label: 'Lyrics' },
  { id: 'hidden', label: 'Hidden' },
];

export const AddStoryDialog: React.FC<{
  open: boolean;
  onClose: () => void;
  onPublish: (input: {
    location: string;
    caption: string;
    moodTag: StoryMoodTag;
    coverKey: CoverKey;
    photoBase64: string;
    musicTitle: string;
    musicArtist: string;
    musicStyle: StoryMusicStyle;
    musicLyricLine: string;
  }) => void;
}> = ({ open, onClose, onPublish }) => {
  const [location, setLocation] = useState('Old Manali');
  const [caption, setCaption] = useState('');
  const [moodTag, setMoodTag] = useState<StoryMoodTag>('Scenic');
  const [coverKey, setCoverKey] = useState<CoverKey>('mountains');
  const [photoBase64, setPhotoBase64] = useState('');
  const [musicCat, setMusicCat] = useState<string>('Trending');
  const [selectedTrack, setSelectedTrack] = useState<StoryMusicTrack | null>(STORY_MUSIC_CATALOG[0]);
  const [musicStyle, setMusicStyle] = useState<StoryMusicStyle>('pill');

  const filteredTracks = useMemo(() => {
    if (musicCat === 'For you') return STORY_MUSIC_CATALOG;
    if (musicCat === 'Trending') return STORY_MUSIC_CATALOG.filter((t) => t.isTrending);
    return STORY_MUSIC_CATALOG.filter((t) => t.category === musicCat);
  }, [musicCat]);

  const handleUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const dataUrl = await readFileAsDataUrl(file, 960, 0.8);
      setPhotoBase64(dataUrl);
    } catch {
      // ignore invalid file
    }
  };

  const handleSubmit = () => {
    onPublish({
      location: location.trim() || 'On the road',
      caption: caption.trim() || 'Chasing golden hour with the crew.',
      moodTag,
      coverKey,
      photoBase64,
      musicTitle: selectedTrack?.title || '',
      musicArtist: selectedTrack?.artist || '',
      musicStyle: selectedTrack ? musicStyle : 'hidden',
      musicLyricLine: selectedTrack?.lyricLine || '',
    });
    setCaption('');
    setPhotoBase64('');
    onClose();
  };

  return (
    <TraomModal
      open={open}
      onClose={onClose}
      title="Share Travel Story"
      subtitle="Visible for 24 hours across your travel circle"
      maxWidth="max-w-lg"
    >
      <div className="space-y-4">
        <div className="relative h-44 overflow-hidden rounded-2xl border border-[var(--border)]">
          <img
            src={getCoverImage(coverKey, photoBase64)}
            alt="Story preview"
            className="h-full w-full object-cover"
          />
          <div className="absolute inset-0 bg-gradient-to-t from-black/70 via-transparent to-black/25" />
          <label className="traom-pill absolute right-3 bottom-3 inline-flex cursor-pointer items-center gap-1.5 rounded-full px-3 py-1.5 text-[11px] font-semibold text-white">
            <ImageIcon className="h-3.5 w-3.5 text-[var(--gold)]" />
            Upload Photo
            <input type="file" accept="image/*" className="hidden" onChange={handleUpload} />
          </label>
          <div className="absolute top-3 left-3 flex gap-1.5">
            {(['mountains', 'coast', 'hero'] as CoverKey[]).map((key) => (
              <button
                key={key}
                type="button"
                onClick={() => {
                  setCoverKey(key);
                  setPhotoBase64('');
                }}
                className={`rounded-full px-2.5 py-1 text-[10px] font-semibold capitalize backdrop-blur-md ${
                  !photoBase64 && coverKey === key
                    ? 'bg-[var(--gold)] text-[var(--on-gold)]'
                    : 'bg-black/45 text-white'
                }`}
              >
                {key}
              </button>
            ))}
          </div>
        </div>

        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
          <div>
            <label className="mb-1 block text-[11px] font-semibold text-[var(--text-secondary)]">Location</label>
            <input
              value={location}
              onChange={(e) => setLocation(e.target.value)}
              placeholder="e.g. Old Manali"
              className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
            />
          </div>
          <div>
            <label className="mb-1 block text-[11px] font-semibold text-[var(--text-secondary)]">Mood</label>
            <select
              value={moodTag}
              onChange={(e) => setMoodTag(e.target.value as StoryMoodTag)}
              className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
            >
              {MOOD_TAGS.map((m) => (
                <option key={m} value={m}>
                  {m}
                </option>
              ))}
            </select>
          </div>
        </div>

        <div>
          <label className="mb-1 block text-[11px] font-semibold text-[var(--text-secondary)]">Caption</label>
          <textarea
            value={caption}
            onChange={(e) => setCaption(e.target.value)}
            rows={2}
            placeholder="Share a quick moment from your trip..."
            className="w-full rounded-xl border border-[var(--border)] bg-[var(--surface-inset)] px-3 py-2 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
          />
        </div>

        <div className="space-y-2 rounded-2xl border border-[var(--border)] bg-[var(--surface-inset)] p-3">
          <div className="flex items-center justify-between">
            <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-[var(--text-primary)]">
              <Music className="h-3.5 w-3.5 text-[var(--gold)]" />
              Story Music Overlay
            </span>
            {selectedTrack && (
              <button
                type="button"
                onClick={() => setSelectedTrack(null)}
                className="text-[11px] text-[var(--text-secondary)] hover:text-[var(--gold)]"
              >
                Remove
              </button>
            )}
          </div>

          <div className="no-scrollbar flex gap-1.5 overflow-x-auto pb-1">
            {MUSIC_CATEGORIES.map((cat) => (
              <button
                key={cat}
                type="button"
                onClick={() => setMusicCat(cat)}
                className={`shrink-0 rounded-full px-2.5 py-1 text-[10px] font-semibold ${
                  musicCat === cat
                    ? 'bg-[var(--gold)] text-[var(--on-gold)]'
                    : 'border border-[var(--border)] text-[var(--text-secondary)]'
                }`}
              >
                {cat}
              </button>
            ))}
          </div>

          <div className="max-h-28 space-y-1.5 overflow-y-auto pr-1">
            {filteredTracks.map((tr) => {
              const active = selectedTrack?.id === tr.id;
              return (
                <button
                  key={tr.id}
                  type="button"
                  onClick={() => setSelectedTrack(tr)}
                  className={`flex w-full items-center justify-between rounded-xl border px-2.5 py-2 text-left text-[11px] transition ${
                    active
                      ? 'border-[var(--gold)] bg-[var(--gold-tint-bg)] text-[var(--text-primary)]'
                      : 'border-[var(--border)] text-[var(--text-secondary)] hover:border-[var(--liquid-spec-bright)]'
                  }`}
                >
                  <div className="min-w-0">
                    <p className="truncate font-semibold text-[var(--text-primary)]">{tr.title}</p>
                    <p className="truncate text-[10px] opacity-80">{tr.artist}</p>
                  </div>
                  <span className="ml-2 shrink-0 text-[10px] text-[var(--gold)]">{tr.durationLabel}</span>
                </button>
              );
            })}
          </div>

          {selectedTrack && (
            <div className="flex flex-wrap gap-1.5 pt-1">
              {MUSIC_STYLES.map((st) => (
                <button
                  key={st.id}
                  type="button"
                  onClick={() => setMusicStyle(st.id)}
                  className={`rounded-lg px-2.5 py-1 text-[10px] font-semibold ${
                    musicStyle === st.id
                      ? 'bg-[var(--gold)] text-[var(--on-gold)]'
                      : 'border border-[var(--border)] text-[var(--text-secondary)]'
                  }`}
                >
                  {st.label}
                </button>
              ))}
            </div>
          )}
        </div>

        <TraomPrimaryButton onClick={handleSubmit} className="w-full">
          Publish Story
        </TraomPrimaryButton>
      </div>
    </TraomModal>
  );
};

export const StoryViewerScreen: React.FC<{
  groups: Array<{ authorId: string; authorName: string; authorInitials: string; stories: TravelStory[] }>;
  initialGroupIndex: number;
  currentUserId: string;
  onClose: () => void;
  onMarkViewed: (storyId: string) => void;
  onToggleLike: (storyId: string) => void;
  onReact: (storyId: string, emoji: string) => void;
  onReply: (storyId: string, message: string) => void;
  onDelete: (storyId: string) => void;
  onReport: (story: TravelStory) => void;
}> = ({
  groups,
  initialGroupIndex,
  currentUserId,
  onClose,
  onMarkViewed,
  onToggleLike,
  onReact,
  onReply,
  onDelete,
  onReport,
}) => {
  const [groupIdx, setGroupIdx] = useState(Math.min(Math.max(0, initialGroupIndex), Math.max(0, groups.length - 1)));
  const [storyIdx, setStoryIdx] = useState(0);
  const [replyText, setReplyText] = useState('');

  const activeGroup = groups[groupIdx];
  const activeStory = activeGroup?.stories[storyIdx];

  useEffect(() => {
    if (!activeStory) return;
    onMarkViewed(activeStory.id);
    const timer = window.setTimeout(() => {
      goNext();
    }, 15000);
    return () => window.clearTimeout(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [activeStory?.id]);

  if (!activeGroup || !activeStory) {
    onClose();
    return null;
  }

  const goNext = () => {
    if (storyIdx < activeGroup.stories.length - 1) {
      setStoryIdx((i) => i + 1);
    } else if (groupIdx < groups.length - 1) {
      setGroupIdx((g) => g + 1);
      setStoryIdx(0);
    } else {
      onClose();
    }
  };

  const goPrev = () => {
    if (storyIdx > 0) {
      setStoryIdx((i) => i - 1);
    } else if (groupIdx > 0) {
      const prevGroup = groups[groupIdx - 1];
      setGroupIdx((g) => g - 1);
      setStoryIdx(Math.max(0, prevGroup.stories.length - 1));
    }
  };

  const isOwn = activeStory.authorId === currentUserId;
  const liked = activeStory.likedByUids.includes(currentUserId);

  const handleSendReply = (e: React.FormEvent) => {
    e.preventDefault();
    if (!replyText.trim()) return;
    onReply(activeStory.id, replyText.trim());
    setReplyText('');
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/95 p-0 sm:p-4 no-print">
      <div className="relative flex h-full w-full max-w-md flex-col overflow-hidden bg-black sm:h-[88vh] sm:rounded-3xl sm:border sm:border-[var(--liquid-spec-gold)]">
        <img
          src={getCoverImage(activeStory.coverKey, activeStory.photoBase64)}
          alt={activeStory.caption}
          className="absolute inset-0 h-full w-full object-cover"
        />
        <div className="absolute inset-0 bg-gradient-to-b from-black/75 via-transparent to-black/85" />

        {/* Tap zones */}
        <button
          type="button"
          onClick={goPrev}
          aria-label="Previous story"
          className="absolute top-20 bottom-28 left-0 z-10 w-1/3"
        />
        <button
          type="button"
          onClick={goNext}
          aria-label="Next story"
          className="absolute top-20 right-0 bottom-28 z-10 w-2/3"
        />

        {/* Top header */}
        <div className="relative z-20 p-3.5">
          <div className="mb-3 flex gap-1">
            {activeGroup.stories.map((s, i) => (
              <div key={s.id} className="h-1 flex-1 overflow-hidden rounded-full bg-white/30">
                {i < storyIdx ? (
                  <div className="h-full w-full bg-[var(--gold)]" />
                ) : i === storyIdx ? (
                  <div key={s.id} className="animate-story-progress h-full bg-[var(--gold)]" />
                ) : null}
              </div>
            ))}
          </div>

          <div className="flex items-center justify-between gap-2">
            <div className="flex min-w-0 items-center gap-2.5">
              <TraomAvatarBadge
                name={activeGroup.authorName}
                initials={activeGroup.authorInitials}
                size="sm"
                ring
              />
              <div className="min-w-0 text-white">
                <p className="truncate text-xs font-semibold">{activeGroup.authorName}</p>
                <p className="flex items-center gap-1 truncate text-[10px] text-white/75">
                  <MapPin className="h-2.5 w-2.5 text-[var(--gold)]" />
                  {activeStory.location} • {formatRelativeTime(activeStory.createdAt)}
                </p>
              </div>
            </div>
            <div className="flex items-center gap-1.5">
              {isOwn ? (
                <button
                  type="button"
                  onClick={() => {
                    onDelete(activeStory.id);
                    if (activeGroup.stories.length <= 1) onClose();
                  }}
                  className="flex h-8 w-8 items-center justify-center rounded-full bg-black/50 text-red-300 backdrop-blur"
                  aria-label="Delete story"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              ) : (
                <button
                  type="button"
                  onClick={() => onReport(activeStory)}
                  className="flex h-8 w-8 items-center justify-center rounded-full bg-black/50 text-white/80 backdrop-blur"
                  aria-label="Report story"
                >
                  <Flag className="h-3.5 w-3.5" />
                </button>
              )}
              <button
                type="button"
                onClick={onClose}
                className="flex h-8 w-8 items-center justify-center rounded-full bg-black/50 text-white backdrop-blur"
                aria-label="Close"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
          </div>
        </div>

        {/* Music overlay */}
        {activeStory.musicTitle && activeStory.musicStyle !== 'hidden' && (
          <div className="relative z-20 mt-4 px-4">
            {activeStory.musicStyle === 'pill' && (
              <div className="inline-flex items-center gap-2 rounded-full border border-white/25 bg-black/55 px-3 py-1.5 text-white backdrop-blur-md">
                <Music className="h-3.5 w-3.5 text-[var(--gold)]" />
                <span className="text-[11px] font-semibold">{activeStory.musicTitle}</span>
                <span className="text-[10px] text-white/70">• {activeStory.musicArtist}</span>
              </div>
            )}
            {activeStory.musicStyle === 'vinyl' && (
              <div className="inline-flex items-center gap-2.5 rounded-2xl border border-[#f2c14e]/40 bg-black/60 p-2 pr-3.5 text-white backdrop-blur-md">
                <Disc3 className="h-8 w-8 animate-spin text-[#f2c14e]" style={{ animationDuration: '5s' }} />
                <div>
                  <p className="text-[11px] font-semibold">{activeStory.musicTitle}</p>
                  <p className="text-[10px] text-white/70">{activeStory.musicArtist}</p>
                </div>
              </div>
            )}
            {activeStory.musicStyle === 'card' && (
              <div className="max-w-[230px] rounded-2xl border border-white/20 bg-black/60 p-3 text-white backdrop-blur-md">
                <div className="flex items-center gap-2">
                  <Music className="h-4 w-4 text-[#f2c14e]" />
                  <p className="truncate text-xs font-semibold">{activeStory.musicTitle}</p>
                </div>
                <p className="mt-0.5 truncate text-[10px] text-white/70">{activeStory.musicArtist}</p>
                {activeStory.musicLyricLine && (
                  <p className="mt-1.5 italic text-[10px] text-[#ffe58f]">&ldquo;{activeStory.musicLyricLine}&rdquo;</p>
                )}
              </div>
            )}
            {activeStory.musicStyle === 'lyrics' && (
              <div className="py-2 text-center text-white drop-shadow-lg">
                <p className="font-display text-lg font-semibold italic text-[#ffe58f]">
                  &ldquo;{activeStory.musicLyricLine || activeStory.musicTitle}&rdquo;
                </p>
                <p className="mt-0.5 text-[10px] uppercase tracking-widest text-white/80">
                  {activeStory.musicTitle} — {activeStory.musicArtist}
                </p>
              </div>
            )}
          </div>
        )}

        {/* Bottom area */}
        <div className="relative z-20 mt-auto space-y-3 p-4">
          <div className="space-y-1 text-white">
            <span className="inline-block rounded-full bg-[#f2c14e]/25 px-2.5 py-0.5 text-[10px] font-semibold text-[#ffe58f] backdrop-blur">
              {activeStory.moodTag}
            </span>
            <p className="text-sm font-medium leading-snug drop-shadow">{activeStory.caption}</p>
          </div>

          {activeStory.replies.length > 0 && (
            <div className="max-h-20 space-y-1 overflow-y-auto">
              {activeStory.replies.slice(-2).map((rep, idx) => (
                <div key={idx} className="rounded-xl bg-black/50 px-2.5 py-1 text-[11px] text-white backdrop-blur">
                  <span className="font-semibold text-[#f2c14e]">{rep.name}: </span>
                  {rep.message}
                </div>
              ))}
            </div>
          )}

          <div className="flex items-center justify-between gap-1">
            {STORY_QUICK_EMOJIS.map((emoji) => (
              <button
                key={emoji}
                type="button"
                onClick={() => onReact(activeStory.id, emoji)}
                className="flex h-8 w-8 items-center justify-center rounded-full bg-white/15 text-base backdrop-blur transition hover:scale-110 hover:bg-white/25"
              >
                {emoji}
              </button>
            ))}
            <button
              type="button"
              onClick={() => onToggleLike(activeStory.id)}
              className={`flex h-8 items-center gap-1 rounded-full px-3 text-xs font-semibold backdrop-blur transition ${
                liked ? 'bg-red-500/80 text-white' : 'bg-white/15 text-white'
              }`}
            >
              <Heart className={`h-3.5 w-3.5 ${liked ? 'fill-current' : ''}`} />
              {activeStory.likedByUids.length}
            </button>
          </div>

          <form onSubmit={handleSendReply} className="flex items-center gap-2">
            <input
              value={replyText}
              onChange={(e) => setReplyText(e.target.value)}
              placeholder={`Reply to ${activeGroup.authorName}...`}
              className="flex-1 rounded-full border border-white/25 bg-black/55 px-4 py-2 text-xs text-white placeholder-white/60 backdrop-blur outline-none focus:border-[#f2c14e]"
            />
            <button
              type="submit"
              className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-[#f2c14e] text-[#0c0a06]"
              aria-label="Send reply"
            >
              <Send className="h-4 w-4" />
            </button>
          </form>
        </div>
      </div>
    </div>
  );
};
