package com.example.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityModerationTest {

  @Test
  fun detectsDirectAndObfuscatedEnglishAbuse() {
    assertTrue(CommunityModeration.containsAbusiveLanguage("what the fuck"))
    assertTrue(CommunityModeration.containsAbusiveLanguage("you are a BITCH!"))
    assertTrue(CommunityModeration.containsAbusiveLanguage("don't be an @sshole"))
    assertTrue(CommunityModeration.containsAbusiveLanguage("f*ck this traffic"))
    assertTrue(CommunityModeration.containsAbusiveLanguage("f.u.c.k you"))
    assertTrue(CommunityModeration.containsAbusiveLanguage("f u c k off"))
    assertTrue(CommunityModeration.containsAbusiveLanguage("fuuuuuck"))
    assertTrue(CommunityModeration.containsAbusiveLanguage("sh1t road"))
  }

  @Test
  fun detectsHindiAndHinglishAbuse() {
    assertTrue(CommunityModeration.containsAbusiveLanguage("sale chutiya hai"))
    assertTrue(CommunityModeration.containsAbusiveLanguage("kya bakwas bhenchod"))
    assertTrue(CommunityModeration.containsAbusiveLanguage("madarchod driver"))
    assertTrue(CommunityModeration.containsAbusiveLanguage("oye bc kya kar raha"))
    assertTrue(CommunityModeration.containsAbusiveLanguage("m.c"))
    assertTrue(CommunityModeration.containsAbusiveLanguage("g@ndu"))
    assertTrue(CommunityModeration.containsAbusiveLanguage("bsdk"))
  }

  @Test
  fun allowsIndianTravelDestinationsAndNormalMessagesWithoutFalsePositives() {
    val safeMessages =
      listOf(
        "Heading to Kasauli and Kasol via Chandigarh",
        "Haridwar evening Ganga Aarti at Har Ki Pauri was peaceful",
        "Driving from Mcleodganj to Dharamsala in heavy mist",
        "Tea gardens of Assam and Kaziranga safari look incredible",
        "Scandal Point in Shimla has the best sunset view",
        "Mussoorie Mall Road and Landour bakery morning walk",
        "Gandhinagar to Udaipur highway is smooth and classic",
        "Awesome pass crossing near Spiti and Chitkul",
        "Kochi backwaters cocktail sunset cruise at 6 PM",
        "Puri beach sunrise and Konark temple itinerary",
      )
    for (msg in safeMessages) {
      assertFalse("Expected safe message not to be flagged: $msg", CommunityModeration.containsAbusiveLanguage(msg))
    }
  }

  @Test
  fun inspectsTagAndContentTogether() {
    assertTrue(CommunityModeration.inspect("gandu", "Nice sunset here").isAbusive)
    assertTrue(CommunityModeration.inspect("Manali", "don't act like a bastard").isAbusive)
    assertFalse(CommunityModeration.inspect("Manali", "Solang Valley snow looks crisp!").isAbusive)
  }

  @Test
  fun formatsBanCountdownCorrectly() {
    assertEquals("02:00", CommunityModeration.formatBanCountdown(120))
    assertEquals("01:59", CommunityModeration.formatBanCountdown(119))
    assertEquals("00:05", CommunityModeration.formatBanCountdown(5))
    assertEquals("00:00", CommunityModeration.formatBanCountdown(-3))
  }
}
