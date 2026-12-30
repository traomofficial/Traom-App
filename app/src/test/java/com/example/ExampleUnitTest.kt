package com.example

import com.example.data.model.COMMUNITY_POST_TTL_MILLIS
import com.example.data.model.CommunityPost
import com.example.data.model.TravelerBadge
import com.example.data.model.Trip
import com.example.data.model.TripSchedulePhase
import com.example.data.model.computeDeparturePlan
import com.example.data.model.daysUntilStart
import com.example.data.model.effectiveAdminUids
import com.example.data.model.effectiveExpiresAtMillis
import com.example.data.model.isActivelyLive
import com.example.data.model.isAdmin
import com.example.data.model.isCurrentlyActive
import com.example.data.model.isExpired
import com.example.data.model.presenceLabel
import com.example.data.model.remainingTtlLabel
import com.example.data.model.schedulePhase
import com.example.data.model.upcomingBadgeLabel
import com.example.data.model.TripExpense
import com.example.ui.components.StoryLyricsApi
import com.example.ui.components.cleanArchiveTrackTitle
import com.example.ui.components.computeEffectiveAudioSeekMs
import com.example.ui.components.encodeArchivePath
import com.example.ui.components.parseArchiveLengthSeconds
import com.example.ui.components.parseDurationLabelMs
import com.example.ui.screens.BusCoachType
import com.example.ui.screens.DestinationBudgetGuide
import com.example.ui.screens.DestinationPhotoCache
import com.example.ui.screens.EXPLORE_DESTINATIONS
import com.example.ui.screens.IrctcTrainClass
import com.example.ui.screens.OnlineDestinationPriceCache
import com.example.ui.screens.StayFoodOptionCost
import com.example.ui.screens.StationType
import com.example.ui.screens.TransitStationDirectory
import com.example.ui.screens.TransportPreference
import com.example.ui.screens.TravelModeCost
import com.example.ui.screens.TravelRoutePricingEngine
import com.example.ui.screens.TravelStyleTier
import com.example.ui.screens.computeCrewPaymentStats
import com.example.ui.screens.computeSmartBudgetEstimate
import com.example.ui.screens.inferVibeForDestination
import com.example.ui.screens.isTripCompletedStatus
import com.example.ui.screens.validateAutoEstimateInputs
import com.example.ui.screens.withRouteFares
import com.example.util.computePagedMessageWindow
import com.example.util.takeLazyBatch
import com.google.firebase.Timestamp
import java.util.Date
import org.junit.Assert.*
import org.junit.Test

/**
 * Local JVM unit tests for TRAOM core helpers.
 */
class ExampleUnitTest {
  @Test
  fun parseDurationLabelMs_parsesMinutesAndSeconds() {
    assertEquals(154_000L, parseDurationLabelMs("2:34"))
    assertEquals(268_000L, parseDurationLabelMs("4:28"))
    assertEquals(180_000L, parseDurationLabelMs("invalid"))
  }

  @Test
  fun storyLyricsApi_parseSyncedLrc_parsesTimestampsAndLines() {
    val rawLrc =
      """
      [00:12.50] Behja mere kol aa ke
      [01:18.20] Mainu dil di gal suna
      """.trimIndent()
    val parsed = StoryLyricsApi.parseSyncedLrc(rawLrc)
    assertEquals(2, parsed.size)
    assertEquals(12_500L, parsed[0].startMs)
    assertEquals("Behja mere kol aa ke", parsed[0].text)
    assertEquals(78_200L, parsed[1].startMs)
    assertFalse(parsed[0].isEstimatedTimestamp)
  }

  @Test
  fun storyLyricsApi_buildPlainLyricsResult_distributesAcrossDuration() {
    val plain = "Line one\nLine two\nLine three"
    val res = StoryLyricsApi.buildPlainLyricsResult(plain, 150_000L)
    assertEquals(3, res.lines.size)
    assertFalse(res.hasExactTimestamps)
    assertTrue(res.lines[1].startMs > res.lines[0].startMs)
    assertTrue(res.lines[2].startMs > res.lines[1].startMs)
  }

  @Test
  fun computeEffectiveAudioSeekMs_seeksExactAndNeverWrapsToZero() {
    // Inside full 2:34 audio stream, exact position is preserved
    assertEquals(92_000L, computeEffectiveAudioSeekMs(92_000L, 154_000L))
    // On a 30s stream, selecting 15s plays at 15s (never modulo-wraps to 0)
    assertEquals(15_000L, computeEffectiveAudioSeekMs(15_000L, 30_000L))
    // Beyond stream end clamps safely to audioTotalMs - 2_000L instead of bouncing to 0:00
    assertEquals(28_000L, computeEffectiveAudioSeekMs(30_000L, 30_000L))
    assertEquals(28_000L, computeEffectiveAudioSeekMs(84_000L, 30_000L))
  }

  @Test
  fun archiveOrgFullAudioHelpers_parseDurationEncodePathAndCleanTitle() {
    assertEquals(215L, parseArchiveLengthSeconds("214.6"))
    assertEquals(214L, parseArchiveLengthSeconds("03:34"))
    assertEquals(3665L, parseArchiveLengthSeconds("1:01:05"))
    assertEquals(0L, parseArchiveLengthSeconds(""))

    assertEquals("Album/01%20-%20Tum%20Hi%20Ho.mp3", encodeArchivePath("/Album/01 - Tum Hi Ho.mp3"))
    assertEquals("Kesariya", cleanArchiveTrackTitle("Kesariya", "01_kesariya.mp3", "Brahmastra"))
    assertEquals("Tum Hi Ho", cleanArchiveTrackTitle("", "Folder/02 - Tum_Hi_Ho.mp3", "Aashiqui 2"))
    assertEquals("Aashiqui 2", cleanArchiveTrackTitle("01", "01.mp3", "Aashiqui 2"))
  }

  @Test
  fun tripAdminHelpers_includeCreatorAndPromotedAdmins() {
    val trip =
      Trip(
        id = "t1",
        createdBy = "creator_uid",
        memberUids = listOf("creator_uid", "bob_uid", "carol_uid"),
        adminUids = listOf("bob_uid"),
      )
    assertTrue(trip.isAdmin("creator_uid"))
    assertTrue(trip.isAdmin("bob_uid"))
    assertFalse(trip.isAdmin("carol_uid"))
    assertEquals(listOf("creator_uid", "bob_uid"), trip.effectiveAdminUids())
  }

  @Test
  fun presenceLabel_usesOfflineWhenUserNotActive() {
    val offlineBadge = TravelerBadge(uid = "u1", name = "Bob", isOnline = false)
    assertEquals("Offline", offlineBadge.presenceLabel())
    val nullBadge: TravelerBadge? = null
    assertEquals("Offline", nullBadge.presenceLabel())
  }

  @Test
  fun computePagedMessageWindow_handlesEmptySmallAndPagedLists() {
    val emptyWindow = computePagedMessageWindow(emptyList<String>(), 30)
    assertTrue(emptyWindow.visibleItems.isEmpty())
    assertEquals(0, emptyWindow.hiddenOlderCount)
    assertFalse(emptyWindow.hasOlder)

    val small = listOf("m1", "m2", "m3")
    val smallWindow = computePagedMessageWindow(small, 30)
    assertEquals(small, smallWindow.visibleItems)
    assertEquals(0, smallWindow.hiddenOlderCount)
    assertFalse(smallWindow.hasOlder)

    val full = (1..100).map { "msg_$it" }
    val paged = computePagedMessageWindow(full, 30)
    assertEquals(30, paged.visibleItems.size)
    assertEquals("msg_71", paged.visibleItems.first())
    assertEquals("msg_100", paged.visibleItems.last())
    assertEquals(70, paged.hiddenOlderCount)
    assertTrue(paged.hasOlder)
  }

  @Test
  fun takeLazyBatch_slicesAndClampsGracefully() {
    val items = (1..25).toList()
    assertTrue(takeLazyBatch(items, 0).isEmpty())
    assertEquals((1..12).toList(), takeLazyBatch(items, 12))
    assertEquals(items, takeLazyBatch(items, 50))
  }

  @Test
  fun communityPostTtl_expiresAfter24HoursAndFormatsCountdown() {
    val baseNow = 1_700_000_000_000L
    val fresh =
      CommunityPost(
        id = "p1",
        createdAt = Timestamp(Date(baseNow)),
        expiresAt = Timestamp(Date(baseNow + COMMUNITY_POST_TTL_MILLIS)),
      )
    assertFalse(fresh.isExpired(baseNow + 1_000L))
    assertEquals("24h", fresh.remainingTtlLabel(baseNow))
    assertEquals("12h", fresh.remainingTtlLabel(baseNow + 12L * 3_600_000L))
    assertEquals("45m", fresh.remainingTtlLabel(baseNow + COMMUNITY_POST_TTL_MILLIS - 45L * 60_000L))
    assertEquals("<1m", fresh.remainingTtlLabel(baseNow + COMMUNITY_POST_TTL_MILLIS - 20_000L))
    assertTrue(fresh.isExpired(baseNow + COMMUNITY_POST_TTL_MILLIS))
    assertEquals("Expired", fresh.remainingTtlLabel(baseNow + COMMUNITY_POST_TTL_MILLIS + 1_000L))

    // Legacy post without explicit expiresAt still auto-expires 24h after createdAt
    val legacy = CommunityPost(id = "p2", createdAt = Timestamp(Date(baseNow)))
    assertEquals(baseNow + COMMUNITY_POST_TTL_MILLIS, legacy.effectiveExpiresAtMillis())
    assertFalse(legacy.isExpired(baseNow + COMMUNITY_POST_TTL_MILLIS - 1L))
    assertTrue(legacy.isExpired(baseNow + COMMUNITY_POST_TTL_MILLIS))
  }

  @Test
  fun validateAutoEstimateInputs_requiresNameDestinationAndDates() {
    val blankAll = validateAutoEstimateInputs("", "", false)
    assertFalse(blankAll.isValid)
    assertEquals(listOf("Group Name", "Destination", "Calendar Dates"), blankAll.missingFields)

    val missingDate = validateAutoEstimateInputs("Delhi Weekend", "Delhi", false)
    assertFalse(missingDate.isValid)
    assertEquals(listOf("Calendar Dates"), missingDate.missingFields)

    val ready = validateAutoEstimateInputs("Delhi Weekend", "Delhi", true)
    assertTrue(ready.isValid)
    assertNull(ready.errorMessage)
  }

  @Test
  fun destinationVibeAndPhotoTitle_matchCitiesCorrectly() {
    assertEquals("city", inferVibeForDestination("Delhi", ""))
    assertEquals("mountains", inferVibeForDestination("Ladhak", ""))
    assertEquals("coast", inferVibeForDestination("Goa", ""))
    assertEquals("Humayun%27s_Tomb", DestinationPhotoCache.resolveDestinationPhotoTitle("Delhi"))
    assertEquals("Leh", DestinationPhotoCache.resolveDestinationPhotoTitle("Ladhak"))
    assertEquals("Manali,_Himachal_Pradesh", DestinationPhotoCache.resolveDestinationPhotoTitle("Manali"))
  }

  @Test
  fun ayodhyaMathuraSomnath_nearbyPlacesDoNotContainTajMahal() {
    listOf("ayodhya", "mathura", "somnath").forEach { id ->
      val dest = EXPLORE_DESTINATIONS.first { it.id == id }
      val nearby = dest.nearbyHighlights
      assertTrue("$id should have curated nearby places", nearby.size >= 3)
      assertFalse(
        "$id nearby places must not include Taj Mahal",
        nearby.any { it.name.contains("Taj", ignoreCase = true) || it.wikiTitle.contains("Taj_Mahal", ignoreCase = true) },
      )
    }
  }

  @Test
  fun customPlanTotal_scalesByDaysAndPeopleAndMatchesDefault3D1P() {
    val guide =
      DestinationBudgetGuide(
        travelOptions = listOf(TravelModeCost("Train", 1_500, "")),
        hotelOptions = listOf(StayFoodOptionCost("Hotel", 2_000, "/night")),
        foodOptions = listOf(StayFoodOptionCost("Meals", 600, "/day")),
        sightseeingInr = 900,
      )
    assertEquals(guide.planTotalInr(0, 0, 0), guide.computeCustomPlanTotal(days = 3, people = 1, 0, 0, 0))
    // 5 days, 2 people -> 1 room, 4 nights: 2*1500 + 2000*4 + 600*5*2 + round50(900*(5/3)*2)
    val fiveDaysTwoPeople = guide.computeCustomPlanTotal(days = 5, people = 2, 0, 0, 0)
    assertTrue(fiveDaysTwoPeople > guide.planTotalInr(0, 0, 0))
  }

  @Test
  fun walletCompletedTripLock_andCrewGraphStatsWorkAccurately() {
    assertFalse(isTripCompletedStatus("active"))
    assertTrue(isTripCompletedStatus("completed"))
    val trip = Trip(id = "t1", status = "completed")
    val expenses =
      listOf(
        TripExpense(id = "e1", paidByUid = "u1", paidByName = "Rohan", amount = 3000.0, category = "Stay"),
        TripExpense(id = "e2", paidByUid = "u2", paidByName = "Piyush", amount = 1000.0, category = "Other"),
      )
    val stats = computeCrewPaymentStats(trip, expenses)
    assertEquals(2, stats.size)
    assertEquals("Rohan", stats[0].name)
    assertEquals(0.75f, stats[0].fractionOfTotal, 0.01f)
    assertEquals("Piyush", stats[1].name)
    assertEquals(0.25f, stats[1].fractionOfTotal, 0.01f)
  }

  @Test
  fun storyMusicHideStyle_togglesAndSanitizesProperly() {
    assertEquals("hidden", com.example.ui.components.sanitizeStoryMusicStyle("hidden"))
    assertEquals("vinyl", com.example.ui.components.sanitizeStoryMusicStyle("unknown"))
    assertTrue(com.example.ui.components.isHiddenStoryMusicStyle("hidden"))
    assertFalse(com.example.ui.components.isHiddenStoryMusicStyle("vinyl"))

    // Hiding preserves audio playback capability while toggling back restores prior visual style
    val hidden = com.example.ui.components.toggleHiddenStoryMusicStyle("card", "card")
    assertEquals("hidden", hidden)
    val restored = com.example.ui.components.toggleHiddenStoryMusicStyle(hidden, "card")
    assertEquals("card", restored)
    // Invalid fallback defaults to vinyl
    assertEquals("vinyl", com.example.ui.components.toggleHiddenStoryMusicStyle("hidden", "invalid"))
  }

  @Test
  fun routeDistanceAndIrctcBusFares_scaleByOriginAndClass() {
    val barautToHaridwar =
      TravelRoutePricingEngine.computeRouteQuoteForNames(
        originQuery = "Baraut",
        destinationQuery = "Haridwar",
        irctcClass = IrctcTrainClass.THREE_A,
        busCoachType = BusCoachType.AC_SEATER,
      )
    val chennaiToHaridwar =
      TravelRoutePricingEngine.computeRouteQuoteForNames(
        originQuery = "Chennai",
        destinationQuery = "Haridwar",
        irctcClass = IrctcTrainClass.THREE_A,
        busCoachType = BusCoachType.AC_SEATER,
      )
    assertNotNull(barautToHaridwar)
    assertNotNull(chennaiToHaridwar)
    assertTrue(chennaiToHaridwar!!.railDistanceKm > barautToHaridwar!!.railDistanceKm * 5)
    assertTrue(chennaiToHaridwar.irctcTrainRoundTripInr > barautToHaridwar.irctcTrainRoundTripInr * 2)
    assertTrue(chennaiToHaridwar.busRoundTripInr > barautToHaridwar.busRoundTripInr * 4)

    // Haridwar has direct IRCTC railhead (HW) so no phantom hill-bus surcharge should be added
    assertEquals(0, barautToHaridwar.lastMileTransferOneWayInr)
    assertTrue(barautToHaridwar.railStationLabel.contains("HW"))

    val slFare = TravelRoutePricingEngine.computeIrctcTrainFare(800, IrctcTrainClass.SL, roundTrip = true)
    val threeEFare = TravelRoutePricingEngine.computeIrctcTrainFare(800, IrctcTrainClass.THREE_E, roundTrip = true)
    val threeAFare = TravelRoutePricingEngine.computeIrctcTrainFare(800, IrctcTrainClass.THREE_A, roundTrip = true)
    val twoAFare = TravelRoutePricingEngine.computeIrctcTrainFare(800, IrctcTrainClass.TWO_A, roundTrip = true)
    assertTrue(slFare < threeEFare && threeEFare < threeAFare && threeAFare < twoAFare)

    val ordBus = TravelRoutePricingEngine.computeBusFare(450, BusCoachType.ORDINARY, roundTrip = true)
    val acBus = TravelRoutePricingEngine.computeBusFare(450, BusCoachType.AC_SEATER, roundTrip = true)
    val volvoBus = TravelRoutePricingEngine.computeBusFare(450, BusCoachType.VOLVO_SLEEPER, roundTrip = true)
    assertTrue(ordBus < acBus && acBus < volvoBus)
  }

  @Test
  fun irctcTrainFares_matchRealIndianRailwaysCurvesAndRailheadHubs() {
    // 250 km direct train (like Delhi -> Haridwar) SL ~195-210 one-way, 3A ~540-585 one-way
    val delhiToHaridwarSl =
      TravelRoutePricingEngine.computeRouteQuoteForNames(
        originQuery = "Delhi",
        destinationQuery = "Haridwar",
        irctcClass = IrctcTrainClass.SL,
      )
    val delhiToHaridwar3A =
      TravelRoutePricingEngine.computeRouteQuoteForNames(
        originQuery = "Delhi",
        destinationQuery = "Haridwar",
        irctcClass = IrctcTrainClass.THREE_A,
      )
    assertNotNull(delhiToHaridwarSl)
    assertNotNull(delhiToHaridwar3A)
    assertEquals(0, delhiToHaridwarSl!!.lastMileTransferOneWayInr)
    assertTrue(
      "Expected Haridwar SL one-way in ₹170..₹230, got ${delhiToHaridwarSl.irctcTrainOneWayInr}",
      delhiToHaridwarSl.irctcTrainOneWayInr in 170..230,
    )
    assertTrue(
      "Expected Haridwar 3A one-way in ₹510..₹610, got ${delhiToHaridwar3A!!.irctcTrainOneWayInr}",
      delhiToHaridwar3A.irctcTrainOneWayInr in 510..610,
    )

    // Non-rail hill station Manali resolves to nearest IRCTC railhead CDG + last-mile bus
    val delhiToManali =
      TravelRoutePricingEngine.computeRouteQuoteForNames(
        originQuery = "Delhi",
        destinationQuery = "Manali",
        irctcClass = IrctcTrainClass.THREE_A,
      )
    assertNotNull(delhiToManali)
    assertTrue(delhiToManali!!.railStationLabel.contains("CDG"))
    assertTrue(delhiToManali.lastMileTransferOneWayInr > 0)
    assertEquals(
      delhiToManali.irctcRailOnlyOneWayInr + delhiToManali.lastMileTransferOneWayInr,
      delhiToManali.irctcTrainOneWayInr,
    )

    // Long haul Delhi -> Goa 3A one-way should sit near real ~₹1850-₹2250 range
    val delhiToGoa3A =
      TravelRoutePricingEngine.computeRouteQuoteForNames(
        originQuery = "Delhi",
        destinationQuery = "Goa",
        irctcClass = IrctcTrainClass.THREE_A,
      )
    assertNotNull(delhiToGoa3A)
    assertTrue(
      "Expected Delhi->Goa 3A one-way in ₹1800..₹2300, got ${delhiToGoa3A!!.irctcTrainOneWayInr}",
      delhiToGoa3A.irctcTrainOneWayInr in 1800..2300,
    )
  }

  @Test
  fun estimatorAndExploreGuide_updateAccurateTotalsFromOriginAndDestination() {
    val nearTrain =
      computeSmartBudgetEstimate(
        destination = "Haridwar",
        origin = "Baraut",
        days = 3,
        travelers = 2,
        style = TravelStyleTier.BUDGET,
        transportMode = TransportPreference.TRAIN,
        irctcClass = IrctcTrainClass.THREE_A,
      )
    val farTrain =
      computeSmartBudgetEstimate(
        destination = "Haridwar",
        origin = "Chennai",
        days = 3,
        travelers = 2,
        style = TravelStyleTier.BUDGET,
        transportMode = TransportPreference.TRAIN,
        irctcClass = IrctcTrainClass.THREE_A,
      )
    assertTrue(farTrain.transportTotal > nearTrain.transportTotal)
    assertTrue(farTrain.totalCost > nearTrain.totalCost)
    assertTrue(farTrain.summaryNote.contains("Chennai"))

    val haridwar = EXPLORE_DESTINATIONS.first { it.id == "haridwar" }
    val baseQuote = OnlineDestinationPriceCache.cachedOrBaseline(haridwar.name, haridwar)
    val nearRoute =
      TravelRoutePricingEngine.computeRouteQuoteForNames("Delhi", haridwar.name, matchedPlace = haridwar)
    val farRoute =
      TravelRoutePricingEngine.computeRouteQuoteForNames("Mumbai", haridwar.name, matchedPlace = haridwar)
    val delhiPlan = haridwar.budgetGuide(baseQuote.withRouteFares(nearRoute)).planTotalInr()
    val mumbaiPlan = haridwar.budgetGuide(baseQuote.withRouteFares(farRoute)).planTotalInr()
    assertTrue(mumbaiPlan > delhiPlan)
  }

  @Test
  fun transitStationDirectory_searchesAllRailwayAndBusStationsAndComputesFares() {
    val allGeneric = TransitStationDirectory.searchStations("stations", limit = 300)
    assertTrue(allGeneric.any { it.type == StationType.RAILWAY })
    assertTrue(allGeneric.any { it.type == StationType.BUS })
    assertTrue(allGeneric.size >= 150)

    val railOnly = TransitStationDirectory.searchStations("railway station", limit = 300)
    assertTrue(railOnly.isNotEmpty())
    assertTrue(railOnly.all { it.type == StationType.RAILWAY })

    val busOnly = TransitStationDirectory.searchStations("bus station", limit = 300)
    assertTrue(busOnly.isNotEmpty())
    assertTrue(busOnly.all { it.type == StationType.BUS })

    val ndls = TransitStationDirectory.searchStations("NDLS")
    assertTrue(ndls.any { it.code == "NDLS" })

    val delhiStations = TransitStationDirectory.searchStations("delhi station")
    assertTrue(delhiStations.any { it.type == StationType.RAILWAY })
    assertTrue(delhiStations.any { it.type == StationType.BUS })

    val barautBus = TransitStationDirectory.searchStations("baraut bus stand")
    assertTrue(barautBus.any { it.city == "Baraut" && it.type == StationType.BUS })

    val quote =
      TravelRoutePricingEngine.computeRouteQuoteForNames(
        originQuery = "Delhi",
        destinationQuery = "Haridwar Junction (HW)",
        irctcClass = IrctcTrainClass.SL,
      )
    assertNotNull(quote)
    assertEquals(0, quote!!.lastMileTransferOneWayInr)
    assertTrue(quote.railStationLabel.contains("HW"))
  }

  @Test
  fun tripModel_supportsOptionalCustomGroupPhotoBase64() {
    val defaultTrip = Trip(id = "t1", name = "Manali Crew")
    assertEquals("", defaultTrip.photoBase64)

    val photoTrip = Trip(id = "t2", name = "Goa Crew", photoBase64 = "base64_group_dp_sample")
    assertEquals("base64_group_dp_sample", photoTrip.photoBase64)
  }

  @Test
  fun seasonAndIndependentStayFoodTiers_scaleExploreAndEstimatorAccurately() {
    val manali = EXPLORE_DESTINATIONS.first { it.id == "manali" }
    val baseQuote = OnlineDestinationPriceCache.cachedOrBaseline(manali.name, manali)

    val offSeasonGuide = manali.budgetGuide(baseQuote, com.example.ui.screens.TripSeasonTier.OFF_SEASON)
    val normalGuide = manali.budgetGuide(baseQuote, com.example.ui.screens.TripSeasonTier.NORMAL)
    val peakGuide = manali.budgetGuide(baseQuote, com.example.ui.screens.TripSeasonTier.PEAK)

    assertEquals(4, normalGuide.hotelOptions.size)
    assertEquals(3, normalGuide.foodOptions.size)
    assertTrue(offSeasonGuide.planTotalInr() < normalGuide.planTotalInr())
    assertTrue(normalGuide.planTotalInr() < peakGuide.planTotalInr())
    assertTrue(normalGuide.withSeason(com.example.ui.screens.TripSeasonTier.PEAK).hotelOptions[1].amountInr > normalGuide.hotelOptions[1].amountInr)

    // For 2 people: Dorm (idx 0) scales per bed (2x) while Budget Hotel (idx 1) uses 1 shared room
    val dormTwoPeople =
      computeSmartBudgetEstimate(
        destination = "Manali",
        origin = "Delhi",
        days = 3,
        travelers = 2,
        season = com.example.ui.screens.TripSeasonTier.NORMAL,
        stayTierIdx = 0,
        foodTierIdx = 0,
      )
    val budgetHotelTwoPeople =
      computeSmartBudgetEstimate(
        destination = "Manali",
        origin = "Delhi",
        days = 3,
        travelers = 2,
        season = com.example.ui.screens.TripSeasonTier.NORMAL,
        stayTierIdx = 1,
        foodTierIdx = 0,
      )
    val comfortPeak =
      computeSmartBudgetEstimate(
        destination = "Manali",
        origin = "Delhi",
        days = 3,
        travelers = 2,
        season = com.example.ui.screens.TripSeasonTier.PEAK,
        stayTierIdx = 2,
        foodTierIdx = 2,
      )

    assertTrue(budgetHotelTwoPeople.foodPerPersonDay < comfortPeak.foodPerPersonDay)
    assertTrue(budgetHotelTwoPeople.totalCost < comfortPeak.totalCost)
    assertTrue(dormTwoPeople.stayPerNight < comfortPeak.stayPerNight)
    assertTrue(comfortPeak.summaryNote.contains("Peak"))
  }

  @Test
  fun aiRouteFare_appliesOverridesToTrainBusAndFlight() {
    val aiFare =
      com.example.ai.AiRouteFareResult(
        originQuery = "Delhi",
        destinationQuery = "Haridwar",
        routeSummary = "Delhi → Haridwar (~225 km)",
        distanceKm = 225,
        nearestRailStation = "Haridwar Jn (HW)",
        irctcSlOneWayInr = 195,
        irctc3eOneWayInr = 505,
        irctc3aOneWayInr = 555,
        irctc2aOneWayInr = 760,
        irctcCcOneWayInr = 490,
        suggestedTrains = "Dehradun Jan Shatabdi, Mussoorie Exp, Vande Bharat",
        busOrdinaryOneWayInr = 360,
        busAcOneWayInr = 580,
        busVolvoOneWayInr = 890,
        busOperatorNote = "UPSRTC / Uttarakhand Roadways direct ISBT (~4.5 hrs)",
        flightOneWayInr = 4200,
        flightRoundTripInr = 8100,
        nearestAirportNote = "DEL → DED (Jolly Grant, 38 km to Haridwar)",
        fareTip = "Jan Shatabdi train or Volvo AC bus is fastest and cheapest vs flight.",
      )

    val trainOverride =
      com.example.ai.applyAiFareOverrideToRouteQuote(
        baseQuote = null,
        aiFare = aiFare,
        irctcClass = com.example.ui.screens.IrctcTrainClass.THREE_A,
        busCoachType = com.example.ui.screens.BusCoachType.VOLVO_SLEEPER,
      )
    assertEquals(555, trainOverride.irctcTrainOneWayInr)
    assertEquals(1110, trainOverride.irctcTrainRoundTripInr)
    assertEquals(890, trainOverride.busOneWayInr)
    assertEquals(1780, trainOverride.busRoundTripInr)
    assertEquals(8100, trainOverride.flightRoundTripInr)

    val slEstimate =
      computeSmartBudgetEstimate(
        destination = "Haridwar",
        origin = "Delhi",
        days = 3,
        travelers = 1,
        transportMode = com.example.ui.screens.TransportPreference.TRAIN,
        irctcClass = com.example.ui.screens.IrctcTrainClass.THREE_A,
        routeFares = trainOverride,
      )
    val flightEstimate =
      computeSmartBudgetEstimate(
        destination = "Haridwar",
        origin = "Delhi",
        days = 3,
        travelers = 1,
        transportMode = com.example.ui.screens.TransportPreference.FLIGHT,
        routeFares = trainOverride,
      )
    assertTrue(flightEstimate.transportTotal > slEstimate.transportTotal)
    assertEquals(8100.0, flightEstimate.transportTotal, 1.0)
  }

  @Test
  fun ownerIdentityVerification_usesHashedEmailAndSecretPublicAlias() {
    assertTrue(com.example.data.model.isAppOwnerEmail("traom.official@gmail.com"))
    assertTrue(com.example.data.model.isAppOwnerEmail("  TRAOM.Official@GMAIL.COM "))
    assertFalse(com.example.data.model.isAppOwnerEmail("tmrsaurabh00@gmail.com"))
    assertFalse(com.example.data.model.isAppOwnerEmail("traveler@gmail.com"))
    assertFalse(com.example.data.model.isAppOwnerEmail(""))
    assertFalse(com.example.data.model.isAppOwnerEmail(null))
    assertEquals("TRAOM Team", com.example.data.model.APP_OWNER_PUBLIC_ALIAS)
    assertEquals(
      "TRAOM Team",
      com.example.data.model.resolvePublicActorName("traom.official@gmail.com", "Traom Official"),
    )
    assertEquals(
      "TRAOM Team",
      com.example.data.model.resolvePublicActorName("TRAOM.Official@GMAIL.COM", "Personal Name"),
    )
    assertEquals(
      "Rohan Sharma",
      com.example.data.model.resolvePublicActorName("rohan@gmail.com", "  Rohan Sharma  "),
    )
    assertEquals(
      "Traveler",
      com.example.data.model.resolvePublicActorName("rohan@gmail.com", "   "),
    )
  }

  @Test
  fun storyAudioLifecycleCoordinator_pausesOnBackgroundAndResumesOnForeground() {
    com.example.ui.components.StoryAudioLifecycleCoordinator.onAppBackgrounded(null)
    assertFalse(com.example.ui.components.StoryAudioLifecycleCoordinator.isAppInForeground)
    assertFalse(com.example.ui.components.StoryAudioLifecycleCoordinator.isAppForegroundFlow.value)

    com.example.ui.components.StoryAudioLifecycleCoordinator.onAppForegrounded()
    assertTrue(com.example.ui.components.StoryAudioLifecycleCoordinator.isAppInForeground)
    assertTrue(com.example.ui.components.StoryAudioLifecycleCoordinator.isAppForegroundFlow.value)
  }

  @Test
  fun storyDurationPresetsAndCycling_supportUpTo90Seconds() {
    assertEquals(
      listOf(15_000L, 30_000L, 45_000L, 60_000L, 90_000L),
      com.example.ui.components.STORY_DURATION_PRESETS_MS,
    )
    assertEquals(15_000L, com.example.ui.components.clampStoryDurationMs(5_000L))
    assertEquals(60_000L, com.example.ui.components.clampStoryDurationMs(60_000L))
    assertEquals(90_000L, com.example.ui.components.clampStoryDurationMs(90_000L))
    assertEquals(90_000L, com.example.ui.components.clampStoryDurationMs(180_000L))

    assertEquals(
      false to 30_000L,
      com.example.ui.components.nextStoryClipDurationChoice(false, 15_000L),
    )
    assertEquals(
      false to 45_000L,
      com.example.ui.components.nextStoryClipDurationChoice(false, 30_000L),
    )
    assertEquals(
      false to 60_000L,
      com.example.ui.components.nextStoryClipDurationChoice(false, 45_000L),
    )
    assertEquals(
      false to 90_000L,
      com.example.ui.components.nextStoryClipDurationChoice(false, 60_000L),
    )
    assertEquals(
      true to 90_000L,
      com.example.ui.components.nextStoryClipDurationChoice(false, 90_000L),
    )
    assertEquals(
      false to 15_000L,
      com.example.ui.components.nextStoryClipDurationChoice(true, 90_000L),
    )
  }

  @Test
  fun chatReceiptUtils_parsesDoubleColonAndLegacySeenEntriesCleanly() {
    val modern = com.example.util.parseSeenByEntry("uid_rohan::Rohan Sharma")
    assertNotNull(modern)
    assertEquals("uid_rohan", modern!!.uid)
    assertEquals("Rohan Sharma", modern.name)

    val legacy = com.example.util.parseSeenByEntry("uid_ananya:Ananya")
    assertNotNull(legacy)
    assertEquals("uid_ananya", legacy!!.uid)
    assertEquals("Ananya", legacy.name)

    assertNull(com.example.util.parseSeenByEntry("   "))
    assertNull(com.example.util.parseSeenByEntry("::MissingUid"))

    val viewers =
      com.example.util.resolveOtherSeenViewers(
        seenByEntries = listOf("author_uid::Author", "uid_1::Rohan", "uid_2:Priya"),
        seenByUids = listOf("author_uid", "uid_1", "uid_2", "uid_3"),
        authorUid = "author_uid",
        nameLookup = { uid ->
          when (uid) {
            "uid_1" -> "Rohan Live"
            "uid_3" -> "TRAOM Team"
            else -> null
          }
        },
        fallbackLabel = "Member",
      )
    assertEquals(3, viewers.size)
    assertEquals("uid_1", viewers[0].uid)
    assertEquals("Rohan Live", viewers[0].name)
    assertEquals("uid_2", viewers[1].uid)
    assertEquals("Priya", viewers[1].name)
    assertEquals("uid_3", viewers[2].uid)
    assertEquals("TRAOM Team", viewers[2].name)
  }

  @Test
  fun chatSearchUtils_matchesMultiTokenQueriesAndComputesSafeHighlightRanges() {
    assertTrue(com.example.util.matchesChatSearchQuery("", "Anything"))
    assertTrue(com.example.util.matchesChatSearchQuery("manali hotel", "Rohan", "Best hotel near Manali Mall Road"))
    assertTrue(com.example.util.matchesChatSearchQuery("rohan #goa", "Rohan", "#Goa Goa", "Sunset beach cafe"))
    assertFalse(com.example.util.matchesChatSearchQuery("manali flight", "Best hotel near Manali"))

    val ranges = com.example.util.findSearchHighlightRanges("Meet at Manali Cafe (Manali)!", "manali (manali)")
    assertEquals(listOf(8..13, 20..27), ranges)
    assertTrue(com.example.util.findSearchHighlightRanges("Hello world", "   ").isEmpty())
    assertEquals(
      listOf(0..4),
      com.example.util.findSearchHighlightRanges("A+B*C test", "a+b*c"),
    )
  }

  @Test
  fun storyMusicScrubberAndLyricMapping_allowPickingAnyPartWithoutResettingToZero() {
    // 15s clip on 30s stream -> 0..15s start range
    assertEquals(15_000L, com.example.ui.components.computeMaxClipStartMs(30_000L, 15_000L, false))
    // 60s story duration on 30s stream -> still allows choosing any start up to 25s
    assertEquals(25_000L, com.example.ui.components.computeMaxClipStartMs(30_000L, 60_000L, false))
    // Full mode on 3:00 stream -> allows starting up to 2:55
    assertEquals(175_000L, com.example.ui.components.computeMaxClipStartMs(180_000L, 15_000L, true))

    // Lyric line mapping maps full-song timestamps monotonically into playable window without wrapping to 0
    val mappedMid =
      com.example.ui.components.mapLyricTimestampToPlayableMs(
        lyricStartMs = 90_000L,
        songDurationMs = 180_000L,
        maxStartMs = 15_000L,
      )
    assertEquals(7_500L, mappedMid)
  }

  @Test
  fun savedItineraryHelpers_normalizeIdAndPreserveLongValidUrls() {
    assertEquals("manali_himachal", com.example.data.repository.normalizeSavedItineraryId("  manali himachal  "))
    assertEquals("leh-ladakh_01", com.example.data.repository.normalizeSavedItineraryId("leh-ladakh_01"))
    val longWikiUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/" + "a".repeat(600) + ".jpg"
    assertEquals(longWikiUrl, com.example.data.repository.sanitizeItineraryPhotoUrl(longWikiUrl))
    assertEquals("", com.example.data.repository.sanitizeItineraryPhotoUrl("javascript:alert(1)"))
  }

  @Test
  fun appUpdateHelpers_detectNewerVersionsSanitizeUrlsAndFormatCopy() {
    assertFalse(com.example.data.model.isAppUpdateAvailable(1, null))
    assertFalse(
      com.example.data.model.isAppUpdateAvailable(
        installedVersionCode = 2,
        config = com.example.data.model.AppReleaseConfig(latestVersionCode = 2),
      )
    )
    assertTrue(
      com.example.data.model.isAppUpdateAvailable(
        installedVersionCode = 1,
        config = com.example.data.model.AppReleaseConfig(latestVersionCode = 2, latestVersionName = "1.1"),
      )
    )

    assertEquals(
      "https://play.google.com/store/apps/details?id=com.aistudio.traom.xkqmpz",
      com.example.data.model.sanitizeAppUpdateUrl("  https://play.google.com/store/apps/details?id=com.aistudio.traom.xkqmpz  "),
    )
    assertEquals("", com.example.data.model.sanitizeAppUpdateUrl("javascript:alert(1)"))
    assertEquals("", com.example.data.model.sanitizeAppUpdateUrl("file:///sdcard/app.apk"))

    val config =
      com.example.data.model.AppReleaseConfig(
        latestVersionCode = 2,
        latestVersionName = "1.1",
        title = "New TRAOM Update Available!",
        message = "Kindly update your app for new features.",
        whatsNew = "• Faster chat search\n• Smoother stories",
      )
    assertEquals("New TRAOM Update Available! (v1.1)", com.example.data.model.formatAppUpdateNotificationTitle(config))
    val formattedBody = com.example.data.model.formatAppUpdateNotificationBody(config)
    assertTrue(formattedBody.contains("Kindly update your app"))
    assertTrue(formattedBody.contains("What's New:"))
    assertTrue(formattedBody.contains("Faster chat search"))

    val sig1 = com.example.data.model.buildAppUpdateSignature(config)
    val sig2 = com.example.data.model.buildAppUpdateSignature(config.copy(latestVersionCode = 3))
    assertNotEquals(sig1, sig2)
  }

  @Test
  fun shouldDisplayStoryCaption_hidesAutoPlaceholdersAndDuplicateMusicTitle() {
    assertFalse(com.example.ui.screens.shouldDisplayStoryCaption("", "Softly"))
    assertFalse(com.example.ui.screens.shouldDisplayStoryCaption("Shared a story", ""))
    assertFalse(com.example.ui.screens.shouldDisplayStoryCaption("Video story", ""))
    assertFalse(com.example.ui.screens.shouldDisplayStoryCaption("♪ Softly", "Softly"))
    assertFalse(com.example.ui.screens.shouldDisplayStoryCaption("Softly", "Softly"))
    assertTrue(com.example.ui.screens.shouldDisplayStoryCaption("Sunset at Manali!", "Softly"))
  }

  @Test
  fun filterActiveTripsForHomeTools_excludesCompletedTrips() {
    val completedOnly =
      listOf(
        Trip(id = "t1", name = "4 Bhagode", status = "completed"),
        Trip(id = "t2", name = "Baraut", status = "completed"),
      )
    assertTrue(com.example.ui.screens.filterActiveTripsForHomeTools(completedOnly).isEmpty())

    val mixed =
      completedOnly +
        listOf(
          Trip(id = "t3", name = "Manali Crew", status = "active"),
          Trip(id = "t4", name = "Goa Crew", status = "Active"),
        )
    val active = com.example.ui.screens.filterActiveTripsForHomeTools(mixed)
    assertEquals(listOf("t3", "t4"), active.map { it.id })
  }

  @Test
  fun storyCanvasFraming_supportsZoomOutZoomInFillScaleAndSafePanClamping() {
    assertEquals(0.5f, com.example.ui.components.clampStoryZoom(0.1f), 0.001f)
    assertEquals(4.0f, com.example.ui.components.clampStoryZoom(9.0f), 0.001f)
    assertEquals(1.2f, com.example.ui.components.stepStoryZoomIn(1.0f), 0.001f)
    assertEquals(0.8f, com.example.ui.components.stepStoryZoomOut(1.0f), 0.001f)
    assertEquals("75%", com.example.ui.components.formatStoryZoomPercent(0.75f))

    assertFalse(com.example.ui.components.hasCustomStoryFraming(1.0f, 0f, 0f))
    assertTrue(com.example.ui.components.hasCustomStoryFraming(0.75f, 0f, 0f))
    assertTrue(com.example.ui.components.hasCustomStoryFraming(1.5f, 0f, 0f))
    assertTrue(com.example.ui.components.hasCustomStoryFraming(1.0f, 24f, 0f))

    // Landscape 4:3 photo on tall 9:16 canvas needs >1.0x fill scale
    val fillScale =
      com.example.ui.components.computeStoryFillScale(
        imageWidth = 1200f,
        imageHeight = 900f,
        canvasWidth = 1080f,
        canvasHeight = 1920f,
      )
    assertTrue("Expected fillScale > 2.0f for 4:3 on 9:16, got $fillScale", fillScale > 2.0f)

    // Pan clamping bounds runaway drags cleanly while allowing movement when zoomed in or out
    val clampedIn =
      com.example.ui.components.clampStoryCanvasOffset(
        offsetX = 5000f,
        offsetY = -5000f,
        scale = 2.0f,
        imageWidth = 1080f,
        imageHeight = 1920f,
        canvasWidth = 1080f,
        canvasHeight = 1920f,
      )
    assertEquals(540f, clampedIn.x, 1f)
    assertEquals(-960f, clampedIn.y, 1f)
  }

  @Test
  fun storyInstagramFeatures_filtersRotationTrashZoneAndOverlaysWork() {
    // Filter color matrices are valid 20-element 4x5 matrices for all non-NORMAL looks
    assertNull(com.example.ui.components.StoryColorFilter.NORMAL.matrixValues())
    com.example.ui.components.StoryColorFilter.entries
      .filter { it != com.example.ui.components.StoryColorFilter.NORMAL }
      .forEach { filter ->
        val values = filter.matrixValues()
        assertNotNull("Expected matrix for $filter", values)
        assertEquals(20, values!!.size)
      }

    // Rotation snaps cleanly near 0° and normalizes wrap-around
    assertEquals(0f, com.example.ui.components.snapStoryRotationDeg(1.8f), 0.001f)
    assertEquals(0f, com.example.ui.components.snapStoryRotationDeg(-2.0f), 0.001f)
    assertEquals(15f, com.example.ui.components.snapStoryRotationDeg(15f), 0.001f)
    assertEquals(-170f, com.example.ui.components.snapStoryRotationDeg(190f), 0.001f)

    // Trash zone triggers only when dragged near the bottom target
    assertFalse(com.example.ui.components.isInStoryTrashZone(0f, 1000f))
    assertFalse(com.example.ui.components.isInStoryTrashZone(200f, 1000f))
    assertTrue(com.example.ui.components.isInStoryTrashZone(340f, 1000f))

    // Custom framing triggers baking for rotation, color filter, text overlays, or location sticker
    assertTrue(com.example.ui.components.hasCustomStoryFraming(1f, 0f, 0f, rotationDeg = 12f))
    assertTrue(
      com.example.ui.components.hasCustomStoryFraming(
        1f,
        0f,
        0f,
        colorFilter = com.example.ui.components.StoryColorFilter.VINTAGE,
      )
    )
    assertTrue(com.example.ui.components.hasCustomStoryFraming(1f, 0f, 0f, hasTextOverlays = true))
    assertTrue(com.example.ui.components.hasCustomStoryFraming(1f, 0f, 0f, hasLocationSticker = true))
  }

  @Test
  fun storyInstagramMusicTimeline_supportsFullSongLengthAndClipBounds() {
    // Supports Instagram standard 5s..15s clips and extended up to 90s
    assertEquals(5_000L, com.example.ui.components.clampInstagramMusicClipMs(2_000L))
    assertEquals(10_000L, com.example.ui.components.clampInstagramMusicClipMs(10_000L))
    assertEquals(15_000L, com.example.ui.components.clampInstagramMusicClipMs(15_000L))
    assertEquals(60_000L, com.example.ui.components.clampInstagramMusicClipMs(60_000L))

    // Full-length stream seeks directly to exact timestamp
    assertEquals(
      84_000L,
      com.example.ui.components.computeMappedAudioSeekMs(
        requestedStartMs = 84_000L,
        timelineTotalMs = 198_000L,
        audioTotalMs = 198_000L,
        clipWindowMs = 15_000L,
      ),
    )

    // 30s studio preview maps midpoint of a 3:18 (198s) timeline proportionally into 0..15s without clamping to end
    val mappedMid =
      com.example.ui.components.computeMappedAudioSeekMs(
        requestedStartMs = 91_500L,
        timelineTotalMs = 198_000L,
        audioTotalMs = 30_000L,
        clipWindowMs = 15_000L,
      )
    assertTrue("Expected mapped midpoint near 7.5s, got $mappedMid", mappedMid in 6_500L..8_500L)
  }

  @Test
  fun resolveAudiusPlayableStreamUrl_prefersCompactPermanentStreamUrlOverSignedUrl() {
    val longSignedUrl =
      "https://creatornode2.audius.co/tracks/cidstream/QmLongCidHash?signature=" + "x".repeat(450)
    val resolved =
      com.example.ui.components.resolveAudiusPlayableStreamUrl(
        host = "http://api.audius.co/",
        trackId = "V66vyPP",
        rawStreamUrl = longSignedUrl,
      )
    assertEquals("https://api.audius.co/v1/tracks/V66vyPP/stream?app_name=TRAOM", resolved)
    assertTrue("Permanent Audius URL must be short and never expire", resolved.length < 100)

    // Falls back to upgraded rawStreamUrl when trackId is blank
    val fallback =
      com.example.ui.components.resolveAudiusPlayableStreamUrl(
        host = "https://api.audius.co",
        trackId = "",
        rawStreamUrl = "http://cdn.audius.co/stream/track.mp3",
      )
    assertEquals("https://cdn.audius.co/stream/track.mp3", fallback)
  }

  @Test
  fun parseUpiActivityResult_extractsNpciSuccessUtrFailureAndCancel() {
    val successReceipt =
      com.example.ui.screens.parseUpiActivityResult(
        resultCode = android.app.Activity.RESULT_OK,
        statusExtra = null,
        responseExtra = "txnId=TRM99123&responseCode=00&ApprovalRefNo=431982746123&Status=SUCCESS",
      )
    assertEquals(com.example.ui.screens.UpiGatewayOutcome.SUCCESS, successReceipt.outcome)
    assertEquals("UPI_APP_VERIFIED", successReceipt.verificationSource)
    assertEquals("431982746123", successReceipt.approvalRefNo)
    assertEquals("TRM99123", successReceipt.upiTxnId)
    assertEquals("00", successReceipt.responseCode)

    val failedReceipt =
      com.example.ui.screens.parseUpiActivityResult(
        resultCode = android.app.Activity.RESULT_OK,
        statusExtra = "FAILURE",
        responseExtra = "txnId=TRM99124&responseCode=ZM&Status=FAILURE",
      )
    assertEquals(com.example.ui.screens.UpiGatewayOutcome.FAILED, failedReceipt.outcome)
    assertEquals("SELF_LOGGED", failedReceipt.verificationSource)

    val cancelledReceipt =
      com.example.ui.screens.parseUpiActivityResult(
        resultCode = android.app.Activity.RESULT_CANCELED,
        statusExtra = null,
        responseExtra = null,
      )
    assertEquals(com.example.ui.screens.UpiGatewayOutcome.CANCELLED, cancelledReceipt.outcome)
  }

  @Test
  fun storyMusicLatestCatalog_coversBollywoodPunjabiHaryanviAndPrefersFullAudioOnMatch() {
    val bollywoodQueries = com.example.ui.components.StoryMusicCatalog.latestQueriesForTab("Bollywood")
    val punjabiQueries = com.example.ui.components.StoryMusicCatalog.latestQueriesForTab("Punjabi")
    val haryanviQueries = com.example.ui.components.StoryMusicCatalog.latestQueriesForTab("Haryanvi")

    assertTrue(bollywoodQueries.any { it.contains("Arijit", ignoreCase = true) || it.contains("2025") || it.contains("2026") })
    assertTrue(punjabiQueries.any { it.contains("Karan Aujla", ignoreCase = true) || it.contains("Diljit", ignoreCase = true) })
    assertTrue(haryanviQueries.any { it.contains("Masoom Sharma", ignoreCase = true) || it.contains("Dhanda Nyoliwala", ignoreCase = true) })

    val itunesHit =
      com.example.ui.components.StoryMusicTrack(
        id = "it_1",
        title = "Tauba Tauba",
        artist = "Karan Aujla",
        vibe = "Punjabi • 2024",
        category = "Punjabi",
        durationLabel = "3:27",
        durationMs = 207_000L,
        previewUrl = "https://audio-ssl.itunes.apple.com/preview.m4a",
        isFullAudioStream = false,
      )
    val audiusFull =
      com.example.ui.components.StoryMusicTrack(
        id = "aud_1",
        title = "Tauba Tauba",
        artist = "Karan Aujla",
        vibe = "Punjabi • Full Song",
        category = "Punjabi",
        durationLabel = "3:27",
        durationMs = 207_000L,
        previewUrl = "https://api.audius.co/v1/tracks/abc/stream?app_name=TRAOM",
        isFullAudioStream = true,
      )
    val uniqueHaryanvi =
      com.example.ui.components.StoryMusicTrack(
        id = "it_2",
        title = "2 Khatole",
        artist = "Masoom Sharma",
        vibe = "Haryanvi • 2025",
        category = "Haryanvi",
        durationLabel = "3:10",
        durationMs = 190_000L,
        previewUrl = "https://audio-ssl.itunes.apple.com/khatole.m4a",
        isFullAudioStream = false,
      )

    val merged = com.example.ui.components.StoryMusicApi.mergeStoryMusicTracks(
      tracks = listOf(itunesHit, uniqueHaryanvi, audiusFull),
      limit = 10,
    )
    assertEquals(2, merged.size)
    // Exact matching track upgrades to the full audio stream while keeping unique latest iTunes hit
    val tauba = merged.first { it.title == "Tauba Tauba" }
    assertTrue(tauba.isFullAudioStream)
    assertTrue(merged.any { it.title == "2 Khatole" })
  }

  @Test
  fun parseUpiQrUri_supportsPhonePeGpayPaytmUppercaseAndBharatQr() {
    // 1. Standard PhonePe QR
    val phonePe =
      com.example.ui.components.parseUpiQrUri(
        "upi://pay?pa=Q123456789@ybl&pn=Sharma%20Tea%20Stall&mc=0000&mode=02&purpose=00"
      )
    assertNotNull(phonePe)
    assertEquals("Q123456789@ybl", phonePe!!.upiId)
    assertEquals("Sharma Tea Stall", phonePe.merchantName)

    // 2. Google Pay / Tez scheme with + spaces & amount
    val gpay =
      com.example.ui.components.parseUpiQrUri(
        "tez://upi/pay?pa=rohan.cafe@okicici&pn=Rohan+Mountain+Cafe&am=450.50&tn=Dinner"
      )
    assertNotNull(gpay)
    assertEquals("rohan.cafe@okicici", gpay!!.upiId)
    assertEquals("Rohan Mountain Cafe", gpay.merchantName)
    assertEquals("450.50", gpay.amountText)
    assertEquals("Dinner", gpay.note)

    // 3. Uppercase UPI QR keys (UPI://PAY?PA=...&PN=...)
    val upper =
      com.example.ui.components.parseUpiQrUri(
        "UPI://PAY?PA=MANALI.HOTEL@PAYTM&PN=Snow%20Peak%20Hotel&AM=2500"
      )
    assertNotNull(upper)
    assertEquals("MANALI.HOTEL@PAYTM", upper!!.upiId)
    assertEquals("Snow Peak Hotel", upper.merchantName)
    assertEquals("2500", upper.amountText)

    // 4. BharatQR / EMVCo TLV format (000201...)
    val bharatQr =
      "00020101021126360010A0000005240118merchant99@okhdfcb5204581253033565405120.05802IN5912Ganga Resort6008Haridwar6304ABCD"
    val emv = com.example.ui.components.parseUpiQrUri(bharatQr)
    assertNotNull(emv)
    assertEquals("merchant99@okhdfcb", emv!!.upiId)
    assertEquals("Ganga Resort", emv.merchantName)
    assertEquals("120.0", emv.amountText)

    // 5. Plain UPI ID
    val plain = com.example.ui.components.parseUpiQrUri("9876543210@ybl")
    assertNotNull(plain)
    assertEquals("9876543210@ybl", plain!!.upiId)

    // 6. Non-UPI web URL returns null
    assertEquals(null, com.example.ui.components.parseUpiQrUri("https://example.com/menu"))
  }

  @Test
  fun storyMusicCatalogPaginationAndMerge_supportsLargeListsAndUniqueIds() {
    val tabs = listOf("For you", "Trending", "Bollywood", "Punjabi", "Haryanvi", "Romantic", "Lofi", "English", "Travel")
    tabs.forEach { tab ->
      assertTrue("$tab should support multiple pages for Load More", com.example.ui.components.StoryMusicCatalog.totalPagesForTab(tab) >= 4)
      val p0 = com.example.ui.components.StoryMusicCatalog.pagedQueriesForTab(tab, 0)
      val p1 = com.example.ui.components.StoryMusicCatalog.pagedQueriesForTab(tab, 1)
      assertTrue("$tab page 0 must be non-empty", p0.size >= 3)
      assertTrue("$tab page 1 must be non-empty", p1.size >= 3)
      assertNotEquals("$tab page 0 and page 1 should fetch fresh artists", p0, p1)
    }

    // Merging 70 unique songs with limit=55 preserves 55 tracks and guarantees unique IDs even if upstream IDs collide
    val largeBatch =
      (1..70).map { i ->
        com.example.ui.components.StoryMusicTrack(
          id = if (i <= 3) "itunes_0" else "itunes_$i",
          title = "Hit Song $i",
          artist = "Artist $i",
          vibe = "India Top • 2025",
          category = "Bollywood",
          durationLabel = "3:15",
          durationMs = 195_000L,
          previewUrl = "https://audio-ssl.itunes.apple.com/song_$i.m4a",
          isFullAudioStream = false,
        )
      }
    val merged = com.example.ui.components.StoryMusicApi.mergeStoryMusicTracks(largeBatch, limit = 55)
    assertEquals(55, merged.size)
    assertEquals("All returned track IDs must be unique for Compose LazyColumn", 55, merged.map { it.id }.toSet().size)
  }

  @Test
  fun shouldNotifyBackgroundItem_handlesClockSkewDeduplicationAndOwnMessages() {
    val watermark = 1_700_000_600_000L
    // 1. Fresh message from a friend notifies cleanly
    assertTrue(
      com.example.notifications.shouldNotifyBackgroundItem(
        itemId = "msg_new_1",
        createdMs = watermark + 5_000L,
        actorUid = "friend_uid",
        currentUid = "my_uid",
        alreadySeenByUser = false,
        notifiedIds = emptySet(),
        lastWatermarkMs = watermark,
      )
    )
    // 2. Message arriving with 45s device-vs-server clock skew still notifies (not silently dropped!)
    assertTrue(
      com.example.notifications.shouldNotifyBackgroundItem(
        itemId = "msg_skew_1",
        createdMs = watermark - 45_000L,
        actorUid = "friend_uid",
        currentUid = "my_uid",
        alreadySeenByUser = false,
        notifiedIds = emptySet(),
        lastWatermarkMs = watermark,
      )
    )
    // 3. Already-notified ID never duplicates
    assertFalse(
      com.example.notifications.shouldNotifyBackgroundItem(
        itemId = "msg_new_1",
        createdMs = watermark + 5_000L,
        actorUid = "friend_uid",
        currentUid = "my_uid",
        alreadySeenByUser = false,
        notifiedIds = setOf("msg_new_1"),
        lastWatermarkMs = watermark,
      )
    )
    // 4. Own message or already-seen message never notifies
    assertFalse(
      com.example.notifications.shouldNotifyBackgroundItem(
        itemId = "msg_own",
        createdMs = watermark + 10_000L,
        actorUid = "my_uid",
        currentUid = "my_uid",
        alreadySeenByUser = false,
        notifiedIds = emptySet(),
        lastWatermarkMs = watermark,
      )
    )
    assertFalse(
      com.example.notifications.shouldNotifyBackgroundItem(
        itemId = "msg_seen",
        createdMs = watermark + 10_000L,
        actorUid = "friend_uid",
        currentUid = "my_uid",
        alreadySeenByUser = true,
        notifiedIds = emptySet(),
        lastWatermarkMs = watermark,
      )
    )
    // 5. Very old history message does not spam
    assertFalse(
      com.example.notifications.shouldNotifyBackgroundItem(
        itemId = "msg_old",
        createdMs = watermark - 600_000L,
        actorUid = "friend_uid",
        currentUid = "my_uid",
        alreadySeenByUser = false,
        notifiedIds = emptySet(),
        lastWatermarkMs = watermark,
      )
    )
  }

  @Test
  fun profileTravelerRankAchievementsAndEmergencyDialer_workAccurately() {
    val starterRank =
      com.example.ui.screens.computeTravelerRank(
        tripsCount = 0,
        completedTripsCount = 0,
        storiesCount = 0,
        savedPlacesCount = 0,
        estimatesCount = 0,
        hasCompleteProfile = false,
      )
    assertEquals("New Explorer", starterRank.title)
    assertEquals(0, starterRank.xp)
    assertEquals("Trail Seeker", starterRank.nextRankTitle)

    val legendRank =
      com.example.ui.screens.computeTravelerRank(
        tripsCount = 8,
        completedTripsCount = 5,
        storiesCount = 5,
        savedPlacesCount = 4,
        estimatesCount = 3,
        hasCompleteProfile = true,
      )
    assertEquals("TRAOM Legend", legendRank.title)
    assertNull(legendRank.nextRankTitle)
    assertEquals(1f, legendRank.progress, 0.001f)

    val fullProfile =
      com.example.data.model.UserProfile(
        uid = "u1",
        name = "Aarav",
        status = "Chasing peaks",
        photoBase64 = "sample_b64",
        upiId = "aarav@okaxis",
        emergencyContact = "Mom • +91 98765 43210",
        travelStyles = listOf("Mountains", "Roadtrips"),
      )
    assertTrue(com.example.ui.screens.isTravelerProfileComplete(fullProfile))

    val badges =
      com.example.ui.screens.computeTravelerAchievements(
        tripsCount = 2,
        completedTripsCount = 1,
        storiesCount = 1,
        savedPlacesCount = 3,
        estimatesCount = 2,
        profile = fullProfile,
      )
    assertEquals(6, badges.size)
    assertTrue(badges.all { it.unlocked })

    assertEquals("+919876543210", com.example.ui.screens.extractDialablePhoneNumber("Mom • +91 98765 43210"))
    assertEquals("9876543210", com.example.ui.screens.extractDialablePhoneNumber("Dad 98765-43210"))
    assertNull(com.example.ui.screens.extractDialablePhoneNumber("Only text no digits"))
  }

  @Test
  fun groupChatBlueTick_turnsBlueOnlyWhenAllOtherMembersHaveSeenMessage() {
    val members = listOf("sender_uid", "saurabh_uid", "piyush_uid")

    // Only Saurabh read it, Piyush has NOT read it yet -> stays grey (false)
    assertFalse(
      com.example.util.isSeenByAllGroupMembers(
        groupMemberUids = members,
        seenByUids = listOf("sender_uid", "saurabh_uid"),
        seenByEntries = listOf("sender_uid::Me", "saurabh_uid::Saurabh Tomar"),
        authorUid = "sender_uid",
      )
    )

    // Both Saurabh and Piyush read it -> turns blue (true)
    assertTrue(
      com.example.util.isSeenByAllGroupMembers(
        groupMemberUids = members,
        seenByUids = listOf("sender_uid", "saurabh_uid", "piyush_uid"),
        seenByEntries = listOf("sender_uid::Me", "saurabh_uid::Saurabh Tomar", "piyush_uid::Piyush Kumar"),
        authorUid = "sender_uid",
      )
    )

    // Solo group with only sender -> stays grey (false)
    assertFalse(
      com.example.util.isSeenByAllGroupMembers(
        groupMemberUids = listOf("sender_uid"),
        seenByUids = listOf("sender_uid"),
        seenByEntries = listOf("sender_uid::Me"),
        authorUid = "sender_uid",
      )
    )
  }

  @Test
  fun tripSettlements_respectsDirectExpenseSettledByUids() {
    val trip =
      com.example.data.model.Trip(
        id = "trip_1",
        name = "Goa Trip",
        memberUids = listOf("alice", "bob", "charlie"),
      )
    val directExpenseUnsettled =
      com.example.data.model.TripExpense(
        id = "exp_1",
        tripId = "trip_1",
        title = "Dinner",
        amount = 900.0,
        paidByUid = "alice",
        paidByName = "Alice",
        splitAmongUids = listOf("alice", "bob", "charlie"),
        settledByUids = listOf("alice"),
      )
    val before =
      com.example.ui.viewmodel.computeTripSettlements(
        trip = trip,
        expenses = listOf(directExpenseUnsettled),
        walletTransactions = emptyList(),
        travelers = emptyList(),
        currentUserId = "alice",
      ).associate { it.uid to it.netBalance }
    assertEquals(600.0, before["alice"] ?: 0.0, 0.01)
    assertEquals(-300.0, before["bob"] ?: 0.0, 0.01)
    assertEquals(-300.0, before["charlie"] ?: 0.0, 0.01)

    // When Bob marks the expense settled, Bob's net becomes 0 and Alice's receivable drops to 300
    val directExpenseBobSettled =
      directExpenseUnsettled.copy(settledByUids = listOf("alice", "bob"))
    val after =
      com.example.ui.viewmodel.computeTripSettlements(
        trip = trip,
        expenses = listOf(directExpenseBobSettled),
        walletTransactions = emptyList(),
        travelers = emptyList(),
        currentUserId = "alice",
      ).associate { it.uid to it.netBalance }
    assertEquals(300.0, after["alice"] ?: 0.0, 0.01)
    assertEquals(0.0, after["bob"] ?: 0.0, 0.01)
    assertEquals(-300.0, after["charlie"] ?: 0.0, 0.01)
  }

  @Test
  fun liveLocationIsActivelyLive_expiresStalePinsAfterTenMinutes() {
    val nowMs = 1_750_000_000_000L
    val freshPin =
      com.example.data.model.LiveLocation(
        uid = "u1",
        latitude = 29.1242,
        longitude = 77.3176,
        isSharing = true,
        updatedAt = com.google.firebase.Timestamp(java.util.Date(nowMs - 2 * 60_000L)),
      )
    val stalePin =
      freshPin.copy(
        updatedAt = com.google.firebase.Timestamp(java.util.Date(nowMs - 15 * 60_000L))
      )
    val pausedPin = freshPin.copy(isSharing = false)

    assertTrue(freshPin.isActivelyLive(nowMs))
    assertFalse(stalePin.isActivelyLive(nowMs))
    assertFalse(pausedPin.isActivelyLive(nowMs))
  }

  @Test
  fun busAndFuelTripFares_matchRealisticIndianRates() {
    // Delhi -> Haridwar (212 km): Ordinary ~₹270, AC Seater ~₹405, Volvo ~₹580 one-way
    val ord212 = TravelRoutePricingEngine.computeBusFare(212, BusCoachType.ORDINARY, roundTrip = false)
    val ac212 = TravelRoutePricingEngine.computeBusFare(212, BusCoachType.AC_SEATER, roundTrip = false)
    val volvo212 = TravelRoutePricingEngine.computeBusFare(212, BusCoachType.VOLVO_SLEEPER, roundTrip = false)
    assertTrue("Expected 212 km ordinary bus in ₹240..₹300, got $ord212", ord212 in 240..300)
    assertTrue("Expected 212 km AC seater in ₹370..₹440, got $ac212", ac212 in 370..440)
    assertTrue("Expected 212 km Volvo in ₹530..₹630, got $volvo212", volvo212 in 530..630)

    // Delhi -> Manali (530 km hill route): Volvo one-way ~₹1,250..₹1,500
    val manaliVolvo =
      TravelRoutePricingEngine.computeBusFare(530, BusCoachType.VOLVO_SLEEPER, roundTrip = false, isMountainTerrain = true)
    assertTrue("Expected 530 km mountain Volvo in ₹1250..₹1500, got $manaliVolvo", manaliVolvo in 1250..1500)

    // Delhi -> Haridwar Car Petrol 18 km/l: 424 km RT -> ~23.6 L -> ₹2,473
    val fuel =
      com.example.ui.screens.computeFuelTripCost(
        oneWayKm = 212,
        mileage = 18,
        fuelType = com.example.ui.screens.FuelType.PETROL,
        transportMode = TransportPreference.CAR,
        travelers = 1,
      )
    assertEquals(424, fuel.roundTripKm)
    assertEquals(1, fuel.vehiclesCount)
    assertEquals(2473.0, fuel.totalCostInr, 1.0)
  }

  @Test
  fun groundedLiveAiFareJson_parsesTrainBusFlightAndSources() {
    val groundedPayload =
      """
      Here are the live fares:
      {"routeSummary":"Jaipur → Udaipur (~395 km)","distanceKm":395,"flightOneWayInr":3450}
      """.trimIndent()
    val extracted = com.example.ai.extractJsonObjectPayload(groundedPayload)
    assertTrue(extracted.startsWith("{"))
    assertTrue(extracted.endsWith("}"))
    assertTrue(extracted.contains("\"distanceKm\":395"))

    val aiResult =
      com.example.ai.AiRouteFareResult(
        originQuery = "Jaipur",
        destinationQuery = "Udaipur",
        routeSummary = "Jaipur → Udaipur (~395 km)",
        distanceKm = 395,
        nearestRailStation = "Udaipur City (UDZ)",
        irctcSlOneWayInr = 275,
        irctc3eOneWayInr = 680,
        irctc3aOneWayInr = 745,
        irctc2aOneWayInr = 1050,
        irctcCcOneWayInr = 615,
        suggestedTrains = "Vande Bharat / Chetak Exp",
        busOrdinaryOneWayInr = 440,
        busAcOneWayInr = 680,
        busVolvoOneWayInr = 980,
        busOperatorNote = "RSRTC / Shrinath Volvo • ~6.5h",
        flightOneWayInr = 3450,
        flightRoundTripInr = 6900,
        nearestAirportNote = "JAI → UDR • IndiGo ~1h",
        fareTip = "Train CC/3A is fastest & best value",
        isWebGrounded = true,
        groundingSources = listOf("irctc.co.in", "redbus.in", "google.com"),
      )
    val quote =
      com.example.ai.applyAiFareOverrideToRouteQuote(
        baseQuote = null,
        aiFare = aiResult,
        irctcClass = IrctcTrainClass.THREE_A,
        busCoachType = BusCoachType.VOLVO_SLEEPER,
      )
    assertEquals(395, quote.roadDistanceKm)
    assertEquals(745, quote.irctcTrainOneWayInr)
    assertEquals(980, quote.busOneWayInr)
    assertEquals(6900, quote.flightRoundTripInr)
    assertTrue(aiResult.isWebGrounded)
    assertEquals(3, aiResult.groundingSources.size)

    // Affordable saver flight curve scales realistically by distance
    val shortFlight = com.example.ui.screens.computeAffordableFlightOneWayInr(300)
    val midFlight = com.example.ui.screens.computeAffordableFlightOneWayInr(650)
    val longFlight = com.example.ui.screens.computeAffordableFlightOneWayInr(1400)
    assertTrue("Expected 300km saver flight in ₹2200..₹3000, got $shortFlight", shortFlight in 2200..3000)
    assertTrue("Expected 650km saver flight in ₹2900..₹3700, got $midFlight", midFlight in 2900..3700)
    assertTrue("Expected 1400km saver flight in ₹4400..₹5400, got $longFlight", longFlight in 4400..5400)
  }

  @Test
  fun exploreDestinations_includesMajorDharmikAndPopularPlacesWithUniqueIds() {
    val allIds = EXPLORE_DESTINATIONS.map { it.id }
    assertEquals("All Explore destination IDs must be unique", allIds.size, allIds.toSet().size)

    val spiritualCount = EXPLORE_DESTINATIONS.count { it.category == "Spiritual" }
    assertTrue("Expected rich Dharmik/Spiritual catalog (>= 30 places), got $spiritualCount", spiritualCount >= 30)
    assertEquals("Spiritual", com.example.ui.screens.EXPLORE_CATEGORIES[1])

    // Verify major Dharmik & popular tourist/city aliases resolve cleanly
    val expectedMatches =
      mapOf(
        "Kedarnath" to "kedarnath",
        "Badrinath" to "badrinath",
        "Vaishno Devi" to "vaishnodevi",
        "Khatu Shyam" to "khatushyam",
        "Kainchi Dham" to "kainchidham",
        "Golden Temple" to "amritsar",
        "Tirupati" to "tirupati",
        "Shirdi" to "shirdi",
        "Prayagraj" to "prayagraj",
        "Mumbai" to "mumbai",
        "Bangalore" to "bengaluru",
        "Dehradun" to "dehradun",
        "Lansdowne" to "lansdowne",
      )
    expectedMatches.forEach { (query, expectedId) ->
      val matched = OnlineDestinationPriceCache.findDestinationMatch(query)
      assertNotNull("Expected match for '$query'", matched)
      assertEquals("Wrong destination match for '$query'", expectedId, matched!!.id)
    }
  }

  @Test
  fun destinationPhotoCache_blocksSvgAndDistrictMapsAndAllowsRealTravelPhotos() {
    // Must reject Wikipedia SVG-rendered .svg.png locator maps & district maps
    assertFalse(
      com.example.ui.screens.DestinationPhotoCache.isCleanPhotoUrl(
        "https://upload.wikimedia.org/wikipedia/commons/thumb/a/ab/Wayanad_in_Kerala_%28India%29.svg/900px-Wayanad_in_Kerala_%28India%29.svg.png"
      )
    )
    assertFalse(
      com.example.ui.screens.DestinationPhotoCache.isCleanPhotoUrl(
        "https://upload.wikimedia.org/wikipedia/commons/thumb/1/12/India_Uttarakhand_location_map.svg/900px-India_Uttarakhand_location_map.svg.png"
      )
    )
    assertFalse(
      com.example.ui.screens.DestinationPhotoCache.isCleanPhotoUrl(
        "https://upload.wikimedia.org/wikipedia/commons/thumb/4/45/Kullu_district_map.png/800px-Kullu_district_map.png"
      )
    )
    assertFalse(
      com.example.ui.screens.DestinationPhotoCache.isCleanPhotoUrl(
        "https://upload.wikimedia.org/wikipedia/commons/thumb/2/22/Goa_in_India.png/600px-Goa_in_India.png"
      )
    )
    assertFalse(
      com.example.ui.screens.DestinationPhotoCache.isCleanPhotoUrl(
        "https://upload.wikimedia.org/wikipedia/commons/thumb/3/33/Chakrata_view.png/600px-Chakrata_view.png",
        titleHint = "Location in Uttarakhand, India",
      )
    )

    // Must allow real travel JPEG photographs (including those with state/India in filename)
    assertTrue(
      com.example.ui.screens.DestinationPhotoCache.isCleanPhotoUrl(
        "https://upload.wikimedia.org/wikipedia/commons/thumb/5/56/Kedarnath_Temple_in_Uttarakhand.jpg/900px-Kedarnath_Temple_in_Uttarakhand.jpg"
      )
    )
    assertTrue(
      com.example.ui.screens.DestinationPhotoCache.isCleanPhotoUrl(
        "https://upload.wikimedia.org/wikipedia/commons/thumb/7/71/Har_ki_Pauri%2C_Haridwar.jpg/900px-Har_ki_Pauri%2C_Haridwar.jpg"
      )
    )
    assertTrue(
      com.example.ui.screens.DestinationPhotoCache.isCleanPhotoUrl(
        "https://upload.wikimedia.org/wikipedia/commons/thumb/9/99/Golden_Temple_in_India.jpeg/900px-Golden_Temple_in_India.jpeg"
      )
    )
  }

  @Test
  fun customItineraryBuilder_supports1To14DaysAndNormalizesAiSteps() {
    val kedarnath = EXPLORE_DESTINATIONS.first { it.id == "kedarnath" }
    val manali = EXPLORE_DESTINATIONS.first { it.id == "manali" }

    // 1-day express plan
    val oneDay =
      com.example.ai.buildSmartDayItinerary(
        place = kedarnath,
        days = 1,
        pace = com.example.ai.ItineraryPace.SPIRITUAL,
      )
    assertEquals(1, oneDay.size)
    assertTrue(oneDay.first().startsWith("Day 1 • "))

    // 6-day and 7-day plans expand smoothly without losing numbering or exceeding Firestore step length
    val sixDays =
      com.example.ai.buildSmartDayItinerary(
        place = manali,
        days = 6,
        pace = com.example.ai.ItineraryPace.ADVENTURE,
      )
    assertEquals(6, sixDays.size)
    sixDays.forEachIndexed { idx, step ->
      assertTrue("Step ${idx + 1} must start with Day ${idx + 1}", step.startsWith("Day ${idx + 1} • "))
      assertTrue("Step ${idx + 1} must be <= 280 chars for Firestore", step.length <= 280)
    }

    val sevenDays =
      com.example.ai.buildSmartDayItinerary(
        place = kedarnath,
        days = 7,
        pace = com.example.ai.ItineraryPace.SPIRITUAL,
      )
    assertEquals(7, sevenDays.size)
    assertTrue(sevenDays.last().startsWith("Day 7 • "))

    // 14-day max cap works cleanly
    val fourteenDays =
      com.example.ai.buildSmartDayItinerary(
        place = manali,
        days = 20, // clamps to 14
        pace = com.example.ai.ItineraryPace.BALANCED,
      )
    assertEquals(14, fourteenDays.size)
    assertTrue(fourteenDays.last().startsWith("Day 14 • "))

    // Partial AI output is padded cleanly to requested 7 days
    val partialAi =
      listOf(
        "Day 1 • Arrival in Manali: Relaxed walk in Old Manali and riverside cafe dinner.",
        "Day 2 • Solang & Atal Tunnel: Scenic drive to Sissu waterfall and valley views.",
      )
    val normalized =
      com.example.ai.normalizeAiItinerarySteps(
        rawSteps = partialAi,
        place = manali,
        days = 7,
        pace = com.example.ai.ItineraryPace.BALANCED,
      )
    assertEquals(7, normalized.size)
    assertTrue(normalized[0].contains("Old Manali"))
    assertTrue(normalized[6].startsWith("Day 7 • "))

    // 6-step structure across Bike/Bus/Car/Train & English/Hinglish fits <= 280 chars
    val hinglishBikePlan =
      com.example.ai.buildSmartDayItinerary(
        place = manali,
        days = 3,
        pace = com.example.ai.ItineraryPace.ADVENTURE,
        originCity = "Delhi",
        transportMode = com.example.ai.ItineraryTransportMode.BIKE,
        language = com.example.ai.ItineraryLanguage.HINGLISH,
      )
    assertEquals(3, hinglishBikePlan.size)
    val joinedHinglish = hinglishBikePlan.joinToString("\n")
    assertTrue(joinedHinglish.contains("1. Bike:"))
    assertTrue(joinedHinglish.contains("2. Hotel Check-in:"))
    assertTrue(joinedHinglish.contains("3. Near Visit & Food:"))
    assertTrue(joinedHinglish.contains("4. New Places:"))
    assertTrue(joinedHinglish.contains("5. Waterfall:"))
    assertTrue(joinedHinglish.contains("6. Adventure:"))
    hinglishBikePlan.forEach { step ->
      assertTrue("Hinglish step must be <= 280 chars", step.length <= 280)
    }

    val oneDayEnglishCar =
      com.example.ai.buildSmartDayItinerary(
        place = manali,
        days = 1,
        pace = com.example.ai.ItineraryPace.BALANCED,
        transportMode = com.example.ai.ItineraryTransportMode.CAR,
        language = com.example.ai.ItineraryLanguage.ENGLISH,
      )
    assertEquals(1, oneDayEnglishCar.size)
    val singleDay = oneDayEnglishCar.first()
    assertTrue(singleDay.contains("1. Car:"))
    assertTrue(singleDay.contains("5. Waterfall:"))
    assertTrue(singleDay.contains("6. Adventure:"))
    assertTrue(singleDay.length <= 280)
  }

  @Test
  fun exploreLiveInfoHelpers_seasonWeatherHowToReachAndCuratedNearbyWork() {
    // Season matching (wrap-around winter, summer, all year)
    assertTrue(com.example.ui.screens.isDestinationBestInMonth("Oct – Mar", month1To12 = 11))
    assertTrue(com.example.ui.screens.isDestinationBestInMonth("Oct – Mar", month1To12 = 1))
    assertTrue(com.example.ui.screens.isDestinationBestInMonth("Oct – Mar", month1To12 = 3))
    assertFalse(com.example.ui.screens.isDestinationBestInMonth("Oct – Mar", month1To12 = 6))

    assertTrue(com.example.ui.screens.isDestinationBestInMonth("May – Oct", month1To12 = 7))
    assertFalse(com.example.ui.screens.isDestinationBestInMonth("May – Oct", month1To12 = 11))
    assertTrue(com.example.ui.screens.isDestinationBestInMonth("All Year", month1To12 = 7))

    // WMO weather code + packing tips
    val (coldCond, coldTip) = com.example.ui.screens.mapWmoWeatherCode(code = 0, tempC = 5)
    assertTrue(coldCond.contains("Cold", ignoreCase = true))
    assertTrue(coldTip.contains("jacket", ignoreCase = true))

    val (rainCond, rainTip) = com.example.ui.screens.mapWmoWeatherCode(code = 63, tempC = 20)
    assertTrue(rainCond.contains("Rain", ignoreCase = true))
    assertTrue(rainTip.contains("umbrella", ignoreCase = true))

    val (clearCond, clearTip) = com.example.ui.screens.mapWmoWeatherCode(code = 0, tempC = 22)
    assertTrue(clearCond.contains("Clear", ignoreCase = true))
    assertTrue(clearTip.contains("Pleasant", ignoreCase = true))

    // How to Reach & Curated Real Nearby Spots for newly added Dharmik & popular destinations
    val expectedNearbyChecks =
      mapOf(
        "kedarnath" to Pair("Rishikesh", "Bhairavnath"),
        "vaishnodevi" to Pair("Katra", "Bhairon Nath"),
        "khatushyam" to Pair("Ringas", "Salasar"),
        "amritsar" to Pair("Amritsar", "Wagah"),
        "mumbai" to Pair("Mumbai", "Gateway"),
      )
    expectedNearbyChecks.forEach { (destId, expected) ->
      val place = EXPLORE_DESTINATIONS.first { it.id == destId }
      val reach = com.example.ui.screens.resolveHowToReach(place)
      assertTrue(
        "Expected rail info for $destId to mention ${expected.first}, got ${reach.nearestRail}",
        reach.nearestRail.contains(expected.first, ignoreCase = true),
      )
      assertTrue(reach.nearestAirport.isNotBlank())

      val nearby = place.nearbyHighlights
      assertTrue("$destId should have >= 3 curated nearby spots", nearby.size >= 3)
      assertFalse(
        "$destId must not fall back to generic placeholder spot",
        nearby.any { it.name.contains("Main Heritage Landmark", ignoreCase = true) },
      )
      assertTrue(
        "$destId nearby highlights should include ${expected.second}",
        nearby.any { it.name.contains(expected.second, ignoreCase = true) },
      )
    }
  }

  @Test
  fun resolveSavedItineraryStepsForDisplay_hidesLegacyAutoAttached3DAndPreservesUserPlans() {
    val haridwar = EXPLORE_DESTINATIONS.first { it.id == "haridwar" }

    // 1. Legacy auto-saved record (had auto budgetHint + default 3D steps) -> hidden
    val legacyAuto =
      com.example.data.model.SavedItinerary(
        id = "haridwar",
        placeName = haridwar.name,
        budgetHint = "₹5,350",
        itinerarySteps = haridwar.visitItinerary,
      )
    assertTrue(
      com.example.ui.screens.resolveSavedItineraryStepsForDisplay(legacyAuto, haridwar).isEmpty()
    )

    // 2. Newly saved place without choosing days -> empty
    val savedPlaceOnly =
      com.example.data.model.SavedItinerary(
        id = "haridwar",
        placeName = haridwar.name,
        budgetHint = "",
        itinerarySteps = emptyList(),
      )
    assertTrue(
      com.example.ui.screens.resolveSavedItineraryStepsForDisplay(savedPlaceOnly, haridwar).isEmpty()
    )

    // 3. Newly saved 3D plan explicitly selected by user (budgetHint = "") -> shown!
    val userChosen3D =
      com.example.data.model.SavedItinerary(
        id = "haridwar",
        placeName = haridwar.name,
        budgetHint = "",
        itinerarySteps = haridwar.visitItinerary,
      )
    assertEquals(
      3,
      com.example.ui.screens.resolveSavedItineraryStepsForDisplay(userChosen3D, haridwar).size,
    )

    // 4. Custom 6D plan -> shown!
    val userCustom6D =
      com.example.data.model.SavedItinerary(
        id = "haridwar",
        placeName = haridwar.name,
        budgetHint = "",
        itinerarySteps = com.example.ai.buildSmartDayItinerary(haridwar, 6, com.example.ai.ItineraryPace.SPIRITUAL),
      )
    assertEquals(
      6,
      com.example.ui.screens.resolveSavedItineraryStepsForDisplay(userCustom6D, haridwar).size,
    )
  }

  @Test
  fun travelerBadgePresence_staysActiveAcrossDozeAndClockSkewAndMarksStaleOffline() {
    val nowMs = 1_750_000_000_000L
    val fourMinAgo = com.google.firebase.Timestamp(java.util.Date(nowMs - 4 * 60_000L))
    val sevenMinAgo = com.google.firebase.Timestamp(java.util.Date(nowMs - 7 * 60_000L))
    val slightFutureSkew = com.google.firebase.Timestamp(java.util.Date(nowMs + 45_000L))

    val activeAtFourMin =
      TravelerBadge(uid = "u1", name = "Rohan Tomar", isOnline = true, lastActiveAt = fourMinAgo)
    assertTrue(activeAtFourMin.isCurrentlyActive(nowMs))
    assertEquals("Active now", activeAtFourMin.presenceLabel(nowMs))

    val activeWithClockSkew =
      TravelerBadge(uid = "u2", name = "Rohan Tomar", isOnline = true, lastActiveAt = slightFutureSkew)
    assertTrue(activeWithClockSkew.isCurrentlyActive(nowMs))
    assertEquals("Active now", activeWithClockSkew.presenceLabel(nowMs))

    val explicitlyOffline =
      TravelerBadge(uid = "u3", name = "Rohan Tomar", isOnline = false, lastActiveAt = fourMinAgo)
    assertFalse(explicitlyOffline.isCurrentlyActive(nowMs))
    assertEquals("Offline • 4m ago", explicitlyOffline.presenceLabel(nowMs))

    val staleOnline =
      TravelerBadge(uid = "u4", name = "Rohan Tomar", isOnline = true, lastActiveAt = sevenMinAgo)
    assertFalse(staleOnline.isCurrentlyActive(nowMs))
    assertEquals("Offline • 7m ago", staleOnline.presenceLabel(nowMs))
  }

  @Test
  fun playSafetyHelpers_blockFilterReportSanitizationAndDeleteConfirmationWork() {
    val posts =
      listOf(
        CommunityPost(id = "p1", authorId = "me", content = "My post"),
        CommunityPost(id = "p2", authorId = "friend1", content = "Safe post"),
        CommunityPost(id = "p3", authorId = "spammer", content = "Spam link"),
      )
    val visiblePosts =
      com.example.data.model.filterUnblockedCommunityPosts(
        posts = posts,
        blockedUids = setOf("spammer", "me"),
        currentUserId = "me",
      )
    // Own posts stay visible even if uid accidentally listed; blocked user's posts are hidden
    assertEquals(listOf("p1", "p2"), visiblePosts.map { it.id })

    val stories =
      listOf(
        com.example.data.model.TravelStory(id = "s1", authorId = "me", authorName = "Me"),
        com.example.data.model.TravelStory(id = "s2", authorId = "spammer", authorName = "Spammer"),
        com.example.data.model.TravelStory(id = "s3", authorId = "friend1", authorName = "Friend"),
      )
    val visibleStories =
      com.example.data.model.filterUnblockedTravelStories(
        stories = stories,
        blockedUids = setOf("spammer"),
        currentUserId = "me",
      )
    assertEquals(listOf("s1", "s3"), visibleStories.map { it.id })

    assertEquals(
      "Other Safety Concern",
      com.example.data.model.sanitizeContentReportReason("   "),
    )
    assertEquals(
      "Spam or Scam Link",
      com.example.data.model.sanitizeContentReportReason("  Spam or Scam Link  "),
    )

    assertFalse(com.example.data.model.isAccountDeleteConfirmationValid(""))
    assertFalse(com.example.data.model.isAccountDeleteConfirmationValid("del"))
    assertTrue(com.example.data.model.isAccountDeleteConfirmationValid("DELETE"))
    assertTrue(com.example.data.model.isAccountDeleteConfirmationValid("  delete  "))
  }

  @Test
  fun autoCapitalizeFirstLetter_capitalizesFirstNonWhitespaceLetterSafely() {
    assertEquals("", com.example.util.autoCapitalizeFirstLetter(""))
    assertEquals("   ", com.example.util.autoCapitalizeFirstLetter("   "))
    assertEquals("H", com.example.util.autoCapitalizeFirstLetter("h"))
    assertEquals("Goa trip", com.example.util.autoCapitalizeFirstLetter("goa trip"))
    assertEquals("  Hello crew!", com.example.util.autoCapitalizeFirstLetter("  hello crew!"))
    assertEquals("Already Capital", com.example.util.autoCapitalizeFirstLetter("Already Capital"))
    assertEquals("123 roadtrip", com.example.util.autoCapitalizeFirstLetter("123 roadtrip"))
  }

  @Test
  fun userProfileCoverPhotoAndMapPinchZoomStep_workWithinBounds() {
    val defaultProfile = com.example.data.model.UserProfile(uid = "u1", name = "Saurabh")
    assertEquals("", defaultProfile.coverPhotoBase64)
    val withCover = defaultProfile.copy(coverPhotoBase64 = "base64_cover_data")
    assertEquals("base64_cover_data", withCover.coverPhotoBase64)

    val (zoomedIn, previewIn) = com.example.ui.components.computePinchZoomStep(1.50f, currentZoom = 12)
    assertEquals(13, zoomedIn)
    assertTrue(previewIn in 0.75f..1.35f)

    val (zoomedOut, previewOut) = com.example.ui.components.computePinchZoomStep(0.65f, currentZoom = 12)
    assertEquals(11, zoomedOut)
    assertTrue(previewOut in 0.75f..1.35f)

    val (clampedMax, _) = com.example.ui.components.computePinchZoomStep(2.5f, currentZoom = 20)
    assertEquals(com.example.ui.components.MAP_MAX_ZOOM, clampedMax)
    assertEquals(20, com.example.ui.components.MAP_MAX_ZOOM)

    val (zoomedPast17, _) = com.example.ui.components.computePinchZoomStep(1.50f, currentZoom = 17)
    assertEquals(18, zoomedPast17)

    val (clampedMin, _) = com.example.ui.components.computePinchZoomStep(0.4f, currentZoom = 3)
    assertEquals(3, clampedMin)

    // Verify over-zoom parent tile cropping at Z19 and Z20 prevents blank tiles past Z18
    val z18Spec = com.example.ui.components.resolveOverZoomTile(18, 100, 200)
    assertEquals(18, z18Spec.fetchZoom)
    assertEquals(1, z18Spec.subDivisions)

    val z20Spec = com.example.ui.components.resolveOverZoomTile(20, 403, 801)
    assertEquals(18, z20Spec.fetchZoom)
    assertEquals(100, z20Spec.fetchX)
    assertEquals(200, z20Spec.fetchY)
    assertEquals(4, z20Spec.subDivisions)
    assertEquals(3, z20Spec.subX)
    assertEquals(1, z20Spec.subY)

    // Deep zoom scale bar unlocks well below 200m (down to 10m-20m at Z20)
    val (deepScaleLabel, _) = com.example.ui.components.computeScaleBar(lat = 29.1, zoom = 20, maxBarPx = 240f)
    assertTrue("Expected deep zoom scale <= 50 m, got $deepScaleLabel", deepScaleLabel in setOf("5 m", "10 m", "20 m", "50 m"))

    // Radar range formatting
    assertEquals("50 m", com.example.ui.components.formatRadarRangeLabel(48.0))
    assertEquals("1.5 km", com.example.ui.components.formatRadarRangeLabel(1500.0))

    // Zero CartoDB API-key-watermark URLs in any map style
    com.example.ui.components.TraomMapStyle.entries.forEach { style ->
      val urls = com.example.ui.components.buildTileUrlsForStyle(style, zoom = 15, tileX = 23456, tileY = 13579)
      assertTrue(urls.isNotEmpty())
      assertTrue(
        "Style ${style.name} must not use cartocdn.com",
        urls.none { it.contains("cartocdn.com", ignoreCase = true) },
      )
    }
  }

  @Test
  fun legalConsentAndSupportEmail_requireAcceptanceOnFreshInstallAndUseOfficialSupportAddress() {
    assertEquals("support@traom.in", com.example.ui.components.TRAOM_SUPPORT_EMAIL)
    assertTrue(com.example.ui.components.LEGAL_POLICY_VERSION.isNotBlank())
    assertFalse(com.example.ui.components.isLegalConsentVersionCurrent(null))
    assertFalse(com.example.ui.components.isLegalConsentVersionCurrent(""))
    assertFalse(com.example.ui.components.isLegalConsentVersionCurrent("2025.01.v0"))
    assertTrue(
      com.example.ui.components.isLegalConsentVersionCurrent(
        com.example.ui.components.LEGAL_POLICY_VERSION,
      )
    )
  }

  @Test
  fun followerGroupInviteFilter_onlyShowsFollowersAndSupportsFallbackAndSearch() {
    val nowMs = 1_760_000_000_000L
    val recentTs = com.google.firebase.Timestamp(java.util.Date(nowMs - 30_000L))

    assertEquals("alice_bob", com.example.data.model.buildFollowDocId(" alice ", " bob "))

    val travelers =
      listOf(
        TravelerBadge(uid = "me", name = "Saurabh", isOnline = true, lastActiveAt = recentTs),
        TravelerBadge(uid = "f1", name = "Rohan Tomar", status = "Mountain lover", isOnline = false),
        TravelerBadge(uid = "f2", name = "Ananya", status = "Goa trips", isOnline = true, lastActiveAt = recentTs),
        TravelerBadge(uid = "stranger", name = "Random Stranger", status = "Exploring", isOnline = true, lastActiveAt = recentTs),
        TravelerBadge(uid = "blocked_f", name = "Blocked Follower", status = "Spam", isOnline = false),
      )
    val myFollowers =
      listOf(
        com.example.data.model.UserFollow(followerUid = "f1", followingUid = "me", followerName = "Rohan Tomar", followingName = "Saurabh"),
        com.example.data.model.UserFollow(followerUid = "f2", followingUid = "me", followerName = "Ananya", followingName = "Saurabh"),
        // Follower without discoverable TravelerBadge still appears via fallback name
        com.example.data.model.UserFollow(followerUid = "private_f", followingUid = "me", followerName = "Vikram Dev", followingName = "Saurabh"),
        com.example.data.model.UserFollow(followerUid = "blocked_f", followingUid = "me", followerName = "Blocked Follower", followingName = "Saurabh"),
        com.example.data.model.UserFollow(followerUid = "already_in", followingUid = "me", followerName = "Already Member", followingName = "Saurabh"),
      )

    val invitable =
      com.example.data.model.filterInvitableFollowers(
        currentUserId = "me",
        myFollowers = myFollowers,
        travelers = travelers,
        blockedUids = setOf("blocked_f"),
        excludeMemberUids = setOf("already_in"),
        query = "",
        nowMillis = nowMs,
      )

    // Stranger, self, blocked follower, and existing member are strictly excluded; online Ananya sorts first
    assertEquals(listOf("f2", "f1", "private_f"), invitable.map { it.uid })
    assertEquals("Vikram Dev", invitable.last().name)
    assertEquals("VD", invitable.last().avatarInitials)

    // Search narrows strictly within followers
    val searched =
      com.example.data.model.filterInvitableFollowers(
        currentUserId = "me",
        myFollowers = myFollowers,
        travelers = travelers,
        blockedUids = setOf("blocked_f"),
        excludeMemberUids = setOf("already_in"),
        query = "rohan",
        nowMillis = nowMs,
      )
    assertEquals(listOf("f1"), searched.map { it.uid })

    // Discoverable list excludes self and blocked users, includes non-followers for Find People tab
    val discoverable =
      com.example.data.model.filterDiscoverableForFollow(
        currentUserId = "me",
        travelers = travelers,
        blockedUids = setOf("blocked_f"),
        query = "",
        nowMillis = nowMs,
      )
    assertTrue("Discoverable Find tab must include strangers so users can follow them", discoverable.any { it.uid == "stranger" })
    assertFalse(discoverable.any { it.uid == "me" || it.uid == "blocked_f" })
  }

  @Test
  fun parseInviteCodeFromDeepLinkString_parsesCustomSchemeHttpsAndRejectsInvalidUrls() {
    assertEquals(
      "https://traom.in/join?code=TRM8A4C2",
      com.example.ui.components.buildTripInviteDeepLink(" trm8a4c2 "),
    )
    assertEquals(
      "TRM8A4C2",
      com.example.ui.components.parseInviteCodeFromDeepLinkString("https://traom.in/join?code=trm8a4c2"),
    )
    assertEquals(
      "TRM8A4C2",
      com.example.ui.components.parseInviteCodeFromDeepLinkString("https://www.traom.in/join?code=trm8a4c2"),
    )
    assertEquals(
      "TRM9B7K3",
      com.example.ui.components.parseInviteCodeFromDeepLinkString("traom://join?code=TRM9B7K3"),
    )
    assertEquals(
      "TRM5X2Q9",
      com.example.ui.components.parseInviteCodeFromDeepLinkString("https://traom.in/join/trm5x2q9?src=whatsapp"),
    )
    assertEquals(
      "TRM4D8P1",
      com.example.ui.components.parseInviteCodeFromDeepLinkString("traom://join/TRM4D8P1"),
    )
    assertNull(com.example.ui.components.parseInviteCodeFromDeepLinkString("https://example.com/join?code=TRM8A4C2"))
    assertNull(com.example.ui.components.parseInviteCodeFromDeepLinkString("https://traom.in/join?code=AB"))
    assertNull(com.example.ui.components.parseInviteCodeFromDeepLinkString(null))
  }

  @Test
  fun buildUpiPaymentQueryParams_omitsBogusTrForP2pAndPreservesMerchantQrParams() {
    // 1. Personal P2P VPA must NOT contain bogus merchant-only `tr` or `mc`
    val p2p =
      com.example.ui.screens.buildUpiPaymentQueryParams(
        payeeUpiId = "8433412947@ptyes",
        payeeName = "Saurabh Tomar",
        amount = 500.0,
        currencyCode = "INR",
        note = "Manali Cafe Split",
      )
    assertEquals("8433412947@ptyes", p2p["pa"])
    assertEquals("Saurabh Tomar", p2p["pn"])
    assertEquals("500.00", p2p["am"])
    assertEquals("INR", p2p["cu"])
    assertEquals("Manali Cafe Split", p2p["tn"])
    assertFalse("P2P URI must not inject merchant-only tr param", p2p.containsKey("tr"))
    assertFalse("P2P URI must not inject mc param", p2p.containsKey("mc"))

    // 2. Zero amount omits `am`
    val noAmount =
      com.example.ui.screens.buildUpiPaymentQueryParams(
        payeeUpiId = "friend@ybl",
        payeeName = "Friend",
        amount = 0.0,
      )
    assertFalse(noAmount.containsKey("am"))

    // 3. Personal QR with mc=0000 is not a verified merchant QR
    assertFalse(
      com.example.ui.screens.isVerifiedMerchantQrUri(
        "upi://pay?pa=8433412947@ptyes&pn=Saurabh&mc=0000&cu=INR"
      )
    )

    // 4. Genuine merchant QR preserves mc/orgid/mode and adds amount cleanly without bogus tr
    val merchantRaw =
      "upi://pay?pa=cafehimalaya@okaxis&pn=Cafe+Himalaya&mc=5812&orgid=159761&mode=02&cu=INR"
    assertTrue(com.example.ui.screens.isVerifiedMerchantQrUri(merchantRaw))
    val merchantParams =
      com.example.ui.screens.buildUpiPaymentQueryParams(
        payeeUpiId = "cafehimalaya@okaxis",
        payeeName = "Cafe Himalaya",
        amount = 3500.0,
        currencyCode = "INR",
        note = "Dinner",
        rawQrUri = merchantRaw,
      )
    assertEquals("5812", merchantParams["mc"])
    assertEquals("159761", merchantParams["orgid"])
    assertEquals("02", merchantParams["mode"])
    assertEquals("3500.00", merchantParams["am"])
    assertEquals("Dinner", merchantParams["tn"])
    assertFalse(merchantParams.containsKey("tr"))

    // 5. Cryptographically signed merchant QR preserves signature and does not mutate tn
    val signedRaw =
      "upi://pay?pa=hotel@icici&pn=Mountain+Inn&mc=7011&am=4200.00&tn=Room101&sign=MEUCIQDemoSig"
    assertTrue(com.example.ui.screens.isVerifiedMerchantQrUri(signedRaw))
    val signedParams =
      com.example.ui.screens.buildUpiPaymentQueryParams(
        payeeUpiId = "hotel@icici",
        payeeName = "Mountain Inn",
        amount = 4200.0,
        note = "Overridden Note",
        rawQrUri = signedRaw,
      )
    assertEquals("MEUCIQDemoSig", signedParams["sign"])
    assertEquals("Room101", signedParams["tn"])
    assertEquals("4200.00", signedParams["am"])
  }

  @Test
  fun simplifiedTransfersAndHisaabSummary_minimizeTransfersAndIncludeMemberUpis() {
    val trip =
      com.example.data.model.Trip(
        id = "trip_manali",
        name = "Manali Roadtrip",
        destination = "Manali",
        startDate = "10 Dec",
        endDate = "14 Dec",
        currency = "INR",
        memberUids = listOf("u_me", "u_rohan", "u_priya"),
      )
    val expenses =
      listOf(
        // Rohan paid 1500 split among all 3 -> each share 500 -> Rohan +1000, Me -500, Priya -500
        com.example.data.model.TripExpense(
          id = "e1",
          tripId = "trip_manali",
          title = "Hotel Booking",
          category = "Stay",
          amount = 1500.0,
          paidByUid = "u_rohan",
          paidByName = "Rohan",
          splitAmongUids = listOf("u_me", "u_rohan", "u_priya"),
        ),
        // Priya paid 400 split ONLY between Me & Priya -> each share 200 -> Priya +200, Me -200
        // Combined nets: Rohan +1000, Priya -300, Me -700
        com.example.data.model.TripExpense(
          id = "e2",
          tripId = "trip_manali",
          title = "Cafe Coffee",
          category = "Food",
          amount = 400.0,
          paidByUid = "u_priya",
          paidByName = "Priya",
          splitAmongUids = listOf("u_me", "u_priya"),
        ),
      )
    val travelers =
      listOf(
        com.example.data.model.TravelerBadge(uid = "u_me", name = "Saurabh"),
        com.example.data.model.TravelerBadge(uid = "u_rohan", name = "Rohan"),
        com.example.data.model.TravelerBadge(uid = "u_priya", name = "Priya"),
      )
    val upiMap =
      mapOf(
        "u_rohan" to "rohan@okaxis",
        "u_priya" to "priya@ybl",
      )

    val settlements =
      com.example.ui.viewmodel.computeTripSettlements(
        trip = trip,
        expenses = expenses,
        walletTransactions = emptyList(),
        travelers = travelers,
        currentUserId = "u_me",
        memberUpiMap = upiMap,
      )
    val rohan = settlements.first { it.uid == "u_rohan" }
    val priya = settlements.first { it.uid == "u_priya" }
    val me = settlements.first { it.uid == "u_me" }

    assertEquals("rohan@okaxis", rohan.upiId)
    assertEquals("priya@ybl", priya.upiId)
    assertEquals(1000.0, rohan.netBalance, 0.01)
    assertEquals(-300.0, priya.netBalance, 0.01)
    assertEquals(-700.0, me.netBalance, 0.01)

    val transfers = com.example.ui.screens.computeSimplifiedTransfers(settlements)
    assertEquals(2, transfers.size)
    assertEquals("u_me", transfers[0].fromUid)
    assertEquals("u_rohan", transfers[0].toUid)
    assertEquals("rohan@okaxis", transfers[0].toUpiId)
    assertEquals(700.0, transfers[0].amount, 0.01)

    assertEquals("u_priya", transfers[1].fromUid)
    assertEquals("u_rohan", transfers[1].toUid)
    assertEquals(300.0, transfers[1].amount, 0.01)

    val summary =
      com.example.ui.screens.buildTripHisaabSummaryText(
        trip = trip,
        expenses = expenses,
        settlements = settlements,
        transfers = transfers,
      )
    assertTrue(summary.contains("Manali Roadtrip"))
    assertTrue(summary.contains("rohan@okaxis"))
    assertTrue(summary.contains("Hotel Booking"))
    assertTrue(summary.contains("Cafe Coffee"))
    assertTrue(summary.contains("split 2 ways"))

    // All-settled produces zero transfers
    val settledList =
      listOf(
        com.example.data.model.MemberSettlement(uid = "a", name = "A", netBalance = 0.0),
        com.example.data.model.MemberSettlement(uid = "b", name = "B", netBalance = 0.0),
      )
    assertTrue(com.example.ui.screens.computeSimplifiedTransfers(settledList).isEmpty())
  }

  @Test
  fun directUpiLaunchAndMobileExtraction_preventsGalleryQrErrorForPersonalVpas() {
    // 1. Personal/P2P VPA entered manually -> always direct app launch (even for ₹1)
    assertTrue(com.example.ui.screens.shouldUseDirectUpiAppLaunch("8433412947@ptyes", ""))
    assertTrue(com.example.ui.screens.shouldUseDirectUpiAppLaunch("rohan@okaxis", ""))
    assertTrue(com.example.ui.screens.shouldUseDirectUpiAppLaunch("", ""))

    // 2. Personal scanned QR (mc=0000, no sign) -> direct app launch
    assertTrue(
      com.example.ui.screens.shouldUseDirectUpiAppLaunch(
        payeeUpiId = "8433412947@ptyes",
        rawQrUri = "upi://pay?pa=8433412947@ptyes&pn=Saurabh&mc=0000&cu=INR",
      )
    )

    // 3. Unsigned merchant QR (no cryptographic sign) -> direct app launch to avoid gallery-QR blocker
    assertTrue(
      com.example.ui.screens.shouldUseDirectUpiAppLaunch(
        payeeUpiId = "cafehimalaya@okaxis",
        rawQrUri = "upi://pay?pa=cafehimalaya@okaxis&mc=5812&orgid=159761&cu=INR",
      )
    )

    // 4. Cryptographically signed merchant QR matching the same VPA -> intent allowed
    val signedMerchantQr =
      "upi://pay?pa=hotel@icici&pn=Mountain+Inn&mc=7011&am=4200.00&tn=Room101&sign=MEUCIQDemoSig"
    assertTrue(com.example.ui.screens.isSignedMerchantQrUri(signedMerchantQr, "hotel@icici"))
    assertFalse(
      com.example.ui.screens.shouldUseDirectUpiAppLaunch(
        payeeUpiId = "hotel@icici",
        rawQrUri = signedMerchantQr,
      )
    )
    // If user edits the VPA away from the signed QR's VPA, fall back safely to direct launch
    assertTrue(
      com.example.ui.screens.shouldUseDirectUpiAppLaunch(
        payeeUpiId = "other@ybl",
        rawQrUri = signedMerchantQr,
      )
    )

    // 5. Mobile number extraction from phone-based VPAs
    assertEquals("8433412947", com.example.ui.screens.extractMobileFromUpiId("8433412947@ptyes"))
    assertEquals("8433412947", com.example.ui.screens.extractMobileFromUpiId("918433412947@ybl"))
    assertNull(com.example.ui.screens.extractMobileFromUpiId("rohan@okaxis"))
    assertNull(com.example.ui.screens.extractMobileFromUpiId("1234567890@ybl"))
  }

  @Test
  fun coverPhotoPositionCropMath_clampsPanAndMapsTopCenterBottomAccurately() {
    // Portrait photo (1000 x 2000) placed inside wide 2.5:1 cover frame (1000 x 400)
    val (maxX1, maxY1) =
      com.example.ui.components.computeCoverMaxPanOffsets(
        imageWidth = 1000f,
        imageHeight = 2000f,
        frameWidth = 1000f,
        frameHeight = 400f,
        zoom = 1.0f,
      )
    assertEquals(0f, maxX1, 0.01f)
    assertEquals(800f, maxY1, 0.01f)

    // Panning to Top (+maxY) maps exactly to y = 0..400 of source image
    val topCrop =
      com.example.ui.components.computeCoverCropBounds(
        imageWidth = 1000,
        imageHeight = 2000,
        frameWidth = 1000f,
        frameHeight = 400f,
        zoom = 1.0f,
        offsetX = 0f,
        offsetY = 9999f, // over-dragged -> clamped to Top
      )
    assertEquals(0, topCrop.left)
    assertEquals(0, topCrop.top)
    assertEquals(1000, topCrop.right)
    assertEquals(400, topCrop.bottom)

    // Center (0, 0) maps to y = 800..1200
    val centerCrop =
      com.example.ui.components.computeCoverCropBounds(
        imageWidth = 1000,
        imageHeight = 2000,
        frameWidth = 1000f,
        frameHeight = 400f,
        zoom = 1.0f,
        offsetX = 0f,
        offsetY = 0f,
      )
    assertEquals(800, centerCrop.top)
    assertEquals(1200, centerCrop.bottom)

    // Bottom (-maxY) maps to y = 1600..2000
    val bottomCrop =
      com.example.ui.components.computeCoverCropBounds(
        imageWidth = 1000,
        imageHeight = 2000,
        frameWidth = 1000f,
        frameHeight = 400f,
        zoom = 1.0f,
        offsetX = 0f,
        offsetY = -9999f,
      )
    assertEquals(1600, bottomCrop.top)
    assertEquals(2000, bottomCrop.bottom)

    // Zooming to 2.0x halves the visible source crop window cleanly
    val zoomedCrop =
      com.example.ui.components.computeCoverCropBounds(
        imageWidth = 1000,
        imageHeight = 2000,
        frameWidth = 1000f,
        frameHeight = 400f,
        zoom = 2.0f,
        offsetX = 0f,
        offsetY = 0f,
      )
    assertEquals(500, zoomedCrop.width)
    assertEquals(200, zoomedCrop.height)
  }

  @Test
  fun pollVotesHelpers_handleMultiUserVotingVoteSwitchingAndMalformedEntries() {
    val step1 =
      com.example.data.model.buildUpdatedPollVotes(
        existingVotes = emptyList(),
        voterUid = "uid_alice",
        optionIndex = 0,
        optionCount = 3,
      )
    val step2 =
      com.example.data.model.buildUpdatedPollVotes(
        existingVotes = step1,
        voterUid = "uid_bob",
        optionIndex = 2,
        optionCount = 3,
      )
    val step3 =
      com.example.data.model.buildUpdatedPollVotes(
        existingVotes = step2 + listOf("malformed_entry", "uid_bad::99", "uid_neg::-1"),
        voterUid = "uid_alice",
        optionIndex = 1,
        optionCount = 3,
      )
    val parsed = com.example.data.model.parsePollVotesMap(step3, optionCount = 3)
    assertEquals(2, parsed.size)
    assertEquals(1, parsed["uid_alice"])
    assertEquals(2, parsed["uid_bob"])
  }

  @Test
  fun filterWalletExpenses_filtersByCategoryAndSearchQueryAcrossTitlePayerAndCategory() {
    val expenses =
      listOf(
        com.example.data.model.TripExpense(
          id = "e1",
          title = "Beach Shack Dinner",
          category = "Food",
          amount = 1800.0,
          paidByName = "Rahul",
        ),
        com.example.data.model.TripExpense(
          id = "e2",
          title = "Boutique Villa Stay",
          category = "Stay",
          amount = 6500.0,
          paidByName = "Priya",
        ),
        com.example.data.model.TripExpense(
          id = "e3",
          title = "Scooter Fuel & Rental",
          category = "Travel",
          amount = 1200.0,
          paidByName = "Rahul",
        ),
      )

    val foodOnly = com.example.ui.screens.filterWalletExpenses(expenses, query = "", category = "Food")
    assertEquals(1, foodOnly.size)
    assertEquals("e1", foodOnly.first().id)

    val rahulBills = com.example.ui.screens.filterWalletExpenses(expenses, query = "rahul", category = "All")
    assertEquals(2, rahulBills.size)

    val stayVilla = com.example.ui.screens.filterWalletExpenses(expenses, query = "villa", category = "Stay")
    assertEquals(1, stayVilla.size)
    assertEquals("e2", stayVilla.first().id)

    val mismatch = com.example.ui.screens.filterWalletExpenses(expenses, query = "villa", category = "Food")
    assertTrue(mismatch.isEmpty())
  }

  @Test
  fun inferExpenseCategoryFromTitle_detectsFoodStayTravelActivityAndFallbackOther() {
    assertEquals("Food", com.example.ui.screens.inferExpenseCategoryFromTitle("Breakfast & Coffee"))
    assertEquals("Food", com.example.ui.screens.inferExpenseCategoryFromTitle("Evening Chai & Maggi"))
    assertEquals("Stay", com.example.ui.screens.inferExpenseCategoryFromTitle("Riverside Cottage Night 1"))
    assertEquals("Travel", com.example.ui.screens.inferExpenseCategoryFromTitle("Cab to Manali + Petrol"))
    assertEquals("Activity", com.example.ui.screens.inferExpenseCategoryFromTitle("River Rafting Pass"))
    assertEquals("Other", com.example.ui.screens.inferExpenseCategoryFromTitle("Group Miscellaneous"))
    assertEquals("Other", com.example.ui.screens.inferExpenseCategoryFromTitle("   "))
  }

  @Test
  fun validatePayAndSplitInputs_requiresPositiveAmountAndNonBlankNote() {
    assertNotNull(com.example.ui.screens.validatePayAndSplitInputs("", "Dinner"))
    assertNotNull(com.example.ui.screens.validatePayAndSplitInputs("0", "Dinner"))
    assertNotNull(com.example.ui.screens.validatePayAndSplitInputs("abc", "Dinner"))
    assertNotNull(com.example.ui.screens.validatePayAndSplitInputs("500", ""))
    assertNotNull(com.example.ui.screens.validatePayAndSplitInputs("500", "   "))
    assertNull(com.example.ui.screens.validatePayAndSplitInputs("500", "Dinner at Shack"))
    assertNull(com.example.ui.screens.validatePayAndSplitInputs("249.50", "Chai"))
    // When scanned QR already provides payee details, blank note must NOT block launching UPI payment
    assertNull(com.example.ui.screens.validatePayAndSplitInputs("100", "", hasScannedQrPayee = true))
    assertNotNull(com.example.ui.screens.validatePayAndSplitInputs("", "", hasScannedQrPayee = true))
  }

  @Test
  fun buildUpiPaymentQueryParams_preservesPlusCharsInBase64MerchantSignature() {
    val rawSigned =
      "upi://pay?pa=shop@icici&pn=Chai+House&mc=5812&sign=MEUCIQ+abc+def==&cu=INR"
    val params =
      com.example.ui.screens.buildUpiPaymentQueryParams(
        payeeUpiId = "shop@icici",
        payeeName = "Chai House",
        amount = 150.0,
        rawQrUri = rawSigned,
      )
    assertEquals("MEUCIQ+abc+def==", params["sign"])
    assertEquals("150.00", params["am"])
    assertEquals("5812", params["mc"])
  }

  @Test
  fun buildUpiPaymentUriString_preservesSignedQrVerbatimAndKeepsUnencodedAtInPa() {
    // 1. Dynamic signed merchant QR stays 100% byte-for-byte identical
    val dynamicSigned =
      "upi://pay?pa=hotel@icici&pn=Mountain+Inn&mc=7011&am=4200.00&tn=Room%20101&cu=INR&sign=MEUCIQ+abc/def%3D%3D"
    assertEquals(
      dynamicSigned,
      com.example.ui.screens.buildUpiPaymentUriString(
        payeeUpiId = "hotel@icici",
        payeeName = "Changed Name",
        amount = 999.0,
        note = "Changed Note",
        rawQrUri = dynamicSigned,
      ),
    )

    // 2. Static signed merchant QR (no am=) keeps original bytes untouched and appends am= only
    val staticSigned =
      "upi://pay?pa=shop@icici&pn=Chai+House&mc=5812&cu=INR&sign=MEUCIQ+xyz=="
    assertEquals(
      "$staticSigned&am=150.00",
      com.example.ui.screens.buildUpiPaymentUriString(
        payeeUpiId = "shop@icici",
        payeeName = "Chai House",
        amount = 150.0,
        note = "Tea",
        rawQrUri = staticSigned,
      ),
    )

    // 3. PSP-specific signed scheme normalizes to upi:// while preserving exact query string
    val phonePeSigned =
      "phonepe://pay?pa=cafe@ybl&pn=Hill+Cafe&mc=5812&sign=SIG+123=="
    assertEquals(
      "upi://pay?pa=cafe@ybl&pn=Hill+Cafe&mc=5812&sign=SIG+123==&am=250.00&cu=INR",
      com.example.ui.screens.buildUpiPaymentUriString(
        payeeUpiId = "cafe@ybl",
        payeeName = "Hill Cafe",
        amount = 250.0,
        rawQrUri = phonePeSigned,
      ),
    )

    // 4. Unsigned personal VPA keeps '@' unencoded in pa= and uses %20 for spaces
    val unsigned =
      com.example.ui.screens.buildUpiPaymentUriString(
        payeeUpiId = "8433412947@ptyes",
        payeeName = "Saurabh Tomar",
        amount = 500.0,
        note = "Cafe Split",
      )
    assertTrue(unsigned.contains("pa=8433412947@ptyes"))
    assertFalse(unsigned.contains("%40"))
    assertTrue(unsigned.contains("pn=Saurabh%20Tomar"))
    assertTrue(unsigned.contains("am=500.00"))
    assertFalse(unsigned.contains("tr="))
  }

  @Test
  fun resolveUpiQrLaunchStrategy_routesPersonalUpTo2kAndAllMerchantsToDirectIntent() {
    assertEquals(
      com.example.ui.screens.UpiQrLaunchStrategy.APP_ONLY_OPEN,
      com.example.ui.screens.resolveUpiQrLaunchStrategy("", "", 500.0),
    )
    // Personal QR (e.g., 8433412947@ptyes with mc=0000) up to ₹2,000 -> direct upi://pay intent
    assertEquals(
      com.example.ui.screens.UpiQrLaunchStrategy.PERSONAL_UPI_INTENT_UP_TO_2K,
      com.example.ui.screens.resolveUpiQrLaunchStrategy(
        payeeUpiId = "8433412947@ptyes",
        rawQrUri = "upi://pay?pa=8433412947@ptyes&pn=Saurabh+Tomar&mc=0000&cu=INR",
        amount = 1.0,
      ),
    )
    assertEquals(
      com.example.ui.screens.UpiQrLaunchStrategy.PERSONAL_UPI_INTENT_UP_TO_2K,
      com.example.ui.screens.resolveUpiQrLaunchStrategy("rohan@okaxis", "", 2000.0),
    )
    // Personal QR above ₹2,000 -> auto-fallback to copy mobile/UPI & open app directly (no ₹2,000 limit)
    assertEquals(
      com.example.ui.screens.UpiQrLaunchStrategy.PERSONAL_COPY_AND_OPEN,
      com.example.ui.screens.resolveUpiQrLaunchStrategy(
        payeeUpiId = "8433412947@ptyes",
        rawQrUri = "upi://pay?pa=8433412947@ptyes&pn=Saurabh+Tomar&mc=0000&cu=INR",
        amount = 2001.0,
      ),
    )
    assertEquals(
      com.example.ui.screens.UpiQrLaunchStrategy.PERSONAL_COPY_AND_OPEN,
      com.example.ui.screens.resolveUpiQrLaunchStrategy("rohan@okaxis", "", 5000.0),
    )
    // Verified merchant QRs -> direct upi://pay intent even for amounts over ₹2,000
    assertEquals(
      com.example.ui.screens.UpiQrLaunchStrategy.MERCHANT_UPI_INTENT,
      com.example.ui.screens.resolveUpiQrLaunchStrategy(
        payeeUpiId = "cafehimalaya@okaxis",
        rawQrUri = "upi://pay?pa=cafehimalaya@okaxis&mc=5812&orgid=159761&cu=INR",
        amount = 15000.0,
      ),
    )
    assertEquals(
      com.example.ui.screens.UpiQrLaunchStrategy.MERCHANT_UPI_INTENT,
      com.example.ui.screens.resolveUpiQrLaunchStrategy("paytmqr28100505@paytm", "", 8500.0),
    )
    assertEquals(
      com.example.ui.screens.UpiQrLaunchStrategy.MERCHANT_UPI_INTENT,
      com.example.ui.screens.resolveUpiQrLaunchStrategy("Q482910342@ybl", "", 4200.0),
    )
    assertEquals(
      com.example.ui.screens.UpiQrLaunchStrategy.MERCHANT_UPI_INTENT,
      com.example.ui.screens.resolveUpiQrLaunchStrategy("gpay-11223344@okbizaxis", "", 3000.0),
    )
    assertEquals(
      com.example.ui.screens.UpiQrLaunchStrategy.MERCHANT_UPI_INTENT,
      com.example.ui.screens.resolveUpiQrLaunchStrategy("bharatpe.90012345@fbpe", "", 6000.0),
    )
  }

  @Test
  fun storyVideoTrimBounds_clampsWithinDurationMinAndMaxAndFormatsTime() {
    val full = com.example.util.clampVideoTrimBounds(0L, 45_000L, totalDurationMs = 45_000L)
    assertEquals(0L, full.startMs)
    assertEquals(45_000L, full.endMs)
    assertFalse(com.example.util.isVideoTrimmed(full.startMs, full.endMs, 45_000L))

    val trimmed = com.example.util.clampVideoTrimBounds(5_000L, 20_000L, totalDurationMs = 45_000L)
    assertEquals(5_000L, trimmed.startMs)
    assertEquals(20_000L, trimmed.endMs)
    assertEquals(15_000L, trimmed.durationMs)
    assertTrue(com.example.util.isVideoTrimmed(trimmed.startMs, trimmed.endMs, 45_000L))

    // Enforce minimum 2s clip length
    val tooShort = com.example.util.clampVideoTrimBounds(10_000L, 10_500L, totalDurationMs = 45_000L)
    assertEquals(2_000L, tooShort.durationMs)

    // Enforce maximum 60s clip length
    val tooLong = com.example.util.clampVideoTrimBounds(0L, 120_000L, totalDurationMs = 120_000L)
    assertEquals(60_000L, tooLong.durationMs)
    assertTrue(com.example.util.isVideoTrimmed(tooLong.startMs, tooLong.endMs, 120_000L))

    assertEquals("0:05", com.example.util.formatVideoTrimTime(5_000L))
    assertEquals("1:05", com.example.util.formatVideoTrimTime(65_000L))
  }

  @Test
  fun exploreAutoRefreshShuffle_preservesAllDestinationsAndVariesOrderAcrossSeeds() {
    val firstOrder = com.example.ui.screens.shuffleExploreDestinations(com.example.ui.screens.EXPLORE_DESTINATIONS, seed = 101)
    val secondOrder = com.example.ui.screens.shuffleExploreDestinations(com.example.ui.screens.EXPLORE_DESTINATIONS, seed = 202)
    assertEquals(com.example.ui.screens.EXPLORE_DESTINATIONS.size, firstOrder.size)
    assertEquals(firstOrder.map { it.id }.toSet(), secondOrder.map { it.id }.toSet())
    assertTrue(firstOrder.map { it.id } != secondOrder.map { it.id })
  }

  @Test
  fun tripSummaryText_usesPureEnglishWithoutHindiWords() {
    val trip =
      com.example.data.model.Trip(
        id = "trip_goa",
        name = "Goa Weekend",
        destination = "Goa",
        currency = "INR",
      )
    val text = com.example.ui.screens.buildTripSummaryText(trip, emptyList(), emptyList(), emptyList())
    assertTrue(text.contains("Trip Expense Summary"))
    assertFalse(text.contains("Hisaab", ignoreCase = true))
  }

  @Test
  fun storyActivityPrivacy_allowsOnlyStoryAuthorAndBlocksOtherUsers() {
    assertTrue(com.example.ui.screens.canViewStoryActivity("uid_author", "uid_author"))
    assertFalse(com.example.ui.screens.canViewStoryActivity("uid_author", "uid_viewer"))
    assertFalse(com.example.ui.screens.canViewStoryActivity("", "uid_viewer"))
    assertFalse(com.example.ui.screens.canViewStoryActivity("uid_author", ""))
    assertFalse(com.example.ui.screens.canViewStoryActivity("", ""))
    assertTrue(com.example.ui.screens.SHARED_WALLET_COMING_SOON)
    assertTrue(com.example.ui.screens.shouldPromptEnableDeviceLocation(isTripActive = true, isDeviceLocationEnabled = false))
    assertFalse(com.example.ui.screens.shouldPromptEnableDeviceLocation(isTripActive = true, isDeviceLocationEnabled = true))
    assertFalse(com.example.ui.screens.shouldPromptEnableDeviceLocation(isTripActive = false, isDeviceLocationEnabled = false))
  }

  @Test
  fun expensesDashboardHelpers_blankAndPopulatedBreakdownCrewAndPayerFilter() {
    val crew =
      listOf(
        com.example.ui.screens.CrewMemberOption(uid = "u_me", name = "You"),
        com.example.ui.screens.CrewMemberOption(uid = "u_piyush", name = "Piyush Kumar"),
        com.example.ui.screens.CrewMemberOption(uid = "u_karan", name = "Karan Patel"),
      )

    // Blank state: all category totals 0 and every crew member listed with ₹0, 0 bills, 0%
    val blankCategories = com.example.ui.screens.computeCategoryBreakdown(emptyList())
    assertTrue(blankCategories.all { it.amount == 0.0 && it.fraction == 0f })

    val blankCrew =
      com.example.ui.screens.computeCrewContributions(
        crewMembers = crew,
        expenses = emptyList(),
        currentUserId = "u_me",
        currentUserName = "Rohan Tomar",
      )
    assertEquals(3, blankCrew.size)
    assertTrue(blankCrew.all { it.totalPaid == 0.0 && it.billCount == 0 && it.percentInt == 0 })
    assertEquals("Rohan • You", blankCrew.first { it.isCurrentUser }.shortName)

    // Populated state
    val expenses =
      listOf(
        TripExpense(id = "e1", title = "Hotel Gauri", category = "Stay", amount = 2500.0, paidByUid = "u_me", paidByName = "Rohan Tomar"),
        TripExpense(id = "e2", title = "Jeep to Kedarnath", category = "Travel", amount = 1000.0, paidByUid = "u_piyush", paidByName = "Piyush Kumar"),
        TripExpense(id = "e3", title = "Dinner", category = "Food", amount = 500.0, paidByUid = "u_piyush", paidByName = "Piyush Kumar"),
      )
    val categories = com.example.ui.screens.computeCategoryBreakdown(expenses)
    assertEquals(2500.0, categories.first { it.category == "Stay" }.amount, 0.01)
    assertEquals(1000.0, categories.first { it.category == "Travel" }.amount, 0.01)
    assertEquals(500.0, categories.first { it.category == "Food" }.amount, 0.01)
    assertEquals(0.0, categories.first { it.category == "Other" }.amount, 0.01)

    val populatedCrew =
      com.example.ui.screens.computeCrewContributions(
        crewMembers = crew,
        expenses = expenses,
        currentUserId = "u_me",
        currentUserName = "Rohan Tomar",
      )
    assertEquals("u_me", populatedCrew[0].uid)
    assertEquals(63, populatedCrew[0].percentInt)
    assertEquals("u_piyush", populatedCrew[1].uid)
    assertEquals(2, populatedCrew[1].billCount)
    assertEquals("u_karan", populatedCrew[2].uid)
    assertEquals(0, populatedCrew[2].percentInt)

    // Filter by payer + category + query
    val byPiyush = com.example.ui.screens.filterExpensesWithPayer(expenses, "", "All", "u_piyush")
    assertEquals(2, byPiyush.size)
    val byPiyushTravel = com.example.ui.screens.filterExpensesWithPayer(expenses, "jeep", "Travel", "u_piyush")
    assertEquals(1, byPiyushTravel.size)
    assertEquals("e2", byPiyushTravel[0].id)
  }

  @Test
  fun tripSchedulePhase_classifiesOngoingUpcomingAndCompletedTripsAccurately() {
    val tz = java.util.TimeZone.getTimeZone("Asia/Kolkata")
    val nov24Cal =
      java.util.Calendar.getInstance(tz).apply {
        clear()
        set(2026, java.util.Calendar.NOVEMBER, 24, 14, 30, 0)
      }
    val nowMs = nov24Cal.timeInMillis

    val ongoingTrip = Trip(id = "t1", name = "Kedarnath", startDate = "Nov 24", endDate = "Nov 26", status = "active")
    val upcomingTrip = Trip(id = "t2", name = "Manali", startDate = "Nov 28", endDate = "Nov 30", status = "active")
    val tomorrowTrip = Trip(id = "t3", name = "Rishikesh", startDate = "Nov 25", endDate = "Nov 27", status = "active")
    val nextYearTrip = Trip(id = "t4", name = "Goa NYE", startDate = "Jan 05", endDate = "Jan 09", status = "active")
    val completedTrip = Trip(id = "t5", name = "Shimla", startDate = "Nov 28", endDate = "Nov 30", status = "completed")

    assertEquals(TripSchedulePhase.ACTIVE, ongoingTrip.schedulePhase(nowMs, tz))
    assertEquals(TripSchedulePhase.UPCOMING, upcomingTrip.schedulePhase(nowMs, tz))
    assertEquals(4, upcomingTrip.daysUntilStart(nowMs, tz))
    assertEquals("Upcoming • In 4 days", upcomingTrip.upcomingBadgeLabel(nowMs, tz))
    assertEquals("Upcoming • Tomorrow", tomorrowTrip.upcomingBadgeLabel(nowMs, tz))
    assertEquals(TripSchedulePhase.UPCOMING, nextYearTrip.schedulePhase(nowMs, tz))
    assertEquals(TripSchedulePhase.COMPLETED, completedTrip.schedulePhase(nowMs, tz))
  }

  @Test
  fun tripDeparturePlan_transfersOwnershipToCoAdminOrNextActiveMemberAndDeletesSoloTrip() {
    // Case 1: Creator departs with 3 friends and NO co-admin -> transfers Owner + Admin to first remaining member
    val groupNoCoAdmin =
      Trip(
        id = "trip_1",
        createdBy = "u_alice",
        memberUids = listOf("u_alice", "u_bob", "u_charlie", "u_dave"),
        adminUids = listOf("u_alice"),
      )
    val plan1 = groupNoCoAdmin.computeDeparturePlan("u_alice")
    assertFalse(plan1.shouldDeleteTrip)
    assertEquals("u_bob", plan1.nextOwnerUid)
    assertEquals(listOf("u_bob", "u_charlie", "u_dave"), plan1.updatedMemberUids)
    assertEquals(listOf("u_bob"), plan1.updatedAdminUids)

    // Case 2: Creator departs when Charlie is already Co-Admin -> promotes Co-Admin Charlie first
    val groupWithCoAdmin =
      Trip(
        id = "trip_2",
        createdBy = "u_alice",
        memberUids = listOf("u_alice", "u_bob", "u_charlie", "u_dave"),
        adminUids = listOf("u_alice", "u_charlie"),
      )
    val plan2 = groupWithCoAdmin.computeDeparturePlan("u_alice")
    assertFalse(plan2.shouldDeleteTrip)
    assertEquals("u_charlie", plan2.nextOwnerUid)
    assertEquals(listOf("u_bob", "u_charlie", "u_dave"), plan2.updatedMemberUids)
    assertEquals(listOf("u_charlie"), plan2.updatedAdminUids)

    // Case 3: Solo creator departs -> marks trip for automatic deletion
    val soloTrip =
      Trip(
        id = "trip_3",
        createdBy = "u_alice",
        memberUids = listOf("u_alice"),
        adminUids = listOf("u_alice"),
      )
    val plan3 = soloTrip.computeDeparturePlan("u_alice")
    assertTrue(plan3.shouldDeleteTrip)
    assertNull(plan3.nextOwnerUid)

    // Case 4: Regular member leaves -> keeps existing creator intact
    val plan4 = groupWithCoAdmin.computeDeparturePlan("u_bob")
    assertFalse(plan4.shouldDeleteTrip)
    assertEquals("u_alice", plan4.nextOwnerUid)
    assertEquals(listOf("u_alice", "u_charlie", "u_dave"), plan4.updatedMemberUids)
    assertEquals(listOf("u_alice", "u_charlie"), plan4.updatedAdminUids)
  }

  @Test
  fun traomId_formatsValidatesNormalizesAndPrioritizesExactIdSearchMatches() {
    assertEquals("TBB-01", com.example.data.model.formatTraomId(1))
    assertEquals("TBB-09", com.example.data.model.formatTraomId(9))
    assertEquals("TBB-10", com.example.data.model.formatTraomId(10))
    assertEquals("TBB-100", com.example.data.model.formatTraomId(100))

    assertTrue(com.example.data.model.isValidTraomId("TBB-01"))
    assertTrue(com.example.data.model.isValidTraomId("TBB-420"))
    assertFalse(com.example.data.model.isValidTraomId("TBB-1"))
    assertFalse(com.example.data.model.isValidTraomId("ABC-01"))
    assertFalse(com.example.data.model.isValidTraomId(""))
    assertFalse(com.example.data.model.isValidTraomId(null))

    assertEquals("TBB-01", com.example.data.model.normalizeTraomIdQuery("tbb-1"))
    assertEquals("TBB-01", com.example.data.model.normalizeTraomIdQuery("tbb01"))
    assertEquals("TBB-01", com.example.data.model.normalizeTraomIdQuery("  TBB 01 "))
    assertEquals("TBB-25", com.example.data.model.normalizeTraomIdQuery("tbb25"))
    assertNull(com.example.data.model.normalizeTraomIdQuery("Rohan"))

    val rohanOne =
      TravelerBadge(
        id = "u_rohan_1",
        uid = "u_rohan_1",
        name = "Rohan Sharma",
        traomId = "TBB-01",
        discoverable = true,
      )
    val rohanTwo =
      TravelerBadge(
        id = "u_rohan_2",
        uid = "u_rohan_2",
        name = "Rohan Sharma",
        traomId = "TBB-02",
        discoverable = true,
      )
    val followers =
      listOf(
        com.example.data.model.UserFollow(followerUid = "u_rohan_1", followerName = "Rohan Sharma", followingUid = "u_me"),
        com.example.data.model.UserFollow(followerUid = "u_rohan_2", followerName = "Rohan Sharma", followingUid = "u_me"),
      )

    // Searching by duplicate name returns both
    val byName =
      com.example.data.model.filterDiscoverableForFollow(
        currentUserId = "u_me",
        travelers = listOf(rohanOne, rohanTwo),
        query = "Rohan",
      )
    assertEquals(2, byName.size)

    // Searching by exact ID (even shorthand "tbb2" or "tbb-02") isolates only Rohan #2
    val byShortId =
      com.example.data.model.filterDiscoverableForFollow(
        currentUserId = "u_me",
        travelers = listOf(rohanOne, rohanTwo),
        query = "tbb2",
      )
    assertEquals(listOf("u_rohan_2"), byShortId.map { it.uid })

    val invitableById =
      com.example.data.model.filterInvitableFollowers(
        currentUserId = "u_me",
        myFollowers = followers,
        travelers = listOf(rohanOne, rohanTwo),
        query = "TBB-02",
      )
    assertEquals(listOf("u_rohan_2"), invitableById.map { it.uid })
  }
}







