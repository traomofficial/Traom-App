import React, { useEffect, useMemo, useState } from 'react';
import {
  CheckCheck,
  Edit3,
  MessageCirclePlus,
  Reply,
  Search,
  Send,
  Trash2,
  X,
} from 'lucide-react';
import {
  ConfirmDialog,
  TraomAvatarBadge,
  TraomCard,
  TraomEmptyState,
  TraomTopBar,
} from '../components/TraomUI';
import { useTraomStore } from '../store/useTraomStore';
import { DirectChatMessage } from '../types/traom';
import { buildDirectChatId, formatRelativeTime, formatTimeLabel } from '../utils/formatters';

export const DirectMessagesInboxScreen: React.FC<{
  onOpenChat: (peerUid: string, peerName: string) => void;
  onOpenTravelCircle: () => void;
}> = ({ onOpenChat, onOpenTravelCircle }) => {
  const { state } = useTraomStore();
  const [query, setQuery] = useState('');

  const threads = useMemo(() => {
    const uid = state.currentUserId;
    return state.directThreads
      .filter((t) => (!uid || t.participantUids.includes(uid)) && (!uid || !t.hiddenForUids.includes(uid)))
      .filter((t) => {
        const peerUid = t.participantUids.find((p) => p !== uid) || t.participantUids[0];
        const peerName = t.participantNames[peerUid] || 'Traveler';
        return !query.trim() || peerName.toLowerCase().includes(query.toLowerCase()) || t.lastMessage.toLowerCase().includes(query.toLowerCase());
      })
      .sort((a, b) => b.lastMessageAt - a.lastMessageAt);
  }, [state.directThreads, state.currentUserId, query]);

  return (
    <div className="pb-28">
      <TraomTopBar
        title="Direct Messages"
        subtitle="Private 1:1 chats with your travel circle"
        right={
          <button
            type="button"
            onClick={onOpenTravelCircle}
            className="traom-pill inline-flex items-center gap-1 rounded-xl px-2.5 py-1.5 text-[11px] font-semibold text-[var(--gold)]"
          >
            <MessageCirclePlus className="h-3.5 w-3.5" />
            New
          </button>
        }
      />

      <div className="mx-auto max-w-2xl space-y-3 px-4 pt-2">
        <div className="flex items-center gap-2 rounded-xl border border-[var(--border)] bg-[var(--surface)] px-3 py-2">
          <Search className="h-4 w-4 text-[var(--text-secondary)]" />
          <input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search conversations..."
            className="w-full bg-transparent text-xs text-[var(--text-primary)] outline-none"
          />
        </div>

        {threads.length === 0 ? (
          <TraomEmptyState
            icon={<MessageCirclePlus className="h-6 w-6" />}
            title="No direct chats yet"
            description="Start a private conversation with anyone from your Travel Circle."
            action={
              <button
                type="button"
                onClick={onOpenTravelCircle}
                className="rounded-xl bg-[var(--gold)] px-4 py-2 text-xs font-semibold text-[var(--on-gold)]"
              >
                Find Travelers
              </button>
            }
          />
        ) : (
          <div className="space-y-2">
            {threads.map((th) => {
              const peerUid = th.participantUids.find((p) => p !== state.currentUserId) || th.participantUids[0];
              const peer = state.travelers.find((t) => t.uid === peerUid);
              const peerName = peer?.name || th.participantNames[peerUid] || 'Traveler';
              const unread = state.currentUserId ? th.unreadByUids.includes(state.currentUserId) : false;

              return (
                <TraomCard
                  key={th.id}
                  gold={unread}
                  onClick={() => onOpenChat(peerUid, peerName)}
                  className="flex w-full items-center justify-between gap-3 p-3.5"
                >
                  <div className="flex min-w-0 items-center gap-3">
                    <TraomAvatarBadge
                      name={peerName}
                      initials={peer?.avatarInitials}
                      photoBase64={peer?.photoBase64}
                      online={peer?.isOnline}
                      size="md"
                    />
                    <div className="min-w-0">
                      <p className="truncate text-sm font-semibold text-[var(--text-primary)]">{peerName}</p>
                      <p
                        className={`truncate text-xs ${
                          unread ? 'font-semibold text-[var(--gold-text)]' : 'text-[var(--text-secondary)]'
                        }`}
                      >
                        {th.lastMessage || 'No messages yet'}
                      </p>
                    </div>
                  </div>
                  <div className="flex shrink-0 flex-col items-end gap-1">
                    <span className="text-[10px] text-[var(--text-secondary)]">
                      {th.lastMessageAt ? formatRelativeTime(th.lastMessageAt) : ''}
                    </span>
                    {unread && <span className="h-2.5 w-2.5 rounded-full bg-[var(--gold)]" />}
                  </div>
                </TraomCard>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
};

export const DirectChatConversationScreen: React.FC<{
  peerUid: string;
  peerName: string;
  onBack: () => void;
}> = ({ peerUid, peerName, onBack }) => {
  const { state, sendDirectMessage, editDirectMessage, deleteDirectMessage, markDirectThreadRead, clearDirectThread } =
    useTraomStore();
  const uid = state.currentUserId || 'uid_arjun';
  const chatId = buildDirectChatId(uid, peerUid);

  const [text, setText] = useState('');
  const [replyTo, setReplyTo] = useState<DirectChatMessage | null>(null);
  const [editing, setEditing] = useState<DirectChatMessage | null>(null);
  const [clearOpen, setClearOpen] = useState(false);

  useEffect(() => {
    markDirectThreadRead(chatId);
  }, [chatId, markDirectThreadRead]);

  const messages = useMemo(
    () =>
      state.directMessages.filter(
        (m) => m.chatId === chatId && !m.deletedForUids.includes(uid),
      ),
    [state.directMessages, chatId, uid],
  );

  const handleSend = (e: React.FormEvent) => {
    e.preventDefault();
    if (!text.trim()) return;
    if (editing) {
      editDirectMessage(editing.id, text.trim());
      setEditing(null);
    } else {
      sendDirectMessage(peerUid, peerName, text.trim(), { replyTo: replyTo || undefined });
      setReplyTo(null);
    }
    setText('');
  };

  return (
    <div className="flex min-h-screen flex-col">
      <TraomTopBar
        title={peerName}
        subtitle="Direct Conversation"
        onBack={onBack}
        right={
          <button
            type="button"
            onClick={() => setClearOpen(true)}
            className="traom-icon-well flex h-9 w-9 items-center justify-center rounded-xl text-[var(--error-text)]"
            aria-label="Clear chat"
          >
            <Trash2 className="h-4 w-4" />
          </button>
        }
      />

      <div className="mx-auto flex w-full max-w-2xl flex-1 flex-col gap-2.5 px-4 pt-2 pb-28">
        {messages.length === 0 ? (
          <div className="py-16 text-center text-xs text-[var(--text-secondary)]">
            Say hello to {peerName} and start planning!
          </div>
        ) : (
          messages.map((msg) => {
            const isOwn = msg.senderId === uid;
            return (
              <div key={msg.id} className={`flex flex-col ${isOwn ? 'items-end' : 'items-start'}`}>
                <TraomCard
                  gold={isOwn}
                  className={`max-w-[84%] space-y-1 px-3.5 py-2.5 ${
                    isOwn ? 'rounded-br-md' : 'rounded-bl-md'
                  }`}
                >
                  {msg.replyToContent && (
                    <div className="rounded-lg border-l-2 border-[var(--gold)] bg-[var(--surface-inset)] px-2 py-1 text-[10px] text-[var(--text-secondary)]">
                      <span className="font-semibold text-[var(--text-primary)]">{msg.replyToSenderName}: </span>
                      {msg.replyToContent}
                    </div>
                  )}
                  <p
                    className={`text-xs leading-relaxed ${
                      msg.deletedForEveryone ? 'italic text-[var(--text-secondary)]' : 'text-[var(--text-primary)]'
                    }`}
                  >
                    {msg.content}
                  </p>
                  <div className="flex items-center justify-end gap-2 text-[9px] text-[var(--text-secondary)]">
                    {msg.edited && !msg.deletedForEveryone && <span>edited</span>}
                    <span>{formatTimeLabel(msg.createdAt)}</span>
                    {isOwn && <CheckCheck className="h-3 w-3 text-[var(--gold)]" />}
                    {!msg.deletedForEveryone && (
                      <>
                        <button type="button" onClick={() => setReplyTo(msg)} className="hover:text-[var(--gold)]">
                          <Reply className="h-3 w-3" />
                        </button>
                        {isOwn && (
                          <button
                            type="button"
                            onClick={() => {
                              setEditing(msg);
                              setText(msg.content);
                            }}
                            className="hover:text-[var(--gold)]"
                          >
                            <Edit3 className="h-3 w-3" />
                          </button>
                        )}
                        <button
                          type="button"
                          onClick={() => deleteDirectMessage(msg.id, isOwn)}
                          className="hover:text-[var(--error-text)]"
                        >
                          <Trash2 className="h-3 w-3" />
                        </button>
                      </>
                    )}
                  </div>
                </TraomCard>
              </div>
            );
          })
        )}
      </div>

      <div className="fixed right-0 bottom-0 left-0 z-30 border-t border-[var(--border)] bg-[var(--bg)]/95 px-4 py-3 backdrop-blur-md">
        <div className="mx-auto max-w-2xl space-y-2">
          {(replyTo || editing) && (
            <div className="flex items-center justify-between rounded-xl border border-[var(--border)] bg-[var(--surface)] px-3 py-1.5 text-[11px]">
              <span className="truncate text-[var(--text-secondary)]">
                {editing ? 'Editing message' : `Replying to ${replyTo?.senderName}`}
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
              placeholder={`Message ${peerName}...`}
              className="flex-1 rounded-full border border-[var(--border)] bg-[var(--surface)] px-4 py-2.5 text-xs text-[var(--text-primary)] outline-none focus:border-[var(--gold)]"
            />
            <button
              type="submit"
              disabled={!text.trim()}
              className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-[var(--gold)] text-[var(--on-gold)] disabled:opacity-40"
              aria-label="Send"
            >
              <Send className="h-4 w-4" />
            </button>
          </form>
        </div>
      </div>

      <ConfirmDialog
        open={clearOpen}
        title="Clear Conversation?"
        message={`This removes all messages in your chat with ${peerName} from your view.`}
        confirmLabel="Clear"
        danger
        onConfirm={() => clearDirectThread(chatId)}
        onClose={() => setClearOpen(false)}
      />
    </div>
  );
};
