import React, { useMemo, useState } from 'react';
import { LegalConsentGate } from './components/LegalConsentGate';
import { SignInScreen } from './components/SignInScreen';
import { AddStoryDialog, StoryViewerScreen } from './components/StoryModals';
import {
  AmbientBackdrop,
  BroadcastBanner,
  MaintenanceScreen,
  TraomFloatingBottomBar,
  TraomToast,
} from './components/TraomUI';
import { TravelCircleDialog, TravelerMiniProfileDialog } from './components/TravelDialogs';
import { BudgetEstimatorScreen } from './screens/BudgetEstimatorScreen';
import { CommunityChatScreen } from './screens/CommunityChatScreen';
import { CreateGroupScreen } from './screens/CreateGroupScreen';
import { DirectChatConversationScreen, DirectMessagesInboxScreen } from './screens/DirectMessagesScreen';
import { ExploreScreen } from './screens/ExploreScreen';
import { FeedbackScreen } from './screens/FeedbackScreen';
import { HomeDashboardScreen } from './screens/HomeDashboardScreen';
import { LiveLocationScreen } from './screens/LiveLocationScreen';
import { NotificationsCenterScreen } from './screens/NotificationsCenterScreen';
import { OwnerAdminCommandCenterScreen } from './screens/OwnerAdminCommandCenterScreen';
import { ProfileSettingsScreen } from './screens/ProfileSettingsScreen';
import { SharedWalletScreen } from './screens/SharedWalletScreen';
import { TripDetailsScreen } from './screens/TripDetailsScreen';
import { TripGroupChatScreen } from './screens/TripGroupChatScreen';
import { TripsScreen } from './screens/TripsScreen';
import { useTraomStore } from './store/useTraomStore';
import { AppRoute, BottomNavTab, LEGAL_POLICY_VERSION, TravelStory } from './types/traom';
import { isTripPastEndDate } from './utils/formatters';

export const App: React.FC = () => {
  const {
    state,
    currentProfile,
    adminRole,
    toastMessage,
    showToast,
    acceptLegalConsent,
    signIn,
    publishStory,
    markStoryViewed,
    toggleStoryLike,
    addStoryReaction,
    addStoryReply,
    deleteStory,
    reportContent,
    followUser,
    unfollowUser,
    acceptFollowRequest,
    declineFollowRequest,
    blockUser,
    unblockUser,
  } = useTraomStore();

  const [route, setRoute] = useState<AppRoute>({ name: 'home' });
  const [addStoryOpen, setAddStoryOpen] = useState(false);
  const [circleTab, setCircleTab] = useState<'followers' | 'following' | 'requests' | 'find' | null>(null);
  const [miniProfileUid, setMiniProfileUid] = useState<string | null>(null);

  const myUid = state.currentUserId || 'uid_arjun';

  const storyGroups = useMemo(() => {
    const blocked = new Set(currentProfile?.blockedUids || []);
    const active = state.stories
      .filter((s) => s.expiresAt > Date.now() && !blocked.has(s.authorId))
      .sort((a, b) => b.createdAt - a.createdAt);

    const map = new Map<
      string,
      { authorId: string; authorName: string; authorInitials: string; stories: TravelStory[]; hasUnseen: boolean }
    >();
    active.forEach((st) => {
      const existing = map.get(st.authorId);
      const unseen = !st.viewedByUids.includes(myUid);
      if (existing) {
        existing.stories.push(st);
        existing.hasUnseen = existing.hasUnseen || unseen;
      } else {
        map.set(st.authorId, {
          authorId: st.authorId,
          authorName: st.authorName,
          authorInitials: st.authorInitials,
          stories: [st],
          hasUnseen: unseen,
        });
      }
    });
    return Array.from(map.values());
  }, [state.stories, currentProfile?.blockedUids, myUid]);

  const unreadChats = useMemo(
    () =>
      state.directThreads.filter(
        (t) => t.participantUids.includes(myUid) && t.unreadByUids.includes(myUid),
      ).length,
    [state.directThreads, myUid],
  );

  const unreadNotifications = useMemo(() => {
    const seen = new Set(state.seenNotificationIds);
    const invCount = state.pendingInvites.filter(
      (i) => i.status === 'pending' && i.recipientUid === myUid && !seen.has(`inv_${i.id}`),
    ).length;
    const folCount = state.follows.filter(
      (f) => f.followingUid === myUid && f.status === 'pending' && !seen.has(`fol_${f.id}`),
    ).length;
    const overdueCount = state.trips.filter(
      (t) => t.memberUids.includes(myUid) && isTripPastEndDate(t) && !seen.has(`ovd_${t.id}`),
    ).length;
    const locCount = state.locationRequests.filter(
      (r) => r.targetUid === myUid && !seen.has(`loc_${r.id}`),
    ).length;
    return invCount + folCount + unreadChats + overdueCount + locCount;
  }, [state, myUid, unreadChats]);

  if (state.legalAcceptedVersion !== LEGAL_POLICY_VERSION) {
    return (
      <>
        <LegalConsentGate
          onAccept={acceptLegalConsent}
          onCopyEmail={() => showToast('Support email copied')}
        />
        <TraomToast message={toastMessage} />
      </>
    );
  }

  if (!state.currentUserId) {
    return (
      <>
        <SignInScreen
          onSignIn={(name, email) => {
            signIn(name, email);
            setRoute({ name: 'home' });
          }}
          onCopyEmail={() => showToast('Support email copied')}
        />
        <TraomToast message={toastMessage} />
      </>
    );
  }

  if (state.runtimeControls.maintenanceMode && route.name !== 'owner_command_center') {
    return (
      <>
        <AmbientBackdrop />
        <MaintenanceScreen
          message={state.runtimeControls.maintenanceMessage}
          canBypass={adminRole !== 'NONE'}
          onOpenAdmin={() => setRoute({ name: 'owner_command_center' })}
        />
        <TraomToast message={toastMessage} />
      </>
    );
  }

  const activeTab: BottomNavTab | null =
    route.name === 'home'
      ? 'HOME'
      : route.name === 'trips'
        ? 'TRIPS'
        : route.name === 'direct_messages'
          ? 'CHATS'
          : route.name === 'community'
            ? 'COMMUNITY'
            : route.name === 'profile'
              ? 'PROFILE'
              : null;

  const handleSelectTab = (tab: BottomNavTab) => {
    if (tab === 'HOME') setRoute({ name: 'home' });
    else if (tab === 'TRIPS') setRoute({ name: 'trips' });
    else if (tab === 'CHATS') setRoute({ name: 'direct_messages' });
    else if (tab === 'COMMUNITY') setRoute({ name: 'community' });
    else setRoute({ name: 'profile' });
  };

  const miniTraveler = miniProfileUid ? state.travelers.find((t) => t.uid === miniProfileUid) || null : null;
  const isFollowingMini = miniTraveler
    ? state.follows.some((f) => f.followerUid === myUid && f.followingUid === miniTraveler.uid)
    : false;
  const isBlockedMini = miniTraveler ? (currentProfile?.blockedUids || []).includes(miniTraveler.uid) : false;

  return (
    <div className="relative min-h-screen bg-[var(--bg)] text-[var(--text-primary)]">
      <AmbientBackdrop />
      <div className="relative z-10">
        {activeTab && <BroadcastBanner controls={state.runtimeControls} />}

        {route.name === 'home' && (
          <HomeDashboardScreen
            unreadNotifications={unreadNotifications}
            storyGroups={storyGroups}
            onNavigate={setRoute}
            onOpenAddStory={() => setAddStoryOpen(true)}
          />
        )}

        {route.name === 'trips' && <TripsScreen onNavigate={setRoute} />}

        {route.name === 'create_group' && (
          <CreateGroupScreen
            prefill={route}
            onBack={() => setRoute({ name: 'trips' })}
            onCreated={(tripId) => setRoute({ name: 'trip_details', tripId })}
          />
        )}

        {route.name === 'trip_details' && (
          <TripDetailsScreen
            tripId={route.tripId}
            onBack={() => setRoute({ name: 'trips' })}
            onNavigate={setRoute}
          />
        )}

        {route.name === 'trip_chat' && (
          <TripGroupChatScreen
            tripId={route.tripId}
            onBack={() => setRoute({ name: 'trip_details', tripId: route.tripId })}
          />
        )}

        {route.name === 'shared_wallet' && (
          <SharedWalletScreen
            tripId={route.tripId}
            initialExpensesMode={route.expensesMode ?? true}
            onBack={() => setRoute({ name: 'trip_details', tripId: route.tripId })}
          />
        )}

        {route.name === 'live_location' && (
          <LiveLocationScreen
            tripId={route.tripId}
            onBack={() => setRoute({ name: 'trip_details', tripId: route.tripId })}
          />
        )}

        {route.name === 'budget_estimator' && (
          <BudgetEstimatorScreen
            initialDestination={route.destination}
            onBack={() => setRoute({ name: 'home' })}
            onNavigate={setRoute}
          />
        )}

        {route.name === 'explore' && (
          <ExploreScreen onBack={() => setRoute({ name: 'home' })} onNavigate={setRoute} />
        )}

        {route.name === 'community' && (
          <CommunityChatScreen onOpenTraveler={(uid) => setMiniProfileUid(uid)} />
        )}

        {route.name === 'direct_messages' && (
          <DirectMessagesInboxScreen
            onOpenChat={(peerUid, peerName) => setRoute({ name: 'direct_chat', peerUid, peerName })}
            onOpenTravelCircle={() => setCircleTab('find')}
          />
        )}

        {route.name === 'direct_chat' && (
          <DirectChatConversationScreen
            peerUid={route.peerUid}
            peerName={route.peerName}
            onBack={() => setRoute({ name: 'direct_messages' })}
          />
        )}

        {route.name === 'profile' && (
          <ProfileSettingsScreen
            onNavigate={setRoute}
            onOpenCircle={(tab) => setCircleTab(tab)}
          />
        )}

        {route.name === 'notifications' && (
          <NotificationsCenterScreen onBack={() => setRoute({ name: 'home' })} onNavigate={setRoute} />
        )}

        {route.name === 'feedback' && <FeedbackScreen onBack={() => setRoute({ name: 'home' })} />}

        {route.name === 'owner_command_center' && (
          <OwnerAdminCommandCenterScreen onBack={() => setRoute({ name: 'profile' })} />
        )}

        {route.name === 'story_viewer' && (
          <StoryViewerScreen
            groups={storyGroups}
            initialGroupIndex={route.authorGroupIndex}
            currentUserId={myUid}
            onClose={() => setRoute({ name: 'home' })}
            onMarkViewed={markStoryViewed}
            onToggleLike={toggleStoryLike}
            onReact={addStoryReaction}
            onReply={addStoryReply}
            onDelete={deleteStory}
            onReport={(st) =>
              reportContent('travel_story', st.id, st.authorId, st.authorName, 'Inappropriate or Explicit Content', st.caption)
            }
          />
        )}

        {activeTab && (
          <TraomFloatingBottomBar
            activeTab={activeTab}
            onSelect={handleSelectTab}
            unreadChats={unreadChats}
          />
        )}
      </div>

      <AddStoryDialog open={addStoryOpen} onClose={() => setAddStoryOpen(false)} onPublish={publishStory} />

      {circleTab && (
        <TravelCircleDialog
          open={true}
          initialTab={circleTab}
          currentUserId={myUid}
          travelers={state.travelers}
          follows={state.follows}
          onClose={() => setCircleTab(null)}
          onFollow={followUser}
          onUnfollow={unfollowUser}
          onAcceptRequest={acceptFollowRequest}
          onDeclineRequest={declineFollowRequest}
          onMessagePeer={(peerUid, peerName) => setRoute({ name: 'direct_chat', peerUid, peerName })}
          onOpenTraveler={(uid) => {
            setCircleTab(null);
            setMiniProfileUid(uid);
          }}
        />
      )}

      <TravelerMiniProfileDialog
        traveler={miniTraveler}
        isFollowing={isFollowingMini}
        isBlocked={isBlockedMini}
        onClose={() => setMiniProfileUid(null)}
        onFollowToggle={() => {
          if (!miniTraveler) return;
          if (isFollowingMini) unfollowUser(miniTraveler.uid);
          else followUser(miniTraveler.uid, miniTraveler.name);
        }}
        onMessage={() => {
          if (!miniTraveler) return;
          setRoute({ name: 'direct_chat', peerUid: miniTraveler.uid, peerName: miniTraveler.name });
        }}
        onBlockToggle={() => {
          if (!miniTraveler) return;
          if (isBlockedMini) unblockUser(miniTraveler.uid);
          else blockUser(miniTraveler.uid);
        }}
      />

      <TraomToast message={toastMessage} />
    </div>
  );
};

export default App;
