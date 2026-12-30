package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.model.isAdmin
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class TraomRepositoryRuleTest : FirestoreEmulatorTestBase() {

  @Test
  fun createTrip_andObserveTrips_succeedsForCreatorAndMember() = runBlocking {
    val aliceUid = signInTestUser("alice_${UUID.randomUUID()}@traom.app")
    val repo = TraomRepository(firestore, auth)

    withTimeout(DEFAULT_TIMEOUT_MS) {
      repo.ensureUserProfile(aliceUid, "Alice Traveler", "alice@traom.app")
    }

    val tripId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        repo
          .createTrip(
            name = "Ladakh Loop",
            destination = "Leh, Ladakh",
            startDate = "2026-12-01",
            endDate = "2026-12-08",
            tripType = "mountains",
            currency = "INR",
            coverKey = "mountains",
            selectedMemberUids = emptyList(),
            shareLiveLocation = true,
            adminOnlyChat = false,
            estimatedBudget = 32000.0,
          )
          .getOrThrow()
      }

    val trips =
      withTimeout(FLOW_TIMEOUT_MS) {
        repo.observeUserTrips(aliceUid).first { list -> list.any { it.id == tripId } }
      }
    assertTrue(trips.any { it.id == tripId && it.name == "Ladakh Loop" })
  }

  @Test
  fun tripAccess_crossUserIsolation_deniesNonMember() = runBlocking {
    val aliceUid = signInTestUser("alice_iso_${UUID.randomUUID()}@traom.app")
    val aliceRepo = TraomRepository(firestore, auth)
    val tripId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        aliceRepo
          .createTrip(
            name = "Private Trek",
            destination = "Spiti",
            startDate = "2026-12-10",
            endDate = "2026-12-15",
            tripType = "mountains",
            currency = "INR",
            coverKey = "mountains",
            selectedMemberUids = emptyList(),
            shareLiveLocation = true,
            adminOnlyChat = false,
            estimatedBudget = 18000.0,
          )
          .getOrThrow()
      }

    val bobUid = signInTestUser("bob_iso_${UUID.randomUUID()}@traom.app")
    val bobRepo = TraomRepository(firestore, auth)
    try {
      withTimeout(FLOW_TIMEOUT_MS) { bobRepo.observeTrip(tripId, bobUid).first() }
      fail("Expected PERMISSION_DENIED for non-member")
    } catch (e: Exception) {
      val firestoreError = checkNotNull(e.unwrapFirestoreException()) { "Expected FirebaseFirestoreException, got $e" }
      assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreError.code)
    }
  }

  @Test
  fun observeUserTrips_unauthenticated_failsWithPermissionDenied() = runBlocking {
    auth.signOut()
    val repo = TraomRepository(firestore, auth)
    try {
      withTimeout(FLOW_TIMEOUT_MS) { repo.observeUserTrips("unauth_uid").first() }
      fail("Expected PERMISSION_DENIED when unauthenticated")
    } catch (e: Exception) {
      val firestoreError = checkNotNull(e.unwrapFirestoreException()) { "Expected FirebaseFirestoreException, got $e" }
      assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreError.code)
    }
  }

  @Test
  fun tripChat_expense_andBudgetEstimate_persistCorrectly() = runBlocking {
    val aliceUid = signInTestUser("alice_full_${UUID.randomUUID()}@traom.app")
    val repo = TraomRepository(firestore, auth)
    val tripId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        repo
          .createTrip(
            name = "Goa Sunset",
            destination = "Palolem, Goa",
            startDate = "2026-12-20",
            endDate = "2026-12-24",
            tripType = "coast",
            currency = "INR",
            coverKey = "coast",
            selectedMemberUids = emptyList(),
            shareLiveLocation = true,
            adminOnlyChat = false,
            estimatedBudget = 24000.0,
          )
          .getOrThrow()
      }

    val trip =
      withTimeout(FLOW_TIMEOUT_MS) {
        repo.observeTrip(tripId, aliceUid).first { it != null }!!
      }

    withTimeout(DEFAULT_TIMEOUT_MS) {
      repo.sendTripMessage(trip, "Alice", "All set for Goa!").getOrThrow()
      repo
        .addTripExpense(
          trip = trip,
          title = "Villa Deposit",
          category = "Stay",
          amount = 10000.0,
          paidByUid = aliceUid,
          paidByName = "Alice",
          splitAmongUids = listOf(aliceUid),
        )
        .getOrThrow()
      repo
        .saveBudgetEstimate(
          title = "Goa Estimate",
          destination = "Goa",
          days = 4,
          travelersCount = 2,
          transportCost = 6000.0,
          stayPerNight = 2500.0,
          foodPerDay = 1000.0,
          activitiesCost = 3000.0,
          bufferPercent = 10,
          currency = "INR",
        )
        .getOrThrow()
    }

    val messages = withTimeout(FLOW_TIMEOUT_MS) { repo.observeTripMessages(tripId, aliceUid).first { it.isNotEmpty() } }
    val expenses = withTimeout(FLOW_TIMEOUT_MS) { repo.observeTripExpenses(tripId, aliceUid).first { it.isNotEmpty() } }
    val estimates = withTimeout(FLOW_TIMEOUT_MS) { repo.observeBudgetEstimates(aliceUid).first { it.isNotEmpty() } }

    assertEquals("All set for Goa!", messages.first().content)
    assertEquals("Villa Deposit", expenses.first().title)
    assertEquals("Goa Estimate", estimates.first().title)
  }

  @Test
  fun travelStories_publicSharing_andFeedback_ownerIsolation() = runBlocking {
    val aliceUid = signInTestUser("alice_story_${UUID.randomUUID()}@traom.app")
    val aliceRepo = TraomRepository(firestore, auth)

    val storyId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        aliceRepo
          .publishTravelStory(
            authorName = "Alice",
            location = "Manali, HP",
            caption = "Fresh snowfall at Solang Valley!",
            moodTag = "Adventure",
            coverKey = "mountains",
          )
          .getOrThrow()
      }

    val publicFeedbackId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        aliceRepo
          .submitFeedback(
            userName = "Alice",
            rating = 5,
            category = "Feature Request",
            message = "Public review: Haridwar photo itinerary saved cleanly!",
          )
          .getOrThrow()
      }

    // Switch to Bob: Bob should see Alice's public story & public feedback, and CANNOT post an owner reply
    val bobUid = signInTestUser("bob_story_${UUID.randomUUID()}@traom.app")
    val bobRepo = TraomRepository(firestore, auth)

    val storiesSeenByBob =
      withTimeout(FLOW_TIMEOUT_MS) {
        bobRepo.observeTravelStories(bobUid).first { list -> list.any { it.id == storyId } }
      }
    assertEquals("Manali, HP", storiesSeenByBob.first { it.id == storyId }.location)

    val publicFeedbackSeenByBob =
      withTimeout(FLOW_TIMEOUT_MS) {
        bobRepo.observePublicFeedback(bobUid).first { list -> list.any { it.id == publicFeedbackId } }
      }
    assertTrue(publicFeedbackSeenByBob.any { it.id == publicFeedbackId })

    val bobReplyResult =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        bobRepo.replyToFeedback(publicFeedbackId, "Unauthorized reply", "Resolved", "Bob")
      }
    assertTrue("Non-owner reply must fail with PERMISSION_DENIED", bobReplyResult.isFailure)

    // Switch to App Owner: owner CAN publish official reply visible to everyone
    val ownerUid = signInTestUser("traom.official@gmail.com")
    val ownerRepo = TraomRepository(firestore, auth)
    withTimeout(DEFAULT_TIMEOUT_MS) {
      ownerRepo
        .replyToFeedback(
          feedbackId = publicFeedbackId,
          replyMessage = "Thank you Alice! More destination guides coming soon.",
          status = "Resolved",
          ownerName = "Saurabh (Owner)",
        )
        .getOrThrow()
    }

    val repliedPublicList =
      withTimeout(FLOW_TIMEOUT_MS) {
        ownerRepo.observePublicFeedback(ownerUid).first { list ->
          list.any { it.id == publicFeedbackId && it.ownerReply.isNotBlank() }
        }
      }
    val updatedItem = repliedPublicList.first { it.id == publicFeedbackId }
    assertEquals("Thank you Alice! More destination guides coming soon.", updatedItem.ownerReply)
    assertEquals("Resolved", updatedItem.ownerReplyStatus)
  }

  @Test
  fun sharedWallet_poolTopUp_gatewayPayment_andLedgerSync() = runBlocking {
    val aliceUid = signInTestUser("alice_wal_${UUID.randomUUID()}@traom.app")
    val aliceRepo = TraomRepository(firestore, auth)

    val tripId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        aliceRepo
          .createTrip(
            name = "Rishikesh Rafting",
            destination = "Rishikesh",
            startDate = "2026-12-22",
            endDate = "2026-12-24",
            tripType = "adventure",
            currency = "INR",
            coverKey = "mountains",
            selectedMemberUids = emptyList(),
            shareLiveLocation = true,
            adminOnlyChat = false,
            estimatedBudget = 12000.0,
          )
          .getOrThrow()
      }

    val trip =
      withTimeout(FLOW_TIMEOUT_MS) {
        aliceRepo.observeTrip(tripId, aliceUid).first { it != null }!!
      }

    withTimeout(DEFAULT_TIMEOUT_MS) {
      aliceRepo
        .topUpSharedWallet(
          trip = trip,
          actorName = "Alice",
          amount = 5000.0,
          paymentChannel = "SHARED_POOL",
          note = "Initial Pool",
        )
        .getOrThrow()

      aliceRepo
        .payViaSharedWallet(
          trip = trip,
          actorName = "Alice",
          title = "Camp & Rafting",
          category = "Activity",
          amount = 2200.0,
          paymentChannel = "UPI_GATEWAY",
          payeeName = "Ganga Adventures",
          payeeUpiId = "ganga@okicici",
          splitAmongUids = trip.memberUids,
          deductFromPool = true,
        )
        .getOrThrow()
    }

    val txs =
      withTimeout(FLOW_TIMEOUT_MS) {
        aliceRepo.observeWalletTransactions(tripId, aliceUid).first { it.size >= 2 }
      }
    val expenses =
      withTimeout(FLOW_TIMEOUT_MS) {
        aliceRepo.observeTripExpenses(tripId, aliceUid).first { it.isNotEmpty() }
      }

    assertTrue(txs.any { it.txType == "TOP_UP" && it.amount == 5000.0 })
    assertTrue(txs.any { it.txType == "WALLET_PAY" && it.paymentChannel == "UPI_GATEWAY" && it.amount == 2200.0 })
    assertTrue(expenses.any { it.title == "Camp & Rafting" && it.paidByUid == "SHARED_WALLET" })
  }

  @Test
  fun storyViews_inviteJoin_memberManagement_andMessageDeletion_workEndToEnd() = runBlocking {
    val aliceUid = signInTestUser("alice_inv_${UUID.randomUUID()}@traom.app")
    val aliceRepo = TraomRepository(firestore, auth)
    withTimeout(DEFAULT_TIMEOUT_MS) {
      aliceRepo.ensureUserProfile(aliceUid, "Alice Admin", "alice@traom.app")
      aliceRepo
        .updateProfile(
          uid = aliceUid,
          name = "Alice Admin",
          phone = "+919876543210",
          age = "26",
          gender = "Female",
          status = "Roaming",
          photoBase64 = "dGVzdF9hdmF0YXI=",
        )
        .getOrThrow()
    }

    val storyId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        aliceRepo
          .publishTravelStory(
            authorName = "Alice Admin",
            location = "Leh",
            caption = "24h Camera Shot",
            moodTag = "Scenic",
            coverKey = "mountains",
            photoBase64 = "c3RvcnlfcGhvdG8=",
            musicTitle = "Himalayan Sunrise",
            musicArtist = "Mountain Lo-Fi",
          )
          .getOrThrow()
      }

    val tripId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        aliceRepo
          .createTrip(
            name = "Zanskar Expedition",
            destination = "Padum",
            startDate = "2026-12-26",
            endDate = "2026-12-31",
            tripType = "adventure",
            currency = "INR",
            coverKey = "mountains",
            selectedMemberUids = emptyList(),
            shareLiveLocation = true,
            adminOnlyChat = false,
            estimatedBudget = 40000.0,
          )
          .getOrThrow()
      }

    val aliceTrip = withTimeout(FLOW_TIMEOUT_MS) { aliceRepo.observeTrip(tripId, aliceUid).first { it != null }!! }
    val inviteCode = aliceTrip.inviteCode
    assertTrue(inviteCode.startsWith("TRM"))

    // Switch to Bob: view & like Alice's story, join trip via inviteCode, post & delete own message
    val bobUid = signInTestUser("bob_inv_${UUID.randomUUID()}@traom.app")
    val bobRepo = TraomRepository(firestore, auth)
    val bobStory = withTimeout(FLOW_TIMEOUT_MS) { bobRepo.observeTravelStories(bobUid).first { it.any { s -> s.id == storyId } } }.first { it.id == storyId }
    assertEquals("Himalayan Sunrise", bobStory.musicTitle)
    assertEquals("Mountain Lo-Fi", bobStory.musicArtist)
    withTimeout(DEFAULT_TIMEOUT_MS) {
      bobRepo.markStoryViewed(bobStory, "Bob Rider").getOrThrow()
      bobRepo.toggleStoryLike(bobStory, "Bob Rider").getOrThrow()
      val joinedTripId = bobRepo.joinTripByInviteCode(inviteCode).getOrThrow()
      assertEquals(tripId, joinedTripId)
    }

    val bobTrip = withTimeout(FLOW_TIMEOUT_MS) { bobRepo.observeTrip(tripId, bobUid).first { it != null }!! }
    assertTrue(bobUid in bobTrip.memberUids)

    val msgId = withTimeout(DEFAULT_TIMEOUT_MS) { bobRepo.sendTripMessage(bobTrip, "Bob Rider", "Delete me soon").getOrThrow() }
    withTimeout(DEFAULT_TIMEOUT_MS) { bobRepo.deleteTripMessage(tripId, msgId).getOrThrow() }
    val msgsAfterDelete = withTimeout(FLOW_TIMEOUT_MS) { bobRepo.observeTripMessages(tripId, bobUid).first() }
    assertTrue(msgsAfterDelete.none { it.id == msgId })

    val postId = withTimeout(DEFAULT_TIMEOUT_MS) { bobRepo.publishCommunityPost("Bob Rider", "Leh", "Temp tip").getOrThrow() }
    withTimeout(DEFAULT_TIMEOUT_MS) { bobRepo.deleteCommunityPost(postId).getOrThrow() }

    signInTestUser("alice_inv2_${UUID.randomUUID()}@traom.app")
    val updatedStory = withTimeout(FLOW_TIMEOUT_MS) { bobRepo.observeTravelStories(aliceUid).first { it.any { s -> s.id == storyId && bobUid in s.viewedByUids && bobUid in s.likedByUids } } }
    assertTrue(updatedStory.any { bobUid in it.viewedByUids && bobUid in it.likedByUids })
  }

  @Test
  fun safetyInvites_readReceipts_andHaridwarProfilePhoto_workEndToEnd() = runBlocking {
    val aliceEmail = "alice_safe_${UUID.randomUUID()}@traom.app"
    val bobEmail = "bob_safe_${UUID.randomUUID()}@traom.app"

    val aliceUid = signInTestUser(aliceEmail)
    val aliceRepo = TraomRepository(firestore, auth)
    withTimeout(DEFAULT_TIMEOUT_MS) {
      aliceRepo.ensureUserProfile(aliceUid, "Alice Organizer", aliceEmail)
      aliceRepo
        .setFeaturedDestinationPhoto(aliceUid, "Haridwar Ganga Aarti", "https://example.org/haridwar.jpg")
        .getOrThrow()
    }
    val aliceProfile = withTimeout(FLOW_TIMEOUT_MS) {
      aliceRepo.observeUserProfile(aliceUid).first { it?.featuredDestination == "Haridwar Ganga Aarti" }!!
    }
    assertEquals("https://example.org/haridwar.jpg", aliceProfile.featuredPhotoUrl)

    val bobUid = signInTestUser(bobEmail)
    val bobRepo = TraomRepository(firestore, auth)
    withTimeout(DEFAULT_TIMEOUT_MS) {
      bobRepo.ensureUserProfile(bobUid, "Bob Invited", bobEmail)
    }

    // Alice creates trip with Bob selected -> Bob MUST NOT be in memberUids yet!
    signInTestUser(aliceEmail)
    val tripId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        aliceRepo
          .createTrip(
            name = "Haridwar Yatra",
            destination = "Haridwar, Uttarakhand",
            startDate = "May 10",
            endDate = "May 12",
            tripType = "city",
            currency = "INR",
            coverKey = "hero",
            selectedMemberUids = listOf(bobUid),
            shareLiveLocation = true,
            adminOnlyChat = false,
            estimatedBudget = 11000.0,
            creatorName = "Alice Organizer",
            recipientNames = mapOf(bobUid to "Bob Invited"),
          )
          .getOrThrow()
      }
    val aliceTrip = withTimeout(FLOW_TIMEOUT_MS) { aliceRepo.observeTrip(tripId, aliceUid).first { it != null }!! }
    assertTrue(bobUid !in aliceTrip.memberUids)
    val sentInvites = withTimeout(FLOW_TIMEOUT_MS) { aliceRepo.observeTripSentInvites(tripId, aliceUid).first { it.isNotEmpty() } }
    assertTrue(sentInvites.any { it.recipientUid == bobUid && it.status == "pending" })

    val communityPostId = withTimeout(DEFAULT_TIMEOUT_MS) {
      aliceRepo.publishCommunityPost("Alice Organizer", "Haridwar", "Attend evening Ganga Aarti at Har Ki Pauri!").getOrThrow()
    }

    // Bob logs in, sees Pending Invitation, accepts it -> joins trip
    signInTestUser(bobEmail)
    val pendingForBob = withTimeout(FLOW_TIMEOUT_MS) {
      bobRepo.observePendingTripInvites(bobUid).first { list -> list.any { it.tripId == tripId } }
    }.first { it.tripId == tripId }

    withTimeout(DEFAULT_TIMEOUT_MS) {
      bobRepo.acceptTripInvitation(pendingForBob).getOrThrow()
    }
    val bobTrip = withTimeout(FLOW_TIMEOUT_MS) { bobRepo.observeTrip(tripId, bobUid).first { it != null && bobUid in it.memberUids }!! }
    assertTrue(bobUid in bobTrip.memberUids)

    // Alice sends a group message to the active crew (Alice + Bob)
    signInTestUser(aliceEmail)
    val aliceTripWithBob = withTimeout(FLOW_TIMEOUT_MS) {
      aliceRepo.observeTrip(tripId, aliceUid).first { it != null && bobUid in it.memberUids }!!
    }
    val tripMsgId = withTimeout(DEFAULT_TIMEOUT_MS) {
      aliceRepo.sendTripMessage(aliceTripWithBob, "Alice Organizer", "Welcome to Haridwar Yatra!").getOrThrow()
    }

    // Bob opens group chat & marks Alice's message as Seen
    signInTestUser(bobEmail)
    val tripMsgs = withTimeout(FLOW_TIMEOUT_MS) {
      bobRepo.observeTripMessages(tripId, bobUid).first { list -> list.any { it.id == tripMsgId } }
    }
    withTimeout(DEFAULT_TIMEOUT_MS) {
      bobRepo.markTripMessagesSeen(tripId, tripMsgs, "Bob Invited").getOrThrow()
    }
    val seenTripMsgs = withTimeout(FLOW_TIMEOUT_MS) {
      bobRepo.observeTripMessages(tripId, bobUid).first { list -> list.any { it.id == tripMsgId && bobUid in it.seenByUids } }
    }
    assertTrue(seenTripMsgs.any { it.id == tripMsgId && bobUid in it.seenByUids })

    val posts = withTimeout(FLOW_TIMEOUT_MS) {
      bobRepo.observeCommunityPosts(bobUid).first { list -> list.any { it.id == communityPostId } }
    }
    withTimeout(DEFAULT_TIMEOUT_MS) {
      bobRepo.markCommunityPostsSeen(posts, "Bob Invited").getOrThrow()
    }
    val updatedPost = withTimeout(FLOW_TIMEOUT_MS) {
      bobRepo.observeCommunityPosts(bobUid).first { list -> list.any { it.id == communityPostId && bobUid in it.seenByUids } }
    }.first { it.id == communityPostId }
    assertTrue(bobUid in updatedPost.seenByUids)

    // Save destination itinerary to Bob's profile, verify it persists, then remove it
    withTimeout(DEFAULT_TIMEOUT_MS) {
      bobRepo
        .saveDestinationItinerary(
          placeId = "haridwar",
          placeName = "Haridwar",
          region = "Uttarakhand, India",
          bestSeason = "Oct–Apr",
          budgetHint = "₹4k/day",
          highlight = "Sacred Ganga Aarti at Har Ki Pauri",
          coverKey = "mountains",
          photoUrl = "https://example.org/haridwar.jpg",
          itinerarySteps = listOf(
            "Day 1 Morning: Har Ki Pauri & Bara Bazaar.",
            "Day 1 Evening: Sacred Ganga Aarti.",
          ),
        )
        .getOrThrow()
    }
    val savedList = withTimeout(FLOW_TIMEOUT_MS) {
      bobRepo.observeSavedItineraries(bobUid).first { list -> list.any { it.id == "haridwar" } }
    }
    assertEquals(2, savedList.first { it.id == "haridwar" }.itinerarySteps.size)

    withTimeout(DEFAULT_TIMEOUT_MS) {
      bobRepo.removeSavedItinerary("haridwar").getOrThrow()
    }
    val afterRemove = withTimeout(FLOW_TIMEOUT_MS) {
      bobRepo.observeSavedItineraries(bobUid).first { list -> list.none { it.id == "haridwar" } }
    }
    assertTrue(afterRemove.none { it.id == "haridwar" })
  }

  @Test
  fun travelerPresence_togglesActiveAndInactive_realTime() = runBlocking {
    val aliceEmail = "alice_pres_${UUID.randomUUID()}@traom.app"
    val bobEmail = "bob_pres_${UUID.randomUUID()}@traom.app"

    val aliceUid = signInTestUser(aliceEmail)
    val aliceRepo = TraomRepository(firestore, auth)
    withTimeout(DEFAULT_TIMEOUT_MS) {
      aliceRepo.ensureUserProfile(aliceUid, "Alice Active", aliceEmail)
      aliceRepo.updateTravelerPresence(aliceUid, true).getOrThrow()
    }

    val bobUid = signInTestUser(bobEmail)
    val bobRepo = TraomRepository(firestore, auth)
    withTimeout(DEFAULT_TIMEOUT_MS) {
      bobRepo.ensureUserProfile(bobUid, "Bob Viewer", bobEmail)
    }

    val seenActive = withTimeout(FLOW_TIMEOUT_MS) {
      bobRepo.observeDiscoverableTravelers(bobUid).first { list ->
        list.any { it.uid == aliceUid && it.isOnline }
      }
    }
    assertTrue(seenActive.first { it.uid == aliceUid }.isOnline)

    signInTestUser(aliceEmail)
    withTimeout(DEFAULT_TIMEOUT_MS) {
      aliceRepo.updateTravelerPresence(aliceUid, false).getOrThrow()
    }

    signInTestUser(bobEmail)
    val seenInactive = withTimeout(FLOW_TIMEOUT_MS) {
      bobRepo.observeDiscoverableTravelers(bobUid).first { list ->
        list.any { it.uid == aliceUid && !it.isOnline }
      }
    }
    assertTrue(!seenInactive.first { it.uid == aliceUid }.isOnline)
  }

  @Test
  fun tripCompleted_stopsLiveLocation_chatEditAndReply_videoStory_andUnlimitedReinvite() = runBlocking {
    val aliceEmail = "alice_v4_${UUID.randomUUID()}@traom.app"
    val bobEmail = "bob_v4_${UUID.randomUUID()}@traom.app"

    val aliceUid = signInTestUser(aliceEmail)
    val aliceRepo = TraomRepository(firestore, auth)
    withTimeout(DEFAULT_TIMEOUT_MS) {
      aliceRepo.ensureUserProfile(aliceUid, "Alice Admin", aliceEmail)
    }

    val bobUid = signInTestUser(bobEmail)
    val bobRepo = TraomRepository(firestore, auth)
    withTimeout(DEFAULT_TIMEOUT_MS) {
      bobRepo.ensureUserProfile(bobUid, "Bob Friend", bobEmail)
    }

    // 1. Create trip & invite Bob -> Bob declines -> Alice re-invites unlimited times -> Bob accepts
    signInTestUser(aliceEmail)
    val tripId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        aliceRepo
          .createTrip(
            name = "Kerala Backwaters",
            destination = "Alleppey",
            startDate = "2026-12-15",
            endDate = "2026-12-18",
            tripType = "coast",
            currency = "INR",
            coverKey = "coast",
            selectedMemberUids = listOf(bobUid),
            shareLiveLocation = true,
            adminOnlyChat = false,
            estimatedBudget = 22000.0,
            creatorName = "Alice Admin",
            recipientNames = mapOf(bobUid to "Bob Friend"),
          )
          .getOrThrow()
      }

    signInTestUser(bobEmail)
    val firstInvite =
      withTimeout(FLOW_TIMEOUT_MS) {
        bobRepo.observePendingTripInvites(bobUid).first { list -> list.any { it.tripId == tripId } }
      }.first { it.tripId == tripId }
    withTimeout(DEFAULT_TIMEOUT_MS) { bobRepo.declineTripInvitation(firstInvite).getOrThrow() }

    // Re-invite after decline
    signInTestUser(aliceEmail)
    val tripBeforeAccept =
      withTimeout(FLOW_TIMEOUT_MS) { aliceRepo.observeTrip(tripId, aliceUid).first { it != null }!! }
    withTimeout(DEFAULT_TIMEOUT_MS) {
      aliceRepo.inviteMemberToTrip(tripBeforeAccept, bobUid, "Alice Admin", "Bob Friend").getOrThrow()
    }

    signInTestUser(bobEmail)
    val secondInvite =
      withTimeout(FLOW_TIMEOUT_MS) {
        bobRepo.observePendingTripInvites(bobUid).first { list -> list.any { it.tripId == tripId } }
      }.first { it.tripId == tripId }
    withTimeout(DEFAULT_TIMEOUT_MS) { bobRepo.acceptTripInvitation(secondInvite).getOrThrow() }

    // 2. Group chat & Community post edit + reply
    val tripWithBob =
      withTimeout(FLOW_TIMEOUT_MS) {
        bobRepo.observeTrip(tripId, bobUid).first { it != null && bobUid in it.memberUids }!!
      }
    val origMsgId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        bobRepo.sendTripMessage(tripWithBob, "Bob Friend", "Initial boarding time 9 AM").getOrThrow()
      }
    withTimeout(DEFAULT_TIMEOUT_MS) {
      bobRepo.editTripMessage(tripId, origMsgId, "Updated boarding time 10 AM").getOrThrow()
    }

    signInTestUser(aliceEmail)
    val aliceTrip =
      withTimeout(FLOW_TIMEOUT_MS) {
        aliceRepo.observeTrip(tripId, aliceUid).first { it != null && bobUid in it.memberUids }!!
      }
    val replyMsgId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        aliceRepo
          .sendTripMessage(
            trip = aliceTrip,
            senderName = "Alice Admin",
            content = "Got it, see you at 10!",
            replyToId = origMsgId,
            replyToSenderName = "Bob Friend",
            replyToContent = "Updated boarding time 10 AM",
          )
          .getOrThrow()
      }
    val msgs =
      withTimeout(FLOW_TIMEOUT_MS) {
        aliceRepo.observeTripMessages(tripId, aliceUid).first { list ->
          list.any { it.id == origMsgId && it.edited } && list.any { it.id == replyMsgId }
        }
      }
    val editedMsg = msgs.first { it.id == origMsgId }
    val replyMsg = msgs.first { it.id == replyMsgId }
    assertTrue(editedMsg.edited)
    assertEquals("Updated boarding time 10 AM", editedMsg.content)
    assertEquals(origMsgId, replyMsg.replyToId)
    assertEquals("Bob Friend", replyMsg.replyToSenderName)

    val postId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        aliceRepo.publishCommunityPost("Alice Admin", "Alleppey", "Houseboat check-in at noon").getOrThrow()
      }
    withTimeout(DEFAULT_TIMEOUT_MS) {
      aliceRepo.editCommunityPost(postId, "Alleppey", "Houseboat check-in at 12:30 PM").getOrThrow()
    }
    val replyPostId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        aliceRepo
          .publishCommunityPost(
            authorName = "Alice Admin",
            destinationTag = "Alleppey",
            content = "Bring mosquito repellent for dusk.",
            replyToId = postId,
            replyToAuthorName = "Alice Admin",
            replyToContent = "Houseboat check-in at 12:30 PM",
          )
          .getOrThrow()
      }
    val posts =
      withTimeout(FLOW_TIMEOUT_MS) {
        aliceRepo.observeCommunityPosts(aliceUid).first { list ->
          list.any { it.id == postId && it.edited } && list.any { it.id == replyPostId }
        }
      }
    assertTrue(posts.first { it.id == postId }.edited)
    assertEquals(postId, posts.first { it.id == replyPostId }.replyToId)

    // 3. Video story with music style & mute flag
    val storyId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        aliceRepo
          .publishTravelStory(
            authorName = "Alice Admin",
            location = "Alleppey",
            caption = "Backwaters sunset reel",
            moodTag = "Scenic",
            coverKey = "coast",
            photoBase64 = "dGh1bWI=",
            musicTitle = "Coastal Breeze",
            musicArtist = "Goa Acoustic",
            mediaType = "video",
            videoBase64 = "AAAAIGZ0eXBtcDQy",
            localVideoUri = "content://media/external/video/media/99",
            musicUri = "",
            musicStyle = "card",
            musicStartMs = 12_000L,
            muteOriginalAudio = true,
          )
          .getOrThrow()
      }
    val savedStory =
      withTimeout(FLOW_TIMEOUT_MS) {
        aliceRepo.observeTravelStories(aliceUid).first { list -> list.any { it.id == storyId } }
      }.first { it.id == storyId }
    assertEquals("video", savedStory.mediaType)
    assertEquals("card", savedStory.musicStyle)
    assertEquals(12_000L, savedStory.musicStartMs)
    assertTrue(savedStory.muteOriginalAudio)

    // 4. Bob shares live location -> Alice completes trip -> Bob's pin automatically becomes isSharing=false & trip.shareLiveLocation=false
    signInTestUser(bobEmail)
    withTimeout(DEFAULT_TIMEOUT_MS) {
      bobRepo.publishLiveLocation(tripWithBob, "Bob Friend", 9.4981, 76.3388, 10.0, true).getOrThrow()
    }

    signInTestUser(aliceEmail)
    withTimeout(DEFAULT_TIMEOUT_MS) {
      aliceRepo.markTripCompleted(tripId).getOrThrow()
    }

    val completedTrip =
      withTimeout(FLOW_TIMEOUT_MS) {
        aliceRepo.observeTrip(tripId, aliceUid).first { it != null && it.status == "completed" }!!
      }
    assertEquals("completed", completedTrip.status)
    assertTrue(!completedTrip.shareLiveLocation)

    val locationsAfterComplete =
      withTimeout(FLOW_TIMEOUT_MS) {
        aliceRepo.observeTripLocations(tripId, aliceUid).first { list ->
          list.any { it.uid == bobUid && !it.isSharing }
        }
      }
    assertTrue(locationsAfterComplete.all { !it.isSharing })
  }

  @Test
  fun communityChat_abuseRejection_andBanEnforcement() = runBlocking {
    val aliceEmail = "alice_mod_${UUID.randomUUID()}@traom.app"
    val aliceUid = signInTestUser(aliceEmail)
    val repo = TraomRepository(firestore, auth)

    withTimeout(DEFAULT_TIMEOUT_MS) {
      repo.ensureUserProfile(aliceUid, "Alice Traveler", aliceEmail)
    }

    // Defense-in-depth: abusive content cannot be published or edited via repository
    val abusiveCreate =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        repo.publishCommunityPost("Alice Traveler", "Goa", "you are a fucker")
      }
    assertTrue("Abusive community post must be rejected", abusiveCreate.isFailure)

    val cleanPostId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        repo.publishCommunityPost("Alice Traveler", "Goa", "Sunset at Vagator cliff").getOrThrow()
      }

    // Apply 2-minute community ban
    val banUntil = System.currentTimeMillis() + 120_000L
    withTimeout(DEFAULT_TIMEOUT_MS) {
      repo.setCommunityChatBan(aliceUid, banUntil).getOrThrow()
    }

    val profileAfterBan =
      withTimeout(FLOW_TIMEOUT_MS) {
        repo.observeUserProfile(aliceUid).first { (it?.communityBanUntilMillis ?: 0L) >= banUntil }!!
      }
    assertEquals(banUntil, profileAfterBan.communityBanUntilMillis)

    // While banned, Firestore rules deny creating or editing community posts
    val blockedPost =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        repo.publishCommunityPost("Alice Traveler", "Goa", "Clean text while banned")
      }
    assertTrue("Post create while banned must fail with PERMISSION_DENIED", blockedPost.isFailure)

    val blockedEdit =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        repo.editCommunityPost(cleanPostId, "Goa", "Edited text while banned")
      }
    assertTrue("Post edit while banned must fail with PERMISSION_DENIED", blockedEdit.isFailure)

    // Deleting offending post immediately still succeeds
    withTimeout(DEFAULT_TIMEOUT_MS) {
      repo.deleteCommunityPost(cleanPostId).getOrThrow()
    }
  }

  @Test
  fun groupChat_adminPromotion_batchDelete_andCommunityOrder_realTime() = runBlocking {
    val aliceEmail = "alice_adm_${UUID.randomUUID()}@traom.app"
    val bobEmail = "bob_adm_${UUID.randomUUID()}@traom.app"

    val bobUid = signInTestUser(bobEmail)
    val bobRepo = TraomRepository(firestore, auth)
    withTimeout(DEFAULT_TIMEOUT_MS) {
      bobRepo.ensureUserProfile(bobUid, "Bob CoAdmin", bobEmail)
    }

    val aliceUid = signInTestUser(aliceEmail)
    val aliceRepo = TraomRepository(firestore, auth)
    withTimeout(DEFAULT_TIMEOUT_MS) {
      aliceRepo.ensureUserProfile(aliceUid, "Alice Creator", aliceEmail)
    }

    // 1. Ascending chronological order in Community Chat (oldest first, newest last)
    val olderPostId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        aliceRepo.publishCommunityPost("Alice Creator", "Goa", "Older message at top").getOrThrow()
      }
    kotlinx.coroutines.delay(50)
    val newerPostId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        aliceRepo.publishCommunityPost("Alice Creator", "Goa", "Newer message at bottom").getOrThrow()
      }
    val orderedPosts =
      withTimeout(FLOW_TIMEOUT_MS) {
        aliceRepo.observeCommunityPosts(aliceUid).first { list ->
          list.any { it.id == olderPostId } && list.any { it.id == newerPostId }
        }
      }
    val olderIdx = orderedPosts.indexOfFirst { it.id == olderPostId }
    val newerIdx = orderedPosts.indexOfFirst { it.id == newerPostId }
    assertTrue("Newer community post must appear downward (after older post)", newerIdx > olderIdx)

    // 1b. Batch delete multiple selected community posts in one WriteBatch
    val deletedCommunityCount =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        aliceRepo.deleteCommunityPostsBatch(listOf(olderPostId, newerPostId)).getOrThrow()
      }
    assertEquals(2, deletedCommunityCount)
    val afterCommunityBatchDelete =
      withTimeout(FLOW_TIMEOUT_MS) {
        aliceRepo.observeCommunityPosts(aliceUid).first { list ->
          list.none { it.id == olderPostId || it.id == newerPostId }
        }
      }
    assertTrue(afterCommunityBatchDelete.none { it.id == olderPostId || it.id == newerPostId })

    // 2. Trip creation + invite Bob -> Bob accepts -> promote Bob to admin + batch delete messages
    val tripId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        aliceRepo
          .createTrip(
            name = "Spiti Squad",
            destination = "Kaza",
            startDate = "2026-08-01",
            endDate = "2026-08-08",
            tripType = "adventure",
            currency = "INR",
            coverKey = "mountains",
            selectedMemberUids = listOf(bobUid),
            shareLiveLocation = true,
            adminOnlyChat = false,
            estimatedBudget = 32000.0,
            creatorName = "Alice Creator",
            recipientNames = mapOf(bobUid to "Bob CoAdmin"),
          )
          .getOrThrow()
      }

    signInTestUser(bobEmail)
    val bobInvite =
      withTimeout(FLOW_TIMEOUT_MS) {
        bobRepo.observePendingTripInvites(bobUid).first { list -> list.any { it.tripId == tripId } }
      }.first { it.tripId == tripId }
    withTimeout(DEFAULT_TIMEOUT_MS) { bobRepo.acceptTripInvitation(bobInvite).getOrThrow() }

    signInTestUser(aliceEmail)
    val createdTrip =
      withTimeout(FLOW_TIMEOUT_MS) {
        aliceRepo.observeTrip(tripId, aliceUid).first { it != null && bobUid in it.memberUids }!!
      }
    assertTrue(createdTrip.isAdmin(aliceUid))
    assertTrue(!createdTrip.isAdmin(bobUid))

    // Promote Bob to co-admin
    withTimeout(DEFAULT_TIMEOUT_MS) {
      aliceRepo.setMemberAdminRole(createdTrip, bobUid, makeAdmin = true).getOrThrow()
    }
    val promotedTrip =
      withTimeout(FLOW_TIMEOUT_MS) {
        aliceRepo.observeTrip(tripId, aliceUid).first { it != null && it.isAdmin(bobUid) }!!
      }
    assertTrue(promotedTrip.isAdmin(bobUid))

    // Lock chat to adminOnlyChat and send two messages as Bob
    withTimeout(DEFAULT_TIMEOUT_MS) {
      aliceRepo.updateTripSettings(tripId, shareLiveLocation = true, adminOnlyChat = true).getOrThrow()
    }
    val lockedTrip =
      withTimeout(FLOW_TIMEOUT_MS) {
        aliceRepo.observeTrip(tripId, aliceUid).first { it != null && it.adminOnlyChat }!!
      }

    signInTestUser(bobEmail)
    val msg1Id =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        bobRepo.sendTripMessage(lockedTrip, "Bob CoAdmin", "First batch message").getOrThrow()
      }
    val msg2Id =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        bobRepo.sendTripMessage(lockedTrip, "Bob CoAdmin", "Second batch message").getOrThrow()
      }

    // Batch delete both selected messages in one WriteBatch
    withTimeout(DEFAULT_TIMEOUT_MS) {
      bobRepo.deleteTripMessagesBatch(tripId, listOf(msg1Id, msg2Id)).getOrThrow()
    }
    val afterDelete =
      withTimeout(FLOW_TIMEOUT_MS) {
        bobRepo.observeTripMessages(tripId, bobUid).first { list ->
          list.none { it.id == msg1Id || it.id == msg2Id }
        }
      }
    assertTrue(afterDelete.none { it.id == msg1Id || it.id == msg2Id })
  }

  private companion object {
    const val DEFAULT_TIMEOUT_MS = 5000L
    const val FLOW_TIMEOUT_MS = 4000L
  }
}
