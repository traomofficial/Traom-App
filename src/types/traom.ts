export type CurrencyCode = 'INR' | 'USD' | 'EUR';
export type TripType = 'mountains' | 'coast' | 'city' | 'adventure';
export type CoverKey = 'mountains' | 'coast' | 'hero';
export type TripSchedulePhase = 'ACTIVE' | 'UPCOMING' | 'COMPLETED';
export type BottomNavTab = 'HOME' | 'TRIPS' | 'CHATS' | 'COMMUNITY' | 'PROFILE';

export type AdminRoleCode = 'NONE' | 'ANALYST' | 'MODERATOR' | 'CO_ADMIN' | 'OWNER';

export const APP_OWNER_PUBLIC_ALIAS = 'TRAOM Team';
export const APP_OWNER_EMAIL = 'traom.official@gmail.com';
export const LEGAL_POLICY_VERSION = '2026.12.v3';
export const TRAOM_SUPPORT_EMAIL = 'support@traom.in';
export const COMMUNITY_POST_TTL_MILLIS = 24 * 60 * 60 * 1000;
export const STORY_TTL_MILLIS = 24 * 60 * 60 * 1000;
export const MAX_TRIP_MEMORIES = 10;
export const SHARED_WALLET_COMING_SOON = true;
export const STORY_QUICK_EMOJIS = ['🔥', '😍', '👏', '😂', '😮', '✈️'];

export interface UserProfile {
  id: string;
  uid: string;
  name: string;
  traomId: string;
  email: string;
  phone: string;
  age: string;
  gender: string;
  featuredDestination: string;
  featuredPhotoUrl: string;
  avatarInitials: string;
  status: string;
  photoBase64: string;
  coverPhotoBase64: string;
  upiId: string;
  emergencyContact: string;
  travelStyles: string[];
  discoverable: boolean;
  communityBanUntilMillis: number;
  blockedUids: string[];
  createdAt: number;
  updatedAt: number;
}

export interface TravelerBadge {
  id: string;
  uid: string;
  name: string;
  traomId: string;
  avatarInitials: string;
  status: string;
  photoBase64: string;
  coverPhotoBase64: string;
  featuredDestination: string;
  discoverable: boolean;
  isOnline: boolean;
  lastActiveAt: number;
  createdAt: number;
}

export interface Trip {
  id: string;
  name: string;
  destination: string;
  startDate: string;
  endDate: string;
  tripType: TripType;
  currency: CurrencyCode;
  coverKey: CoverKey;
  photoBase64: string;
  createdBy: string;
  inviteCode: string;
  memberUids: string[];
  adminUids: string[];
  shareLiveLocation: boolean;
  adminOnlyChat: boolean;
  status: 'active' | 'completed';
  estimatedBudget: number;
  pinnedItinerarySteps: string[];
  sharedAlbumUrl: string;
  createdAt: number;
  updatedAt: number;
}

export interface PendingTripInvite {
  id: string;
  tripId: string;
  tripName: string;
  destination: string;
  startDate: string;
  endDate: string;
  tripType: TripType;
  senderUid: string;
  senderName: string;
  recipientUid: string;
  recipientName: string;
  status: 'pending' | 'accepted' | 'declined';
  createdAt: number;
}

export interface TripMessage {
  id: string;
  tripId: string;
  senderId: string;
  senderName: string;
  senderInitials: string;
  content: string;
  messageType: 'text' | 'system' | 'poll';
  seenByUids: string[];
  edited: boolean;
  replyToId?: string;
  replyToSenderName?: string;
  replyToContent?: string;
  pollOptions?: string[];
  pollVotes?: string[]; // "uid::optionIndex"
  createdAt: number;
  updatedAt?: number;
}

export interface PackingItem {
  id: string;
  tripId: string;
  title: string;
  category: string;
  packed: boolean;
  assignedToUid: string;
  assignedToName: string;
  createdBy: string;
  createdAt: number;
}

export const PACKING_CATEGORIES = ['Essentials', 'Gear', 'Clothing', 'Documents', 'Health', 'Other'];

export const STARTER_PACKING_ITEMS: Array<[string, string]> = [
  ['Government ID & Tickets', 'Documents'],
  ['Powerbank & Charging Cables', 'Gear'],
  ['First-Aid Kit & Basic Meds', 'Health'],
  ['Reusable Water Bottles', 'Essentials'],
  ['Weather Jacket / Rainwear', 'Clothing'],
  ['Torch & Cash Backup', 'Essentials'],
];

export type ExpenseCategory = 'Stay' | 'Food' | 'Travel' | 'Activity' | 'Other';
export const EXPENSE_CATEGORIES: ExpenseCategory[] = ['Stay', 'Food', 'Travel', 'Activity', 'Other'];

export interface TripExpense {
  id: string;
  tripId: string;
  title: string;
  category: ExpenseCategory;
  amount: number;
  currency: CurrencyCode;
  paidByUid: string;
  paidByName: string;
  splitAmongUids: string[];
  settledByUids: string[];
  createdBy: string;
  receiptBase64: string;
  linkedTxId: string;
  createdAt: number;
}

export interface WalletTransaction {
  id: string;
  tripId: string;
  txType: 'TOP_UP' | 'WALLET_PAY' | 'DIRECT_PAY' | 'SETTLEMENT';
  paymentChannel: 'SHARED_POOL' | 'UPI_GATEWAY' | 'CASH_LOG';
  title: string;
  category: string;
  amount: number;
  currency: CurrencyCode;
  actorUid: string;
  actorName: string;
  payeeName: string;
  payeeUpiId: string;
  counterpartyUid: string;
  referenceCode: string;
  status: 'COMPLETED' | 'PENDING';
  createdAt: number;
}

export interface MemberSettlement {
  uid: string;
  name: string;
  netBalance: number;
  upiId: string;
}

export interface SuggestedTransfer {
  fromUid: string;
  fromName: string;
  toUid: string;
  toName: string;
  toUpiId: string;
  amount: number;
}

export interface LiveLocation {
  id: string;
  tripId: string;
  uid: string;
  displayName: string;
  latitude: number;
  longitude: number;
  accuracyMeters: number;
  isSharing: boolean;
  updatedAt: number;
}

export interface LiveLocationRequest {
  id: string;
  tripId: string;
  tripName: string;
  requesterUid: string;
  requesterName: string;
  targetUid: string;
  targetName: string;
  createdAt: number;
}

export interface TripMemory {
  id: string;
  tripId: string;
  uploadedBy: string;
  uploaderName: string;
  photoBase64: string;
  caption: string;
  createdAt: number;
}

export interface BudgetEstimate {
  id: string;
  userId: string;
  title: string;
  destination: string;
  days: number;
  travelersCount: number;
  transportCost: number;
  stayPerNight: number;
  foodPerDay: number;
  activitiesCost: number;
  bufferPercent: number;
  currency: CurrencyCode;
  totalCost: number;
  perPersonCost: number;
  createdAt: number;
}

export interface SavedItinerary {
  id: string;
  userId: string;
  placeName: string;
  region: string;
  bestSeason: string;
  budgetHint: string;
  highlight: string;
  coverKey: CoverKey;
  photoUrl: string;
  itinerarySteps: string[];
  createdAt: number;
}

export interface CommunityPost {
  id: string;
  authorId: string;
  authorName: string;
  authorInitials: string;
  destinationTag: string;
  content: string;
  seenByUids: string[];
  edited: boolean;
  replyToId?: string;
  replyToAuthorName?: string;
  replyToContent?: string;
  mentionedUserIds: string[];
  mentionedUserNames: string[];
  createdAt: number;
  expiresAt: number;
}

export type StoryMoodTag = 'Adventure' | 'Scenic' | 'Food' | 'Roadtrip' | 'Culture';
export type StoryMusicStyle = 'vinyl' | 'pill' | 'card' | 'lyrics' | 'hidden';

export interface StoryReactionEntry {
  uid: string;
  name: string;
  emoji: string;
  timestampMillis: number;
}

export interface StoryReplyEntry {
  uid: string;
  name: string;
  message: string;
  timestampMillis: number;
}

export interface TravelStory {
  id: string;
  authorId: string;
  authorName: string;
  authorInitials: string;
  location: string;
  caption: string;
  moodTag: StoryMoodTag;
  coverKey: CoverKey;
  photoBase64: string;
  musicTitle: string;
  musicArtist: string;
  musicStyle: StoryMusicStyle;
  musicLyricLine: string;
  viewedByUids: string[];
  likedByUids: string[];
  reactions: StoryReactionEntry[];
  replies: StoryReplyEntry[];
  createdAt: number;
  expiresAt: number;
}

export interface UserFeedback {
  id: string;
  userId: string;
  userName: string;
  rating: number;
  category: 'UI & Design' | 'Trip Tools' | 'Chat & Sync' | 'Feature Request' | 'Bug Report';
  message: string;
  ownerReply: string;
  ownerReplyAuthor: string;
  ownerReplyStatus: '' | 'Pending' | 'In Progress' | 'Resolved';
  ownerRepliedAt?: number;
  createdAt: number;
}

export interface UserFollow {
  id: string;
  followerUid: string;
  followingUid: string;
  followerName: string;
  followingName: string;
  status: 'accepted' | 'pending';
  createdAt: number;
}

export interface DirectChatThread {
  id: string;
  participantUids: [string, string];
  participantNames: Record<string, string>;
  lastMessage: string;
  lastSenderUid: string;
  lastSenderName: string;
  lastMessageAt: number;
  unreadByUids: string[];
  readAtByUid: Record<string, number>;
  clearedAtByUid: Record<string, number>;
  hiddenForUids: string[];
  updatedAt: number;
}

export interface DirectChatMessage {
  id: string;
  chatId: string;
  senderId: string;
  senderName: string;
  content: string;
  storyRefId?: string;
  storyRefCaption?: string;
  replyToId?: string;
  replyToSenderName?: string;
  replyToContent?: string;
  edited: boolean;
  deletedForUids: string[];
  deletedForEveryone: boolean;
  createdAt: number;
}

export interface DataStorePolicyConfig {
  policyVersion: string;
  maxProfileDocSizeMb: number;
  maxDocsPerProfile: number;
  storyRetentionHours: number;
  communityPostRetentionHours: number;
  storageWarningThresholdMb: number;
  autoCleanExpiredMedia: boolean;
  enforceStrictCompression: boolean;
  policySummary: string;
  updatedBy: string;
  updatedAt: number;
}

export interface AdminRuntimeControls {
  maintenanceMode: boolean;
  maintenanceMessage: string;
  storiesEnabled: boolean;
  communityLoungeEnabled: boolean;
  directChatEnabled: boolean;
  newTripsEnabled: boolean;
  broadcastEnabled: boolean;
  broadcastLevel: 'info' | 'feature' | 'warning' | 'promo';
  broadcastTitle: string;
  broadcastMessage: string;
  updatedBy: string;
  updatedAt: number;
}

export interface AdminAuditLogEntry {
  id: string;
  actionType:
    | 'DATA_POLICY'
    | 'RUNTIME_CONTROL'
    | 'REPORT_MODERATED'
    | 'CONTENT_REMOVED'
    | 'CLEANUP_SWEEP'
    | 'RELEASE_PUBLISHED'
    | 'TEAM_ACCESS';
  title: string;
  details: string;
  actorAlias: string;
  createdAt: number;
}

export interface AdminTeamMember {
  id: string;
  email: string;
  displayName: string;
  role: Exclude<AdminRoleCode, 'NONE' | 'OWNER'>;
  active: boolean;
  note: string;
  addedBy: string;
  createdAt: number;
}

export interface ContentSafetyReport {
  id: string;
  reporterUid: string;
  targetType: 'community_post' | 'travel_story';
  targetId: string;
  targetAuthorUid: string;
  targetAuthorName: string;
  reason: string;
  details: string;
  targetPreview: string;
  status: 'open' | 'reviewed' | 'resolved';
  createdAt: number;
}

export interface AppReleaseConfig {
  latestVersionCode: number;
  latestVersionName: string;
  title: string;
  message: string;
  whatsNew: string;
  updateUrl: string;
  forceUpdate: boolean;
  updatedBy: string;
  updatedAt: number;
}

export const CONTENT_REPORT_REASONS = [
  'Harassment or Abusive Language',
  'Spam or Scam Link',
  'Inappropriate or Explicit Content',
  'Hate Speech or Threat',
  'Misleading / Fake Information',
  'Other Safety Concern',
];

export type AppRoute =
  | { name: 'home' }
  | { name: 'trips' }
  | { name: 'create_group'; destination?: string; budget?: number; currency?: CurrencyCode; days?: number; vibe?: string }
  | { name: 'budget_estimator'; destination?: string }
  | { name: 'explore' }
  | { name: 'community' }
  | { name: 'feedback' }
  | { name: 'profile' }
  | { name: 'story_viewer'; authorGroupIndex: number }
  | { name: 'trip_details'; tripId: string }
  | { name: 'trip_chat'; tripId: string }
  | { name: 'shared_wallet'; tripId: string; expensesMode?: boolean }
  | { name: 'live_location'; tripId: string }
  | { name: 'direct_messages' }
  | { name: 'direct_chat'; peerUid: string; peerName: string }
  | { name: 'notifications' }
  | { name: 'owner_command_center' };
