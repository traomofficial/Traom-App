package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Traom", appName)
  }

  @Test
  fun `parseAiRouteFareJson parses structured Gemini fare JSON accurately`() {
    val rawJson =
      """
      {
        "routeSummary": "Delhi → Haridwar (~225 km)",
        "distanceKm": 225,
        "nearestRailStation": "Haridwar Jn (HW)",
        "irctcSlOneWayInr": 195,
        "irctc3eOneWayInr": 505,
        "irctc3aOneWayInr": 555,
        "irctc2aOneWayInr": 760,
        "irctcCcOneWayInr": 490,
        "suggestedTrains": "Dehradun Jan Shatabdi, Mussoorie Exp, Vande Bharat",
        "busOrdinaryOneWayInr": 360,
        "busAcOneWayInr": 580,
        "busVolvoOneWayInr": 890,
        "busOperatorNote": "UPSRTC / Uttarakhand Roadways direct ISBT (~4.5 hrs)",
        "flightOneWayInr": 4200,
        "flightRoundTripInr": 8100,
        "nearestAirportNote": "DEL → DED (Jolly Grant, 38 km to Haridwar)",
        "fareTip": "Jan Shatabdi train or Volvo AC bus is fastest and cheapest vs flight."
      }
      """.trimIndent()

    val parsed =
      com.example.ai.parseAiRouteFareJson(
        jsonString = rawJson,
        originQuery = "Delhi",
        destinationQuery = "Haridwar",
      )
    assertEquals("Haridwar Jn (HW)", parsed.nearestRailStation)
    assertEquals(195, parsed.irctcSlOneWayInr)
    assertEquals(555, parsed.irctc3aOneWayInr)
    assertEquals(890, parsed.busVolvoOneWayInr)
    assertEquals(8100, parsed.flightRoundTripInr)
  }

  @Test
  fun `story photo capture URI and Full-HD 1920px encoding preserve clarity within Firestore budget`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val captureUri = com.example.ui.components.createTempStoryPhotoUri(context)
    org.junit.Assert.assertEquals("content", captureUri.scheme)
    org.junit.Assert.assertTrue(captureUri.toString().contains("story_photo_"))

    // Simulate a tall 9:16 multi-megapixel phone camera photo (2160 x 3840)
    val cameraBitmap = android.graphics.Bitmap.createBitmap(2160, 3840, android.graphics.Bitmap.Config.ARGB_8888)
    cameraBitmap.eraseColor(android.graphics.Color.rgb(32, 110, 168))

    val encoded =
      com.example.ui.components.bitmapToBase64(
        bitmap = cameraBitmap,
        maxDimension = 1920,
        quality = 92,
        maxBase64Chars = 700_000,
      )
    org.junit.Assert.assertTrue(encoded.isNotBlank())
    org.junit.Assert.assertTrue(encoded.length <= 700_000)

    val decodedBytes = android.util.Base64.decode(encoded, android.util.Base64.DEFAULT)
    val decodedBitmap = android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
    org.junit.Assert.assertNotNull(decodedBitmap)
    assertEquals(1080, decodedBitmap.width)
    assertEquals(1920, decodedBitmap.height)

    com.example.ui.components.deleteTempCaptureUri(context, captureUri)
  }

  @Test
  fun `renderFramedStoryPhotoBase64 bakes zoomed-out and panned framing into portrait canvas`() {
    val srcBitmap = android.graphics.Bitmap.createBitmap(1200, 900, android.graphics.Bitmap.Config.ARGB_8888)
    srcBitmap.eraseColor(android.graphics.Color.rgb(212, 175, 55))
    val srcBase64 = com.example.ui.components.bitmapToBase64(srcBitmap, maxDimension = 1200, quality = 90)

    val framedBase64 =
      com.example.ui.components.renderFramedStoryPhotoBase64(
        sourceBase64 = srcBase64,
        scale = 0.75f,
        offsetX = 40f,
        offsetY = -60f,
        canvasWidthPx = 1080f,
        canvasHeightPx = 1920f,
        maxOutputHeight = 1600,
      )
    org.junit.Assert.assertNotNull(framedBase64)
    org.junit.Assert.assertTrue(framedBase64!!.length <= 700_000)

    val decodedBytes = android.util.Base64.decode(framedBase64, android.util.Base64.DEFAULT)
    val decodedBitmap = android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
    org.junit.Assert.assertNotNull(decodedBitmap)
    assertEquals(900, decodedBitmap.width)
    assertEquals(1600, decodedBitmap.height)
  }

  @Test
  fun `renderTravelerCardBitmap generates 1080x1350 shareable card photo`() {
    val profile =
      com.example.data.model.UserProfile(
        uid = "u_card_1",
        name = "Saurabh Tomar",
        age = "24",
        gender = "Male",
        status = "Ready for group adventures",
        upiId = "saurabh@okaxis",
        avatarInitials = "ST",
      )
    val rank =
      com.example.ui.screens.computeTravelerRank(
        tripsCount = 4,
        completedTripsCount = 2,
        storiesCount = 3,
        savedPlacesCount = 5,
        estimatesCount = 2,
        hasCompleteProfile = true,
      )
    val cardBitmap =
      com.example.util.renderTravelerCardBitmap(
        profile = profile,
        activePhotoBase64 = null,
        rank = rank,
        tripsCount = 4,
        storiesCount = 3,
        savedCount = 5,
        estimatesCount = 2,
      )
    assertEquals(1080, cardBitmap.width)
    assertEquals(1350, cardBitmap.height)
    cardBitmap.recycle()
  }
}
