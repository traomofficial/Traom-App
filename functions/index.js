const { initializeApp } = require("firebase-admin/app");
const { FieldValue, getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");
const {
  onDocumentCreated,
  onDocumentWritten,
} = require("firebase-functions/v2/firestore");
const { logger } = require("firebase-functions");

const DATABASE_ID = "ai-studio-android-63d24c66-b461-4163-8e55-7633b56efb33";
const TOPIC_TRAOM_UPDATES = "traom_updates";

const app = initializeApp();
const db = getFirestore(app, DATABASE_ID);
const messaging = getMessaging(app);

const INVALID_TOKEN_CODES = new Set([
  "messaging/registration-token-not-registered",
  "messaging/invalid-registration-token",
]);

function cleanText(value, fallback = "", maxLen = 180) {
  const s = typeof value === "string" ? value.trim() : "";
  return (s || fallback).slice(0, maxLen);
}

/**
 * Loads valid FCM tokens for a list of recipient UIDs, excluding any specified actor UIDs.
 */
async function fetchTokensForUsers(recipientUids, excludeUids = []) {
  const excluded = new Set(excludeUids.filter(Boolean));
  const uniqueUids = [...new Set(recipientUids.filter((u) => u && !excluded.has(u)))];
  if (uniqueUids.length === 0) return [];

  const refs = uniqueUids.map((uid) => db.collection("users").doc(uid));
  const snapshots = await db.getAll(...refs);
  const targets = [];

  for (const snap of snapshots) {
    if (!snap.exists) continue;
    const token = cleanText(snap.get("fcmToken"), "", 300);
    if (token) {
      targets.push({ uid: snap.id, token });
    }
  }
  return targets;
}

/**
 * Sends a high-priority Android FCM push (notification + data) to one or more users so
 * notifications arrive immediately even when TRAOM is completely closed or locked.
 * Automatically clears dead/unregistered tokens from users/{uid}.
 */
async function sendPushToUsers({
  recipientUids,
  excludeUids = [],
  title,
  body,
  channelId,
  data = {},
}) {
  const targets = await fetchTokensForUsers(recipientUids, excludeUids);
  if (targets.length === 0) return;

  const stringData = {};
  for (const [k, v] of Object.entries(data)) {
    if (v !== undefined && v !== null) {
      stringData[k] = String(v);
    }
  }
  stringData.title = title;
  stringData.body = body;

  const tokens = targets.map((t) => t.token);
  const response = await messaging.sendEachForMulticast({
    tokens,
    notification: {
      title,
      body,
    },
    data: stringData,
    android: {
      priority: "high",
      notification: {
        channelId,
        sound: "default",
        defaultVibrateTimings: true,
        visibility: "public",
      },
    },
  });

  if (response.failureCount > 0) {
    const cleanupTasks = [];
    response.responses.forEach((res, idx) => {
      if (!res.success && res.error && INVALID_TOKEN_CODES.has(res.error.code)) {
        const badUid = targets[idx].uid;
        cleanupTasks.push(
          db.collection("users").doc(badUid).update({
            fcmToken: "",
            updatedAt: FieldValue.serverTimestamp(),
          }).catch(() => null)
        );
      }
    });
    if (cleanupTasks.length > 0) {
      await Promise.all(cleanupTasks);
    }
  }
}

/**
 * 1. Group Chat Message -> instant push to all trip crew members except sender
 */
exports.onTripMessageCreated = onDocumentCreated(
  {
    database: DATABASE_ID,
    document: "trips/{tripId}/messages/{messageId}",
  },
  async (event) => {
    const msg = event.data?.data();
    if (!msg) return;

    const tripId = event.params.tripId;
    const senderId = cleanText(msg.senderId);
    const senderName = cleanText(msg.senderName, "Crew Member", 80);
    const content = cleanText(msg.content, "Sent a new message", 240);

    let memberUids = Array.isArray(msg.memberUids) ? msg.memberUids : [];
    let tripName = "Trip Group";

    const tripSnap = await db.collection("trips").doc(tripId).get();
    if (tripSnap.exists) {
      tripName = cleanText(tripSnap.get("name"), "Trip Group", 80);
      const tripMembers = tripSnap.get("memberUids");
      if (Array.isArray(tripMembers) && tripMembers.length > 0) {
        memberUids = tripMembers;
      }
    }

    await sendPushToUsers({
      recipientUids: memberUids,
      excludeUids: [senderId],
      title: tripName,
      body: `${senderName}: ${content}`,
      channelId: "traom_group_chat",
      data: {
        type: "chat",
        channel: "chat",
        tripId,
        tripName,
        senderId,
        senderName,
        messageId: event.params.messageId,
        traom_nav_route: `trip_chat/${tripId}`,
      },
    });
  }
);

/**
 * 2. Shared Wallet Expense -> instant push to all trip crew members except payer/creator
 */
exports.onTripExpenseCreated = onDocumentCreated(
  {
    database: DATABASE_ID,
    document: "trips/{tripId}/expenses/{expenseId}",
  },
  async (event) => {
    const exp = event.data?.data();
    if (!exp) return;

    const tripId = event.params.tripId;
    const paidByUid = cleanText(exp.paidByUid);
    const createdBy = cleanText(exp.createdBy);
    const paidByName = cleanText(exp.paidByName, "Crew Member", 80);
    const expenseTitle = cleanText(exp.title, "Trip Expense", 120);
    const amountNum = Number(exp.amount) || 0;
    const rounded = Math.max(0, Math.round(amountNum));

    let memberUids = Array.isArray(exp.memberUids) ? exp.memberUids : [];
    let tripName = "Shared Wallet";

    const tripSnap = await db.collection("trips").doc(tripId).get();
    if (tripSnap.exists) {
      tripName = cleanText(tripSnap.get("name"), "Shared Wallet", 80);
      const tripMembers = tripSnap.get("memberUids");
      if (Array.isArray(tripMembers) && tripMembers.length > 0) {
        memberUids = tripMembers;
      }
    }

    await sendPushToUsers({
      recipientUids: memberUids,
      excludeUids: [paidByUid, createdBy],
      title: `${tripName} • Shared Wallet`,
      body: `${paidByName} logged ₹${rounded} for ${expenseTitle}`,
      channelId: "traom_shared_wallet",
      data: {
        type: "wallet",
        channel: "wallet",
        tripId,
        tripName,
        paidByName,
        expenseTitle,
        amount: String(amountNum),
        expenseId: event.params.expenseId,
        traom_nav_route: `shared_wallet/${tripId}?expensesMode=false`,
      },
    });
  }
);

/**
 * 3. Trip Invitation -> instant push to invited traveler
 */
exports.onTripInviteCreated = onDocumentCreated(
  {
    database: DATABASE_ID,
    document: "trip_invitations/{inviteId}",
  },
  async (event) => {
    const invite = event.data?.data();
    if (!invite || invite.status !== "pending") return;

    const recipientUid = cleanText(invite.recipientUid);
    const senderUid = cleanText(invite.senderUid);
    if (!recipientUid || recipientUid === senderUid) return;

    const senderName = cleanText(invite.senderName, "A friend", 80);
    const tripName = cleanText(invite.tripName, "Trip Group", 80);
    const destination = cleanText(invite.destination, "a new trip", 100);

    await sendPushToUsers({
      recipientUids: [recipientUid],
      excludeUids: [senderUid],
      title: `New Trip Invite: ${tripName}`,
      body: `${senderName} invited you to ${destination}. Tap to Accept or Decline.`,
      channelId: "traom_invites",
      data: {
        type: "invite",
        channel: "invite",
        inviteId: event.params.inviteId,
        tripId: cleanText(invite.tripId),
        tripName,
        destination,
        senderUid,
        senderName,
        traom_nav_route: "trips",
      },
    });
  }
);

/**
 * 4. Follow Request & Accepted Follow -> instant push to target traveler
 */
exports.onUserFollowWritten = onDocumentWritten(
  {
    database: DATABASE_ID,
    document: "user_follows/{followId}",
  },
  async (event) => {
    const before = event.data?.before?.data();
    const after = event.data?.after?.data();
    if (!after) return;

    const followerUid = cleanText(after.followerUid);
    const followingUid = cleanText(after.followingUid);
    if (!followerUid || !followingUid || followerUid === followingUid) return;

    const followerName = cleanText(after.followerName, "A traveler", 80);
    const followingName = cleanText(after.followingName, "A traveler", 80);
    const prevStatus = cleanText(before?.status).toLowerCase();
    const nextStatus = cleanText(after.status, "accepted").toLowerCase();

    // Case A: New follow request (pending)
    if (!before && nextStatus === "pending") {
      await sendPushToUsers({
        recipientUids: [followingUid],
        excludeUids: [followerUid],
        title: "New Follow Request",
        body: `${followerName} wants to follow you on TRAOM. Tap to Accept or Decline.`,
        channelId: "traom_invites",
        data: {
          type: "follow_request",
          channel: "follow_request",
          followId: event.params.followId,
          followerUid,
          followerName,
          traom_nav_route: "profile",
        },
      });
      return;
    }

    // Case B: Pending follow request was accepted -> notify the requester
    if (prevStatus === "pending" && nextStatus === "accepted") {
      await sendPushToUsers({
        recipientUids: [followerUid],
        excludeUids: [followingUid],
        title: "Follow Request Accepted",
        body: `${followingName} accepted your follow request on TRAOM!`,
        channelId: "traom_community_stories",
        data: {
          type: "new_follower",
          channel: "new_follower",
          followId: event.params.followId,
          followerUid: followingUid,
          followerName: followingName,
          traom_nav_route: "profile",
        },
      });
      return;
    }

    // Case C: Direct accepted follow created -> notify the followed user
    if (!before && nextStatus === "accepted") {
      await sendPushToUsers({
        recipientUids: [followingUid],
        excludeUids: [followerUid],
        title: "New Follower on TRAOM",
        body: `${followerName} started following you! You can now add them to group trips.`,
        channelId: "traom_community_stories",
        data: {
          type: "new_follower",
          channel: "new_follower",
          followId: event.params.followId,
          followerUid,
          followerName,
          traom_nav_route: "profile",
        },
      });
    }
  }
);

/**
 * 5. Live Location Request Ping -> instant push to offline crew member
 */
exports.onLiveLocationRequested = onDocumentWritten(
  {
    database: DATABASE_ID,
    document: "trips/{tripId}/location_requests/{targetUid}",
  },
  async (event) => {
    const req = event.data?.after?.data();
    if (!req) return;

    const tripId = event.params.tripId;
    const targetUid = event.params.targetUid;
    const requesterUid = cleanText(req.requesterUid);
    if (!targetUid || !requesterUid || requesterUid === targetUid) return;

    const tripName = cleanText(req.tripName, "Trip Crew", 80);
    const requesterName = cleanText(req.requesterName, "A crew member", 80);

    await sendPushToUsers({
      recipientUids: [targetUid],
      excludeUids: [requesterUid],
      title: `Live Location Requested • ${tripName}`,
      body: `${requesterName} asked you to turn on Live Location so your crew can track you safely.`,
      channelId: "traom_alerts",
      data: {
        type: "location_request",
        channel: "location_request",
        tripId,
        tripName,
        requesterUid,
        requesterName,
        traom_nav_route: `live_location/${tripId}`,
      },
    });
  }
);

/**
 * 6. New Community Post -> high-priority data push to traom_updates topic
 *    (Data-only so TraomFirebaseMessagingService skips notifying the author's own phone)
 */
exports.onCommunityPostCreated = onDocumentCreated(
  {
    database: DATABASE_ID,
    document: "community_posts/{postId}",
  },
  async (event) => {
    const post = event.data?.data();
    if (!post || post.visibility !== "public") return;

    const authorId = cleanText(post.authorId);
    const authorName = cleanText(post.authorName, "Traveler", 80);
    const content = cleanText(post.content, "Posted a new update", 240);
    const destinationTag = cleanText(post.destinationTag, "General", 40);

    await messaging.send({
      topic: TOPIC_TRAOM_UPDATES,
      data: {
        type: "community",
        channel: "community",
        postId: event.params.postId,
        authorId,
        senderName: authorName,
        body: content,
        destinationTag,
        traom_nav_route: "community",
      },
      android: {
        priority: "high",
      },
    });
  }
);

/**
 * 7. New Travel Story -> high-priority data push to traom_updates topic
 *    (Data-only so TraomFirebaseMessagingService skips notifying the author's own phone)
 */
exports.onTravelStoryCreated = onDocumentCreated(
  {
    database: DATABASE_ID,
    document: "travel_stories/{storyId}",
  },
  async (event) => {
    const story = event.data?.data();
    if (!story || story.visibility !== "public") return;

    const authorId = cleanText(story.authorId);
    const authorName = cleanText(story.authorName, "A traveler", 80);
    const locationLabel = cleanText(story.location, "", 100);

    await messaging.send({
      topic: TOPIC_TRAOM_UPDATES,
      data: {
        type: "story",
        channel: "story",
        storyId: event.params.storyId,
        authorId,
        authorName,
        locationLabel,
        body: locationLabel
          ? `${authorName} shared a new story from ${locationLabel}`
          : `${authorName} shared a new travel story`,
        traom_nav_route: "home",
      },
      android: {
        priority: "high",
      },
    });
  }
);

/**
 * 8. App Release Announcement -> broadcast push whenever latestVersionCode increases
 */
exports.onAppReleaseUpdated = onDocumentWritten(
  {
    database: DATABASE_ID,
    document: "app_config/release",
  },
  async (event) => {
    const before = event.data?.before?.data();
    const after = event.data?.after?.data();
    if (!after) return;

    const prevVersion = Number(before?.latestVersionCode) || 0;
    const nextVersion = Number(after.latestVersionCode) || 0;
    if (nextVersion <= prevVersion) return;

    const versionName = cleanText(after.latestVersionName, String(nextVersion), 30);
    const title = cleanText(after.title, `TRAOM Update v${versionName}`, 100);
    const body = cleanText(
      after.message,
      `TRAOM v${versionName} is now available. Tap to update.`,
      240
    );

    logger.info("Broadcasting TRAOM app release push", { nextVersion, versionName });
    await messaging.send({
      topic: TOPIC_TRAOM_UPDATES,
      notification: {
        title,
        body,
      },
      data: {
        type: "app_update",
        channel: "update",
        latestVersionCode: String(nextVersion),
        latestVersionName: versionName,
        updateUrl: cleanText(after.updateUrl, "", 400),
        traom_nav_route: "home",
      },
      android: {
        priority: "high",
        notification: {
          channelId: "traom_app_updates",
          sound: "default",
          visibility: "public",
        },
      },
    });
  }
);

/**
 * 9. 1-on-1 Direct Message -> instant push to recipient even when TRAOM is closed or locked
 */
exports.onDirectMessageCreated = onDocumentCreated(
  {
    database: DATABASE_ID,
    document: "direct_chats/{chatId}/messages/{messageId}",
  },
  async (event) => {
    const msg = event.data?.data();
    if (!msg || msg.deletedForEveryone === true) return;

    const chatId = event.params.chatId;
    const senderId = cleanText(msg.senderId);
    const senderName = cleanText(msg.senderName, "Traveler", 80);
    const content = cleanText(msg.content, "Sent you a message", 240);
    if (!senderId) return;

    let participants = Array.isArray(msg.participantUids) ? msg.participantUids : [];
    if (participants.length < 2) {
      const threadSnap = await db.collection("direct_chats").doc(chatId).get();
      if (threadSnap.exists) {
        const threadParticipants = threadSnap.get("participantUids");
        if (Array.isArray(threadParticipants)) {
          participants = threadParticipants;
        }
      }
    }

    const recipients = participants.filter((uid) => typeof uid === "string" && uid && uid !== senderId);
    if (recipients.length === 0) return;

    const navRoute = `direct_chat/${encodeURIComponent(senderId)}?peerName=${encodeURIComponent(senderName)}`;
    await sendPushToUsers({
      recipientUids: recipients,
      excludeUids: [senderId],
      title: senderName,
      body: content,
      channelId: "traom_direct_chat",
      data: {
        type: "direct_chat",
        channel: "direct_chat",
        chatId,
        messageId: event.params.messageId,
        senderId,
        senderName,
        peerUid: senderId,
        peerName: senderName,
        traom_nav_route: navRoute,
      },
    });
  }
);

