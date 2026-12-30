const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const ts = () => new Date(Date.now() - 1000);

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write users, trips, or community", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("trips").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauth.collection("community_posts").where("visibility", "==", "public").get());
});

test("PII Isolation: Bob cannot read Alice's private user profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      name: "Alice Traveler",
      email: "alice@traom.app",
      phone: "+919999999999",
      avatarInitials: "AT",
      status: "Exploring",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ name: "Hacked" })
  );
});

test("Shadow Update Test: Ghost field rejected on user profile and trip", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      name: "Alice",
      email: "alice@traom.app",
      avatarInitials: "A",
      status: "Ready",
      isAdmin: true,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
});

test("Trip CRUD, member isolation, and completed terminal state lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const tripRef = aliceDb.collection("trips").doc("trip_ladakh_1");
  await assertSucceeds(
    tripRef.set({
      name: "Ladakh Riders",
      destination: "Leh, Ladakh",
      startDate: "2026-12-01",
      endDate: "2026-12-08",
      tripType: "mountains",
      currency: "INR",
      coverKey: "mountains",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      shareLiveLocation: true,
      adminOnlyChat: false,
      status: "active",
      estimatedBudget: 35000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Member Bob can query and read
  await assertSucceeds(
    bobDb.collection("trips").where("memberUids", "array-contains", BOB_UID).get()
  );
  // Non-member Charlie cannot read or query without matching filter
  await assertFails(charlieDb.collection("trips").doc("trip_ladakh_1").get());
  await assertFails(charlieDb.collection("trips").get());

  // Complete trip -> terminal state lock prevents further updates
  await assertSucceeds(
    tripRef.update({ status: "completed", updatedAt: ts() })
  );
  await assertFails(
    tripRef.update({ name: "Reopened", updatedAt: ts() })
  );
});

test("Trip chat, adminOnlyChat enforcement, expenses, and live location", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("trips").doc("trip_goa_1").set({
      name: "Goa Escape",
      destination: "South Goa",
      startDate: "2026-12-10",
      endDate: "2026-12-14",
      tripType: "coast",
      currency: "INR",
      coverKey: "coast",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      shareLiveLocation: true,
      adminOnlyChat: true,
      status: "active",
      estimatedBudget: 20000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // adminOnlyChat is true: Alice can message, Bob cannot
  await assertSucceeds(
    aliceDb
      .collection("trips")
      .doc("trip_goa_1")
      .collection("messages")
      .doc("msg_1")
      .set({
        tripId: "trip_goa_1",
        senderId: ALICE_UID,
        senderName: "Alice",
        senderInitials: "AL",
        content: "Welcome to Goa!",
        messageType: "text",
        memberUids: [ALICE_UID, BOB_UID],
        createdAt: ts(),
      })
  );
  await assertFails(
    bobDb
      .collection("trips")
      .doc("trip_goa_1")
      .collection("messages")
      .doc("msg_2")
      .set({
        tripId: "trip_goa_1",
        senderId: BOB_UID,
        senderName: "Bob",
        senderInitials: "BO",
        content: "Hi!",
        messageType: "text",
        memberUids: [ALICE_UID, BOB_UID],
        createdAt: ts(),
      })
  );

  // Member Bob can add an expense and share own location; Charlie cannot
  await assertSucceeds(
    bobDb
      .collection("trips")
      .doc("trip_goa_1")
      .collection("expenses")
      .doc("exp_1")
      .set({
        tripId: "trip_goa_1",
        title: "Beach Villa",
        category: "Stay",
        amount: 8000,
        currency: "INR",
        paidByUid: BOB_UID,
        paidByName: "Bob",
        splitAmongUids: [ALICE_UID, BOB_UID],
        settledByUids: [BOB_UID],
        memberUids: [ALICE_UID, BOB_UID],
        createdBy: BOB_UID,
        createdAt: ts(),
        updatedAt: ts(),
      })
  );
  await assertFails(
    charlieDb
      .collection("trips")
      .doc("trip_goa_1")
      .collection("expenses")
      .doc("exp_1")
      .get()
  );
  await assertFails(
    charlieDb
      .collection("trips")
      .doc("trip_goa_1")
      .collection("expenses")
      .get()
  );

  await assertSucceeds(
    bobDb
      .collection("trips")
      .doc("trip_goa_1")
      .collection("locations")
      .doc(BOB_UID)
      .set({
        tripId: "trip_goa_1",
        uid: BOB_UID,
        displayName: "Bob",
        latitude: 15.2993,
        longitude: 74.124,
        accuracyMeters: 12.5,
        isSharing: true,
        memberUids: [ALICE_UID, BOB_UID],
        updatedAt: ts(),
      })
  );
  await assertFails(
    bobDb
      .collection("trips")
      .doc("trip_goa_1")
      .collection("locations")
      .doc(ALICE_UID)
      .set({
        tripId: "trip_goa_1",
        uid: ALICE_UID,
        displayName: "Spoof",
        latitude: 15.2,
        longitude: 74.1,
        accuracyMeters: 10,
        isSharing: true,
        memberUids: [ALICE_UID, BOB_UID],
        updatedAt: ts(),
      })
  );
});

test("Travelers directory, Budget Estimates, and Community Lounge", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("travelers").doc(ALICE_UID).set({
      uid: ALICE_UID,
      name: "Alice",
      avatarInitials: "AL",
      status: "Ready for trips",
      discoverable: true,
      isOnline: true,
      lastActiveAt: ts(),
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("travelers").doc(ALICE_UID).update({
      isOnline: false,
      lastActiveAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertFails(
    bobDb.collection("travelers").doc(ALICE_UID).update({
      isOnline: true,
      lastActiveAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    bobDb.collection("travelers").where("discoverable", "==", true).get()
  );
  // Unfiltered list fails
  await assertFails(bobDb.collection("travelers").get());

  // Budget estimates isolated to owner
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("budget_estimates")
      .doc("est_1")
      .set({
        userId: ALICE_UID,
        title: "Spiti Valley",
        destination: "Kaza",
        days: 6,
        travelersCount: 4,
        transportCost: 12000,
        stayPerNight: 2500,
        foodPerDay: 1200,
        activitiesCost: 4000,
        bufferPercent: 10,
        currency: "INR",
        totalCost: 39270,
        perPersonCost: 9817.5,
        createdAt: ts(),
        updatedAt: ts(),
      })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("budget_estimates").get()
  );

  // Community post
  await assertSucceeds(
    aliceDb.collection("community_posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      destinationTag: "Ladakh",
      content: "Carry extra power banks above 4000m!",
      visibility: "public",
      createdAt: ts(),
    })
  );
  await assertSucceeds(
    bobDb.collection("community_posts").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("community_posts").doc("post_1").delete());
});

test("Travel Stories 24h TTL, view tracking, photoBase64, and Feedback owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const expiresAt = new Date(Date.now() + 24 * 60 * 60 * 1000);

  await assertSucceeds(
    aliceDb.collection("travel_stories").doc("story_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      location: "Spiti Valley",
      caption: "Morning views from Key Monastery!",
      moodTag: "Scenic",
      coverKey: "mountains",
      photoBase64: "dGVzdF9waG90bw==",
      viewedByUids: [],
      viewerEntries: [],
      visibility: "public",
      createdAt: ts(),
      expiresAt,
    })
  );
  await assertSucceeds(
    bobDb.collection("travel_stories").where("visibility", "==", "public").get()
  );
  // Bob records his view
  await assertSucceeds(
    bobDb.collection("travel_stories").doc("story_1").update({
      viewedByUids: [BOB_UID],
      viewerEntries: [`${BOB_UID}::Bob`],
    })
  );
  // Bob cannot tamper with caption or delete Alice's story
  await assertFails(
    bobDb.collection("travel_stories").doc("story_1").update({ caption: "Hacked" })
  );
  await assertFails(bobDb.collection("travel_stories").doc("story_1").delete());

  // Private feedback is rejected (public-only feedback enforced)
  await assertFails(
    aliceDb.collection("feedback").doc("fb_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      rating: 5,
      category: "Trip Tools",
      message: "Private feedback should fail",
      visibility: "private",
      createdAt: ts(),
    })
  );
  // Public feedback creation succeeds
  await assertSucceeds(
    aliceDb.collection("feedback").doc("fb_public_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      rating: 5,
      category: "Feature Request",
      message: "Haridwar itinerary saved smoothly to profile!",
      visibility: "public",
      createdAt: ts(),
    })
  );
  // Unfiltered list is denied
  await assertFails(bobDb.collection("feedback").get());
  // Public feedback is readable by other signed-in travelers, but cannot be replied to or deleted by them
  await assertSucceeds(
    bobDb.collection("feedback").where("visibility", "==", "public").get()
  );
  await assertSucceeds(bobDb.collection("feedback").doc("fb_public_1").get());
  await assertFails(
    bobDb.collection("feedback").doc("fb_public_1").update({
      ownerReply: "Fake non-owner reply",
      ownerReplyAuthor: "Bob",
      ownerReplyStatus: "Resolved",
      ownerRepliedAt: ts(),
    })
  );
  await assertFails(bobDb.collection("feedback").doc("fb_public_1").delete());

  // App Owner (traom.official@gmail.com) can reply & update status cleanly, without altering user message
  const ownerDb = testEnv.authenticatedContext("owner_uid", {
    email: "traom.official@gmail.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    ownerDb.collection("feedback").doc("fb_public_1").update({
      ownerReply: "Thanks Alice! Glad Haridwar itinerary helped.",
      ownerReplyAuthor: "TRAOM Owner",
      ownerReplyStatus: "Resolved",
      ownerRepliedAt: ts(),
    })
  );
  await assertFails(
    ownerDb.collection("feedback").doc("fb_public_1").update({
      message: "Altered user review",
      ownerReply: "Reply",
      ownerReplyAuthor: "TRAOM Owner",
      ownerReplyStatus: "Resolved",
      ownerRepliedAt: ts(),
    })
  );
});

test("Invite code lookup, join trip by code, remove/leave member, and delete own messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("trips").doc("trip_inv_1").set({
      name: "Manali Crew",
      destination: "Manali, HP",
      startDate: "2026-12-25",
      endDate: "2026-12-30",
      tripType: "mountains",
      currency: "INR",
      coverKey: "mountains",
      createdBy: ALICE_UID,
      inviteCode: "TRM99X",
      memberUids: [ALICE_UID],
      shareLiveLocation: true,
      adminOnlyChat: false,
      status: "active",
      estimatedBudget: 25000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("trip_invites").doc("TRM99X").set({
      inviteCode: "TRM99X",
      tripId: "trip_inv_1",
      tripName: "Manali Crew",
      destination: "Manali, HP",
      createdBy: ALICE_UID,
      createdAt: ts(),
    })
  );

  // Listing all invites is denied; exact get by code succeeds for signed-in user
  await assertFails(bobDb.collection("trip_invites").get());
  await assertSucceeds(bobDb.collection("trip_invites").doc("TRM99X").get());

  // Bob joins trip_inv_1 using inviteCode
  await assertSucceeds(
    bobDb.collection("trips").doc("trip_inv_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: ts(),
    })
  );

  // Bob sends a message and deletes his own message; Charlie cannot send
  await assertSucceeds(
    bobDb.collection("trips").doc("trip_inv_1").collection("messages").doc("m_bob").set({
      tripId: "trip_inv_1",
      senderId: BOB_UID,
      senderName: "Bob",
      senderInitials: "BO",
      content: "Joined via invite!",
      messageType: "text",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts(),
    })
  );
  await assertSucceeds(
    bobDb.collection("trips").doc("trip_inv_1").collection("messages").doc("m_bob").delete()
  );

  // Bob leaves the trip
  await assertSucceeds(
    bobDb.collection("trips").doc("trip_inv_1").update({
      memberUids: [ALICE_UID],
      updatedAt: ts(),
    })
  );

  // Charlie cannot force-join without being in incoming memberUids properly (cannot overwrite Alice out)
  await assertFails(
    charlieDb.collection("trips").doc("trip_inv_1").update({
      memberUids: [CHARLIE_UID],
      updatedAt: ts(),
    })
  );
});

test("Shared Wallet ledger transactions: member access, immutable updates, non-member isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("trips").doc("trip_wallet_1").set({
      name: "Kasol Weekend",
      destination: "Kasol, HP",
      startDate: "2026-12-18",
      endDate: "2026-12-21",
      tripType: "mountains",
      currency: "INR",
      coverKey: "mountains",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      shareLiveLocation: true,
      adminOnlyChat: false,
      status: "active",
      estimatedBudget: 15000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Alice tops up pool, Bob pays via UPI gateway from pool
  await assertSucceeds(
    aliceDb
      .collection("trips")
      .doc("trip_wallet_1")
      .collection("wallet_transactions")
      .doc("tx_1")
      .set({
        tripId: "trip_wallet_1",
        txType: "TOP_UP",
        paymentChannel: "SHARED_POOL",
        title: "Pool Contribution",
        category: "Pool",
        amount: 5000,
        currency: "INR",
        actorUid: ALICE_UID,
        actorName: "Alice",
        payeeName: "Shared Trip Pool",
        payeeUpiId: "",
        counterpartyUid: "",
        referenceCode: "TRM-100001",
        status: "COMPLETED",
        memberUids: [ALICE_UID, BOB_UID],
        createdAt: ts(),
      })
  );

  await assertSucceeds(
    bobDb
      .collection("trips")
      .doc("trip_wallet_1")
      .collection("wallet_transactions")
      .doc("tx_2")
      .set({
        tripId: "trip_wallet_1",
        txType: "WALLET_PAY",
        paymentChannel: "UPI_GATEWAY",
        title: "Riverview Cafe",
        category: "Food",
        amount: 1200,
        currency: "INR",
        actorUid: BOB_UID,
        actorName: "Bob",
        payeeName: "Riverview Cafe",
        payeeUpiId: "riverview@okicici",
        counterpartyUid: "",
        referenceCode: "TRM-100002",
        status: "COMPLETED",
        memberUids: [ALICE_UID, BOB_UID],
        createdAt: ts(),
      })
  );

  // Non-actor/non-admin Bob cannot tamper with Alice's ledger transaction
  await assertFails(
    bobDb
      .collection("trips")
      .doc("trip_wallet_1")
      .collection("wallet_transactions")
      .doc("tx_1")
      .update({ amount: 9000 })
  );

  // Even actor Alice cannot tamper with immutable audit fields (txType / referenceCode)
  await assertFails(
    aliceDb
      .collection("trips")
      .doc("trip_wallet_1")
      .collection("wallet_transactions")
      .doc("tx_1")
      .update({ referenceCode: "TAMPERED-999" })
  );

  // Actor Alice can update title/category/amount when syncing an expense edit
  await assertSucceeds(
    aliceDb
      .collection("trips")
      .doc("trip_wallet_1")
      .collection("wallet_transactions")
      .doc("tx_1")
      .update({ amount: 5500, title: "Updated Pool Contribution" })
  );

  // Non-member Charlie cannot read or write wallet ledger
  await assertFails(
    charlieDb
      .collection("trips")
      .doc("trip_wallet_1")
      .collection("wallet_transactions")
      .doc("tx_1")
      .get()
  );
});

test("Pending 3rd-party trip invitations, seen receipts in group & community chat, story likes, and extended profile fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Extended UserProfile fields (age, gender, featuredDestination, featuredPhotoUrl)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      name: "Alice",
      email: "alice@traom.app",
      phone: "+919999999999",
      age: "26",
      gender: "Female",
      featuredDestination: "Haridwar Ganga Aarti",
      featuredPhotoUrl: "https://example.com/haridwar.jpg",
      avatarInitials: "AL",
      status: "Exploring Haridwar",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Alice creates trip with ONLY herself in memberUids
  await assertSucceeds(
    aliceDb.collection("trips").doc("trip_safe_1").set({
      name: "Haridwar Yatra",
      destination: "Haridwar, UK",
      startDate: "2026-12-10",
      endDate: "2026-12-12",
      tripType: "adventure",
      currency: "INR",
      coverKey: "mountains",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID],
      shareLiveLocation: true,
      adminOnlyChat: false,
      status: "active",
      estimatedBudget: 9000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Alice sends pending invite to Bob; Bob cannot be auto-added without consent
  const inviteId = `trip_safe_1_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("trip_invitations").doc(inviteId).set({
      tripId: "trip_safe_1",
      tripName: "Haridwar Yatra",
      destination: "Haridwar, UK",
      startDate: "2026-12-10",
      endDate: "2026-12-12",
      tripType: "adventure",
      senderUid: ALICE_UID,
      senderName: "Alice",
      recipientUid: BOB_UID,
      recipientName: "Bob",
      status: "pending",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Charlie cannot read Bob's pending invite or join trip_safe_1
  await assertFails(charlieDb.collection("trip_invitations").doc(inviteId).get());
  await assertFails(
    charlieDb.collection("trips").doc("trip_safe_1").update({
      memberUids: [ALICE_UID, CHARLIE_UID],
      updatedAt: ts(),
    })
  );

  // Bob accepts his invite atomically via WriteBatch
  const batch = bobDb.batch();
  batch.update(bobDb.collection("trips").doc("trip_safe_1"), {
    memberUids: [ALICE_UID, BOB_UID],
    updatedAt: ts(),
  });
  batch.update(bobDb.collection("trip_invitations").doc(inviteId), {
    status: "accepted",
    updatedAt: ts(),
  });
  await assertSucceeds(batch.commit());

  // Alice sends group message, Bob marks it seen
  await assertSucceeds(
    aliceDb.collection("trips").doc("trip_safe_1").collection("messages").doc("m_seen_1").set({
      tripId: "trip_safe_1",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderInitials: "AL",
      content: "Evening Ganga Aarti at 6 PM!",
      messageType: "text",
      memberUids: [ALICE_UID, BOB_UID],
      seenByUids: [ALICE_UID],
      seenByEntries: [`${ALICE_UID}::Alice`],
      createdAt: ts(),
    })
  );
  await assertSucceeds(
    bobDb.collection("trips").doc("trip_safe_1").collection("messages").doc("m_seen_1").update({
      seenByUids: [ALICE_UID, BOB_UID],
      seenByEntries: [`${ALICE_UID}::Alice`, `${BOB_UID}::Bob`],
    })
  );
  await assertFails(
    bobDb.collection("trips").doc("trip_safe_1").collection("messages").doc("m_seen_1").update({
      content: "Tampered",
    })
  );

  // Community post seen tracking
  await assertSucceeds(
    aliceDb.collection("community_posts").doc("post_seen_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      destinationTag: "Haridwar",
      content: "Har Ki Pauri evening aarti tips",
      seenByUids: [ALICE_UID],
      seenByEntries: [`${ALICE_UID}::Alice`],
      visibility: "public",
      createdAt: ts(),
    })
  );
  await assertSucceeds(
    bobDb.collection("community_posts").doc("post_seen_1").update({
      seenByUids: [ALICE_UID, BOB_UID],
      seenByEntries: [`${ALICE_UID}::Alice`, `${BOB_UID}::Bob`],
    })
  );

  // Travel story like & unlike
  const expiresAt = new Date(Date.now() + 24 * 60 * 60 * 1000);
  await assertSucceeds(
    aliceDb.collection("travel_stories").doc("story_like_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      location: "Haridwar",
      caption: "Ganga Aarti glow!",
      moodTag: "Culture",
      coverKey: "hero",
      musicTitle: "Ganga Evening Bells",
      musicArtist: "Rishikesh Folk",
      viewedByUids: [],
      viewerEntries: [],
      likedByUids: [],
      likerEntries: [],
      visibility: "public",
      createdAt: ts(),
      expiresAt,
    })
  );
  await assertSucceeds(
    bobDb.collection("travel_stories").doc("story_like_1").update({
      likedByUids: [BOB_UID],
      likerEntries: [`${BOB_UID}::Bob`],
    })
  );
  // Another user (Alice) must NOT be able to wipe Bob's like or forge another UID's like
  await assertFails(
    aliceDb.collection("travel_stories").doc("story_like_1").update({
      likedByUids: [],
      likerEntries: [],
    })
  );
  await assertSucceeds(
    aliceDb.collection("travel_stories").doc("story_like_1").update({
      likedByUids: [BOB_UID, ALICE_UID],
      likerEntries: [`${BOB_UID}::Bob`, `${ALICE_UID}::Alice`],
    })
  );
  // Bob can only remove his own like, preserving Alice's like
  await assertSucceeds(
    bobDb.collection("travel_stories").doc("story_like_1").update({
      likedByUids: [ALICE_UID],
      likerEntries: [`${ALICE_UID}::Alice`],
    })
  );
  // Bob cannot wipe Alice's remaining like
  await assertFails(
    bobDb.collection("travel_stories").doc("story_like_1").update({
      likedByUids: [],
      likerEntries: [],
    })
  );
});

test("Saved Profile Itineraries: owner save, update, delete, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const itinRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("saved_itineraries")
    .doc("haridwar");

  await assertSucceeds(
    itinRef.set({
      userId: ALICE_UID,
      placeName: "Haridwar",
      region: "Uttarakhand, India",
      bestSeason: "Oct–Apr",
      budgetHint: "₹4k/day",
      highlight: "Sacred Ganga Aarti at Har Ki Pauri and riverside temples.",
      coverKey: "mountains",
      photoUrl: "https://example.org/haridwar.jpg",
      itinerarySteps: [
        "Day 1 Morning: Dip at Har Ki Pauri & walk Bara Bazaar.",
        "Day 1 Evening: Attend Ganga Aarti at dusk.",
      ],
      createdAt: ts(),
    })
  );

  // Bob cannot read or delete Alice's saved itinerary
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_itineraries").doc("haridwar").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_itineraries").doc("haridwar").delete()
  );

  // Alice can remove her saved itinerary
  await assertSucceeds(itinRef.delete());
});

test("Trip completion locks live location sharing and organizer stops active crew pins", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const tripRef = aliceDb.collection("trips").doc("trip_done_loc");
  await assertSucceeds(
    tripRef.set({
      name: "Spiti Drive",
      destination: "Kaza",
      startDate: "2026-12-01",
      endDate: "2026-12-05",
      tripType: "mountains",
      currency: "INR",
      coverKey: "mountains",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      shareLiveLocation: true,
      adminOnlyChat: false,
      status: "active",
      estimatedBudget: 25000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Bob shares live pin while trip is active
  const bobPinRef = bobDb.collection("trips").doc("trip_done_loc").collection("locations").doc(BOB_UID);
  await assertSucceeds(
    bobPinRef.set({
      tripId: "trip_done_loc",
      uid: BOB_UID,
      displayName: "Bob",
      latitude: 32.2276,
      longitude: 78.0715,
      accuracyMeters: 8.0,
      isSharing: true,
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: ts(),
    })
  );

  // Organizer Alice marks trip completed + turns off shareLiveLocation + stops Bob's active pin atomically
  const batch = aliceDb.batch();
  batch.update(tripRef, {
    status: "completed",
    shareLiveLocation: false,
    updatedAt: ts(),
  });
  batch.update(
    aliceDb.collection("trips").doc("trip_done_loc").collection("locations").doc(BOB_UID),
    { isSharing: false, updatedAt: ts() }
  );
  await assertSucceeds(batch.commit());

  // Bob cannot re-enable isSharing: true after trip completion
  await assertFails(
    bobPinRef.set({
      tripId: "trip_done_loc",
      uid: BOB_UID,
      displayName: "Bob",
      latitude: 32.23,
      longitude: 78.08,
      accuracyMeters: 6.0,
      isSharing: true,
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: ts(),
    })
  );
});

test("Group chat & community post reply + author-only edit, video/music stories, and unlimited re-invites", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("trips").doc("trip_reinvite_1").set({
      name: "Unlimited Crew Trip",
      destination: "Munnar",
      startDate: "2026-12-10",
      endDate: "2026-12-14",
      tripType: "mountains",
      currency: "INR",
      coverKey: "mountains",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID],
      shareLiveLocation: true,
      adminOnlyChat: false,
      status: "active",
      estimatedBudget: 18000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Unlimited friend re-invite flow: create pending -> Bob declines -> Alice re-invites via update -> Bob accepts
  const invId = `trip_reinvite_1_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("trip_invitations").doc(invId).set({
      tripId: "trip_reinvite_1",
      tripName: "Unlimited Crew Trip",
      destination: "Munnar",
      startDate: "2026-12-10",
      endDate: "2026-12-14",
      tripType: "mountains",
      senderUid: ALICE_UID,
      senderName: "Alice",
      recipientUid: BOB_UID,
      recipientName: "Bob",
      status: "pending",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    bobDb.collection("trip_invitations").doc(invId).update({
      status: "declined",
      updatedAt: ts(),
    })
  );
  // Alice re-invites Bob to pending
  await assertSucceeds(
    aliceDb.collection("trip_invitations").doc(invId).update({
      tripName: "Unlimited Crew Trip",
      destination: "Munnar",
      startDate: "2026-12-10",
      endDate: "2026-12-14",
      tripType: "mountains",
      senderUid: ALICE_UID,
      senderName: "Alice",
      recipientName: "Bob",
      status: "pending",
      updatedAt: ts(),
    })
  );
  // Bob accepts on second invite
  const acceptBatch = bobDb.batch();
  acceptBatch.update(bobDb.collection("trips").doc("trip_reinvite_1"), {
    memberUids: [ALICE_UID, BOB_UID],
    updatedAt: ts(),
  });
  acceptBatch.update(bobDb.collection("trip_invitations").doc(invId), {
    status: "accepted",
    updatedAt: ts(),
  });
  await assertSucceeds(acceptBatch.commit());

  // Group chat reply + author edit (and deny non-author edit)
  const msg1Ref = aliceDb.collection("trips").doc("trip_reinvite_1").collection("messages").doc("m_orig");
  await assertSucceeds(
    msg1Ref.set({
      tripId: "trip_reinvite_1",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderInitials: "AL",
      content: "Meet at tea gardens at 7",
      messageType: "text",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts(),
    })
  );
  // Alice edits own message
  await assertSucceeds(
    msg1Ref.update({
      content: "Meet at tea gardens at 7:30 AM",
      edited: true,
      updatedAt: ts(),
    })
  );
  // Bob cannot edit Alice's message
  await assertFails(
    bobDb.collection("trips").doc("trip_reinvite_1").collection("messages").doc("m_orig").update({
      content: "Bob spoof",
      edited: true,
      updatedAt: ts(),
    })
  );
  // Bob replies to Alice's message
  await assertSucceeds(
    bobDb.collection("trips").doc("trip_reinvite_1").collection("messages").doc("m_reply").set({
      tripId: "trip_reinvite_1",
      senderId: BOB_UID,
      senderName: "Bob",
      senderInitials: "BO",
      content: "Sounds great, on my way!",
      messageType: "text",
      replyToId: "m_orig",
      replyToSenderName: "Alice",
      replyToContent: "Meet at tea gardens at 7:30 AM",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts(),
    })
  );

  // Community post edit + reply
  const postRef = aliceDb.collection("community_posts").doc("post_edit_1");
  await assertSucceeds(
    postRef.set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      destinationTag: "Munnar",
      content: "Morning mist at Top Station!",
      visibility: "public",
      createdAt: ts(),
    })
  );
  await assertSucceeds(
    postRef.update({
      destinationTag: "Munnar Hills",
      content: "Morning mist at Top Station — carry jackets!",
      edited: true,
      updatedAt: ts(),
    })
  );
  await assertFails(
    bobDb.collection("community_posts").doc("post_edit_1").update({
      destinationTag: "Hacked",
      content: "Hacked",
      edited: true,
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    bobDb.collection("community_posts").doc("post_reply_1").set({
      authorId: BOB_UID,
      authorName: "Bob",
      authorInitials: "BO",
      destinationTag: "Munnar",
      content: "Thanks for the tip!",
      replyToId: "post_edit_1",
      replyToAuthorName: "Alice",
      replyToContent: "Morning mist at Top Station — carry jackets!",
      visibility: "public",
      createdAt: ts(),
    })
  );

  // Video story with music sticker style
  const expiresAt = new Date(Date.now() + 24 * 60 * 60 * 1000);
  await assertSucceeds(
    aliceDb.collection("travel_stories").doc("story_video_music").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      location: "Munnar",
      caption: "Drone clip over tea valley",
      moodTag: "Roadtrip",
      coverKey: "mountains",
      photoBase64: "dGh1bWI=",
      mediaType: "video",
      videoBase64: "AAAAIGZ0eXBtcDQy",
      localVideoUri: "content://media/external/video/media/10",
      musicTitle: "Highway Horizon",
      musicArtist: "Nomad Beats",
      musicStyle: "card",
      musicStartMs: 12000,
      muteOriginalAudio: true,
      viewedByUids: [],
      viewerEntries: [],
      likedByUids: [],
      likerEntries: [],
      visibility: "public",
      createdAt: ts(),
      expiresAt,
    })
  );
  // Negative musicStartMs must be rejected
  await assertFails(
    aliceDb.collection("travel_stories").doc("story_bad_clip").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      location: "Munnar",
      caption: "Negative clip start",
      moodTag: "Roadtrip",
      coverKey: "mountains",
      mediaType: "photo",
      musicStyle: "pill",
      musicStartMs: -500,
      visibility: "public",
      createdAt: ts(),
      expiresAt,
    })
  );
  // Hidden sticker audio-only style must be accepted
  await assertSucceeds(
    aliceDb.collection("travel_stories").doc("story_hidden_music").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      location: "Munnar",
      caption: "Clean view with hidden music",
      moodTag: "Scenic",
      coverKey: "mountains",
      mediaType: "photo",
      musicTitle: "Highway Horizon",
      musicArtist: "Nomad Beats",
      musicStyle: "hidden",
      musicStartMs: 0,
      visibility: "public",
      createdAt: ts(),
      expiresAt,
    })
  );
  // Author can update musicStyle to hidden; non-author cannot
  await assertSucceeds(
    aliceDb.collection("travel_stories").doc("story_video_music").update({ musicStyle: "hidden" })
  );
  await assertFails(
    bobDb.collection("travel_stories").doc("story_video_music").update({ musicStyle: "pill" })
  );
  // Invalid musicStyle must be rejected
  await assertFails(
    aliceDb.collection("travel_stories").doc("story_bad_style").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      location: "Munnar",
      caption: "Invalid style",
      moodTag: "Roadtrip",
      coverKey: "mountains",
      mediaType: "video",
      musicStyle: "unknown_style",
      visibility: "public",
      createdAt: ts(),
      expiresAt,
    })
  );
});

test("Community chat 2-min ban enforcement, anti-early-unban protection, and moderation deletion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ownerDb = testEnv.authenticatedContext("owner_mod_uid", {
    email: "traom.official@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      name: "Alice",
      email: "alice@traom.app",
      avatarInitials: "AL",
      status: "Exploring",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Alice creates a valid community post first
  const postRef = aliceDb.collection("community_posts").doc("post_mod_1");
  await assertSucceeds(
    postRef.set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      destinationTag: "Goa",
      content: "Anjuna flea market opens early.",
      visibility: "public",
      createdAt: ts(),
    })
  );

  // Alice gets banned for 2 minutes
  const futureBanMillis = Date.now() + 120000;
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      communityBanUntilMillis: futureBanMillis,
      updatedAt: ts(),
    })
  );

  // Alice cannot decrease/bypass an active ban timestamp early
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      communityBanUntilMillis: 0,
      updatedAt: ts(),
    })
  );

  // While banned, Alice cannot create a new community post or edit existing post
  await assertFails(
    aliceDb.collection("community_posts").doc("post_mod_2").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      destinationTag: "Goa",
      content: "Trying to bypass ban",
      visibility: "public",
      createdAt: ts(),
    })
  );
  await assertFails(
    postRef.update({
      destinationTag: "Goa",
      content: "Trying to edit while banned",
      edited: true,
      updatedAt: ts(),
    })
  );

  // Bob can still mark seenByUids on existing post
  await assertSucceeds(
    bobDb.collection("community_posts").doc("post_mod_1").update({
      seenByUids: [BOB_UID],
      seenByEntries: [`${BOB_UID}::Bob`],
    })
  );

  // App owner (or author) can delete a post cleanly
  await assertSucceeds(
    ownerDb.collection("community_posts").doc("post_mod_1").delete()
  );
});

test("Group admin promotion (adminUids), co-admin moderation, and creator protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const tripRef = aliceDb.collection("trips").doc("trip_admins_1");

  await assertSucceeds(
    tripRef.set({
      name: "Ladakh Ride",
      destination: "Leh",
      startDate: "2026-07-01",
      endDate: "2026-07-08",
      tripType: "adventure",
      currency: "INR",
      coverKey: "mountains",
      createdBy: ALICE_UID,
      inviteCode: "LEH99",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      adminUids: [ALICE_UID],
      shareLiveLocation: true,
      adminOnlyChat: true,
      status: "active",
      estimatedBudget: 45000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Regular member Charlie cannot post while adminOnlyChat=true, and cannot promote self
  await assertFails(
    charlieDb.collection("trips").doc("trip_admins_1").collection("messages").doc("msg_c1").set({
      tripId: "trip_admins_1",
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      senderInitials: "CH",
      content: "Hello",
      messageType: "text",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      createdAt: ts(),
    })
  );
  await assertFails(
    charlieDb.collection("trips").doc("trip_admins_1").update({
      adminUids: [ALICE_UID, CHARLIE_UID],
      updatedAt: ts(),
    })
  );

  // Creator Alice promotes Bob to co-admin
  await assertSucceeds(
    tripRef.update({
      adminUids: [ALICE_UID, BOB_UID],
      updatedAt: ts(),
    })
  );

  // Promoted co-admin Bob can now post even with adminOnlyChat=true
  await assertSucceeds(
    bobDb.collection("trips").doc("trip_admins_1").collection("messages").doc("msg_b1").set({
      tripId: "trip_admins_1",
      senderId: BOB_UID,
      senderName: "Bob",
      senderInitials: "BO",
      content: "Admin announcement",
      messageType: "text",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      createdAt: ts(),
    })
  );

  // Turn off adminOnlyChat so Charlie can post, then co-admin Bob can delete Charlie's message
  await assertSucceeds(
    bobDb.collection("trips").doc("trip_admins_1").update({
      adminOnlyChat: false,
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    charlieDb.collection("trips").doc("trip_admins_1").collection("messages").doc("msg_c2").set({
      tripId: "trip_admins_1",
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      senderInitials: "CH",
      content: "Temporary message",
      messageType: "text",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      createdAt: ts(),
    })
  );
  // Charlie cannot delete Bob's message, but co-admin Bob CAN delete Charlie's message
  await assertFails(
    charlieDb.collection("trips").doc("trip_admins_1").collection("messages").doc("msg_b1").delete()
  );
  await assertSucceeds(
    bobDb.collection("trips").doc("trip_admins_1").collection("messages").doc("msg_c2").delete()
  );

  // Co-admin Bob cannot strip Creator Alice from adminUids
  await assertFails(
    bobDb.collection("trips").doc("trip_admins_1").update({
      adminUids: [BOB_UID],
      updatedAt: ts(),
    })
  );
});

test("Community chat 24-hour auto-delete TTL enforcement and expired post cleanup", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const expiresAt24h = new Date(Date.now() + 24 * 60 * 60 * 1000);

  // Active post with 24h expiresAt succeeds
  await assertSucceeds(
    aliceDb.collection("community_posts").doc("post_ttl_active").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      destinationTag: "Goa",
      content: "Fresh road update (vanishes in 24h)",
      visibility: "public",
      createdAt: ts(),
      expiresAt: expiresAt24h,
    })
  );

  // Post attempting to exceed 24-hour TTL ceiling is rejected
  await assertFails(
    aliceDb.collection("community_posts").doc("post_ttl_too_long").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      destinationTag: "Goa",
      content: "Trying to stay forever",
      visibility: "public",
      createdAt: ts(),
      expiresAt: new Date(Date.now() + 72 * 60 * 60 * 1000),
    })
  );

  // Bob cannot delete Alice's active (<24h) community message
  await assertFails(
    bobDb.collection("community_posts").doc("post_ttl_active").delete()
  );

  // Seed an expired (>24h) community message via admin rules bypass
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("community_posts").doc("post_ttl_expired").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      destinationTag: "Manali",
      content: "Yesterday's alert",
      visibility: "public",
      createdAt: new Date(Date.now() - 25 * 60 * 60 * 1000),
      expiresAt: new Date(Date.now() - 60 * 60 * 1000),
    });
  });

  // Any signed-in traveler can auto-purge an expired (>24h) community message
  await assertSucceeds(
    bobDb.collection("community_posts").doc("post_ttl_expired").delete()
  );
});

test("Group trip creation, null-safe get on missing docs, and creator delete with subcollection cleanup", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const tripId = "trip_delete_flow_1";
  const inviteCode = "TRMDEL99";

  // Reading a non-existent trip or invitation returns cleanly (exists=false) instead of PERMISSION_DENIED
  const missingTripSnap = await assertSucceeds(
    aliceDb.collection("trips").doc("trip_does_not_exist").get()
  );
  if (missingTripSnap.exists) {
    throw new Error("Expected missing trip snapshot to have exists === false");
  }
  const missingInviteSnap = await assertSucceeds(
    aliceDb.collection("trip_invitations").doc(`${tripId}_${BOB_UID}`).get()
  );
  if (missingInviteSnap.exists) {
    throw new Error("Expected missing invitation snapshot to have exists === false");
  }

  // Exact Kotlin createTrip payload (with inviteCode, adminUids, photoBase64)
  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).set({
      name: "Leh Crew",
      destination: "Ladakh",
      startDate: "20 Nov 2026",
      endDate: "26 Nov 2026",
      tripType: "mountains",
      currency: "INR",
      coverKey: "mountains",
      photoBase64: "sampleBase64PhotoData",
      createdBy: ALICE_UID,
      inviteCode,
      memberUids: [ALICE_UID],
      adminUids: [ALICE_UID],
      shareLiveLocation: true,
      adminOnlyChat: false,
      status: "active",
      estimatedBudget: 25000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Invite-code index creation matches Kotlin TraomRepository.createTrip
  await assertSucceeds(
    aliceDb.collection("trip_invites").doc(inviteCode).set({
      inviteCode,
      tripId,
      tripName: "Leh Crew",
      destination: "Ladakh",
      createdBy: ALICE_UID,
      createdAt: ts(),
    })
  );

  // Non-member Charlie still CANNOT read existing trip
  await assertFails(charlieDb.collection("trips").doc(tripId).get());

  // Bob joins via invite code
  await assertSucceeds(
    bobDb.collection("trips").doc(tripId).update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: ts(),
    })
  );

  // Bob creates an expense, live location, and wallet transaction inside the trip
  await assertSucceeds(
    bobDb.collection("trips").doc(tripId).collection("expenses").doc("exp_bob_1").set({
      tripId,
      title: "Lunch",
      category: "Food",
      amount: 1200,
      currency: "INR",
      paidByUid: BOB_UID,
      paidByName: "Bob",
      splitAmongUids: [ALICE_UID, BOB_UID],
      settledByUids: [BOB_UID],
      memberUids: [ALICE_UID, BOB_UID],
      createdBy: BOB_UID,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    bobDb.collection("trips").doc(tripId).collection("locations").doc(BOB_UID).set({
      tripId,
      uid: BOB_UID,
      displayName: "Bob",
      latitude: 34.15,
      longitude: 77.57,
      accuracyMeters: 10,
      isSharing: true,
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    bobDb.collection("trips").doc(tripId).collection("wallet_transactions").doc("tx_bob_1").set({
      tripId,
      txType: "TOP_UP",
      paymentChannel: "SHARED_POOL",
      title: "Pool Top-up",
      category: "Pool",
      amount: 5000,
      currency: "INR",
      actorUid: BOB_UID,
      actorName: "Bob",
      payeeName: "Shared Trip Pool",
      payeeUpiId: "",
      counterpartyUid: "",
      referenceCode: "TRM-1234ABCD",
      status: "COMPLETED",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts(),
    })
  );

  // Non-creator Bob CANNOT delete the group trip
  await assertFails(bobDb.collection("trips").doc(tripId).delete());

  // Creator Alice CAN clean up subcollection docs, invite index, and delete the group trip
  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).collection("expenses").doc("exp_bob_1").delete()
  );
  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).collection("locations").doc(BOB_UID).delete()
  );
  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).collection("wallet_transactions").doc("tx_bob_1").delete()
  );
  await assertSucceeds(aliceDb.collection("trip_invites").doc(inviteCode).delete());
  await assertSucceeds(aliceDb.collection("trips").doc(tripId).delete());

  // After deletion, getting the deleted trip returns exists === false cleanly (no PERMISSION_DENIED)
  const deletedSnap = await assertSucceeds(aliceDb.collection("trips").doc(tripId).get());
  if (deletedSnap.exists) {
    throw new Error("Expected deleted trip snapshot to have exists === false");
  }
});

test("Atomic single-batch createTrip (trip + invite code + multiple invitations) and co-admin re-invite", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const tripId = "trip_atomic_batch_1";
  const inviteCode = "ATMC2026";
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("trips").doc(tripId), {
    name: "Spiti Roadtrip",
    destination: "Spiti Valley, HP",
    startDate: "Jun 10",
    endDate: "Jun 16",
    tripType: "mountains",
    currency: "INR",
    coverKey: "mountains",
    createdBy: ALICE_UID,
    inviteCode,
    memberUids: [ALICE_UID],
    adminUids: [ALICE_UID],
    shareLiveLocation: true,
    adminOnlyChat: false,
    status: "active",
    estimatedBudget: 40000,
    createdAt: ts(),
    updatedAt: ts(),
  });
  batch.set(aliceDb.collection("trip_invites").doc(inviteCode), {
    inviteCode,
    tripId,
    tripName: "Spiti Roadtrip",
    destination: "Spiti Valley, HP",
    createdBy: ALICE_UID,
    createdAt: ts(),
  });
  batch.set(aliceDb.collection("trip_invitations").doc(`${tripId}_${BOB_UID}`), {
    tripId,
    tripName: "Spiti Roadtrip",
    destination: "Spiti Valley, HP",
    startDate: "Jun 10",
    endDate: "Jun 16",
    tripType: "mountains",
    senderUid: ALICE_UID,
    senderName: "Alice",
    recipientUid: BOB_UID,
    recipientName: "Bob",
    status: "pending",
    createdAt: ts(),
    updatedAt: ts(),
  });
  batch.set(aliceDb.collection("trip_invitations").doc(`${tripId}_${CHARLIE_UID}`), {
    tripId,
    tripName: "Spiti Roadtrip",
    destination: "Spiti Valley, HP",
    startDate: "Jun 10",
    endDate: "Jun 16",
    tripType: "mountains",
    senderUid: ALICE_UID,
    senderName: "Alice",
    recipientUid: CHARLIE_UID,
    recipientName: "Charlie",
    status: "pending",
    createdAt: ts(),
    updatedAt: ts(),
  });
  await assertSucceeds(batch.commit());

  // Both Bob and Charlie immediately see their pending invites; Alice sees her sent invites
  const bobInvites = await assertSucceeds(
    bobDb.collection("trip_invitations").where("recipientUid", "==", BOB_UID).get()
  );
  if (bobInvites.size < 1) {
    throw new Error("Expected Bob to receive pending trip invitation from atomic batch");
  }
  const aliceSent = await assertSucceeds(
    aliceDb.collection("trip_invitations").where("senderUid", "==", ALICE_UID).get()
  );
  if (aliceSent.size < 2) {
    throw new Error("Expected Alice to see both sent trip invitations");
  }

  // Bob accepts invitation and joins trip
  const acceptBatch = bobDb.batch();
  acceptBatch.update(bobDb.collection("trips").doc(tripId), {
    memberUids: [ALICE_UID, BOB_UID],
    updatedAt: ts(),
  });
  acceptBatch.update(bobDb.collection("trip_invitations").doc(`${tripId}_${BOB_UID}`), {
    status: "accepted",
    updatedAt: ts(),
  });
  await assertSucceeds(acceptBatch.commit());

  // Now Bob (trip member) can read and re-send Charlie's invitation even though Alice created it originally
  await assertSucceeds(
    bobDb.collection("trip_invitations").doc(`${tripId}_${CHARLIE_UID}`).get()
  );
  await assertSucceeds(
    bobDb.collection("trip_invitations").doc(`${tripId}_${CHARLIE_UID}`).update({
      tripName: "Spiti Roadtrip",
      destination: "Spiti Valley, HP",
      startDate: "Jun 10",
      endDate: "Jun 16",
      tripType: "mountains",
      senderUid: BOB_UID,
      senderName: "Bob",
      recipientName: "Charlie",
      status: "pending",
      updatedAt: ts(),
    })
  );

  // Non-member Charlie cannot forge an invite for Alice's trip (even in a batch)
  const forgedBatch = charlieDb.batch();
  forgedBatch.set(charlieDb.collection("trip_invitations").doc(`${tripId}_stranger_uid`), {
    tripId,
    tripName: "Spiti Roadtrip",
    destination: "Spiti Valley, HP",
    startDate: "Jun 10",
    endDate: "Jun 16",
    tripType: "mountains",
    senderUid: CHARLIE_UID,
    senderName: "Charlie",
    recipientUid: "stranger_uid",
    recipientName: "Stranger",
    status: "pending",
    createdAt: ts(),
    updatedAt: ts(),
  });
  await assertFails(forgedBatch.commit());
});

test("Late-joiner sees full older trip history, marks seen, and loses access immediately when removed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const tripId = "trip_live_membership";

  // Alice creates trip alone with invite code
  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).set({
      name: "Leh Riders",
      destination: "Leh, Ladakh",
      startDate: "2026-08-01",
      endDate: "2026-08-08",
      tripType: "mountains",
      currency: "INR",
      coverKey: "mountains",
      createdBy: ALICE_UID,
      inviteCode: "LEH2026",
      memberUids: [ALICE_UID],
      adminUids: [ALICE_UID],
      shareLiveLocation: true,
      adminOnlyChat: false,
      status: "active",
      estimatedBudget: 32000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("trip_invites").doc("LEH2026").set({
      inviteCode: "LEH2026",
      tripId,
      tripName: "Leh Riders",
      destination: "Leh, Ladakh",
      createdBy: ALICE_UID,
      createdAt: ts(),
    })
  );

  // Alice posts message, expense, wallet transaction, and location BEFORE Bob joins
  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).collection("messages").doc("msg_old").set({
      tripId,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderInitials: "AL",
      content: "Early packing checklist!",
      messageType: "text",
      memberUids: [ALICE_UID],
      seenByUids: [ALICE_UID],
      seenByEntries: [`${ALICE_UID}::Alice`],
      createdAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).collection("expenses").doc("exp_old").set({
      tripId,
      title: "Bike Advance",
      category: "Travel",
      amount: 4000,
      currency: "INR",
      paidByUid: ALICE_UID,
      paidByName: "Alice",
      splitAmongUids: [ALICE_UID],
      settledByUids: [ALICE_UID],
      memberUids: [ALICE_UID],
      createdBy: ALICE_UID,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).collection("wallet_transactions").doc("tx_old").set({
      tripId,
      txType: "TOP_UP",
      paymentChannel: "SHARED_POOL",
      title: "Initial Pool",
      category: "Pool",
      amount: 5000,
      currency: "INR",
      actorUid: ALICE_UID,
      actorName: "Alice",
      payeeName: "Shared Trip Pool",
      payeeUpiId: "",
      counterpartyUid: "",
      referenceCode: "TRM-OLD01",
      status: "COMPLETED",
      memberUids: [ALICE_UID],
      createdAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).collection("locations").doc(ALICE_UID).set({
      tripId,
      uid: ALICE_UID,
      displayName: "Alice",
      latitude: 34.1526,
      longitude: 77.5771,
      accuracyMeters: 10,
      isSharing: true,
      memberUids: [ALICE_UID],
      updatedAt: ts(),
    })
  );

  // Before joining, Bob cannot list any subcollection
  await assertFails(bobDb.collection("trips").doc(tripId).collection("messages").get());
  await assertFails(bobDb.collection("trips").doc(tripId).collection("expenses").get());
  await assertFails(bobDb.collection("trips").doc(tripId).collection("wallet_transactions").get());
  await assertFails(bobDb.collection("trips").doc(tripId).collection("locations").get());

  // Bob joins trip later
  await assertSucceeds(
    bobDb.collection("trips").doc(tripId).update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: ts(),
    })
  );

  // Bob immediately sees ALL older history even though his UID wasn't in older docs' memberUids
  const msgs = await assertSucceeds(bobDb.collection("trips").doc(tripId).collection("messages").get());
  const exps = await assertSucceeds(bobDb.collection("trips").doc(tripId).collection("expenses").get());
  const txs = await assertSucceeds(bobDb.collection("trips").doc(tripId).collection("wallet_transactions").get());
  const locs = await assertSucceeds(bobDb.collection("trips").doc(tripId).collection("locations").get());
  if (msgs.size !== 1 || exps.size !== 1 || txs.size !== 1 || locs.size !== 1) {
    throw new Error("Expected Bob to see all older trip history after joining");
  }

  // Bob can also mark Alice's older message as seen
  await assertSucceeds(
    bobDb.collection("trips").doc(tripId).collection("messages").doc("msg_old").update({
      seenByUids: [ALICE_UID, BOB_UID],
      seenByEntries: [`${ALICE_UID}::Alice`, `${BOB_UID}::Bob`],
    })
  );

  // Alice removes Bob from trip -> Bob IMMEDIATELY loses access to all subcollections
  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).update({
      memberUids: [ALICE_UID],
      updatedAt: ts(),
    })
  );
  await assertFails(bobDb.collection("trips").doc(tripId).collection("messages").get());
  await assertFails(bobDb.collection("trips").doc(tripId).collection("expenses").get());
  await assertFails(bobDb.collection("trips").doc(tripId).collection("wallet_transactions").get());
  await assertFails(bobDb.collection("trips").doc(tripId).collection("locations").get());
});

test("Co-admin trip invite listing by tripId and long travel_stories musicUri up to 2000 chars", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const tripId = "trip_coadmin_invites";

  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).set({
      name: "Goa Crew",
      destination: "Goa",
      startDate: "2026-09-01",
      endDate: "2026-09-04",
      tripType: "coast",
      currency: "INR",
      coverKey: "coast",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID, BOB_UID],
      shareLiveLocation: true,
      adminOnlyChat: false,
      status: "active",
      estimatedBudget: 18000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("trip_invitations").doc(`${tripId}_${CHARLIE_UID}`).set({
      tripId,
      tripName: "Goa Crew",
      destination: "Goa",
      startDate: "2026-09-01",
      endDate: "2026-09-04",
      tripType: "coast",
      senderUid: ALICE_UID,
      senderName: "Alice",
      recipientUid: CHARLIE_UID,
      recipientName: "Charlie",
      status: "pending",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Co-admin Bob can list all pending invites for this trip (even ones sent by Alice)
  const bobVisible = await assertSucceeds(
    bobDb.collection("trip_invitations").where("tripId", "==", tripId).get()
  );
  if (bobVisible.size !== 1) {
    throw new Error("Expected co-admin Bob to list pending trip invite sent by Alice");
  }

  // Non-member Charlie cannot list all invites by tripId (only his own via recipientUid)
  await assertFails(
    charlieDb.collection("trip_invitations").where("tripId", "==", tripId).get()
  );

  // Story musicUri > 400 chars and <= 2000 chars succeeds; > 2000 chars fails
  const expiresAt = new Date(Date.now() + 24 * 60 * 60 * 1000);
  const longMusicUri = "https://archive.org/download/bollywood_hits/" + "a".repeat(520) + ".mp3";
  await assertSucceeds(
    aliceDb.collection("travel_stories").doc("story_long_music_ok").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      location: "Goa",
      caption: "Beach vibe",
      moodTag: "Scenic",
      coverKey: "coast",
      musicTitle: "Long Track",
      musicArtist: "Artist",
      musicUri: longMusicUri,
      musicStyle: "vinyl",
      visibility: "public",
      createdAt: ts(),
      expiresAt,
    })
  );
  await assertFails(
    aliceDb.collection("travel_stories").doc("story_too_long_music").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      location: "Goa",
      caption: "Too long URL",
      moodTag: "Scenic",
      coverKey: "coast",
      musicUri: "https://archive.org/" + "b".repeat(2050),
      visibility: "public",
      createdAt: ts(),
      expiresAt,
    })
  );
});

test("FCM token owner-only storage, UPI verification fields, and cloud video stories (videoUrl + video_chunks)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const expiresAt = new Date(Date.now() + 24 * 60 * 60 * 1000);

  // 1. Private user FCM token update allowed for owner, denied for other users
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      name: "Alice",
      email: "alice@traom.app",
      avatarInitials: "AL",
      status: "Active",
      fcmToken: "fcm_token_sample_1234567890",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fcmToken: "fcm_token_rotated_9876543210",
      updatedAt: ts(),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      fcmToken: "hijacked_token",
      updatedAt: ts(),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // 2. Wallet transaction with UPI_APP_VERIFIED + UTR succeeds; invalid verificationSource fails
  const tripId = "trip_upi_verified_1";
  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).set({
      name: "Rishikesh Trip",
      destination: "Rishikesh",
      startDate: "2026-10-01",
      endDate: "2026-10-03",
      tripType: "adventure",
      currency: "INR",
      coverKey: "mountains",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID],
      shareLiveLocation: true,
      adminOnlyChat: false,
      status: "active",
      estimatedBudget: 12000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).collection("wallet_transactions").doc("tx_upi_ok").set({
      tripId,
      txType: "DIRECT_PAY",
      paymentChannel: "UPI_GATEWAY",
      title: "Rafting Booking",
      category: "Activity",
      amount: 1800,
      currency: "INR",
      actorUid: ALICE_UID,
      actorName: "Alice",
      payeeName: "Ganga Rafting",
      payeeUpiId: "gangaraft@okicici",
      counterpartyUid: "",
      referenceCode: "TRM-VERIF01",
      upiTxnId: "431982746123",
      verificationSource: "UPI_APP_VERIFIED",
      status: "COMPLETED",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts(),
    })
  );

  await assertFails(
    aliceDb.collection("trips").doc(tripId).collection("wallet_transactions").doc("tx_upi_bad").set({
      tripId,
      txType: "DIRECT_PAY",
      paymentChannel: "UPI_GATEWAY",
      title: "Fake Source",
      category: "Activity",
      amount: 500,
      currency: "INR",
      actorUid: ALICE_UID,
      actorName: "Alice",
      payeeName: "Merchant",
      referenceCode: "TRM-BAD001",
      verificationSource: "UNTRUSTED_SOURCE",
      status: "COMPLETED",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts(),
    })
  );

  // 3. Cloud video story: https videoUrl succeeds, insecure http fails
  await assertSucceeds(
    aliceDb.collection("travel_stories").doc("story_hd_cloud").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      location: "Rishikesh",
      caption: "HD Rafting Clip",
      moodTag: "Adventure",
      coverKey: "mountains",
      mediaType: "video",
      videoUrl: "https://firebasestorage.googleapis.com/v0/b/traom/o/story_videos%2Falice%2Fstory_hd_cloud.mp4?alt=media",
      visibility: "public",
      createdAt: ts(),
      expiresAt,
    })
  );
  await assertFails(
    aliceDb.collection("travel_stories").doc("story_http_bad").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      location: "Rishikesh",
      caption: "Insecure URL",
      moodTag: "Adventure",
      coverKey: "mountains",
      mediaType: "video",
      videoUrl: "http://insecure.example.com/clip.mp4",
      visibility: "public",
      createdAt: ts(),
      expiresAt,
    })
  );

  // 4. Chunked cloud video story: author creates chunks, signed-in Bob reads them, Bob cannot forge/delete chunks, author deletes cleanly
  await assertSucceeds(
    aliceDb.collection("travel_stories").doc("story_chunked_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      location: "Manali",
      caption: "Snow drive clip",
      moodTag: "Roadtrip",
      coverKey: "mountains",
      mediaType: "video",
      videoChunkCount: 2,
      visibility: "public",
      createdAt: ts(),
      expiresAt,
    })
  );
  await assertSucceeds(
    aliceDb.collection("travel_stories").doc("story_chunked_1").collection("video_chunks").doc("chunk_0").set({
      chunkIndex: 0,
      data: "AAAAIGZ0eXBpc29t",
    })
  );
  await assertSucceeds(
    bobDb.collection("travel_stories").doc("story_chunked_1").collection("video_chunks").get()
  );
  await assertFails(
    bobDb.collection("travel_stories").doc("story_chunked_1").collection("video_chunks").doc("chunk_1").set({
      chunkIndex: 1,
      data: "forged_chunk",
    })
  );
  await assertFails(
    bobDb.collection("travel_stories").doc("story_chunked_1").collection("video_chunks").doc("chunk_0").delete()
  );
  await assertSucceeds(
    aliceDb.collection("travel_stories").doc("story_chunked_1").collection("video_chunks").doc("chunk_0").delete()
  );
});

test("Profile essentials: owner can save upiId, emergencyContact, and travelStyles with strict bounds and PII isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(
    aliceRef.set({
      uid: ALICE_UID,
      name: "Alice Explorer",
      email: "alice@traom.app",
      avatarInitials: "AE",
      status: "Chasing peaks",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Valid update with UPI ID, emergency contact, and travel style tags succeeds
  await assertSucceeds(
    aliceRef.update({
      upiId: "alice.travel@okaxis",
      emergencyContact: "Mom • +91 98765 43210",
      travelStyles: ["Mountains", "Roadtrips", "Photography"],
      updatedAt: ts(),
    })
  );

  // Oversized UPI ID (>100 chars) fails
  await assertFails(
    aliceRef.update({
      upiId: "a".repeat(101),
      updatedAt: ts(),
    })
  );

  // Oversized emergencyContact (>80 chars) fails
  await assertFails(
    aliceRef.update({
      emergencyContact: "E".repeat(81),
      updatedAt: ts(),
    })
  );

  // Too many travelStyles (>8) fails
  await assertFails(
    aliceRef.update({
      travelStyles: ["1", "2", "3", "4", "5", "6", "7", "8", "9"],
      updatedAt: ts(),
    })
  );

  // Cross-user read & write of Alice's private UPI / emergency contact stays blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      upiId: "bob@upi",
      updatedAt: ts(),
    })
  );
});

test("User Follows: deterministic ID, self-follow block, scoped queries, unfollow & remove follower", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const followId = `${ALICE_UID}_${BOB_UID}`;

  // Unauthenticated cannot read or create follows
  await assertFails(unauthDb.collection("user_follows").doc(followId).get());
  await assertFails(
    unauthDb.collection("user_follows").doc(followId).set({
      followerUid: ALICE_UID,
      followingUid: BOB_UID,
      followerName: "Alice",
      followingName: "Bob",
      createdAt: ts(),
    })
  );

  // Self-follow rejected
  await assertFails(
    aliceDb.collection("user_follows").doc(`${ALICE_UID}_${ALICE_UID}`).set({
      followerUid: ALICE_UID,
      followingUid: ALICE_UID,
      followerName: "Alice",
      followingName: "Alice",
      createdAt: ts(),
    })
  );

  // Forged followerUid rejected
  await assertFails(
    aliceDb.collection("user_follows").doc(`${BOB_UID}_${CHARLIE_UID}`).set({
      followerUid: BOB_UID,
      followingUid: CHARLIE_UID,
      followerName: "Bob",
      followingName: "Charlie",
      createdAt: ts(),
    })
  );

  // Mismatched deterministic doc ID rejected
  await assertFails(
    aliceDb.collection("user_follows").doc("wrong_follow_id").set({
      followerUid: ALICE_UID,
      followingUid: BOB_UID,
      followerName: "Alice",
      followingName: "Bob",
      createdAt: ts(),
    })
  );

  // Extra ghost field rejected
  await assertFails(
    aliceDb.collection("user_follows").doc(followId).set({
      followerUid: ALICE_UID,
      followingUid: BOB_UID,
      followerName: "Alice",
      followingName: "Bob",
      extraField: true,
      createdAt: ts(),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("user_follows").doc(followId).set({
      followerUid: ALICE_UID,
      followingUid: BOB_UID,
      followerName: "Alice",
      followingName: "Bob",
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Valid follow: Alice follows Bob
  await assertSucceeds(
    aliceDb.collection("user_follows").doc(followId).set({
      followerUid: ALICE_UID,
      followingUid: BOB_UID,
      followerName: "Alice Explorer",
      followingName: "Bob Rider",
      createdAt: ts(),
    })
  );

  // Updates are immutable (forbidden)
  await assertFails(
    aliceDb.collection("user_follows").doc(followId).update({
      followerName: "Edited Name",
    })
  );

  // Scoped Kotlin queries succeed: Alice's following & Bob's followers
  await assertSucceeds(
    aliceDb.collection("user_follows").where("followerUid", "==", ALICE_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("user_follows").where("followingUid", "==", BOB_UID).get()
  );

  // Unfiltered list query fails
  await assertFails(aliceDb.collection("user_follows").get());

  // Third party Charlie cannot get or delete Alice -> Bob follow
  await assertFails(charlieDb.collection("user_follows").doc(followId).get());
  await assertFails(charlieDb.collection("user_follows").doc(followId).delete());

  // Target user Bob can remove Alice as a follower
  await assertSucceeds(bobDb.collection("user_follows").doc(followId).delete());

  // Re-create follow and confirm follower Alice can unfollow Bob
  await assertSucceeds(
    aliceDb.collection("user_follows").doc(followId).set({
      followerUid: ALICE_UID,
      followingUid: BOB_UID,
      followerName: "Alice Explorer",
      followingName: "Bob Rider",
      createdAt: ts(),
    })
  );
  await assertSucceeds(aliceDb.collection("user_follows").doc(followId).delete());
});

test("Pinned Trip Itinerary, Shared Packing Checklist, and Group Chat Quick Polls rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const tripRefAlice = aliceDb.collection("trips").doc("trip_smart_1");
  await assertSucceeds(
    tripRefAlice.set({
      name: "Goa Crew 2026",
      destination: "North Goa",
      startDate: "Dec 12",
      endDate: "Dec 16",
      tripType: "coast",
      currency: "INR",
      coverKey: "coast",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID],
      shareLiveLocation: true,
      adminOnlyChat: false,
      status: "active",
      estimatedBudget: 24000,
      photoBase64: "",
      pinnedItinerarySteps: [],
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // 1. Pinned Trip Itinerary: member Bob can pin itinerary steps; non-member Charlie is denied
  await assertSucceeds(
    bobDb.collection("trips").doc("trip_smart_1").update({
      pinnedItinerarySteps: [
        "Day 1: Check-in, Vagator sunset & beach café",
        "Day 2: Fort Aguada & Old Goa walk",
      ],
      updatedAt: ts(),
    })
  );
  await assertFails(
    charlieDb.collection("trips").doc("trip_smart_1").update({
      pinnedItinerarySteps: ["Hacked step"],
      updatedAt: ts(),
    })
  );

  // 2. Shared Packing Checklist: member Bob creates & toggles item; creator/admin deletes; Charlie denied
  const bobPackRef = bobDb.collection("trips").doc("trip_smart_1").collection("packing_items").doc("pack_1");
  await assertSucceeds(
    bobPackRef.set({
      tripId: "trip_smart_1",
      title: "Power Bank 20000mAh",
      category: "Gear",
      assignedToUid: BOB_UID,
      assignedToName: "Bob",
      packed: false,
      createdBy: BOB_UID,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("trips").doc("trip_smart_1").collection("packing_items").doc("pack_1").update({
      packed: true,
      updatedAt: ts(),
    })
  );
  await assertFails(
    charlieDb.collection("trips").doc("trip_smart_1").collection("packing_items").doc("pack_1").get()
  );
  await assertFails(
    charlieDb.collection("trips").doc("trip_smart_1").collection("packing_items").doc("pack_1").update({
      packed: false,
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("trips").doc("trip_smart_1").collection("packing_items").doc("pack_1").delete()
  );

  // 3. Group Chat Quick Poll: Alice creates poll, Bob votes, Bob cannot tamper with question/options, Charlie denied
  const pollRefAlice = aliceDb.collection("trips").doc("trip_smart_1").collection("messages").doc("poll_1");
  await assertSucceeds(
    pollRefAlice.set({
      tripId: "trip_smart_1",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderInitials: "AL",
      content: "Dinner tonight?",
      messageType: "poll",
      pollOptions: ["Beach Shack", "Cafe Hopping", "Night Market"],
      pollVotes: [],
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts(),
    })
  );
  await assertSucceeds(
    bobDb.collection("trips").doc("trip_smart_1").collection("messages").doc("poll_1").update({
      pollVotes: [`${BOB_UID}::0`],
      updatedAt: ts(),
    })
  );
  await assertFails(
    bobDb.collection("trips").doc("trip_smart_1").collection("messages").doc("poll_1").update({
      content: "Tampered Question",
      pollVotes: [`${BOB_UID}::1`],
      updatedAt: ts(),
    })
  );
  await assertFails(
    charlieDb.collection("trips").doc("trip_smart_1").collection("messages").doc("poll_1").update({
      pollVotes: [`${CHARLIE_UID}::0`],
      updatedAt: ts(),
    })
  );
});

test("Public Traveler Profile fields: coverPhotoBase64 & featuredDestination allowed while PII & travelStyles stay rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("travelers").doc(ALICE_UID).set({
      uid: ALICE_UID,
      name: "Alice Explorer",
      avatarInitials: "AE",
      status: "Chasing sunsets in Spiti",
      photoBase64: "ZGF0YQ==",
      coverPhotoBase64: "Y292ZXI=",
      featuredDestination: "Spiti Valley",
      discoverable: true,
      isOnline: true,
      lastActiveAt: ts(),
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Bob can read Alice's public traveler profile (cover + featured destination)
  await assertSucceeds(bobDb.collection("travelers").doc(ALICE_UID).get());

  // Alice can update her public cover photo and featured destination
  await assertSucceeds(
    aliceDb.collection("travelers").doc(ALICE_UID).update({
      coverPhotoBase64: "bmV3Y292ZXI=",
      featuredDestination: "Ladakh",
      updatedAt: ts(),
    })
  );

  // Bob cannot modify Alice's public profile
  await assertFails(
    bobDb.collection("travelers").doc(ALICE_UID).update({
      featuredDestination: "Hacked",
      updatedAt: ts(),
    })
  );

  // Private fields (email, phone, upiId) and excluded travelStyles are strictly rejected on /travelers
  await assertFails(
    aliceDb.collection("travelers").doc(ALICE_UID).update({
      travelStyles: ["Mountains"],
      updatedAt: ts(),
    })
  );
  await assertFails(
    aliceDb.collection("travelers").doc(ALICE_UID).update({
      upiId: "alice@okaxis",
      updatedAt: ts(),
    })
  );
});

test("Creator departure / account deletion: automatic admin & ownership transfer lets remaining active member delete group", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const tripId = "trip_handoff_1";
  const inviteCode = "TRMHND01";
  const aliceTripRef = aliceDb.collection("trips").doc(tripId);

  await assertSucceeds(
    aliceTripRef.set({
      name: "Spiti Crew",
      destination: "Spiti Valley",
      startDate: "Nov 24",
      endDate: "Nov 28",
      tripType: "mountains",
      currency: "INR",
      coverKey: "mountains",
      inviteCode,
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      adminUids: [ALICE_UID],
      shareLiveLocation: true,
      adminOnlyChat: false,
      status: "active",
      estimatedBudget: 25000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("trip_invites").doc(inviteCode).set({
      inviteCode,
      tripId,
      tripName: "Spiti Crew",
      destination: "Spiti Valley",
      createdBy: ALICE_UID,
      createdAt: ts(),
    })
  );

  // Before handoff: Bob (regular member) cannot hijack ownership or delete the group
  await assertFails(
    bobDb.collection("trips").doc(tripId).update({
      createdBy: BOB_UID,
      memberUids: [BOB_UID, CHARLIE_UID],
      adminUids: [BOB_UID],
      updatedAt: ts(),
    })
  );
  await assertFails(bobDb.collection("trips").doc(tripId).delete());

  // Creator Alice cannot transfer ownership to an outsider or stay in memberUids while transferring
  await assertFails(
    aliceTripRef.update({
      createdBy: "outsider_999",
      memberUids: [BOB_UID, CHARLIE_UID],
      adminUids: ["outsider_999"],
      updatedAt: ts(),
    })
  );
  await assertFails(
    aliceTripRef.update({
      createdBy: BOB_UID,
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      adminUids: [BOB_UID],
      updatedAt: ts(),
    })
  );

  // Creator Alice leaves / deletes account -> atomically transfers createdBy & adminUids to next active member Bob
  await assertSucceeds(
    aliceTripRef.update({
      createdBy: BOB_UID,
      memberUids: [BOB_UID, CHARLIE_UID],
      adminUids: [BOB_UID],
      updatedAt: ts(),
    })
  );

  // Former creator Alice can no longer read or delete the trip
  await assertFails(aliceTripRef.get());
  await assertFails(aliceTripRef.delete());

  // New owner Bob can manage settings, delete the trip invite code, and permanently delete the group
  await assertSucceeds(
    bobDb.collection("trips").doc(tripId).update({
      adminOnlyChat: true,
      updatedAt: ts(),
    })
  );
  await assertFails(charlieDb.collection("trips").doc(tripId).delete());
  await assertSucceeds(bobDb.collection("trip_invites").doc(inviteCode).delete());
  await assertSucceeds(bobDb.collection("trips").doc(tripId).delete());
});

test("Completed trip: creator deleting account can still transfer ownership without unlocking edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const tripId = "trip_completed_handoff_1";

  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).set({
      name: "Kasol Done",
      destination: "Kasol",
      startDate: "Nov 10",
      endDate: "Nov 12",
      tripType: "mountains",
      currency: "INR",
      coverKey: "mountains",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID],
      shareLiveLocation: false,
      adminOnlyChat: false,
      status: "active",
      estimatedBudget: 10000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).update({
      status: "completed",
      updatedAt: ts(),
    })
  );

  // Cannot reopen status while transferring ownership
  await assertFails(
    aliceDb.collection("trips").doc(tripId).update({
      status: "active",
      createdBy: BOB_UID,
      memberUids: [BOB_UID],
      adminUids: [BOB_UID],
      updatedAt: ts(),
    })
  );

  // Can transfer ownership & depart cleanly on completed trip
  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).update({
      createdBy: BOB_UID,
      memberUids: [BOB_UID],
      adminUids: [BOB_UID],
      updatedAt: ts(),
    })
  );

  // New owner Bob can delete the completed group
  await assertSucceeds(bobDb.collection("trips").doc(tripId).delete());
});

test("TRAOM ID (TBB-01, TBB-02): atomic sequential claim, immutability, anti-spoofing, counter integrity, and delete cleanup", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Seed Alice & Bob baseline profiles without traomId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      name: "Alice",
      email: "alice@traom.app",
      avatarInitials: "AL",
      status: "Ready",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("travelers").doc(ALICE_UID).set({
      uid: ALICE_UID,
      name: "Alice",
      avatarInitials: "AL",
      status: "Ready",
      discoverable: true,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      name: "Bob",
      email: "bob@traom.app",
      avatarInitials: "BO",
      status: "Ready",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    bobDb.collection("travelers").doc(BOB_UID).set({
      uid: BOB_UID,
      name: "Bob",
      avatarInitials: "BO",
      status: "Ready",
      discoverable: true,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Cannot set traomId on users without claiming /traom_ids/TBB-01
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      traomId: "TBB-01",
      updatedAt: ts(),
    })
  );

  // Invalid format (missing zero-padding or wrong prefix) is rejected
  await assertFails(
    aliceDb.collection("traom_ids").doc("TBB-1").set({
      traomId: "TBB-1",
      uid: ALICE_UID,
      createdAt: ts(),
    })
  );
  await assertFails(
    aliceDb.collection("traom_ids").doc("ABC-01").set({
      traomId: "ABC-01",
      uid: ALICE_UID,
      createdAt: ts(),
    })
  );

  // Step 1: Alice atomically initializes counter (nextNumber: 2) and claims TBB-01
  const aliceClaimBatch = aliceDb.batch();
  aliceClaimBatch.set(aliceDb.collection("app_meta").doc("tbb_id_counter"), {
    nextNumber: 2,
    updatedAt: ts(),
  });
  aliceClaimBatch.set(aliceDb.collection("traom_ids").doc("TBB-01"), {
    traomId: "TBB-01",
    uid: ALICE_UID,
    createdAt: ts(),
  });
  await assertSucceeds(aliceClaimBatch.commit());

  // Step 2: Alice binds TBB-01 to users & travelers (verified via plain exists/get)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      traomId: "TBB-01",
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("travelers").doc(ALICE_UID).update({
      traomId: "TBB-01",
      updatedAt: ts(),
    })
  );

  // Bob CANNOT spoof Alice's TBB-01 on his user or traveler profile
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      traomId: "TBB-01",
      updatedAt: ts(),
    })
  );
  await assertFails(
    bobDb.collection("travelers").doc(BOB_UID).update({
      traomId: "TBB-01",
      updatedAt: ts(),
    })
  );

  // Bob CANNOT reset or jump the counter (+5 instead of +1)
  await assertFails(
    bobDb.collection("app_meta").doc("tbb_id_counter").update({
      nextNumber: 1,
      updatedAt: ts(),
    })
  );
  await assertFails(
    bobDb.collection("app_meta").doc("tbb_id_counter").update({
      nextNumber: 7,
      updatedAt: ts(),
    })
  );

  // Step 1: Bob atomically increments counter to 3 and claims TBB-02
  const bobClaimBatch = bobDb.batch();
  bobClaimBatch.update(bobDb.collection("app_meta").doc("tbb_id_counter"), {
    nextNumber: 3,
    updatedAt: ts(),
  });
  bobClaimBatch.set(bobDb.collection("traom_ids").doc("TBB-02"), {
    traomId: "TBB-02",
    uid: BOB_UID,
    createdAt: ts(),
  });
  await assertSucceeds(bobClaimBatch.commit());

  // Step 2: Bob binds TBB-02 to users & travelers
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).update({
      traomId: "TBB-02",
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    bobDb.collection("travelers").doc(BOB_UID).update({
      traomId: "TBB-02",
      updatedAt: ts(),
    })
  );

  // Immutability: Alice CANNOT change her assigned TBB-01 to TBB-03
  await assertSucceeds(
    aliceDb.collection("traom_ids").doc("TBB-03").set({
      traomId: "TBB-03",
      uid: ALICE_UID,
      createdAt: ts(),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      traomId: "TBB-03",
      updatedAt: ts(),
    })
  );

  // Normal profile updates preserving traomId continue to work smoothly
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      status: "Heading to Spiti",
      updatedAt: ts(),
    })
  );

  // Privacy: listing /traom_ids collection is denied, single get is allowed
  await assertSucceeds(bobDb.collection("traom_ids").doc("TBB-01").get());
  await assertFails(bobDb.collection("traom_ids").get());

  // Account deletion cleanup: Bob cannot delete Alice's claim, Alice can delete her own
  await assertFails(bobDb.collection("traom_ids").doc("TBB-01").delete());
  await assertSucceeds(aliceDb.collection("traom_ids").doc("TBB-01").delete());
});

test("TRAOM ID App Owner backfill & real runTransaction: owner assigns missing TBB IDs to existing & legacy users while regular users cannot", async () => {
  const ownerDb = testEnv
    .authenticatedContext("owner_uid_1", { email: "traom.official@gmail.com" })
    .firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Seed legacy Bob user doc (even missing createdAt!) using admin bypass
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      name: "Bob Legacy",
      email: "bob@traom.app",
      avatarInitials: "BO",
      status: "Old legacy user without createdAt",
      updatedAt: ts(),
    });
    await adminDb.collection("travelers").doc(BOB_UID).set({
      uid: BOB_UID,
      name: "Bob Legacy",
      avatarInitials: "BO",
      status: "Old legacy user without createdAt",
      discoverable: true,
      updatedAt: ts(),
    });
  });

  // Regular user Charlie CANNOT create a claim for Bob or backfill Bob's traomId
  await assertFails(
    charlieDb.collection("traom_ids").doc("TBB-01").set({
      traomId: "TBB-01",
      uid: BOB_UID,
      createdAt: ts(),
    })
  );

  // Step 1: App Owner atomically claims TBB-01 for Bob using real 2-doc runTransaction
  await assertSucceeds(
    ownerDb.runTransaction(async (tx) => {
      const counterRef = ownerDb.collection("app_meta").doc("tbb_id_counter");
      const claimRef = ownerDb.collection("traom_ids").doc("TBB-01");
      const counterSnap = await tx.get(counterRef);
      const claimSnap = await tx.get(claimRef);
      if (counterSnap.exists || claimSnap.exists) {
        throw new Error("Unexpected initial state");
      }
      tx.set(counterRef, { nextNumber: 2, updatedAt: ts() });
      tx.set(claimRef, { traomId: "TBB-01", uid: BOB_UID, createdAt: ts() });
    })
  );

  // Step 2: App Owner binds TBB-01 onto legacy Bob's travelers/{bob} and users/{bob} (short-circuits cleanly even without createdAt!)
  await assertFails(ownerDb.collection("users").doc(BOB_UID).get());
  await assertSucceeds(
    ownerDb.collection("travelers").doc(BOB_UID).update({
      traomId: "TBB-01",
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(BOB_UID).update({
      traomId: "TBB-01",
      updatedAt: ts(),
    })
  );

  // App Owner CANNOT overwrite Bob's already-assigned traomId or touch Bob's other fields
  await assertFails(
    ownerDb.collection("travelers").doc(BOB_UID).update({
      name: "Hacked",
      updatedAt: ts(),
    })
  );
  await assertFails(
    ownerDb.collection("users").doc(BOB_UID).update({
      traomId: "TBB-02",
      updatedAt: ts(),
    })
  );
});

test("Follow Requests: create pending, recipient accept/decline, block self-accept and forged status", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const followId = `${ALICE_UID}_${BOB_UID}`;

  // Alice cannot bypass request approval by creating with status='accepted' directly
  await assertFails(
    aliceDb.collection("user_follows").doc(followId).set({
      followerUid: ALICE_UID,
      followingUid: BOB_UID,
      followerName: "Alice",
      followingName: "Bob",
      status: "accepted",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Alice sends a pending follow request to Bob
  await assertSucceeds(
    aliceDb.collection("user_follows").doc(followId).set({
      followerUid: ALICE_UID,
      followingUid: BOB_UID,
      followerName: "Alice",
      followingName: "Bob",
      status: "pending",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Alice (sender) cannot accept her own follow request; Charlie cannot accept it
  await assertFails(
    aliceDb.collection("user_follows").doc(followId).update({
      status: "accepted",
      updatedAt: ts(),
    })
  );
  await assertFails(
    charlieDb.collection("user_follows").doc(followId).update({
      status: "accepted",
      updatedAt: ts(),
    })
  );

  // Recipient Bob accepts the pending follow request cleanly
  await assertSucceeds(
    bobDb.collection("user_follows").doc(followId).update({
      status: "accepted",
      updatedAt: ts(),
    })
  );

  // Already accepted follow cannot be flipped back to pending
  await assertFails(
    bobDb.collection("user_follows").doc(followId).update({
      status: "pending",
      updatedAt: ts(),
    })
  );

  // Recipient Bob can also decline a new pending request by deleting it
  const charlieFollowId = `${CHARLIE_UID}_${BOB_UID}`;
  await assertSucceeds(
    charlieDb.collection("user_follows").doc(charlieFollowId).set({
      followerUid: CHARLIE_UID,
      followingUid: BOB_UID,
      followerName: "Charlie",
      followingName: "Bob",
      status: "pending",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(bobDb.collection("user_follows").doc(charlieFollowId).delete());
});

test("Trip Live Location Requests: active member can ping offline member, non-members denied, target clears", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const tripId = "trip_loc_ping_1";
  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).set({
      name: "Spiti Convoy",
      destination: "Kaza",
      startDate: "2026-12-01",
      endDate: "2026-12-07",
      tripType: "mountains",
      currency: "INR",
      coverKey: "mountains",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      shareLiveLocation: true,
      adminOnlyChat: false,
      status: "active",
      estimatedBudget: 30000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  const bobReqRef = (db) =>
    db.collection("trips").doc(tripId).collection("location_requests").doc(BOB_UID);

  // Alice pings offline member Bob to turn on live location
  await assertSucceeds(
    bobReqRef(aliceDb).set({
      tripId,
      tripName: "Spiti Convoy",
      requesterUid: ALICE_UID,
      requesterName: "Alice",
      targetUid: BOB_UID,
      targetName: "Bob",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Cannot ping self or non-member Charlie
  await assertFails(
    aliceDb.collection("trips").doc(tripId).collection("location_requests").doc(ALICE_UID).set({
      tripId,
      tripName: "Spiti Convoy",
      requesterUid: ALICE_UID,
      requesterName: "Alice",
      targetUid: ALICE_UID,
      targetName: "Alice",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertFails(
    aliceDb.collection("trips").doc(tripId).collection("location_requests").doc(CHARLIE_UID).set({
      tripId,
      tripName: "Spiti Convoy",
      requesterUid: ALICE_UID,
      requesterName: "Alice",
      targetUid: CHARLIE_UID,
      targetName: "Charlie",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Non-member Charlie cannot read or write location requests
  await assertFails(bobReqRef(charlieDb).get());
  await assertFails(
    bobReqRef(charlieDb).set({
      tripId,
      tripName: "Spiti Convoy",
      requesterUid: CHARLIE_UID,
      requesterName: "Charlie",
      targetUid: BOB_UID,
      targetName: "Bob",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Target Bob reads and clears the request after turning on live location
  await assertSucceeds(bobReqRef(bobDb).get());
  await assertSucceeds(bobReqRef(bobDb).delete());
});

test("Travel story mentions and Instagram-style reshare authorization", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const expiresAt = new Date(Date.now() + 24 * 60 * 60 * 1000);

  // Alice creates a story mentioning Bob
  await assertSucceeds(
    aliceDb.collection("travel_stories").doc("story_mention_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      location: "Manali",
      caption: "Sunset drive with @Bob",
      moodTag: "Roadtrip",
      coverKey: "mountains",
      mediaType: "photo",
      musicStyle: "pill",
      musicStartMs: 0,
      musicClipDurationMs: 60000,
      mentionedUserIds: [BOB_UID],
      mentionedUserNames: ["Bob"],
      visibility: "public",
      createdAt: ts(),
      expiresAt,
    })
  );

  // Mentioned user Bob CAN add Alice's story to his own story
  await assertSucceeds(
    bobDb.collection("travel_stories").doc("story_reshare_bob").set({
      authorId: BOB_UID,
      authorName: "Bob",
      authorInitials: "BO",
      location: "Manali",
      caption: "Sunset drive with @Bob",
      moodTag: "Roadtrip",
      coverKey: "mountains",
      mediaType: "photo",
      musicStyle: "pill",
      musicStartMs: 0,
      musicClipDurationMs: 60000,
      resharedFromStoryId: "story_mention_1",
      resharedFromAuthorId: ALICE_UID,
      resharedFromAuthorName: "Alice",
      visibility: "public",
      createdAt: ts(),
      expiresAt,
    })
  );

  // Non-mentioned user Charlie CANNOT reshare Alice's story
  await assertFails(
    charlieDb.collection("travel_stories").doc("story_reshare_charlie").set({
      authorId: CHARLIE_UID,
      authorName: "Charlie",
      authorInitials: "CH",
      location: "Manali",
      caption: "Trying unauthorized reshare",
      moodTag: "Roadtrip",
      coverKey: "mountains",
      mediaType: "photo",
      resharedFromStoryId: "story_mention_1",
      resharedFromAuthorId: ALICE_UID,
      resharedFromAuthorName: "Alice",
      visibility: "public",
      createdAt: ts(),
      expiresAt,
    })
  );

  // Mentioned user Bob CANNOT spoof resharedFromAuthorId
  await assertFails(
    bobDb.collection("travel_stories").doc("story_reshare_spoof").set({
      authorId: BOB_UID,
      authorName: "Bob",
      authorInitials: "BO",
      location: "Manali",
      caption: "Spoofed attribution",
      moodTag: "Roadtrip",
      coverKey: "mountains",
      mediaType: "photo",
      resharedFromStoryId: "story_mention_1",
      resharedFromAuthorId: CHARLIE_UID,
      resharedFromAuthorName: "Charlie",
      visibility: "public",
      createdAt: ts(),
      expiresAt,
    })
  );

  // Too many mentions (>15) must be rejected
  await assertFails(
    aliceDb.collection("travel_stories").doc("story_too_many_mentions").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      location: "Manali",
      caption: "Spam mentions",
      moodTag: "Roadtrip",
      coverKey: "mountains",
      mentionedUserIds: Array.from({ length: 16 }, (_, i) => `user_${i}`),
      mentionedUserNames: Array.from({ length: 16 }, (_, i) => `User ${i}`),
      visibility: "public",
      createdAt: ts(),
      expiresAt,
    })
  );
});

test("Shared Trip Memories (Hybrid Vault) & Shared Album URL: members upload, non-members denied, admin links HTTPS album", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const tripId = "trip_memories_1";
  const fakePhoto = "A".repeat(64);

  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).set({
      name: "Ladakh Vault Trip",
      destination: "Leh",
      startDate: "2026-12-10",
      endDate: "2026-12-15",
      tripType: "mountains",
      currency: "INR",
      coverKey: "mountains",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID],
      shareLiveLocation: false,
      adminOnlyChat: false,
      status: "active",
      estimatedBudget: 15000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Admin Alice can attach HTTPS shared album URL
  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).update({
      sharedAlbumUrl: "https://photos.app.goo.gl/traomSampleAlbum",
      updatedAt: ts(),
    })
  );

  // Non-HTTPS shared album URL must be rejected
  await assertFails(
    aliceDb.collection("trips").doc(tripId).update({
      sharedAlbumUrl: "http://insecure.example.com/album",
      updatedAt: ts(),
    })
  );

  // Non-admin member Bob cannot overwrite sharedAlbumUrl
  await assertFails(
    bobDb.collection("trips").doc(tripId).update({
      sharedAlbumUrl: "https://photos.app.goo.gl/bobHijack",
      updatedAt: ts(),
    })
  );

  // Trip member Bob CAN upload a curated trip memory highlight
  await assertSucceeds(
    bobDb.collection("trips").doc(tripId).collection("memories").doc("mem_1").set({
      tripId,
      uploadedBy: BOB_UID,
      uploaderName: "Bob",
      photoBase64: fakePhoto,
      caption: "Pangong sunrise",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts(),
    })
  );

  // Non-member Charlie CANNOT read or upload memories
  await assertFails(
    charlieDb.collection("trips").doc(tripId).collection("memories").doc("mem_1").get()
  );
  await assertFails(
    charlieDb.collection("trips").doc(tripId).collection("memories").doc("mem_2").set({
      tripId,
      uploadedBy: CHARLIE_UID,
      uploaderName: "Charlie",
      photoBase64: fakePhoto,
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      createdAt: ts(),
    })
  );

  // Admin Alice can delete Bob's memory, non-member Charlie cannot
  await assertFails(
    charlieDb.collection("trips").doc(tripId).collection("memories").doc("mem_1").delete()
  );
  await assertSucceeds(
    aliceDb.collection("trips").doc(tripId).collection("memories").doc("mem_1").delete()
  );
});

test("1-on-1 Mutual Direct Chats: mutual followers chat privately, non-mutuals and outsiders denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const pair = [ALICE_UID, BOB_UID].sort();
  const chatId = `dm_${pair[0]}_${pair[1]}`;

  // Before mutual follow, creating DM chat MUST fail
  await assertFails(
    aliceDb.collection("direct_chats").doc(chatId).set({
      participantUids: pair,
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      lastMessage: "Hey!",
      lastSenderUid: ALICE_UID,
      lastSenderName: "Alice",
      unreadByUids: [BOB_UID],
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Seed mutual accepted follow edges (Alice <-> Bob)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("user_follows").doc(`${ALICE_UID}_${BOB_UID}`).set({
      followerUid: ALICE_UID,
      followingUid: BOB_UID,
      followerName: "Alice",
      followingName: "Bob",
      status: "accepted",
      createdAt: ts(),
    });
    await adminDb.collection("user_follows").doc(`${BOB_UID}_${ALICE_UID}`).set({
      followerUid: BOB_UID,
      followingUid: ALICE_UID,
      followerName: "Bob",
      followingName: "Alice",
      status: "accepted",
      createdAt: ts(),
    });
  });

  // Opening a brand-new chat BEFORE the thread doc exists MUST allow participant-scoped list query
  await assertSucceeds(
    aliceDb
      .collection("direct_chats")
      .doc(chatId)
      .collection("messages")
      .where("participantUids", "array-contains", ALICE_UID)
      .get()
  );

  // Now Alice CAN create the mutual DM thread (with her own readAtByUid) and send a message matching TraomSocialRepository.kt
  await assertSucceeds(
    aliceDb.collection("direct_chats").doc(chatId).set({
      participantUids: pair,
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      lastMessage: "Ready for Spiti?",
      lastSenderUid: ALICE_UID,
      lastSenderName: "Alice",
      lastMessageAt: ts(),
      unreadByUids: [BOB_UID],
      readAtByUid: { [ALICE_UID]: ts() },
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("direct_chats").doc(chatId).collection("messages").doc("dmmsg_1").set({
      chatId,
      participantUids: pair,
      senderId: ALICE_UID,
      senderName: "Alice",
      content: "Ready for Spiti?",
      storyRefId: "",
      storyRefCaption: "",
      createdAt: ts(),
    })
  );

  // Bob reads messages via participant-scoped list & get, and records his own read receipt timestamp
  await assertSucceeds(bobDb.collection("direct_chats").doc(chatId).get());
  await assertSucceeds(
    bobDb
      .collection("direct_chats")
      .doc(chatId)
      .collection("messages")
      .where("participantUids", "array-contains", BOB_UID)
      .get()
  );
  await assertSucceeds(
    bobDb.collection("direct_chats").doc(chatId).collection("messages").doc("dmmsg_1").get()
  );
  await assertSucceeds(
    bobDb.collection("direct_chats").doc(chatId).update({
      unreadByUids: [],
      [`readAtByUid.${BOB_UID}`]: ts(),
      updatedAt: ts(),
    })
  );
  // Alice CANNOT forge Bob's read receipt timestamp
  await assertFails(
    aliceDb.collection("direct_chats").doc(chatId).update({
      [`readAtByUid.${BOB_UID}`]: ts(),
      updatedAt: ts(),
    })
  );

  // Bob CANNOT delete Alice's message; Alice CAN delete her own message
  await assertFails(
    bobDb.collection("direct_chats").doc(chatId).collection("messages").doc("dmmsg_1").delete()
  );

  // Outsider Charlie CANNOT read chat, list unfiltered messages, read message, or inject a message
  await assertFails(charlieDb.collection("direct_chats").doc(chatId).get());
  await assertFails(
    charlieDb.collection("direct_chats").doc(chatId).collection("messages").get()
  );
  await assertFails(
    charlieDb.collection("direct_chats").doc(chatId).collection("messages").doc("dmmsg_1").get()
  );
  await assertFails(
    charlieDb.collection("direct_chats").doc(chatId).collection("messages").doc("dmmsg_2").set({
      chatId,
      participantUids: pair,
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      content: "Intruder!",
      storyRefId: "",
      storyRefCaption: "",
      createdAt: ts(),
    })
  );

  // Sender Alice deletes her own message
  await assertSucceeds(
    aliceDb.collection("direct_chats").doc(chatId).collection("messages").doc("dmmsg_1").delete()
  );
});

test("Travel Story Quick Emoji Reactions & Short Replies: append-only updates allowed, overwriting blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const expiresAt = new Date(Date.now() + 24 * 60 * 60 * 1000);
  const storyRef = (db) => db.collection("travel_stories").doc("story_react_1");

  await assertSucceeds(
    storyRef(aliceDb).set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      location: "Goa",
      caption: "Beach sunset",
      moodTag: "Scenic",
      coverKey: "coast",
      visibility: "public",
      createdAt: ts(),
      expiresAt,
    })
  );

  // Bob appends a quick emoji reaction
  await assertSucceeds(
    storyRef(bobDb).update({
      reactionEntries: [`${BOB_UID}::Bob::🔥::1700000000000`],
    })
  );

  // Bob appends a short reply
  await assertSucceeds(
    storyRef(bobDb).update({
      replyEntries: [`${BOB_UID}::Bob::Amazing view!::1700000001000`],
    })
  );

  // Bob CANNOT delete existing reactions or modify caption
  await assertFails(
    storyRef(bobDb).update({
      reactionEntries: [],
    })
  );
  await assertFails(
    storyRef(bobDb).update({
      caption: "Hacked caption",
    })
  );
});

test("Community chat posts support @mentions (max 10) on create and author edit only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const postRef = (db) => db.collection("community_posts").doc("post_mention_1");

  // Alice creates a community message mentioning Bob
  await assertSucceeds(
    postRef(aliceDb).set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      destinationTag: "Goa",
      content: "Hey @Bob are you joining the Goa sunset ride?",
      edited: false,
      seenByUids: [ALICE_UID],
      seenByEntries: [`${ALICE_UID}::Alice`],
      mentionedUserIds: [BOB_UID],
      mentionedUserNames: ["Bob"],
      visibility: "public",
      createdAt: ts(),
    })
  );

  // Author can update content and mentions when editing
  await assertSucceeds(
    postRef(aliceDb).update({
      destinationTag: "Goa",
      content: "Hey @Bob and @Charlie see you at Baga!",
      mentionedUserIds: [BOB_UID, CHARLIE_UID],
      mentionedUserNames: ["Bob", "Charlie"],
      edited: true,
      updatedAt: ts(),
    })
  );

  // Non-author cannot edit mentions
  await assertFails(
    postRef(bobDb).update({
      mentionedUserIds: [],
      mentionedUserNames: [],
      edited: true,
      updatedAt: ts(),
    })
  );

  // Exceeding 10 mentions on create is rejected
  await assertFails(
    aliceDb.collection("community_posts").doc("post_mention_overflow").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      destinationTag: "Goa",
      content: "Too many mentions",
      edited: false,
      mentionedUserIds: ["u1", "u2", "u3", "u4", "u5", "u6", "u7", "u8", "u9", "u10", "u11"],
      mentionedUserNames: ["1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11"],
      visibility: "public",
      createdAt: ts(),
    })
  );
});

test("Direct Messages: WhatsApp-style Delete for Me, Delete for Everyone, Clear Chat, and Delete Chat rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const pair = [ALICE_UID, BOB_UID].sort();
  const chatId = `dm_${pair[0]}_${pair[1]}`;

  // Establish mutual accepted follows between Alice and Bob
  await assertSucceeds(
    aliceDb.collection("user_follows").doc(`${ALICE_UID}_${BOB_UID}`).set({
      followerUid: ALICE_UID,
      followingUid: BOB_UID,
      followerName: "Alice",
      followingName: "Bob",
      status: "pending",
      createdAt: ts(),
    })
  );
  await assertSucceeds(
    bobDb.collection("user_follows").doc(`${ALICE_UID}_${BOB_UID}`).update({
      status: "accepted",
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    bobDb.collection("user_follows").doc(`${BOB_UID}_${ALICE_UID}`).set({
      followerUid: BOB_UID,
      followingUid: ALICE_UID,
      followerName: "Bob",
      followingName: "Alice",
      status: "pending",
      createdAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("user_follows").doc(`${BOB_UID}_${ALICE_UID}`).update({
      status: "accepted",
      updatedAt: ts(),
    })
  );

  // Create thread and two messages (Alice's msg + Bob's msg)
  await assertSucceeds(
    aliceDb.collection("direct_chats").doc(chatId).set({
      participantUids: pair,
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      lastMessage: "Meet at 7pm?",
      lastSenderUid: ALICE_UID,
      lastSenderName: "Alice",
      lastMessageAt: ts(),
      unreadByUids: [BOB_UID],
      readAtByUid: { [ALICE_UID]: ts() },
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  const aliceMsgRef = (db) =>
    db.collection("direct_chats").doc(chatId).collection("messages").doc("dm_wa_1");
  await assertSucceeds(
    aliceMsgRef(aliceDb).set({
      chatId,
      participantUids: pair,
      senderId: ALICE_UID,
      senderName: "Alice",
      content: "Meet at 7pm?",
      storyRefId: "story_1",
      storyRefCaption: "Goa sunset",
      createdAt: ts(),
    })
  );

  // 1. Delete for Me: Bob hides Alice's message for himself ONLY
  await assertSucceeds(
    aliceMsgRef(bobDb).update({
      deletedForUids: [BOB_UID],
    })
  );

  // Bob CANNOT forge Alice into deletedForUids
  await assertFails(
    aliceMsgRef(bobDb).update({
      deletedForUids: [BOB_UID, ALICE_UID],
    })
  );

  // Alice can also add herself to deletedForUids while preserving Bob's UID
  await assertSucceeds(
    aliceMsgRef(aliceDb).update({
      deletedForUids: [BOB_UID, ALICE_UID],
    })
  );

  // Alice CANNOT remove Bob from deletedForUids
  await assertFails(
    aliceMsgRef(aliceDb).update({
      deletedForUids: [ALICE_UID],
    })
  );

  // 2. Delete for Everyone: Bob CANNOT delete Alice's message for everyone
  await assertFails(
    aliceMsgRef(bobDb).update({
      content: "This message was deleted",
      storyRefId: "",
      storyRefCaption: "",
      deletedForEveryone: true,
      deletedAt: ts(),
    })
  );

  // Alice CANNOT set arbitrary content when marking deletedForEveryone
  await assertFails(
    aliceMsgRef(aliceDb).update({
      content: "Fake edited text",
      storyRefId: "",
      storyRefCaption: "",
      deletedForEveryone: true,
      deletedAt: ts(),
    })
  );

  // Alice CAN delete her own message for everyone with exact tombstone + update thread preview
  await assertSucceeds(
    aliceMsgRef(aliceDb).update({
      content: "This message was deleted",
      storyRefId: "",
      storyRefCaption: "",
      deletedForEveryone: true,
      deletedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("direct_chats").doc(chatId).update({
      lastMessage: "This message was deleted",
      updatedAt: ts(),
    })
  );

  // 3. Clear Chat: Alice updates ONLY her own clearedAtByUid
  await assertSucceeds(
    aliceDb.collection("direct_chats").doc(chatId).update({
      [`clearedAtByUid.${ALICE_UID}`]: ts(),
      unreadByUids: [],
      updatedAt: ts(),
    })
  );

  // Alice CANNOT forge Bob's clearedAtByUid
  await assertFails(
    aliceDb.collection("direct_chats").doc(chatId).update({
      [`clearedAtByUid.${BOB_UID}`]: ts(),
      updatedAt: ts(),
    })
  );

  // 4. Delete Chat (per-user hide): Alice hides chat for herself ONLY
  await assertSucceeds(
    aliceDb.collection("direct_chats").doc(chatId).update({
      [`clearedAtByUid.${ALICE_UID}`]: ts(),
      hiddenForUids: [ALICE_UID],
      unreadByUids: [],
      updatedAt: ts(),
    })
  );

  // Alice CANNOT hide chat for Bob
  await assertFails(
    aliceDb.collection("direct_chats").doc(chatId).update({
      hiddenForUids: [ALICE_UID, BOB_UID],
      updatedAt: ts(),
    })
  );

  // Outsider Charlie CANNOT clear or hide the chat
  await assertFails(
    charlieDb.collection("direct_chats").doc(chatId).update({
      hiddenForUids: [CHARLIE_UID],
      updatedAt: ts(),
    })
  );

  // 5. Reopen on new message: Bob sends a new message & clears hiddenForUids so chat reappears in Alice's inbox
  await assertSucceeds(
    bobDb.collection("direct_chats").doc(chatId).update({
      lastMessage: "Hey are you back?",
      lastSenderUid: BOB_UID,
      lastSenderName: "Bob",
      lastMessageAt: ts(),
      unreadByUids: [ALICE_UID],
      [`readAtByUid.${BOB_UID}`]: ts(),
      hiddenForUids: [],
      updatedAt: ts(),
    })
  );
});

test("Direct Messages: Reply fields, Sender-only Edit, and Live typingByUid rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const pair = [ALICE_UID, BOB_UID].sort();
  const chatId = `dm_${pair[0]}_${pair[1]}`;

  // Mutual accepted follows
  await assertSucceeds(
    aliceDb.collection("user_follows").doc(`${ALICE_UID}_${BOB_UID}`).set({
      followerUid: ALICE_UID,
      followingUid: BOB_UID,
      followerName: "Alice",
      followingName: "Bob",
      status: "pending",
      createdAt: ts(),
    })
  );
  await assertSucceeds(
    bobDb.collection("user_follows").doc(`${ALICE_UID}_${BOB_UID}`).update({
      status: "accepted",
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    bobDb.collection("user_follows").doc(`${BOB_UID}_${ALICE_UID}`).set({
      followerUid: BOB_UID,
      followingUid: ALICE_UID,
      followerName: "Bob",
      followingName: "Alice",
      status: "pending",
      createdAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("user_follows").doc(`${BOB_UID}_${ALICE_UID}`).update({
      status: "accepted",
      updatedAt: ts(),
    })
  );

  // Create thread + initial message
  await assertSucceeds(
    aliceDb.collection("direct_chats").doc(chatId).set({
      participantUids: pair,
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      lastMessage: "Flight lands at 6pm",
      lastSenderUid: ALICE_UID,
      lastSenderName: "Alice",
      lastMessageAt: ts(),
      unreadByUids: [BOB_UID],
      readAtByUid: { [ALICE_UID]: ts() },
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  const msg1Ref = (db) =>
    db.collection("direct_chats").doc(chatId).collection("messages").doc("dm_reply_base");
  await assertSucceeds(
    msg1Ref(aliceDb).set({
      chatId,
      participantUids: pair,
      senderId: ALICE_UID,
      senderName: "Alice",
      content: "Flight lands at 6pm",
      storyRefId: "",
      storyRefCaption: "",
      replyToId: "",
      replyToSenderName: "",
      replyToContent: "",
      createdAt: ts(),
    })
  );

  // 1. Bob replies to Alice's message with replyTo* fields
  const replyMsgRef = (db) =>
    db.collection("direct_chats").doc(chatId).collection("messages").doc("dm_reply_1");
  await assertSucceeds(
    replyMsgRef(bobDb).set({
      chatId,
      participantUids: pair,
      senderId: BOB_UID,
      senderName: "Bob",
      content: "Cool, I will pick you up!",
      storyRefId: "",
      storyRefCaption: "",
      replyToId: "dm_reply_base",
      replyToSenderName: "Alice",
      replyToContent: "Flight lands at 6pm",
      createdAt: ts(),
    })
  );

  // 2. Edit: Bob CAN edit his own message; Alice CANNOT edit Bob's message
  await assertSucceeds(
    replyMsgRef(bobDb).update({
      content: "Cool, I will pick you up at Gate 2!",
      edited: true,
      updatedAt: ts(),
    })
  );
  await assertFails(
    replyMsgRef(aliceDb).update({
      content: "Tampered by Alice",
      edited: true,
      updatedAt: ts(),
    })
  );

  // Once Bob deletes his message for everyone, he CANNOT edit it back
  await assertSucceeds(
    replyMsgRef(bobDb).update({
      content: "This message was deleted",
      storyRefId: "",
      storyRefCaption: "",
      replyToId: "",
      replyToSenderName: "",
      replyToContent: "",
      deletedForEveryone: true,
      deletedAt: ts(),
    })
  );
  await assertFails(
    replyMsgRef(bobDb).update({
      content: "Trying to resurrect deleted msg",
      edited: true,
      updatedAt: ts(),
    })
  );

  // 3. Typing indicator: Alice sets & clears her own typingByUid; CANNOT forge Bob's
  await assertSucceeds(
    aliceDb.collection("direct_chats").doc(chatId).update({
      [`typingByUid.${ALICE_UID}`]: ts(),
      updatedAt: ts(),
    })
  );
  await assertFails(
    aliceDb.collection("direct_chats").doc(chatId).update({
      [`typingByUid.${BOB_UID}`]: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("direct_chats").doc(chatId).update({
      typingByUid: {},
      updatedAt: ts(),
    })
  );
});

test("Public website release feed: owner publishes app_config/release + app_releases history; public reads allowed, writes blocked", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ownerDb = testEnv.authenticatedContext("owner_uid", {
    email: "traom.official@gmail.com",
    email_verified: true,
  }).firestore();

  const validPayload = {
    latestVersionCode: 5,
    latestVersionName: "1.0.4",
    title: "TRAOM v1.0.4 is live",
    message: "Fresh Liquid Glass UI, Instagram-style Profile, and Stage Tags.",
    whatsNew: "• Pure colorless Liquid Glass backdrop\n• Trip & Story Stage Tags",
    updateUrl: "https://play.google.com/store/apps/details?id=com.aistudio.traom.xkqmpz",
    forceUpdate: false,
    updatedBy: "TRAOM Team",
    updatedAt: ts(),
  };

  // Unauthenticated visitor & regular user CANNOT write release config or history
  await assertFails(unauthDb.collection("app_config").doc("release").set(validPayload));
  await assertFails(unauthDb.collection("app_releases").doc("v_5").set(validPayload));
  await assertFails(aliceDb.collection("app_config").doc("release").set(validPayload));
  await assertFails(aliceDb.collection("app_releases").doc("v_5").set(validPayload));

  // Owner atomically publishes both latest release + changelog history entry (matches Kotlin publishAppReleaseConfig)
  const batch = ownerDb.batch();
  batch.set(ownerDb.collection("app_config").doc("release"), validPayload);
  batch.set(ownerDb.collection("app_releases").doc("v_5"), validPayload);
  await assertSucceeds(batch.commit());

  // Unauthenticated website visitor CAN read latest release & list full changelog history
  await assertSucceeds(unauthDb.collection("app_config").doc("release").get());
  await assertSucceeds(unauthDb.collection("app_releases").doc("v_5").get());
  const listSnap = await assertSucceeds(unauthDb.collection("app_releases").get());
  if (listSnap.size !== 1) {
    throw new Error(`Expected 1 public release entry, got ${listSnap.size}`);
  }

  // Unauthenticated visitor CANNOT list app_config, read other config docs, or delete releases
  await assertFails(unauthDb.collection("app_config").get());
  await assertFails(unauthDb.collection("app_config").doc("other_secret").get());
  await assertFails(unauthDb.collection("app_releases").doc("v_5").delete());
  await assertFails(aliceDb.collection("app_releases").doc("v_5").delete());

  // Tampered extra key or invalid URL is rejected even for owner
  await assertFails(
    ownerDb.collection("app_releases").doc("v_6").set({
      ...validPayload,
      latestVersionCode: 6,
      updateUrl: "javascript:alert(1)",
    })
  );
  await assertFails(
    ownerDb.collection("app_releases").doc("v_6").set({
      ...validPayload,
      latestVersionCode: 6,
      extraInjectedField: true,
    })
  );

  // Owner can clean up history entry
  await assertSucceeds(ownerDb.collection("app_releases").doc("v_5").delete());
});

test("Owner Command Center: Data Store Policy, Runtime Controls, and Immutable Audit Logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ownerDb = testEnv.authenticatedContext("owner_uid", {
    email: "traom.official@gmail.com",
    email_verified: true,
  }).firestore();

  const validPolicy = {
    policyVersion: "2026.12.v1",
    maxProfileDocSizeMb: 2.0,
    maxDocsPerProfile: 10,
    storyRetentionHours: 24,
    communityPostRetentionHours: 24,
    storageWarningThresholdMb: 512,
    autoCleanExpiredMedia: true,
    enforceStrictCompression: true,
    policySummary: "TRAOM Data Store Policy: up to 2.0 MB per profile doc (max 10 docs).",
    updatedBy: "TRAOM Team",
    updatedAt: ts(),
  };

  const validControls = {
    maintenanceMode: false,
    maintenanceMessage: "Scheduled optimization.",
    storiesEnabled: true,
    communityLoungeEnabled: true,
    directChatEnabled: true,
    newTripsEnabled: true,
    broadcastEnabled: true,
    broadcastLevel: "feature",
    broadcastTitle: "New Release",
    broadcastMessage: "TRAOM Command Center is active.",
    updatedBy: "TRAOM Team",
    updatedAt: ts(),
  };

  // Unauth & regular user cannot write data_policy or admin_controls
  await assertFails(unauthDb.collection("app_config").doc("data_policy").set(validPolicy));
  await assertFails(aliceDb.collection("app_config").doc("data_policy").set(validPolicy));
  await assertFails(aliceDb.collection("app_config").doc("admin_controls").set(validControls));

  // Owner writes both cleanly
  await assertSucceeds(ownerDb.collection("app_config").doc("data_policy").set(validPolicy));
  await assertSucceeds(ownerDb.collection("app_config").doc("admin_controls").set(validControls));

  // Signed-in user can read data_policy, but CANNOT read admin_controls; unauth cannot read either
  await assertSucceeds(aliceDb.collection("app_config").doc("data_policy").get());
  await assertFails(unauthDb.collection("app_config").doc("data_policy").get());
  await assertFails(aliceDb.collection("app_config").doc("admin_controls").get());
  await assertFails(unauthDb.collection("app_config").doc("admin_controls").get());
  await assertSucceeds(ownerDb.collection("app_config").doc("admin_controls").get());

  // Invalid bounds & shadow keys rejected even for Owner
  await assertFails(
    ownerDb.collection("app_config").doc("data_policy").set({
      ...validPolicy,
      maxProfileDocSizeMb: 99.0,
    })
  );
  await assertFails(
    ownerDb.collection("app_config").doc("admin_controls").set({
      ...validControls,
      broadcastLevel: "invalid_level",
    })
  );

  // Immutable Owner Audit Logs
  const logPayload = {
    actionType: "DATA_POLICY",
    title: "Data Store Policy 2026.12.v1 saved",
    details: "Doc cap 2.0MB x 10, Stories 24h",
    actorAlias: "TRAOM Team",
    createdAt: ts(),
  };
  await assertFails(unauthDb.collection("admin_audit_logs").doc("log_1").set(logPayload));
  await assertFails(aliceDb.collection("admin_audit_logs").doc("log_1").set(logPayload));
  await assertSucceeds(ownerDb.collection("admin_audit_logs").doc("log_1").set(logPayload));
  await assertSucceeds(ownerDb.collection("admin_audit_logs").get());
  await assertFails(aliceDb.collection("admin_audit_logs").get());
  // Audit logs are immutable — updates must fail even for Owner
  await assertFails(
    ownerDb.collection("admin_audit_logs").doc("log_1").update({ title: "Tampered" })
  );
  await assertSucceeds(ownerDb.collection("admin_audit_logs").doc("log_1").delete());
});

test("Owner Command Center: Owner live analytics read on travelers/trips & story moderation delete; cross-user isolation preserved", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ownerDb = testEnv.authenticatedContext("owner_uid", {
    email: "traom.official@gmail.com",
    email_verified: true,
  }).firestore();

  // Seed a hidden traveler badge, a private trip, and a public story by Alice
  await assertSucceeds(
    aliceDb.collection("travelers").doc(ALICE_UID).set({
      uid: ALICE_UID,
      name: "Alice Hidden",
      avatarInitials: "AH",
      status: "Stealth mode",
      discoverable: false,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("trips").doc("trip_owner_telemetry_1").set({
      name: "Spiti Circuit",
      destination: "Spiti Valley",
      startDate: "2026-12-20",
      endDate: "2026-12-26",
      tripType: "mountains",
      currency: "INR",
      coverKey: "mountains",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID],
      adminUids: [ALICE_UID],
      shareLiveLocation: false,
      adminOnlyChat: false,
      status: "active",
      estimatedBudget: 25000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("travel_stories").doc("story_mod_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      location: "Manali",
      caption: "Snowy roads!",
      moodTag: "Adventure",
      coverKey: "mountains",
      visibility: "public",
      createdAt: ts(),
      expiresAt: new Date(Date.now() + 86400000),
    })
  );

  // Bob CANNOT see Alice's hidden badge, private trip, or delete Alice's story
  await assertFails(bobDb.collection("travelers").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("trips").doc("trip_owner_telemetry_1").get());
  await assertFails(bobDb.collection("travel_stories").doc("story_mod_1").delete());

  // Owner CAN list/read travelers & trips for live telemetry and moderate/delete stories
  await assertSucceeds(ownerDb.collection("travelers").get());
  await assertSucceeds(ownerDb.collection("trips").get());
  await assertSucceeds(ownerDb.collection("travel_stories").doc("story_mod_1").delete());
});

test("Admin Team RBAC: Super Owner manages CO_ADMIN/MODERATOR/ANALYST; zero privilege escalation & instant revoke", async () => {
  const ownerDb = testEnv.authenticatedContext("owner_uid", {
    email: "traom.official@gmail.com",
    email_verified: true,
  }).firestore();
  const coAdminDb = testEnv.authenticatedContext("coadmin_uid", {
    email: "CoAdmin@Gmail.com",
    email_verified: true,
  }).firestore();
  const unverifiedCoAdminDb = testEnv.authenticatedContext("unverified_uid", {
    email: "coadmin@gmail.com",
    email_verified: false,
  }).firestore();
  const modDb = testEnv.authenticatedContext("mod_uid", {
    email: "mod@gmail.com",
    email_verified: true,
  }).firestore();
  const analystDb = testEnv.authenticatedContext("analyst_uid", {
    email: "analyst@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@gmail.com",
    email_verified: true,
  }).firestore();

  // Seed sample user PII, trip, story, report, and feedback from Alice
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      name: "Alice Private",
      email: "alice@gmail.com",
      avatarInitials: "AP",
      status: "Private bio",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("trips").doc("trip_rbac_1").set({
      name: "Goa Crew",
      destination: "Goa",
      startDate: "2026-12-20",
      endDate: "2026-12-25",
      tripType: "coast",
      currency: "INR",
      coverKey: "coast",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID],
      adminUids: [ALICE_UID],
      shareLiveLocation: false,
      adminOnlyChat: false,
      status: "active",
      estimatedBudget: 18000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("travel_stories").doc("story_rbac_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorInitials: "AL",
      location: "Goa",
      caption: "Beach sunset",
      moodTag: "Scenic",
      coverKey: "coast",
      visibility: "public",
      createdAt: ts(),
      expiresAt: new Date(Date.now() + 86400000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("content_reports").doc("rep_rbac_1").set({
      reporterUid: ALICE_UID,
      targetType: "story",
      targetId: "story_rbac_1",
      targetAuthorUid: ALICE_UID,
      targetAuthorName: "Alice",
      reason: "Spam",
      status: "open",
      createdAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("feedback").doc("fb_rbac_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      rating: 5,
      category: "UI & Design",
      message: "Love the app!",
      visibility: "public",
      createdAt: ts(),
    })
  );

  // Regular user checking their own membership doc succeeds cleanly with exists === false
  const aliceSelfCheck = await assertSucceeds(
    aliceDb.collection("admin_team_members").doc("alice@gmail.com").get()
  );
  if (aliceSelfCheck.exists) {
    throw new Error("Expected regular user not to exist in admin_team_members");
  }
  // Regular user cannot list team roster or self-promote
  await assertFails(aliceDb.collection("admin_team_members").get());
  await assertFails(
    aliceDb.collection("admin_team_members").doc("alice@gmail.com").set({
      email: "alice@gmail.com",
      displayName: "Alice",
      role: "CO_ADMIN",
      active: true,
      addedBy: "Alice",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Super Owner cannot add themselves or invalid role
  await assertFails(
    ownerDb.collection("admin_team_members").doc("traom.official@gmail.com").set({
      email: "traom.official@gmail.com",
      displayName: "Owner",
      role: "CO_ADMIN",
      active: true,
      addedBy: "TRAOM Team",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertFails(
    ownerDb.collection("admin_team_members").doc("bad@gmail.com").set({
      email: "bad@gmail.com",
      displayName: "Bad",
      role: "SUPER_OWNER",
      active: true,
      addedBy: "TRAOM Team",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Super Owner invites CO_ADMIN, MODERATOR, and ANALYST
  await assertSucceeds(
    ownerDb.collection("admin_team_members").doc("coadmin@gmail.com").set({
      email: "coadmin@gmail.com",
      displayName: "Rohan Co-Admin",
      role: "CO_ADMIN",
      active: true,
      note: "Operations lead",
      addedBy: "TRAOM Team",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    ownerDb.collection("admin_team_members").doc("mod@gmail.com").set({
      email: "mod@gmail.com",
      displayName: "Priya Mod",
      role: "MODERATOR",
      active: true,
      note: "Safety & reviews",
      addedBy: "TRAOM Team",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    ownerDb.collection("admin_team_members").doc("analyst@gmail.com").set({
      email: "analyst@gmail.com",
      displayName: "Aman Analyst",
      role: "ANALYST",
      active: true,
      addedBy: "TRAOM Team",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Unverified email token is blocked from accessing analytics or team doc even with matching email
  await assertFails(unverifiedCoAdminDb.collection("admin_team_members").doc("coadmin@gmail.com").get());
  await assertFails(unverifiedCoAdminDb.collection("trips").get());

  // ANALYST: read-only analytics allowed; moderation, controls, audit logs, PII blocked
  await assertSucceeds(analystDb.collection("admin_team_members").doc("analyst@gmail.com").get());
  await assertSucceeds(analystDb.collection("trips").get());
  await assertFails(analystDb.collection("content_reports").get());
  await assertFails(analystDb.collection("travel_stories").doc("story_rbac_1").delete());
  await assertFails(analystDb.collection("admin_audit_logs").get());
  await assertFails(analystDb.collection("users").doc(ALICE_UID).get());
  await assertFails(analystDb.collection("admin_team_members").doc("mod@gmail.com").get());

  // MODERATOR: analytics + reports + feedback reply + story delete + audit log create allowed; controls & team roster blocked
  await assertSucceeds(modDb.collection("trips").get());
  await assertSucceeds(modDb.collection("content_reports").get());
  await assertSucceeds(modDb.collection("content_reports").doc("rep_rbac_1").update({ status: "reviewed" }));
  await assertSucceeds(
    modDb.collection("feedback").doc("fb_rbac_1").update({
      ownerReply: "Thank you from TRAOM Safety Team!",
      ownerReplyAuthor: "TRAOM Team",
      ownerReplyStatus: "Resolved",
      ownerRepliedAt: ts(),
    })
  );
  await assertSucceeds(modDb.collection("travel_stories").doc("story_rbac_1").delete());
  await assertSucceeds(
    modDb.collection("admin_audit_logs").doc("log_mod_1").set({
      actionType: "CONTENT_REMOVED",
      title: "Moderator removed flagged story",
      details: "Removed story_rbac_1",
      actorAlias: "Priya Mod (MODERATOR)",
      createdAt: ts(),
    })
  );
  await assertFails(modDb.collection("admin_audit_logs").get());
  await assertFails(
    modDb.collection("app_config").doc("data_policy").set({
      policyVersion: "2026.12.v2",
      maxProfileDocSizeMb: 2.0,
      maxDocsPerProfile: 10,
      storyRetentionHours: 24,
      communityPostRetentionHours: 24,
      storageWarningThresholdMb: 512,
      autoCleanExpiredMedia: true,
      enforceStrictCompression: true,
      policySummary: "Mod attempt",
      updatedBy: "Priya Mod",
      updatedAt: ts(),
    })
  );

  // CO_ADMIN (even with mixed-case Gmail token): analytics + controls + policy + audit log read allowed;
  // CANNOT clear audit logs, CANNOT manage team roster, CANNOT read user PII
  await assertSucceeds(coAdminDb.collection("trips").get());
  await assertSucceeds(
    coAdminDb.collection("app_config").doc("data_policy").set({
      policyVersion: "2026.12.v2",
      maxProfileDocSizeMb: 2.0,
      maxDocsPerProfile: 10,
      storyRetentionHours: 24,
      communityPostRetentionHours: 24,
      storageWarningThresholdMb: 512,
      autoCleanExpiredMedia: true,
      enforceStrictCompression: true,
      policySummary: "Co-Admin updated policy",
      updatedBy: "TRAOM Team",
      updatedAt: ts(),
    })
  );
  await assertSucceeds(coAdminDb.collection("admin_audit_logs").get());
  await assertFails(coAdminDb.collection("admin_audit_logs").doc("log_mod_1").delete());
  await assertFails(coAdminDb.collection("admin_team_members").get());
  await assertFails(coAdminDb.collection("admin_team_members").doc("mod@gmail.com").delete());
  await assertFails(coAdminDb.collection("users").doc(ALICE_UID).get());

  // Super Owner pauses Co-Admin -> Co-Admin loses all admin permissions immediately
  await assertSucceeds(
    ownerDb.collection("admin_team_members").doc("coadmin@gmail.com").update({
      active: false,
      updatedAt: ts(),
    })
  );
  await assertFails(coAdminDb.collection("trips").get());
  await assertFails(coAdminDb.collection("content_reports").get());
  await assertFails(coAdminDb.collection("admin_audit_logs").get());

  // Super Owner logs TEAM_ACCESS audit entry & removes team member cleanly
  await assertSucceeds(
    ownerDb.collection("admin_audit_logs").doc("log_team_1").set({
      actionType: "TEAM_ACCESS",
      title: "Paused Co-Admin access",
      details: "coadmin@gmail.com paused",
      actorAlias: "TRAOM Team",
      createdAt: ts(),
    })
  );
  await assertSucceeds(ownerDb.collection("admin_team_members").doc("coadmin@gmail.com").delete());
  await assertSucceeds(ownerDb.collection("admin_audit_logs").doc("log_mod_1").delete());
});







