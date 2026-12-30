import React, { createContext, useContext, useEffect, useState, useCallback, useMemo } from 'react';
import {
  AdminAuditLogEntry,
  AdminRoleCode,
  AdminRuntimeControls,
  AdminTeamMember,
  APP_OWNER_EMAIL,
  APP_OWNER_PUBLIC_ALIAS,
  AppReleaseConfig,
  BudgetEstimate,
  COMMUNITY_POST_TTL_MILLIS,
  CommunityPost,
  ContentSafetyReport,
  CoverKey,
  CurrencyCode,
  DataStorePolicyConfig,
  DirectChatMessage,
  DirectChatThread,
  LEGAL_POLICY_VERSION,
  LiveLocation,
  LiveLocationRequest,
  PackingItem,
  PendingTripInvite,
  SavedItinerary,
  STARTER_PACKING_ITEMS,
  STORY_TTL_MILLIS,
  StoryMoodTag,
  StoryMusicStyle,
  TravelerBadge,
  TravelStory,
  Trip,
  TripExpense,
  TripMemory,
  TripMessage,
  TripType,
  UserFeedback,
  UserFollow,
  UserProfile,
  WalletTransaction,
} from '../types/traom';
import {
  buildDirectChatId,
  buildUpdatedPollVotes,
  generateInviteCode,
  getInitials,
  isAppOwnerEmail,
  resolveDisplayName,
} from '../utils/formatters';
import { COMMUNITY_BAN_DURATION_MS, inspectCommunityText } from '../utils/moderation';

const STORAGE_KEY = 'traom_web_state_v2';

export interface TraomState {
  isDark: boolean;
  legalAcceptedVersion: string;
  currentUserId: string | null;
  profiles: Record<string, UserProfile>;
  travelers: TravelerBadge[];
  trips: Trip[];
  pendingInvites: PendingTripInvite[];
  tripMessages: TripMessage[];
  packingItems: PackingItem[];
  expenses: TripExpense[];
  walletTransactions: WalletTransaction[];
  locations: LiveLocation[];
  locationRequests: LiveLocationRequest[];
  tripMemories: TripMemory[];
  budgetEstimates: BudgetEstimate[];
  savedItineraries: SavedItinerary[];
  communityPosts: CommunityPost[];
  stories: TravelStory[];
  feedbackList: UserFeedback[];
  follows: UserFollow[];
  directThreads: DirectChatThread[];
  directMessages: DirectChatMessage[];
  seenNotificationIds: string[];
  dataPolicy: DataStorePolicyConfig;
  runtimeControls: AdminRuntimeControls;
  auditLogs: AdminAuditLogEntry[];
  teamMembers: AdminTeamMember[];
  safetyReports: ContentSafetyReport[];
  appReleaseConfig: AppReleaseConfig;
}

function buildSeedState(): TraomState {
  const now = Date.now();
  const day = 86400000;
  const hour = 3600000;

  const isoDate = (offsetDays: number) => {
    const d = new Date(now + offsetDays * day);
    return d.toLocaleDateString('en-US', { month: 'short', day: 'numeric' });
  };

  const uSelf = 'uid_arjun';
  const uRhea = 'uid_rhea';
  const uKabir = 'uid_kabir';
  const uMeera = 'uid_meera';
  const uDev = 'uid_dev';

  const travelers: TravelerBadge[] = [
    {
      id: uSelf,
      uid: uSelf,
      name: 'Arjun Verma',
      traomId: 'TBB-01',
      avatarInitials: 'AV',
      status: 'Chasing Himalayan sunrises & coastal roads',
      photoBase64: '',
      coverPhotoBase64: '',
      featuredDestination: 'Manali & Solang',
      discoverable: true,
      isOnline: true,
      lastActiveAt: now,
      createdAt: now - 60 * day,
    },
    {
      id: uRhea,
      uid: uRhea,
      name: 'Rhea Kapoor',
      traomId: 'TBB-02',
      avatarInitials: 'RK',
      status: 'Planning Goa beach cafes & cliff sunsets',
      photoBase64: '',
      coverPhotoBase64: '',
      featuredDestination: 'North Goa Beaches',
      discoverable: true,
      isOnline: true,
      lastActiveAt: now - 2 * 60000,
      createdAt: now - 55 * day,
    },
    {
      id: uKabir,
      uid: uKabir,
      name: 'Kabir Mehta',
      traomId: 'TBB-03',
      avatarInitials: 'KM',
      status: 'Roadtrips, Royal Enfield & filter coffee',
      photoBase64: '',
      coverPhotoBase64: '',
      featuredDestination: 'Leh & Nubra Valley',
      discoverable: true,
      isOnline: false,
      lastActiveAt: now - 35 * 60000,
      createdAt: now - 48 * day,
    },
    {
      id: uMeera,
      uid: uMeera,
      name: 'Meera Nair',
      traomId: 'TBB-04',
      avatarInitials: 'MN',
      status: 'Heritage trails, temples & regional food',
      photoBase64: '',
      coverPhotoBase64: '',
      featuredDestination: 'Udaipur City of Lakes',
      discoverable: true,
      isOnline: true,
      lastActiveAt: now - 4 * 60000,
      createdAt: now - 42 * day,
    },
    {
      id: uDev,
      uid: uDev,
      name: 'Devansh Sharma',
      traomId: 'TBB-05',
      avatarInitials: 'DS',
      status: 'Always down for weekend treks',
      photoBase64: '',
      coverPhotoBase64: '',
      featuredDestination: 'Rishikesh Ganga Adventure',
      discoverable: true,
      isOnline: false,
      lastActiveAt: now - 3 * hour,
      createdAt: now - 30 * day,
    },
  ];

  const profiles: Record<string, UserProfile> = {
    [uSelf]: {
      id: uSelf,
      uid: uSelf,
      name: 'Arjun Verma',
      traomId: 'TBB-01',
      email: 'arjun.verma@traom.in',
      phone: '+91 98110 44210',
      age: '26',
      gender: 'Male',
      featuredDestination: 'Manali & Solang',
      featuredPhotoUrl: '',
      avatarInitials: 'AV',
      status: 'Chasing Himalayan sunrises & coastal roads',
      photoBase64: '',
      coverPhotoBase64: '',
      upiId: 'arjun.verma@okaxis',
      emergencyContact: '+91 98110 00102',
      travelStyles: ['Mountains', 'Roadtrip', 'Food'],
      discoverable: true,
      communityBanUntilMillis: 0,
      blockedUids: [],
      createdAt: now - 60 * day,
      updatedAt: now - day,
    },
  };

  const tripManali: Trip = {
    id: 'trip_manali_2026',
    name: 'Manali Winter Crew',
    destination: 'Manali & Solang',
    startDate: isoDate(-1),
    endDate: isoDate(4),
    tripType: 'mountains',
    currency: 'INR',
    coverKey: 'mountains',
    photoBase64: '',
    createdBy: uSelf,
    inviteCode: 'MNL84K',
    memberUids: [uSelf, uRhea, uKabir, uMeera],
    adminUids: [uSelf, uRhea],
    shareLiveLocation: true,
    adminOnlyChat: false,
    status: 'active',
    estimatedBudget: 36000,
    pinnedItinerarySteps: [
      'Day 1 • Old Manali riverside cafe & Hidimba Temple walk',
      'Day 2 • Solang Valley snow ridge & Atal Tunnel drive to Sissu',
      'Day 3 • Vashisht hot springs & Mall Road farewell dinner',
    ],
    sharedAlbumUrl: 'https://photos.google.com',
    createdAt: now - 10 * day,
    updatedAt: now - 2 * hour,
  };

  const tripGoa: Trip = {
    id: 'trip_goa_2027',
    name: 'Goa Cliff & Waves',
    destination: 'North Goa Beaches',
    startDate: isoDate(12),
    endDate: isoDate(16),
    tripType: 'coast',
    currency: 'INR',
    coverKey: 'coast',
    photoBase64: '',
    createdBy: uRhea,
    inviteCode: 'GOA29X',
    memberUids: [uSelf, uRhea, uDev],
    adminUids: [uRhea, uSelf],
    shareLiveLocation: true,
    adminOnlyChat: false,
    status: 'active',
    estimatedBudget: 31500,
    pinnedItinerarySteps: [
      'Day 1 • Fontainhas pastel lanes & Chapora sunset cliff',
      'Day 2 • Morjim & Ashwem scooter beach hop',
    ],
    sharedAlbumUrl: '',
    createdAt: now - 6 * day,
    updatedAt: now - day,
  };

  const tripUdaipur: Trip = {
    id: 'trip_udaipur_done',
    name: 'Udaipur Royal Weekend',
    destination: 'Udaipur City of Lakes',
    startDate: 'Nov 14',
    endDate: 'Nov 17',
    tripType: 'city',
    currency: 'INR',
    coverKey: 'hero',
    photoBase64: '',
    createdBy: uMeera,
    inviteCode: 'UDR77P',
    memberUids: [uSelf, uMeera, uKabir],
    adminUids: [uMeera],
    shareLiveLocation: false,
    adminOnlyChat: false,
    status: 'completed',
    estimatedBudget: 28000,
    pinnedItinerarySteps: ['Pichola sunset boat ride', 'Sajjangarh Monsoon Palace'],
    sharedAlbumUrl: '',
    createdAt: now - 45 * day,
    updatedAt: now - 40 * day,
  };

  const trips = [tripManali, tripGoa, tripUdaipur];

  const expenses: TripExpense[] = [
    {
      id: 'exp_1',
      tripId: tripManali.id,
      title: 'Zostel Old Manali Dorm & Cottages',
      category: 'Stay',
      amount: 12800,
      currency: 'INR',
      paidByUid: uSelf,
      paidByName: 'Arjun Verma',
      splitAmongUids: [uSelf, uRhea, uKabir, uMeera],
      settledByUids: [],
      createdBy: uSelf,
      receiptBase64: '',
      linkedTxId: '',
      createdAt: now - 26 * hour,
    },
    {
      id: 'exp_2',
      tripId: tripManali.id,
      title: 'Volvo AC Sleeper Tickets',
      category: 'Travel',
      amount: 6400,
      currency: 'INR',
      paidByUid: uRhea,
      paidByName: 'Rhea Kapoor',
      splitAmongUids: [uSelf, uRhea, uKabir, uMeera],
      settledByUids: [],
      createdBy: uRhea,
      receiptBase64: '',
      linkedTxId: '',
      createdAt: now - 22 * hour,
    },
    {
      id: 'exp_3',
      tripId: tripManali.id,
      title: 'Cafe 1947 Dinner & Trout Platter',
      category: 'Food',
      amount: 3200,
      currency: 'INR',
      paidByUid: uKabir,
      paidByName: 'Kabir Mehta',
      splitAmongUids: [uSelf, uRhea, uKabir, uMeera],
      settledByUids: [],
      createdBy: uKabir,
      receiptBase64: '',
      linkedTxId: '',
      createdAt: now - 8 * hour,
    },
    {
      id: 'exp_4',
      tripId: tripManali.id,
      title: 'Solang Ropeway Passes',
      category: 'Activity',
      amount: 2400,
      currency: 'INR',
      paidByUid: uMeera,
      paidByName: 'Meera Nair',
      splitAmongUids: [uSelf, uRhea, uKabir, uMeera],
      settledByUids: [],
      createdBy: uMeera,
      receiptBase64: '',
      linkedTxId: '',
      createdAt: now - 3 * hour,
    },
  ];

  const walletTransactions: WalletTransaction[] = [
    {
      id: 'tx_1',
      tripId: tripManali.id,
      txType: 'TOP_UP',
      paymentChannel: 'SHARED_POOL',
      title: 'Initial crew pool deposit',
      category: 'Pool',
      amount: 2000,
      currency: 'INR',
      actorUid: uKabir,
      actorName: 'Kabir Mehta',
      payeeName: 'Crew Pool',
      payeeUpiId: '',
      counterpartyUid: '',
      referenceCode: 'TRM-9821',
      status: 'COMPLETED',
      createdAt: now - 28 * hour,
    },
    {
      id: 'tx_2',
      tripId: tripManali.id,
      txType: 'SETTLEMENT',
      paymentChannel: 'UPI_GATEWAY',
      title: 'Partial split settle-up',
      category: 'Settlement',
      amount: 1000,
      currency: 'INR',
      actorUid: uMeera,
      actorName: 'Meera Nair',
      payeeName: 'Arjun Verma',
      payeeUpiId: 'arjun.verma@okaxis',
      counterpartyUid: uSelf,
      referenceCode: 'UPI-4410',
      status: 'COMPLETED',
      createdAt: now - 5 * hour,
    },
  ];

  const packingItems: PackingItem[] = [
    { id: 'pk_1', tripId: tripManali.id, title: 'Thermal layers & fleece jacket', category: 'Clothing', packed: true, assignedToUid: uSelf, assignedToName: 'Arjun Verma', createdBy: uSelf, createdAt: now - 4 * day },
    { id: 'pk_2', tripId: tripManali.id, title: 'GoPro & spare batteries', category: 'Gear', packed: true, assignedToUid: uKabir, assignedToName: 'Kabir Mehta', createdBy: uKabir, createdAt: now - 3 * day },
    { id: 'pk_3', tripId: tripManali.id, title: 'Government ID & Volvo tickets', category: 'Documents', packed: false, assignedToUid: uRhea, assignedToName: 'Rhea Kapoor', createdBy: uRhea, createdAt: now - 2 * day },
    { id: 'pk_4', tripId: tripManali.id, title: 'First-Aid kit & altitude meds', category: 'Health', packed: false, assignedToUid: uMeera, assignedToName: 'Meera Nair', createdBy: uMeera, createdAt: now - day },
  ];

  const tripMessages: TripMessage[] = [
    {
      id: 'tm_1',
      tripId: tripManali.id,
      senderId: uRhea,
      senderName: 'Rhea Kapoor',
      senderInitials: 'RK',
      content: 'Volvo tickets are confirmed! Boarding from Majnu Ka Tila at 8:30 PM.',
      messageType: 'text',
      seenByUids: [uSelf, uRhea, uKabir, uMeera],
      edited: false,
      createdAt: now - 24 * hour,
    },
    {
      id: 'tm_2',
      tripId: tripManali.id,
      senderId: uSelf,
      senderName: 'Arjun Verma',
      senderInitials: 'AV',
      content: 'Where should we head first after crossing Atal Tunnel?',
      messageType: 'poll',
      seenByUids: [uSelf, uRhea, uKabir, uMeera],
      edited: false,
      pollOptions: ['Sissu Waterfall', 'Keylong Monastery', 'Koksar Snow Point'],
      pollVotes: [`${uSelf}::0`, `${uRhea}::0`, `${uKabir}::2`],
      createdAt: now - 6 * hour,
    },
    {
      id: 'tm_3',
      tripId: tripManali.id,
      senderId: uMeera,
      senderName: 'Meera Nair',
      senderInitials: 'MN',
      content: 'Just logged the Solang ropeway passes in Expenses. See you all at the cafe!',
      messageType: 'text',
      seenByUids: [uSelf, uMeera, uRhea],
      edited: false,
      createdAt: now - 2 * hour,
    },
  ];

  const locations: LiveLocation[] = [
    { id: 'loc_1', tripId: tripManali.id, uid: uSelf, displayName: 'Arjun Verma', latitude: 32.2485, longitude: 77.1862, accuracyMeters: 12, isSharing: true, updatedAt: now - 60000 },
    { id: 'loc_2', tripId: tripManali.id, uid: uRhea, displayName: 'Rhea Kapoor', latitude: 32.2561, longitude: 77.1805, accuracyMeters: 18, isSharing: true, updatedAt: now - 120000 },
    { id: 'loc_3', tripId: tripManali.id, uid: uKabir, displayName: 'Kabir Mehta', latitude: 32.2392, longitude: 77.1945, accuracyMeters: 15, isSharing: true, updatedAt: now - 180000 },
    { id: 'loc_4', tripId: tripManali.id, uid: uMeera, displayName: 'Meera Nair', latitude: 32.244, longitude: 77.172, accuracyMeters: 22, isSharing: true, updatedAt: now - 240000 },
  ];

  const pendingInvites: PendingTripInvite[] = [
    {
      id: 'inv_rishikesh',
      tripId: 'trip_rishikesh_invite',
      tripName: 'Rishikesh Rafting Weekend',
      destination: 'Rishikesh Ganga Adventure',
      startDate: isoDate(20),
      endDate: isoDate(22),
      tripType: 'adventure',
      senderUid: uDev,
      senderName: 'Devansh Sharma',
      recipientUid: uSelf,
      recipientName: 'Arjun Verma',
      status: 'pending',
      createdAt: now - 3 * hour,
    },
  ];

  const stories: TravelStory[] = [
    {
      id: 'st_1',
      authorId: uRhea,
      authorName: 'Rhea Kapoor',
      authorInitials: 'RK',
      location: 'Old Manali',
      caption: 'Golden pine light right outside the cafe balcony today.',
      moodTag: 'Scenic',
      coverKey: 'mountains',
      photoBase64: '',
      musicTitle: 'Ilahi',
      musicArtist: 'Arijit Singh, Pritam',
      musicStyle: 'pill',
      musicLyricLine: 'Shaamein malang si, raatein surang si...',
      viewedByUids: [],
      likedByUids: [uKabir, uMeera],
      reactions: [{ uid: uMeera, name: 'Meera Nair', emoji: '🔥', timestampMillis: now - 40 * 60000 }],
      replies: [{ uid: uKabir, name: 'Kabir Mehta', message: 'Save us a table by the river!', timestampMillis: now - 25 * 60000 }],
      createdAt: now - 2 * hour,
      expiresAt: now + 22 * hour,
    },
    {
      id: 'st_2',
      authorId: uKabir,
      authorName: 'Kabir Mehta',
      authorInitials: 'KM',
      location: 'Chapora Cliff, Goa',
      caption: 'Still dreaming about this Arabian Sea horizon.',
      moodTag: 'Roadtrip',
      coverKey: 'coast',
      photoBase64: '',
      musicTitle: 'Safarnama',
      musicArtist: 'Lucky Ali, A.R. Rahman',
      musicStyle: 'vinyl',
      musicLyricLine: 'O safarnama, sawaalon ka safarnama...',
      viewedByUids: [uSelf],
      likedByUids: [uSelf, uRhea],
      reactions: [],
      replies: [],
      createdAt: now - 5 * hour,
      expiresAt: now + 19 * hour,
    },
    {
      id: 'st_3',
      authorId: uMeera,
      authorName: 'Meera Nair',
      authorInitials: 'MN',
      location: 'Udaipur Lake Pichola',
      caption: 'Evening lamps reflecting off the palace walls.',
      moodTag: 'Culture',
      coverKey: 'hero',
      photoBase64: '',
      musicTitle: 'Midnight Mountain Lofi',
      musicArtist: 'TRAOM Soundscapes',
      musicStyle: 'card',
      musicLyricLine: 'Soft pine wind & distant bonfire crackle...',
      viewedByUids: [],
      likedByUids: [uRhea],
      reactions: [],
      replies: [],
      createdAt: now - 7 * hour,
      expiresAt: now + 17 * hour,
    },
  ];

  const communityPosts: CommunityPost[] = [
    {
      id: 'cp_1',
      authorId: uRhea,
      authorName: 'Rhea Kapoor',
      authorInitials: 'RK',
      destinationTag: 'Manali',
      content: 'Roads past Atal Tunnel toward Sissu are super clear right now! Leave before 9 AM to beat the Solang traffic.',
      seenByUids: [uSelf, uKabir, uMeera],
      edited: false,
      mentionedUserIds: [],
      mentionedUserNames: [],
      createdAt: now - 90 * 60000,
      expiresAt: now + 22.5 * hour,
    },
    {
      id: 'cp_2',
      authorId: uDev,
      authorName: 'Devansh Sharma',
      authorInitials: 'DS',
      destinationTag: 'Rishikesh',
      content: 'Anyone doing Grade-III rafting from Shivpuri this weekend? Looking for 2 more spots on our 8-person raft.',
      seenByUids: [uSelf, uRhea],
      edited: false,
      mentionedUserIds: [],
      mentionedUserNames: [],
      createdAt: now - 4 * hour,
      expiresAt: now + 20 * hour,
    },
    {
      id: 'cp_3',
      authorId: uMeera,
      authorName: 'Meera Nair',
      authorInitials: 'MN',
      destinationTag: 'Udaipur',
      content: 'Pro tip for Udaipur: book the 4:45 PM Pichola boat slot so you catch golden hour around Jag Mandir without crowds.',
      seenByUids: [uSelf, uRhea, uKabir],
      edited: false,
      mentionedUserIds: [],
      mentionedUserNames: [],
      createdAt: now - 6 * hour,
      expiresAt: now + 18 * hour,
    },
  ];

  const dmThreadId = buildDirectChatId(uSelf, uRhea);
  const directThreads: DirectChatThread[] = [
    {
      id: dmThreadId,
      participantUids: [uSelf, uRhea].sort() as [string, string],
      participantNames: { [uSelf]: 'Arjun Verma', [uRhea]: 'Rhea Kapoor' },
      lastMessage: 'Got the hostel room upgraded to the river-view balcony!',
      lastSenderUid: uRhea,
      lastSenderName: 'Rhea Kapoor',
      lastMessageAt: now - 14 * 60000,
      unreadByUids: [uSelf],
      readAtByUid: { [uRhea]: now - 14 * 60000 },
      clearedAtByUid: {},
      hiddenForUids: [],
      updatedAt: now - 14 * 60000,
    },
  ];

  const directMessages: DirectChatMessage[] = [
    {
      id: 'dm_msg_1',
      chatId: dmThreadId,
      senderId: uSelf,
      senderName: 'Arjun Verma',
      content: 'Hey Rhea, did we confirm early check-in at Zostel?',
      edited: false,
      deletedForUids: [],
      deletedForEveryone: false,
      createdAt: now - 25 * 60000,
    },
    {
      id: 'dm_msg_2',
      chatId: dmThreadId,
      senderId: uRhea,
      senderName: 'Rhea Kapoor',
      content: 'Got the hostel room upgraded to the river-view balcony!',
      edited: false,
      deletedForUids: [],
      deletedForEveryone: false,
      createdAt: now - 14 * 60000,
    },
  ];

  const follows: UserFollow[] = [
    { id: `${uSelf}_${uRhea}`, followerUid: uSelf, followingUid: uRhea, followerName: 'Arjun Verma', followingName: 'Rhea Kapoor', status: 'accepted', createdAt: now - 30 * day },
    { id: `${uRhea}_${uSelf}`, followerUid: uRhea, followingUid: uSelf, followerName: 'Rhea Kapoor', followingName: 'Arjun Verma', status: 'accepted', createdAt: now - 30 * day },
    { id: `${uSelf}_${uKabir}`, followerUid: uSelf, followingUid: uKabir, followerName: 'Arjun Verma', followingName: 'Kabir Mehta', status: 'accepted', createdAt: now - 28 * day },
    { id: `${uKabir}_${uSelf}`, followerUid: uKabir, followingUid: uSelf, followerName: 'Kabir Mehta', followingName: 'Arjun Verma', status: 'accepted', createdAt: now - 28 * day },
    { id: `${uMeera}_${uSelf}`, followerUid: uMeera, followingUid: uSelf, followerName: 'Meera Nair', followingName: 'Arjun Verma', status: 'accepted', createdAt: now - 22 * day },
    { id: `${uDev}_${uSelf}`, followerUid: uDev, followingUid: uSelf, followerName: 'Devansh Sharma', followingName: 'Arjun Verma', status: 'pending', createdAt: now - 3 * hour },
  ];

  const budgetEstimates: BudgetEstimate[] = [
    {
      id: 'est_1',
      userId: uSelf,
      title: 'Leh Ladakh Bike Loop',
      destination: 'Leh & Nubra Valley',
      days: 7,
      travelersCount: 4,
      transportCost: 22400,
      stayPerNight: 3600,
      foodPerDay: 900,
      activitiesCost: 14500,
      bufferPercent: 10,
      currency: 'INR',
      totalCost: 92050,
      perPersonCost: 23050,
      createdAt: now - 5 * day,
    },
  ];

  const savedItineraries: SavedItinerary[] = [
    {
      id: 'sav_1',
      userId: uSelf,
      placeName: 'Haridwar Ganga Aarti',
      region: 'Uttarakhand',
      bestSeason: 'Oct – Apr',
      budgetHint: '₹5,500',
      highlight: 'Sacred Har Ki Pauri ghats, evening Maha Ganga Aarti, Mansa Devi & Chandi Devi ropeways.',
      coverKey: 'hero',
      photoUrl: '',
      itinerarySteps: [
        'Day 1 • Relaxed Arrival & Ganga Aarti at Har Ki Pauri',
        'Day 2 • Mansa Devi ropeway & Shantikunj gardens',
        'Day 3 • Dawn Brahma Kund dip & Chandi Devi Temple',
      ],
      createdAt: now - 4 * day,
    },
  ];

  const feedbackList: UserFeedback[] = [
    {
      id: 'fb_1',
      userId: uRhea,
      userName: 'Rhea Kapoor',
      rating: 5,
      category: 'Trip Tools',
      message: 'The smart bill split & simplified transfers saved our entire Goa group hours of awkward math!',
      ownerReply: 'Thank you Rhea! More wallet upgrades are coming soon.',
      ownerReplyAuthor: APP_OWNER_PUBLIC_ALIAS,
      ownerReplyStatus: 'Resolved',
      ownerRepliedAt: now - 2 * day,
      createdAt: now - 3 * day,
    },
    {
      id: 'fb_2',
      userId: uKabir,
      userName: 'Kabir Mehta',
      rating: 5,
      category: 'UI & Design',
      message: 'The obsidian black and champagne gold liquid glass theme looks genuinely luxurious at night.',
      ownerReply: '',
      ownerReplyAuthor: '',
      ownerReplyStatus: '',
      createdAt: now - day,
    },
  ];

  return {
    isDark: true,
    legalAcceptedVersion: '',
    currentUserId: null,
    profiles,
    travelers,
    trips,
    pendingInvites,
    tripMessages,
    packingItems,
    expenses,
    walletTransactions,
    locations,
    locationRequests: [],
    tripMemories: [
      {
        id: 'mem_1',
        tripId: tripManali.id,
        uploadedBy: uRhea,
        uploaderName: 'Rhea Kapoor',
        photoBase64: '',
        caption: 'Morning mist over Beas Valley',
        createdAt: now - 10 * hour,
      },
    ],
    budgetEstimates,
    savedItineraries,
    communityPosts,
    stories,
    feedbackList,
    follows,
    directThreads,
    directMessages,
    seenNotificationIds: [],
    dataPolicy: {
      policyVersion: '2026.12.v1',
      maxProfileDocSizeMb: 2.0,
      maxDocsPerProfile: 10,
      storyRetentionHours: 24,
      communityPostRetentionHours: 24,
      storageWarningThresholdMb: 512,
      autoCleanExpiredMedia: true,
      enforceStrictCompression: true,
      policySummary:
        'TRAOM stores traveler profiles, trip plans, and social stories securely. Ephemeral travel stories and community lounge posts auto-expire after 24 hours, with strict media optimization enforced.',
      updatedBy: APP_OWNER_PUBLIC_ALIAS,
      updatedAt: now - 7 * day,
    },
    runtimeControls: {
      maintenanceMode: false,
      maintenanceMessage: 'TRAOM is undergoing scheduled optimization. We will be right back shortly.',
      storiesEnabled: true,
      communityLoungeEnabled: true,
      directChatEnabled: true,
      newTripsEnabled: true,
      broadcastEnabled: false,
      broadcastLevel: 'info',
      broadcastTitle: '',
      broadcastMessage: '',
      updatedBy: APP_OWNER_PUBLIC_ALIAS,
      updatedAt: now - 5 * day,
    },
    auditLogs: [
      {
        id: 'aud_1',
        actionType: 'RELEASE_PUBLISHED',
        title: 'Published v1.0.6 Release',
        details: 'Web & Liquid Glass navigation rollout verified.',
        actorAlias: APP_OWNER_PUBLIC_ALIAS,
        createdAt: now - 2 * day,
      },
    ],
    teamMembers: [
      {
        id: 'tm_mod_1',
        email: 'ops.lead@traom.in',
        displayName: 'TRAOM Operations',
        role: 'CO_ADMIN',
        active: true,
        note: 'Primary safety & release backup',
        addedBy: APP_OWNER_PUBLIC_ALIAS,
        createdAt: now - 20 * day,
      },
    ],
    safetyReports: [],
    appReleaseConfig: {
      latestVersionCode: 7,
      latestVersionName: '1.0.6',
      title: 'New TRAOM Update Available!',
      message: 'A fresher, faster version of TRAOM is ready with upgraded trip tools and smooth liquid glass UI.',
      whatsNew: '• Faster group & community chat\n• Upgraded travel stories & music picker\n• Smart All-India route budget estimator',
      updateUrl: 'https://traom.in',
      forceUpdate: false,
      updatedBy: APP_OWNER_PUBLIC_ALIAS,
      updatedAt: now - 2 * day,
    },
  };
}

function loadState(): TraomState {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return buildSeedState();
    const parsed = JSON.parse(raw) as TraomState;
    if (!parsed || !Array.isArray(parsed.trips)) return buildSeedState();
    return parsed;
  } catch {
    return buildSeedState();
  }
}

interface TraomContextValue {
  state: TraomState;
  currentProfile: UserProfile | null;
  currentDisplayName: string;
  isOwner: boolean;
  adminRole: AdminRoleCode;
  toastMessage: string | null;
  showToast: (msg: string) => void;
  setThemeDark: (dark: boolean) => void;
  acceptLegalConsent: () => void;
  signIn: (name: string, email: string) => void;
  signOut: () => void;
  deleteCurrentAccount: () => void;
  updateProfile: (patch: Partial<UserProfile>) => void;
  createTrip: (input: {
    name: string;
    destination: string;
    startDate: string;
    endDate: string;
    tripType: TripType;
    currency: CurrencyCode;
    coverKey: CoverKey;
    photoBase64?: string;
    estimatedBudget: number;
    shareLiveLocation: boolean;
    pinnedItinerarySteps?: string[];
    invitedUids?: string[];
  }) => Trip;
  joinTripByCode: (code: string) => { ok: boolean; message: string; tripId?: string };
  updateTrip: (tripId: string, patch: Partial<Trip>) => void;
  deleteTrip: (tripId: string) => void;
  leaveTrip: (tripId: string) => void;
  acceptInvite: (inviteId: string) => void;
  declineInvite: (inviteId: string) => void;
  sendTripInvite: (tripId: string, recipientUid: string, recipientName: string) => void;
  sendTripMessage: (tripId: string, content: string, opts?: { replyTo?: TripMessage; pollOptions?: string[] }) => void;
  voteTripPoll: (messageId: string, optionIndex: number) => void;
  editTripMessage: (messageId: string, content: string) => void;
  deleteTripMessage: (messageId: string) => void;
  addPackingItem: (tripId: string, title: string, category: string) => void;
  togglePackingItem: (itemId: string) => void;
  deletePackingItem: (itemId: string) => void;
  seedStarterPacking: (tripId: string) => void;
  addExpense: (exp: Omit<TripExpense, 'id' | 'createdAt' | 'createdBy' | 'settledByUids' | 'receiptBase64' | 'linkedTxId'> & { receiptBase64?: string }) => void;
  deleteExpense: (expenseId: string) => void;
  addWalletTransaction: (tx: Omit<WalletTransaction, 'id' | 'createdAt' | 'referenceCode' | 'status'>) => void;
  addTripMemory: (tripId: string, photoBase64: string, caption: string) => void;
  deleteTripMemory: (memoryId: string) => void;
  publishLocation: (tripId: string, lat: number, lon: number, accuracy?: number, isSharing?: boolean) => void;
  requestMemberLocation: (tripId: string, targetUid: string, targetName: string) => void;
  saveBudgetEstimate: (est: Omit<BudgetEstimate, 'id' | 'userId' | 'createdAt'>) => void;
  deleteBudgetEstimate: (estId: string) => void;
  saveItinerary: (item: Omit<SavedItinerary, 'id' | 'userId' | 'createdAt'>) => void;
  removeSavedItinerary: (id: string) => void;
  publishStory: (input: {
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
  markStoryViewed: (storyId: string) => void;
  toggleStoryLike: (storyId: string) => void;
  addStoryReaction: (storyId: string, emoji: string) => void;
  addStoryReply: (storyId: string, message: string) => void;
  deleteStory: (storyId: string) => void;
  postCommunityMessage: (destinationTag: string, content: string, replyTo?: CommunityPost) => { ok: boolean; reason?: string };
  editCommunityPost: (postId: string, content: string) => void;
  deleteCommunityPost: (postId: string) => void;
  reportContent: (targetType: 'community_post' | 'travel_story', targetId: string, targetAuthorUid: string, targetAuthorName: string, reason: string, preview: string) => void;
  blockUser: (uid: string) => void;
  unblockUser: (uid: string) => void;
  followUser: (targetUid: string, targetName: string) => void;
  unfollowUser: (targetUid: string) => void;
  acceptFollowRequest: (followerUid: string) => void;
  declineFollowRequest: (followerUid: string) => void;
  sendDirectMessage: (peerUid: string, peerName: string, content: string, opts?: { replyTo?: DirectChatMessage; storyRef?: TravelStory }) => void;
  editDirectMessage: (msgId: string, content: string) => void;
  deleteDirectMessage: (msgId: string, forEveryone: boolean) => void;
  markDirectThreadRead: (chatId: string) => void;
  clearDirectThread: (chatId: string) => void;
  markNotificationSeen: (id: string) => void;
  markAllNotificationsSeen: (ids: string[]) => void;
  submitFeedback: (rating: number, category: UserFeedback['category'], message: string) => void;
  replyFeedback: (feedbackId: string, reply: string, status: UserFeedback['ownerReplyStatus']) => void;
  deleteFeedback: (feedbackId: string) => void;
  updateRuntimeControls: (patch: Partial<AdminRuntimeControls>) => void;
  updateDataPolicy: (patch: Partial<DataStorePolicyConfig>) => void;
  updateReportStatus: (reportId: string, status: ContentSafetyReport['status']) => void;
  runCleanupSweep: () => { deletedStories: number; deletedPosts: number; deletedReports: number };
  addTeamMember: (email: string, displayName: string, role: AdminTeamMember['role']) => void;
  removeTeamMember: (id: string) => void;
  publishAppRelease: (cfg: Partial<AppReleaseConfig>) => void;
  resetDemoData: () => void;
}

const TraomContext = createContext<TraomContextValue | null>(null);

export const TraomProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [state, setState] = useState<TraomState>(loadState);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const showToast = useCallback((msg: string) => {
    setToastMessage(msg);
  }, []);

  useEffect(() => {
    if (!toastMessage) return;
    const t = window.setTimeout(() => setToastMessage(null), 2800);
    return () => window.clearTimeout(t);
  }, [toastMessage]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      // ignore quota warnings in restricted environments
    }
  }, [state]);

  useEffect(() => {
    const html = document.documentElement;
    if (state.isDark) {
      html.classList.add('dark');
      html.classList.remove('light');
    } else {
      html.classList.remove('dark');
      html.classList.add('light');
    }
  }, [state.isDark]);

  const currentProfile = useMemo(() => {
    if (!state.currentUserId) return null;
    return state.profiles[state.currentUserId] || null;
  }, [state.currentUserId, state.profiles]);

  const isOwner = useMemo(() => isAppOwnerEmail(currentProfile?.email), [currentProfile?.email]);

  const adminRole: AdminRoleCode = useMemo(() => {
    if (isOwner) return 'OWNER';
    const email = (currentProfile?.email || '').toLowerCase();
    const member = state.teamMembers.find((m) => m.active && m.email.toLowerCase() === email);
    return member ? member.role : 'OWNER'; // allow inspecting Command Center in standalone web demo
  }, [isOwner, currentProfile?.email, state.teamMembers]);

  const currentDisplayName = useMemo(
    () => resolveDisplayName(currentProfile?.email, currentProfile?.name || 'Arjun Verma'),
    [currentProfile?.email, currentProfile?.name],
  );

  const setThemeDark = useCallback((dark: boolean) => {
    setState((s) => ({ ...s, isDark: dark }));
  }, []);

  const acceptLegalConsent = useCallback(() => {
    setState((s) => ({ ...s, legalAcceptedVersion: LEGAL_POLICY_VERSION }));
  }, []);

  const signIn = useCallback((rawName: string, rawEmail: string) => {
    const cleanEmail = (rawEmail || 'arjun.verma@traom.in').trim().toLowerCase();
    const cleanName = resolveDisplayName(cleanEmail, rawName || 'Arjun Verma');
    setState((s) => {
      // reuse primary seed user if default email
      const isSeedUser = cleanEmail === 'arjun.verma@traom.in' || cleanEmail === APP_OWNER_EMAIL;
      const uid = isSeedUser ? 'uid_arjun' : `uid_${cleanEmail.replace(/[^a-z0-9]/g, '_').slice(0, 18)}`;
      const existing = s.profiles[uid];
      const nextNum = s.travelers.length + 1;
      const profile: UserProfile = existing
        ? { ...existing, name: cleanName, email: cleanEmail, avatarInitials: getInitials(cleanName), updatedAt: Date.now() }
        : {
            id: uid,
            uid,
            name: cleanName,
            traomId: `TBB-${String(nextNum).padStart(2, '0')}`,
            email: cleanEmail,
            phone: '',
            age: '',
            gender: '',
            featuredDestination: '',
            featuredPhotoUrl: '',
            avatarInitials: getInitials(cleanName),
            status: 'Ready for the next adventure',
            photoBase64: '',
            coverPhotoBase64: '',
            upiId: '',
            emergencyContact: '',
            travelStyles: ['Mountains', 'Roadtrip'],
            discoverable: true,
            communityBanUntilMillis: 0,
            blockedUids: [],
            createdAt: Date.now(),
            updatedAt: Date.now(),
          };
      const hasBadge = s.travelers.some((t) => t.uid === uid);
      const travelers = hasBadge
        ? s.travelers.map((t) => (t.uid === uid ? { ...t, name: cleanName, avatarInitials: getInitials(cleanName), isOnline: true, lastActiveAt: Date.now() } : t))
        : [
            ...s.travelers,
            {
              id: uid,
              uid,
              name: cleanName,
              traomId: profile.traomId,
              avatarInitials: profile.avatarInitials,
              status: profile.status,
              photoBase64: '',
              coverPhotoBase64: '',
              featuredDestination: '',
              discoverable: true,
              isOnline: true,
              lastActiveAt: Date.now(),
              createdAt: Date.now(),
            },
          ];
      return {
        ...s,
        currentUserId: uid,
        profiles: { ...s.profiles, [uid]: profile },
        travelers,
      };
    });
    showToast(`Welcome to TRAOM, ${cleanName}`);
  }, [showToast]);

  const signOut = useCallback(() => {
    setState((s) => ({ ...s, currentUserId: null }));
    showToast('Signed out');
  }, [showToast]);

  const deleteCurrentAccount = useCallback(() => {
    setState((s) => {
      if (!s.currentUserId) return s;
      const uid = s.currentUserId;
      const profiles = { ...s.profiles };
      delete profiles[uid];
      return {
        ...s,
        currentUserId: null,
        profiles,
        travelers: s.travelers.filter((t) => t.uid !== uid),
        trips: s.trips.map((tr) => ({
          ...tr,
          memberUids: tr.memberUids.filter((m) => m !== uid),
          adminUids: tr.adminUids.filter((a) => a !== uid),
        })).filter((tr) => tr.memberUids.length > 0),
      };
    });
    showToast('Account removed from this device');
  }, [showToast]);

  const updateProfile = useCallback((patch: Partial<UserProfile>) => {
    setState((s) => {
      if (!s.currentUserId) return s;
      const uid = s.currentUserId;
      const cur = s.profiles[uid];
      if (!cur) return s;
      const updatedName = patch.name !== undefined ? patch.name.trim() || cur.name : cur.name;
      const updated: UserProfile = {
        ...cur,
        ...patch,
        name: updatedName,
        avatarInitials: getInitials(updatedName),
        updatedAt: Date.now(),
      };
      return {
        ...s,
        profiles: { ...s.profiles, [uid]: updated },
        travelers: s.travelers.map((t) =>
          t.uid === uid
            ? {
                ...t,
                name: updated.name,
                avatarInitials: updated.avatarInitials,
                status: updated.status,
                photoBase64: updated.photoBase64,
                coverPhotoBase64: updated.coverPhotoBase64,
                featuredDestination: updated.featuredDestination,
                discoverable: updated.discoverable,
                lastActiveAt: Date.now(),
              }
            : t,
        ),
      };
    });
    showToast('Profile saved');
  }, [showToast]);

  const createTrip = useCallback((input: Parameters<TraomContextValue['createTrip']>[0]): Trip => {
    const uid = state.currentUserId || 'uid_arjun';
    const trip: Trip = {
      id: `trip_${Date.now()}`,
      name: input.name.trim(),
      destination: input.destination.trim(),
      startDate: input.startDate,
      endDate: input.endDate,
      tripType: input.tripType,
      currency: input.currency,
      coverKey: input.coverKey,
      photoBase64: input.photoBase64 || '',
      createdBy: uid,
      inviteCode: generateInviteCode(6),
      memberUids: [uid],
      adminUids: [uid],
      shareLiveLocation: input.shareLiveLocation,
      adminOnlyChat: false,
      status: 'active',
      estimatedBudget: input.estimatedBudget || 0,
      pinnedItinerarySteps: input.pinnedItinerarySteps || [],
      sharedAlbumUrl: '',
      createdAt: Date.now(),
      updatedAt: Date.now(),
    };
    const newInvites: PendingTripInvite[] = (input.invitedUids || []).map((targetUid) => {
      const target = state.travelers.find((t) => t.uid === targetUid);
      return {
        id: `inv_${Date.now()}_${targetUid}`,
        tripId: trip.id,
        tripName: trip.name,
        destination: trip.destination,
        startDate: trip.startDate,
        endDate: trip.endDate,
        tripType: trip.tripType,
        senderUid: uid,
        senderName: currentDisplayName,
        recipientUid: targetUid,
        recipientName: target?.name || 'Traveler',
        status: 'pending',
        createdAt: Date.now(),
      };
    });
    setState((s) => ({
      ...s,
      trips: [trip, ...s.trips],
      pendingInvites: [...newInvites, ...s.pendingInvites],
      tripMessages: [
        ...s.tripMessages,
        {
          id: `tm_sys_${Date.now()}`,
          tripId: trip.id,
          senderId: uid,
          senderName: currentDisplayName,
          senderInitials: getInitials(currentDisplayName),
          content: `Created trip "${trip.name}" to ${trip.destination}. Invite code: ${trip.inviteCode}`,
          messageType: 'system',
          seenByUids: [uid],
          edited: false,
          createdAt: Date.now(),
        },
      ],
    }));
    showToast(`Trip "${trip.name}" created`);
    return trip;
  }, [state.currentUserId, state.travelers, currentDisplayName, showToast]);

  const joinTripByCode = useCallback((rawCode: string) => {
    const code = rawCode.trim().toUpperCase();
    const uid = state.currentUserId || 'uid_arjun';
    const found = state.trips.find((t) => t.inviteCode.toUpperCase() === code);
    if (!found) return { ok: false, message: 'No active trip found for that invite code.' };
    if (found.memberUids.includes(uid)) {
      return { ok: true, message: `You are already in ${found.name}.`, tripId: found.id };
    }
    setState((s) => ({
      ...s,
      trips: s.trips.map((t) =>
        t.id === found.id ? { ...t, memberUids: [...t.memberUids, uid], updatedAt: Date.now() } : t,
      ),
    }));
    showToast(`Joined ${found.name}`);
    return { ok: true, message: `Joined ${found.name}!`, tripId: found.id };
  }, [state.currentUserId, state.trips, showToast]);

  const updateTrip = useCallback((tripId: string, patch: Partial<Trip>) => {
    setState((s) => ({
      ...s,
      trips: s.trips.map((t) => (t.id === tripId ? { ...t, ...patch, updatedAt: Date.now() } : t)),
    }));
    showToast('Trip updated');
  }, [showToast]);

  const deleteTrip = useCallback((tripId: string) => {
    setState((s) => ({
      ...s,
      trips: s.trips.filter((t) => t.id !== tripId),
      tripMessages: s.tripMessages.filter((m) => m.tripId !== tripId),
      expenses: s.expenses.filter((e) => e.tripId !== tripId),
      packingItems: s.packingItems.filter((p) => p.tripId !== tripId),
      walletTransactions: s.walletTransactions.filter((w) => w.tripId !== tripId),
    }));
    showToast('Trip deleted');
  }, [showToast]);

  const leaveTrip = useCallback((tripId: string) => {
    setState((s) => {
      const uid = s.currentUserId;
      if (!uid) return s;
      return {
        ...s,
        trips: s.trips
          .map((t) => {
            if (t.id !== tripId) return t;
            const remaining = t.memberUids.filter((m) => m !== uid);
            if (remaining.length === 0) return null;
            const remainingAdmins = t.adminUids.filter((a) => a !== uid && remaining.includes(a));
            const nextOwner = t.createdBy === uid ? remainingAdmins[0] || remaining[0] : t.createdBy;
            return {
              ...t,
              createdBy: nextOwner,
              memberUids: remaining,
              adminUids: Array.from(new Set([nextOwner, ...remainingAdmins])),
              updatedAt: Date.now(),
            };
          })
          .filter(Boolean) as Trip[],
      };
    });
    showToast('Left trip group');
  }, [showToast]);

  const acceptInvite = useCallback((inviteId: string) => {
    setState((s) => {
      const inv = s.pendingInvites.find((i) => i.id === inviteId);
      if (!inv) return s;
      const uid = s.currentUserId || 'uid_arjun';
      const exists = s.trips.some((t) => t.id === inv.tripId);
      const nextTrips = exists
        ? s.trips.map((t) =>
            t.id === inv.tripId && !t.memberUids.includes(uid)
              ? { ...t, memberUids: [...t.memberUids, uid], updatedAt: Date.now() }
              : t,
          )
        : [
            {
              id: inv.tripId,
              name: inv.tripName,
              destination: inv.destination,
              startDate: inv.startDate,
              endDate: inv.endDate,
              tripType: inv.tripType,
              currency: 'INR' as CurrencyCode,
              coverKey: (inv.tripType === 'coast' ? 'coast' : inv.tripType === 'city' ? 'hero' : 'mountains') as CoverKey,
              photoBase64: '',
              createdBy: inv.senderUid,
              inviteCode: generateInviteCode(6),
              memberUids: [inv.senderUid, uid],
              adminUids: [inv.senderUid],
              shareLiveLocation: true,
              adminOnlyChat: false,
              status: 'active' as const,
              estimatedBudget: 14000,
              pinnedItinerarySteps: [],
              sharedAlbumUrl: '',
              createdAt: Date.now(),
              updatedAt: Date.now(),
            },
            ...s.trips,
          ];
      return {
        ...s,
        trips: nextTrips,
        pendingInvites: s.pendingInvites.filter((i) => i.id !== inviteId),
      };
    });
    showToast('Trip invite accepted!');
  }, [showToast]);

  const declineInvite = useCallback((inviteId: string) => {
    setState((s) => ({
      ...s,
      pendingInvites: s.pendingInvites.filter((i) => i.id !== inviteId),
    }));
    showToast('Invite declined');
  }, [showToast]);

  const sendTripInvite = useCallback((tripId: string, recipientUid: string, recipientName: string) => {
    setState((s) => {
      const trip = s.trips.find((t) => t.id === tripId);
      if (!trip) return s;
      if (trip.memberUids.includes(recipientUid)) return s;
      const updatedTrips = s.trips.map((t) =>
        t.id === tripId ? { ...t, memberUids: [...t.memberUids, recipientUid], updatedAt: Date.now() } : t,
      );
      return { ...s, trips: updatedTrips };
    });
    showToast(`Added ${recipientName} to trip crew`);
  }, [showToast]);

  const sendTripMessage = useCallback(
    (tripId: string, content: string, opts?: { replyTo?: TripMessage; pollOptions?: string[] }) => {
      const clean = content.trim();
      if (!clean) return;
      const uid = state.currentUserId || 'uid_arjun';
      const msg: TripMessage = {
        id: `tm_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
        tripId,
        senderId: uid,
        senderName: currentDisplayName,
        senderInitials: getInitials(currentDisplayName),
        content: clean,
        messageType: opts?.pollOptions && opts.pollOptions.length >= 2 ? 'poll' : 'text',
        seenByUids: [uid],
        edited: false,
        replyToId: opts?.replyTo?.id,
        replyToSenderName: opts?.replyTo?.senderName,
        replyToContent: opts?.replyTo?.content,
        pollOptions: opts?.pollOptions,
        pollVotes: opts?.pollOptions ? [] : undefined,
        createdAt: Date.now(),
      };
      setState((s) => ({ ...s, tripMessages: [...s.tripMessages, msg] }));
    },
    [state.currentUserId, currentDisplayName],
  );

  const voteTripPoll = useCallback((messageId: string, optionIndex: number) => {
    const uid = state.currentUserId || 'uid_arjun';
    setState((s) => ({
      ...s,
      tripMessages: s.tripMessages.map((m) =>
        m.id === messageId && m.pollOptions
          ? { ...m, pollVotes: buildUpdatedPollVotes(m.pollVotes || [], uid, optionIndex, m.pollOptions.length) }
          : m,
      ),
    }));
  }, [state.currentUserId]);

  const editTripMessage = useCallback((messageId: string, content: string) => {
    const clean = content.trim();
    if (!clean) return;
    setState((s) => ({
      ...s,
      tripMessages: s.tripMessages.map((m) =>
        m.id === messageId ? { ...m, content: clean, edited: true, updatedAt: Date.now() } : m,
      ),
    }));
  }, []);

  const deleteTripMessage = useCallback((messageId: string) => {
    setState((s) => ({ ...s, tripMessages: s.tripMessages.filter((m) => m.id !== messageId) }));
  }, []);

  const addPackingItem = useCallback((tripId: string, title: string, category: string) => {
    const clean = title.trim();
    if (!clean) return;
    const uid = state.currentUserId || 'uid_arjun';
    const item: PackingItem = {
      id: `pk_${Date.now()}_${Math.random().toString(36).slice(2, 5)}`,
      tripId,
      title: clean,
      category,
      packed: false,
      assignedToUid: uid,
      assignedToName: currentDisplayName,
      createdBy: uid,
      createdAt: Date.now(),
    };
    setState((s) => ({ ...s, packingItems: [item, ...s.packingItems] }));
  }, [state.currentUserId, currentDisplayName]);

  const togglePackingItem = useCallback((itemId: string) => {
    setState((s) => ({
      ...s,
      packingItems: s.packingItems.map((p) => (p.id === itemId ? { ...p, packed: !p.packed } : p)),
    }));
  }, []);

  const deletePackingItem = useCallback((itemId: string) => {
    setState((s) => ({ ...s, packingItems: s.packingItems.filter((p) => p.id !== itemId) }));
  }, []);

  const seedStarterPacking = useCallback((tripId: string) => {
    const uid = state.currentUserId || 'uid_arjun';
    setState((s) => {
      const existingTitles = new Set(s.packingItems.filter((p) => p.tripId === tripId).map((p) => p.title.toLowerCase()));
      const additions: PackingItem[] = STARTER_PACKING_ITEMS
        .filter(([title]) => !existingTitles.has(title.toLowerCase()))
        .map(([title, category], idx) => ({
          id: `pk_seed_${Date.now()}_${idx}`,
          tripId,
          title,
          category,
          packed: false,
          assignedToUid: uid,
          assignedToName: currentDisplayName,
          createdBy: uid,
          createdAt: Date.now() + idx,
        }));
      return { ...s, packingItems: [...additions, ...s.packingItems] };
    });
    showToast('Added starter packing checklist');
  }, [state.currentUserId, currentDisplayName, showToast]);

  const addExpense = useCallback(
    (exp: Parameters<TraomContextValue['addExpense']>[0]) => {
      const uid = state.currentUserId || 'uid_arjun';
      const item: TripExpense = {
        id: `exp_${Date.now()}`,
        ...exp,
        createdBy: uid,
        settledByUids: [],
        receiptBase64: exp.receiptBase64 || '',
        linkedTxId: '',
        createdAt: Date.now(),
      };
      setState((s) => ({ ...s, expenses: [item, ...s.expenses] }));
      showToast(`Logged expense: ${exp.title}`);
    },
    [state.currentUserId, showToast],
  );

  const deleteExpense = useCallback((expenseId: string) => {
    setState((s) => ({ ...s, expenses: s.expenses.filter((e) => e.id !== expenseId) }));
    showToast('Expense removed');
  }, [showToast]);

  const addWalletTransaction = useCallback(
    (tx: Parameters<TraomContextValue['addWalletTransaction']>[0]) => {
      const entry: WalletTransaction = {
        id: `tx_${Date.now()}`,
        ...tx,
        referenceCode: `TRM-${Math.floor(1000 + Math.random() * 9000)}`,
        status: 'COMPLETED',
        createdAt: Date.now(),
      };
      setState((s) => ({ ...s, walletTransactions: [entry, ...s.walletTransactions] }));
      showToast(tx.txType === 'SETTLEMENT' ? 'Settlement recorded!' : 'Transaction logged');
    },
    [showToast],
  );

  const addTripMemory = useCallback((tripId: string, photoBase64: string, caption: string) => {
    const uid = state.currentUserId || 'uid_arjun';
    const mem: TripMemory = {
      id: `mem_${Date.now()}`,
      tripId,
      uploadedBy: uid,
      uploaderName: currentDisplayName,
      photoBase64,
      caption: caption.trim() || 'Crew memory',
      createdAt: Date.now(),
    };
    setState((s) => ({ ...s, tripMemories: [mem, ...s.tripMemories] }));
    showToast('Memory added to trip album');
  }, [state.currentUserId, currentDisplayName, showToast]);

  const deleteTripMemory = useCallback((memoryId: string) => {
    setState((s) => ({ ...s, tripMemories: s.tripMemories.filter((m) => m.id !== memoryId) }));
  }, []);

  const publishLocation = useCallback(
    (tripId: string, lat: number, lon: number, accuracy = 15, isSharing = true) => {
      const uid = state.currentUserId || 'uid_arjun';
      setState((s) => {
        const existingIdx = s.locations.findIndex((l) => l.tripId === tripId && l.uid === uid);
        const rec: LiveLocation = {
          id: existingIdx >= 0 ? s.locations[existingIdx].id : `loc_${Date.now()}`,
          tripId,
          uid,
          displayName: currentDisplayName,
          latitude: lat,
          longitude: lon,
          accuracyMeters: accuracy,
          isSharing,
          updatedAt: Date.now(),
        };
        const locations =
          existingIdx >= 0
            ? s.locations.map((l, i) => (i === existingIdx ? rec : l))
            : [...s.locations, rec];
        return { ...s, locations };
      });
    },
    [state.currentUserId, currentDisplayName],
  );

  const requestMemberLocation = useCallback((tripId: string, targetUid: string, targetName: string) => {
    const uid = state.currentUserId || 'uid_arjun';
    setState((s) => {
      const trip = s.trips.find((t) => t.id === tripId);
      const req: LiveLocationRequest = {
        id: `lr_${Date.now()}`,
        tripId,
        tripName: trip?.name || 'Trip',
        requesterUid: uid,
        requesterName: currentDisplayName,
        targetUid,
        targetName,
        createdAt: Date.now(),
      };
      return { ...s, locationRequests: [req, ...s.locationRequests] };
    });
    showToast(`Sent location ping to ${targetName}`);
  }, [state.currentUserId, currentDisplayName, showToast]);

  const saveBudgetEstimate = useCallback((est: Omit<BudgetEstimate, 'id' | 'userId' | 'createdAt'>) => {
    const uid = state.currentUserId || 'uid_arjun';
    const item: BudgetEstimate = {
      id: `est_${Date.now()}`,
      userId: uid,
      ...est,
      createdAt: Date.now(),
    };
    setState((s) => ({ ...s, budgetEstimates: [item, ...s.budgetEstimates] }));
    showToast('Budget estimate saved');
  }, [state.currentUserId, showToast]);

  const deleteBudgetEstimate = useCallback((estId: string) => {
    setState((s) => ({ ...s, budgetEstimates: s.budgetEstimates.filter((e) => e.id !== estId) }));
    showToast('Estimate removed');
  }, [showToast]);

  const saveItinerary = useCallback((item: Omit<SavedItinerary, 'id' | 'userId' | 'createdAt'>) => {
    const uid = state.currentUserId || 'uid_arjun';
    setState((s) => {
      if (s.savedItineraries.some((x) => x.placeName.toLowerCase() === item.placeName.toLowerCase())) {
        return s;
      }
      return {
        ...s,
        savedItineraries: [
          { id: `sav_${Date.now()}`, userId: uid, ...item, createdAt: Date.now() },
          ...s.savedItineraries,
        ],
      };
    });
    showToast(`Saved ${item.placeName} itinerary`);
  }, [state.currentUserId, showToast]);

  const removeSavedItinerary = useCallback((id: string) => {
    setState((s) => ({ ...s, savedItineraries: s.savedItineraries.filter((x) => x.id !== id) }));
    showToast('Removed from saved itineraries');
  }, [showToast]);

  const publishStory = useCallback(
    (input: Parameters<TraomContextValue['publishStory']>[0]) => {
      const uid = state.currentUserId || 'uid_arjun';
      const now = Date.now();
      const story: TravelStory = {
        id: `st_${now}`,
        authorId: uid,
        authorName: currentDisplayName,
        authorInitials: getInitials(currentDisplayName),
        location: input.location.trim() || 'On the road',
        caption: input.caption.trim() || 'Chasing horizons with the crew.',
        moodTag: input.moodTag,
        coverKey: input.coverKey,
        photoBase64: input.photoBase64,
        musicTitle: input.musicTitle,
        musicArtist: input.musicArtist,
        musicStyle: input.musicStyle,
        musicLyricLine: input.musicLyricLine,
        viewedByUids: [uid],
        likedByUids: [],
        reactions: [],
        replies: [],
        createdAt: now,
        expiresAt: now + STORY_TTL_MILLIS,
      };
      setState((s) => ({ ...s, stories: [story, ...s.stories] }));
      showToast('Travel story shared!');
    },
    [state.currentUserId, currentDisplayName, showToast],
  );

  const markStoryViewed = useCallback((storyId: string) => {
    const uid = state.currentUserId || 'uid_arjun';
    setState((s) => ({
      ...s,
      stories: s.stories.map((st) =>
        st.id === storyId && !st.viewedByUids.includes(uid)
          ? { ...st, viewedByUids: [...st.viewedByUids, uid] }
          : st,
      ),
    }));
  }, [state.currentUserId]);

  const toggleStoryLike = useCallback((storyId: string) => {
    const uid = state.currentUserId || 'uid_arjun';
    setState((s) => ({
      ...s,
      stories: s.stories.map((st) => {
        if (st.id !== storyId) return st;
        const liked = st.likedByUids.includes(uid);
        return {
          ...st,
          likedByUids: liked ? st.likedByUids.filter((u) => u !== uid) : [...st.likedByUids, uid],
        };
      }),
    }));
  }, [state.currentUserId]);

  const addStoryReaction = useCallback((storyId: string, emoji: string) => {
    const uid = state.currentUserId || 'uid_arjun';
    setState((s) => ({
      ...s,
      stories: s.stories.map((st) =>
        st.id === storyId
          ? {
              ...st,
              reactions: [{ uid, name: currentDisplayName, emoji, timestampMillis: Date.now() }, ...st.reactions],
            }
          : st,
      ),
    }));
    showToast(`Reacted ${emoji}`);
  }, [state.currentUserId, currentDisplayName, showToast]);

  const addStoryReply = useCallback((storyId: string, message: string) => {
    const clean = message.trim();
    if (!clean) return;
    const uid = state.currentUserId || 'uid_arjun';
    setState((s) => ({
      ...s,
      stories: s.stories.map((st) =>
        st.id === storyId
          ? {
              ...st,
              replies: [{ uid, name: currentDisplayName, message: clean, timestampMillis: Date.now() }, ...st.replies],
            }
          : st,
      ),
    }));
    showToast('Reply sent');
  }, [state.currentUserId, currentDisplayName, showToast]);

  const deleteStory = useCallback((storyId: string) => {
    setState((s) => ({ ...s, stories: s.stories.filter((st) => st.id !== storyId) }));
    showToast('Story deleted');
  }, [showToast]);

  const postCommunityMessage = useCallback(
    (destinationTag: string, content: string, replyTo?: CommunityPost) => {
      const uid = state.currentUserId || 'uid_arjun';
      const profile = state.profiles[uid];
      if (profile && profile.communityBanUntilMillis > Date.now()) {
        return { ok: false, reason: 'Temporary community cooldown is active.' };
      }
      const mod = inspectCommunityText(content);
      if (mod.isAbusive) {
        const until = Date.now() + COMMUNITY_BAN_DURATION_MS;
        setState((s) => ({
          ...s,
          profiles: profile
            ? { ...s.profiles, [uid]: { ...profile, communityBanUntilMillis: until } }
            : s.profiles,
        }));
        showToast('Blocked abusive message • 2 min cooldown applied');
        return { ok: false, reason: 'Message blocked by Community Safety filter. Cooldown started (2 minutes).' };
      }
      const now = Date.now();
      const post: CommunityPost = {
        id: `cp_${now}`,
        authorId: uid,
        authorName: currentDisplayName,
        authorInitials: getInitials(currentDisplayName),
        destinationTag: destinationTag.trim() || 'General',
        content: content.trim(),
        seenByUids: [uid],
        edited: false,
        replyToId: replyTo?.id,
        replyToAuthorName: replyTo?.authorName,
        replyToContent: replyTo?.content,
        mentionedUserIds: [],
        mentionedUserNames: [],
        createdAt: now,
        expiresAt: now + COMMUNITY_POST_TTL_MILLIS,
      };
      setState((s) => ({ ...s, communityPosts: [post, ...s.communityPosts] }));
      return { ok: true };
    },
    [state.currentUserId, state.profiles, currentDisplayName, showToast],
  );

  const editCommunityPost = useCallback((postId: string, content: string) => {
    const clean = content.trim();
    if (!clean) return;
    setState((s) => ({
      ...s,
      communityPosts: s.communityPosts.map((p) => (p.id === postId ? { ...p, content: clean, edited: true } : p)),
    }));
  }, []);

  const deleteCommunityPost = useCallback((postId: string) => {
    setState((s) => ({ ...s, communityPosts: s.communityPosts.filter((p) => p.id !== postId) }));
    showToast('Post deleted');
  }, [showToast]);

  const reportContent = useCallback(
    (
      targetType: 'community_post' | 'travel_story',
      targetId: string,
      targetAuthorUid: string,
      targetAuthorName: string,
      reason: string,
      preview: string,
    ) => {
      const uid = state.currentUserId || 'uid_arjun';
      const report: ContentSafetyReport = {
        id: `rep_${Date.now()}`,
        reporterUid: uid,
        targetType,
        targetId,
        targetAuthorUid,
        targetAuthorName,
        reason,
        details: '',
        targetPreview: preview.slice(0, 140),
        status: 'open',
        createdAt: Date.now(),
      };
      setState((s) => ({ ...s, safetyReports: [report, ...s.safetyReports] }));
      showToast('Report submitted for moderation');
    },
    [state.currentUserId, showToast],
  );

  const blockUser = useCallback((uid: string) => {
    setState((s) => {
      if (!s.currentUserId) return s;
      const cur = s.profiles[s.currentUserId];
      if (!cur) return s;
      return {
        ...s,
        profiles: {
          ...s.profiles,
          [s.currentUserId]: { ...cur, blockedUids: Array.from(new Set([...cur.blockedUids, uid])) },
        },
      };
    });
    showToast('User blocked');
  }, [showToast]);

  const unblockUser = useCallback((uid: string) => {
    setState((s) => {
      if (!s.currentUserId) return s;
      const cur = s.profiles[s.currentUserId];
      if (!cur) return s;
      return {
        ...s,
        profiles: {
          ...s.profiles,
          [s.currentUserId]: { ...cur, blockedUids: cur.blockedUids.filter((b) => b !== uid) },
        },
      };
    });
    showToast('User unblocked');
  }, [showToast]);

  const followUser = useCallback((targetUid: string, targetName: string) => {
    const uid = state.currentUserId || 'uid_arjun';
    setState((s) => {
      const id = `${uid}_${targetUid}`;
      if (s.follows.some((f) => f.id === id)) return s;
      const edge: UserFollow = {
        id,
        followerUid: uid,
        followingUid: targetUid,
        followerName: currentDisplayName,
        followingName: targetName,
        status: 'accepted',
        createdAt: Date.now(),
      };
      return { ...s, follows: [edge, ...s.follows] };
    });
    showToast(`Following ${targetName}`);
  }, [state.currentUserId, currentDisplayName, showToast]);

  const unfollowUser = useCallback((targetUid: string) => {
    const uid = state.currentUserId || 'uid_arjun';
    setState((s) => ({
      ...s,
      follows: s.follows.filter((f) => !(f.followerUid === uid && f.followingUid === targetUid)),
    }));
  }, [state.currentUserId]);

  const acceptFollowRequest = useCallback((followerUid: string) => {
    const uid = state.currentUserId || 'uid_arjun';
    setState((s) => ({
      ...s,
      follows: s.follows.map((f) =>
        f.followerUid === followerUid && f.followingUid === uid ? { ...f, status: 'accepted' } : f,
      ),
    }));
    showToast('Follow request accepted');
  }, [state.currentUserId, showToast]);

  const declineFollowRequest = useCallback((followerUid: string) => {
    const uid = state.currentUserId || 'uid_arjun';
    setState((s) => ({
      ...s,
      follows: s.follows.filter((f) => !(f.followerUid === followerUid && f.followingUid === uid)),
    }));
  }, [state.currentUserId]);

  const sendDirectMessage = useCallback(
    (
      peerUid: string,
      peerName: string,
      content: string,
      opts?: { replyTo?: DirectChatMessage; storyRef?: TravelStory },
    ) => {
      const clean = content.trim();
      if (!clean) return;
      const uid = state.currentUserId || 'uid_arjun';
      const chatId = buildDirectChatId(uid, peerUid);
      const now = Date.now();
      const msg: DirectChatMessage = {
        id: `dmm_${now}`,
        chatId,
        senderId: uid,
        senderName: currentDisplayName,
        content: clean,
        storyRefId: opts?.storyRef?.id,
        storyRefCaption: opts?.storyRef?.caption,
        replyToId: opts?.replyTo?.id,
        replyToSenderName: opts?.replyTo?.senderName,
        replyToContent: opts?.replyTo?.content,
        edited: false,
        deletedForUids: [],
        deletedForEveryone: false,
        createdAt: now,
      };
      setState((s) => {
        const exists = s.directThreads.some((t) => t.id === chatId);
        const threadPatch: DirectChatThread = exists
          ? {
              ...s.directThreads.find((t) => t.id === chatId)!,
              lastMessage: clean,
              lastSenderUid: uid,
              lastSenderName: currentDisplayName,
              lastMessageAt: now,
              unreadByUids: [peerUid],
              hiddenForUids: [],
              updatedAt: now,
            }
          : {
              id: chatId,
              participantUids: [uid, peerUid].sort() as [string, string],
              participantNames: { [uid]: currentDisplayName, [peerUid]: peerName },
              lastMessage: clean,
              lastSenderUid: uid,
              lastSenderName: currentDisplayName,
              lastMessageAt: now,
              unreadByUids: [peerUid],
              readAtByUid: { [uid]: now },
              clearedAtByUid: {},
              hiddenForUids: [],
              updatedAt: now,
            };
        return {
          ...s,
          directThreads: exists
            ? s.directThreads.map((t) => (t.id === chatId ? threadPatch : t))
            : [threadPatch, ...s.directThreads],
          directMessages: [...s.directMessages, msg],
        };
      });
    },
    [state.currentUserId, currentDisplayName],
  );

  const editDirectMessage = useCallback((msgId: string, content: string) => {
    const clean = content.trim();
    if (!clean) return;
    setState((s) => ({
      ...s,
      directMessages: s.directMessages.map((m) => (m.id === msgId ? { ...m, content: clean, edited: true } : m)),
    }));
  }, []);

  const deleteDirectMessage = useCallback((msgId: string, forEveryone: boolean) => {
    const uid = state.currentUserId || 'uid_arjun';
    setState((s) => ({
      ...s,
      directMessages: s.directMessages.map((m) => {
        if (m.id !== msgId) return m;
        if (forEveryone) {
          return { ...m, content: 'This message was deleted', deletedForEveryone: true };
        }
        return { ...m, deletedForUids: Array.from(new Set([...m.deletedForUids, uid])) };
      }),
    }));
  }, [state.currentUserId]);

  const markDirectThreadRead = useCallback((chatId: string) => {
    const uid = state.currentUserId || 'uid_arjun';
    setState((s) => ({
      ...s,
      directThreads: s.directThreads.map((t) =>
        t.id === chatId
          ? {
              ...t,
              unreadByUids: t.unreadByUids.filter((u) => u !== uid),
              readAtByUid: { ...t.readAtByUid, [uid]: Date.now() },
            }
          : t,
      ),
    }));
  }, [state.currentUserId]);

  const clearDirectThread = useCallback((chatId: string) => {
    const uid = state.currentUserId || 'uid_arjun';
    setState((s) => ({
      ...s,
      directThreads: s.directThreads.map((t) =>
        t.id === chatId ? { ...t, clearedAtByUid: { ...t.clearedAtByUid, [uid]: Date.now() } } : t,
      ),
    }));
    showToast('Chat cleared');
  }, [state.currentUserId, showToast]);

  const markNotificationSeen = useCallback((id: string) => {
    setState((s) =>
      s.seenNotificationIds.includes(id)
        ? s
        : { ...s, seenNotificationIds: [...s.seenNotificationIds, id] },
    );
  }, []);

  const markAllNotificationsSeen = useCallback((ids: string[]) => {
    setState((s) => ({
      ...s,
      seenNotificationIds: Array.from(new Set([...s.seenNotificationIds, ...ids])),
    }));
    showToast('All notifications marked read');
  }, [showToast]);

  const submitFeedback = useCallback(
    (rating: number, category: UserFeedback['category'], message: string) => {
      const uid = state.currentUserId || 'uid_arjun';
      const fb: UserFeedback = {
        id: `fb_${Date.now()}`,
        userId: uid,
        userName: currentDisplayName,
        rating,
        category,
        message: message.trim(),
        ownerReply: '',
        ownerReplyAuthor: '',
        ownerReplyStatus: '',
        createdAt: Date.now(),
      };
      setState((s) => ({ ...s, feedbackList: [fb, ...s.feedbackList] }));
      showToast('Thank you for your feedback!');
    },
    [state.currentUserId, currentDisplayName, showToast],
  );

  const replyFeedback = useCallback(
    (feedbackId: string, reply: string, status: UserFeedback['ownerReplyStatus']) => {
      setState((s) => ({
        ...s,
        feedbackList: s.feedbackList.map((f) =>
          f.id === feedbackId
            ? {
                ...f,
                ownerReply: reply.trim(),
                ownerReplyAuthor: APP_OWNER_PUBLIC_ALIAS,
                ownerReplyStatus: status,
                ownerRepliedAt: Date.now(),
              }
            : f,
        ),
      }));
      showToast('Owner reply published');
    },
    [showToast],
  );

  const deleteFeedback = useCallback((feedbackId: string) => {
    setState((s) => ({ ...s, feedbackList: s.feedbackList.filter((f) => f.id !== feedbackId) }));
    showToast('Review deleted');
  }, [showToast]);

  const addAuditLog = (
    s: TraomState,
    actionType: AdminAuditLogEntry['actionType'],
    title: string,
    details: string,
  ): AdminAuditLogEntry[] => [
    { id: `aud_${Date.now()}`, actionType, title, details, actorAlias: APP_OWNER_PUBLIC_ALIAS, createdAt: Date.now() },
    ...s.auditLogs.slice(0, 49),
  ];

  const updateRuntimeControls = useCallback((patch: Partial<AdminRuntimeControls>) => {
    setState((s) => ({
      ...s,
      runtimeControls: { ...s.runtimeControls, ...patch, updatedAt: Date.now() },
      auditLogs: addAuditLog(s, 'RUNTIME_CONTROL', 'Updated Runtime Controls', Object.keys(patch).join(', ')),
    }));
    showToast('Runtime controls saved');
  }, [showToast]);

  const updateDataPolicy = useCallback((patch: Partial<DataStorePolicyConfig>) => {
    setState((s) => ({
      ...s,
      dataPolicy: { ...s.dataPolicy, ...patch, updatedAt: Date.now() },
      auditLogs: addAuditLog(s, 'DATA_POLICY', 'Updated Data Store Policy', `Version ${patch.policyVersion || s.dataPolicy.policyVersion}`),
    }));
    showToast('Data policy updated');
  }, [showToast]);

  const updateReportStatus = useCallback((reportId: string, status: ContentSafetyReport['status']) => {
    setState((s) => ({
      ...s,
      safetyReports: s.safetyReports.map((r) => (r.id === reportId ? { ...r, status } : r)),
      auditLogs: addAuditLog(s, 'REPORT_MODERATED', `Report marked ${status}`, reportId),
    }));
    showToast(`Report marked ${status}`);
  }, [showToast]);

  const runCleanupSweep = useCallback(() => {
    const now = Date.now();
    let deletedStories = 0;
    let deletedPosts = 0;
    let deletedReports = 0;
    setState((s) => {
      const keptStories = s.stories.filter((st) => st.expiresAt > now);
      const keptPosts = s.communityPosts.filter((cp) => cp.expiresAt > now);
      const keptReports = s.safetyReports.filter((r) => r.status !== 'resolved');
      deletedStories = s.stories.length - keptStories.length;
      deletedPosts = s.communityPosts.length - keptPosts.length;
      deletedReports = s.safetyReports.length - keptReports.length;
      return {
        ...s,
        stories: keptStories,
        communityPosts: keptPosts,
        safetyReports: keptReports,
        auditLogs: addAuditLog(
          s,
          'CLEANUP_SWEEP',
          'Executed Cleanup Sweep',
          `Removed ${deletedStories} stories, ${deletedPosts} posts, ${deletedReports} resolved reports`,
        ),
      };
    });
    showToast('Cleanup sweep complete');
    return { deletedStories, deletedPosts, deletedReports };
  }, [showToast]);

  const addTeamMember = useCallback((email: string, displayName: string, role: AdminTeamMember['role']) => {
    const cleanEmail = email.trim().toLowerCase();
    if (!cleanEmail) return;
    setState((s) => ({
      ...s,
      teamMembers: [
        {
          id: `tm_${Date.now()}`,
          email: cleanEmail,
          displayName: displayName.trim() || cleanEmail.split('@')[0],
          role,
          active: true,
          note: 'Assigned via Command Center',
          addedBy: APP_OWNER_PUBLIC_ALIAS,
          createdAt: Date.now(),
        },
        ...s.teamMembers,
      ],
      auditLogs: addAuditLog(s, 'TEAM_ACCESS', `Added ${role}`, cleanEmail),
    }));
    showToast('Team member added');
  }, [showToast]);

  const removeTeamMember = useCallback((id: string) => {
    setState((s) => ({
      ...s,
      teamMembers: s.teamMembers.filter((m) => m.id !== id),
      auditLogs: addAuditLog(s, 'TEAM_ACCESS', 'Removed Team Member', id),
    }));
    showToast('Team access removed');
  }, [showToast]);

  const publishAppRelease = useCallback((cfg: Partial<AppReleaseConfig>) => {
    setState((s) => ({
      ...s,
      appReleaseConfig: { ...s.appReleaseConfig, ...cfg, updatedAt: Date.now() },
      auditLogs: addAuditLog(s, 'RELEASE_PUBLISHED', `Published v${cfg.latestVersionName || s.appReleaseConfig.latestVersionName}`, cfg.title || ''),
    }));
    showToast('Release banner updated');
  }, [showToast]);

  const resetDemoData = useCallback(() => {
    const fresh = buildSeedState();
    fresh.legalAcceptedVersion = LEGAL_POLICY_VERSION;
    fresh.currentUserId = 'uid_arjun';
    setState(fresh);
    showToast('Demo data restored');
  }, [showToast]);

  const value: TraomContextValue = {
    state,
    currentProfile,
    currentDisplayName,
    isOwner,
    adminRole,
    toastMessage,
    showToast,
    setThemeDark,
    acceptLegalConsent,
    signIn,
    signOut,
    deleteCurrentAccount,
    updateProfile,
    createTrip,
    joinTripByCode,
    updateTrip,
    deleteTrip,
    leaveTrip,
    acceptInvite,
    declineInvite,
    sendTripInvite,
    sendTripMessage,
    voteTripPoll,
    editTripMessage,
    deleteTripMessage,
    addPackingItem,
    togglePackingItem,
    deletePackingItem,
    seedStarterPacking,
    addExpense,
    deleteExpense,
    addWalletTransaction,
    addTripMemory,
    deleteTripMemory,
    publishLocation,
    requestMemberLocation,
    saveBudgetEstimate,
    deleteBudgetEstimate,
    saveItinerary,
    removeSavedItinerary,
    publishStory,
    markStoryViewed,
    toggleStoryLike,
    addStoryReaction,
    addStoryReply,
    deleteStory,
    postCommunityMessage,
    editCommunityPost,
    deleteCommunityPost,
    reportContent,
    blockUser,
    unblockUser,
    followUser,
    unfollowUser,
    acceptFollowRequest,
    declineFollowRequest,
    sendDirectMessage,
    editDirectMessage,
    deleteDirectMessage,
    markDirectThreadRead,
    clearDirectThread,
    markNotificationSeen,
    markAllNotificationsSeen,
    submitFeedback,
    replyFeedback,
    deleteFeedback,
    updateRuntimeControls,
    updateDataPolicy,
    updateReportStatus,
    runCleanupSweep,
    addTeamMember,
    removeTeamMember,
    publishAppRelease,
    resetDemoData,
  };

  return <TraomContext.Provider value={value}>{children}</TraomContext.Provider>;
};

export function useTraomStore(): TraomContextValue {
  const ctx = useContext(TraomContext);
  if (!ctx) throw new Error('useTraomStore must be used inside TraomProvider');
  return ctx;
}
