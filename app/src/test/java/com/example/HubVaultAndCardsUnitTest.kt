package com.example

import com.example.data.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HubVaultAndCardsUnitTest {

  @Test
  fun hubVaultCodec_formatsManualRip_sortsPinned_andRoundTripsJson() {
    val rip = "00799999001234567897"
    val grouped = com.example.data.HubVaultCodec.formatRipGrouped(rip)
    assertEquals("007 99999 0012345678 97", grouped)

    val keys = listOf(
      com.example.data.VaultKeyEntry(
        id = "k1",
        label = "Edahabia",
        username = "charfeddine@mail.com",
        secretValue = "S@lery#2026!Dz",
        category = "BANK",
        note = "Main card"
      )
    )
    val parsedKeys = com.example.data.HubVaultCodec.parseVaultKeys(
      com.example.data.HubVaultCodec.encodeVaultKeys(keys)
    )
    assertEquals(1, parsedKeys.size)
    assertEquals("Edahabia", parsedKeys[0].label)
    assertEquals("charfeddine@mail.com", parsedKeys[0].username)
    assertEquals("S@lery#2026!Dz", parsedKeys[0].secretValue)

    val unpinned = com.example.data.CcpAccountEntry(
      id = "c1", firstName = "Amine", lastName = "Benali", holderName = "Amine Benali",
      ccpNumber = "12345678", ccpKey = "42", ripFull = "", agencyNote = "Algiers",
      isPinned = false, createdAt = 2000L
    )
    val pinned = com.example.data.CcpAccountEntry(
      id = "c2", firstName = "Charfeddine", lastName = "Ka", holderName = "Charfeddine Ka",
      ccpNumber = "87654321", ccpKey = "11", ripFull = rip, contactName = "Charfeddine",
      contactPhone = "0550112233", isPinned = true, pinnedAt = 1000L, createdAt = 1000L
    )
    val parsedCcps = com.example.data.HubVaultCodec.parseCcpAccounts(
      com.example.data.HubVaultCodec.encodeCcpAccounts(listOf(unpinned, pinned))
    )
    assertEquals(2, parsedCcps.size)
    assertEquals("c2", parsedCcps[0].id)
    assertTrue(parsedCcps[0].isPinned)
    assertEquals("Charfeddine Ka", parsedCcps[0].displayFullName)
    assertEquals("0550112233", parsedCcps[0].contactPhone)
    assertEquals("", parsedCcps[1].ripFull)
  }

  @Test
  fun passwordStrengthAnalyzer_evaluatesWeakStrongAndReusedPasswords() {
    val weak = com.example.data.PasswordStrengthAnalyzer.analyze(
      password = "123456", username = "amine", label = "BaridiMob"
    )
    assertEquals(com.example.data.PasswordStrengthLevel.WEAK, weak.level)
    assertTrue(weak.score < 40)

    val strong = com.example.data.PasswordStrengthAnalyzer.analyze(
      password = "K9!vX2@mPq#84Lw", username = "amine", label = "BaridiMob"
    )
    assertEquals(com.example.data.PasswordStrengthLevel.STRONG, strong.level)
    assertTrue(strong.score >= 82)

    val reused = com.example.data.PasswordStrengthAnalyzer.analyze(
      password = "K9!vX2@mPq#84Lw", duplicateCount = 3
    )
    assertTrue(reused.isReused)
    assertTrue(reused.score < strong.score)

    val generated = com.example.data.PasswordStrengthAnalyzer.generateStrongPassword(14)
    assertEquals(14, generated.length)
    assertEquals(
      com.example.data.PasswordStrengthLevel.STRONG,
      com.example.data.PasswordStrengthAnalyzer.analyze(generated).level
    )
  }

  @Test
  fun vaultAppPresets_detectsAndResolvesAppThemesAndRoundTripsPresetId() {
    val insta = com.example.data.VaultAppPresets.detectFromLabel("My Instagram Account")
    assertNotNull(insta)
    assertEquals("instagram", insta!!.id)
    assertEquals(com.example.data.VaultAppMotif.CAMERA_LENS_RINGS, insta.motif)

    val bybit = com.example.data.VaultAppPresets.findById("bybit")
    assertEquals(com.example.data.VaultAppMotif.CRYPTO_HEX_GRID, bybit.motif)

    val entry = com.example.data.VaultKeyEntry(
      id = "v_app_1", label = "TikTok Creator", username = "@charfeddine",
      secretValue = "Strong#Pass2026!", category = "APP", appPresetId = "tiktok"
    )
    val encoded = com.example.data.HubVaultCodec.encodeVaultKeys(listOf(entry))
    val decoded = com.example.data.HubVaultCodec.parseVaultKeys(encoded)
    assertEquals(1, decoded.size)
    assertEquals("tiktok", decoded[0].appPresetId)
    assertEquals(
      com.example.data.VaultAppMotif.SOUND_WAVES,
      com.example.data.VaultAppPresets.resolveForEntry(decoded[0]).motif
    )
  }

  @Test
  fun ccpAccountEntry_appPresetResolution_andLegacyJsonBackwardCompat() {
    val styledEntry = com.example.data.CcpAccountEntry(
      id = "c_styled_1", firstName = "Charfeddine", lastName = "Ka",
      holderName = "Charfeddine Ka", ccpNumber = "12345678", ccpKey = "99", appPresetId = "redotpay"
    )
    val encoded = com.example.data.HubVaultCodec.encodeCcpAccounts(listOf(styledEntry))
    val decoded = com.example.data.HubVaultCodec.parseCcpAccounts(encoded)
    assertEquals(1, decoded.size)
    assertEquals("redotpay", decoded[0].appPresetId)
    assertEquals("redotpay", com.example.data.VaultAppPresets.resolveForCcpEntry(decoded[0]).id)

    val legacyJson = """[{"id":"c_legacy","holderName":"Amine","ccpNumber":"87654321","ccpKey":"12"}]"""
    val parsedLegacy = com.example.data.HubVaultCodec.parseCcpAccounts(legacyJson)
    assertEquals(1, parsedLegacy.size)
    assertEquals("algerie_poste", parsedLegacy[0].appPresetId)
    assertEquals("algerie_poste", com.example.data.VaultAppPresets.resolveForCcpEntry(parsedLegacy[0]).id)
  }

  @Test
  fun algerianBankCardCatalog_andThirdCardSettings_areComplete() {
    val banks = com.example.data.AlgerianBankCardCatalog.all
    assertEquals(18, banks.size)
    val expectedIds = listOf(
      "EDAHABIA", "EDAHABIA_MCA", "BNA", "CPA", "BEA", "BADR", "BDL", "CNEP",
      "AGB", "SGA", "BNP", "NATIXIS", "HOUSING", "AL_BARAKA",
      "AL_SALAM", "TRUST", "ABC", "FRANSABANK"
    )
    expectedIds.forEach { id -> assertEquals(id, com.example.data.AlgerianBankCardCatalog.findById(id).id) }
    assertEquals(com.example.data.AlgerianBankMotif.MCA_FAN, com.example.data.AlgerianBankCardCatalog.findById("EDAHABIA_MCA").motif)
    assertEquals("EDAHABIA", com.example.data.AlgerianBankCardCatalog.findById("UNKNOWN").id)

    val defaults = UserSettings()
    assertEquals("EDAHABIA", defaults.classicCardBankStyle)
    assertFalse(defaults.thirdCardEnabled)
    assertEquals("BINANCE", defaults.thirdCardProvider)
  }

  @Test
  fun vaultKeys_pinSorting_andRealAppPackagePresets() {
    val olderUnpinned = com.example.data.VaultKeyEntry(
      id = "k_old", label = "GitHub", username = "dev", secretValue = "Secret#1234",
      isPinned = false, createdAt = 1000L, appPresetId = "github"
    )
    val newerUnpinned = com.example.data.VaultKeyEntry(
      id = "k_new", label = "Instagram", username = "@insta", secretValue = "Secret#5678",
      isPinned = false, createdAt = 3000L, appPresetId = "instagram"
    )
    val pinnedKey = com.example.data.VaultKeyEntry(
      id = "k_pin", label = "BaridiMob", username = "user", secretValue = "Secret#9999",
      isPinned = true, pinnedAt = 2000L, createdAt = 500L, appPresetId = "baridimob"
    )

    val sorted = com.example.data.HubVaultCodec.parseVaultKeys(
      com.example.data.HubVaultCodec.encodeVaultKeys(listOf(olderUnpinned, newerUnpinned, pinnedKey))
    )
    assertEquals(3, sorted.size)
    assertEquals("k_pin", sorted[0].id)
    assertTrue(sorted[0].isPinned)
    assertEquals("k_new", sorted[1].id)
    assertEquals("k_old", sorted[2].id)

    assertEquals(listOf("com.instagram.android"), com.example.data.VaultAppPresets.findById("instagram").packageNames)
    assertEquals(listOf("com.google.android.youtube"), com.example.data.VaultAppPresets.findById("youtube").packageNames)
    assertEquals(listOf("com.transferwise.android"), com.example.data.VaultAppPresets.findById("wise").packageNames)
    assertEquals(listOf("com.linkedin.android"), com.example.data.VaultAppPresets.findById("linkedin").packageNames)
    assertTrue(com.example.data.VaultAppPresets.findById("baridimob").packageNames.contains("dz.poste.baridimob"))
  }

  @Test
  fun algeriaLocationsCatalog_containsAll69WilayasAnd1541CommunesWithAccurateSearch() {
    val assetFile = listOf(
      java.io.File("src/main/assets/algeria_locations.json"),
      java.io.File("app/src/main/assets/algeria_locations.json")
    ).firstOrNull { it.exists() }
      ?: throw AssertionError("algeria_locations.json not found from working directory ${java.io.File(".").absolutePath}")

    val wilayas = com.example.data.AlgeriaLocationsCatalog.parseJson(assetFile.readText(Charsets.UTF_8))

    assertEquals("Algeria must contain all 69 official wilayas (01..69)", 69, wilayas.size)
    assertEquals((1..69).map { it.toString().padStart(2, '0') }, wilayas.map { it.code })
    assertEquals("Algeria must contain all 1541 official communes", 1541, wilayas.sumOf { it.communes.size })
    assertTrue("Every wilaya must have at least one commune", wilayas.all { it.communes.isNotEmpty() })
    assertTrue(
      "Every wilaya and commune must have non-blank Arabic and Latin names",
      wilayas.all { w ->
        w.nameAr.isNotBlank() && w.nameEn.isNotBlank() &&
          w.communes.all { c -> c.nameAr.isNotBlank() && c.nameEn.isNotBlank() }
      }
    )

    val expectedNewWilayas = mapOf(
      "59" to "Aflou", "60" to "Barika", "61" to "El Kantara", "62" to "Bir El Ater",
      "63" to "El Aricha", "64" to "Ksar Chellala", "65" to "Aïn Oussera", "66" to "Messaad",
      "67" to "Ksar El Boukhari", "68" to "Bou Saâda", "69" to "El Abiodh Sidi Cheikh"
    )
    expectedNewWilayas.forEach { (code, expectedName) ->
      val w = wilayas.firstOrNull { it.code == code }
      assertNotNull("Wilaya $code must exist", w)
      assertEquals(expectedName, w!!.nameEn)
    }

    assertTrue(com.example.data.AlgeriaLocationsCatalog.filterWilayas(wilayas, "الجزائر").any { it.code == "16" })
    assertEquals(listOf("16"), com.example.data.AlgeriaLocationsCatalog.filterWilayas(wilayas, "16").map { it.code })
    val w16 = wilayas.first { it.code == "16" }
    assertTrue(com.example.data.AlgeriaLocationsCatalog.filterCommunes(w16.communes, "باب الوادي").any { it.nameEn == "Bab El Oued" })
    assertTrue(com.example.data.AlgeriaLocationsCatalog.searchAllCommunes(wilayas, "بوسعادة").any { it.wilaya.code == "68" && it.commune.nameEn == "Bou Saâda" })
  }

  @Test
  fun cardHubOrder_parsesMovesEncodesAndResetsSafely() {
    val defaultOrder = com.example.data.CardHubOrder.parse(null)
    assertEquals(
      listOf(com.example.data.CardHubSlot.CLASSIC, com.example.data.CardHubSlot.VISA, com.example.data.CardHubSlot.THIRD),
      defaultOrder
    )
    val movedOnce = com.example.data.CardHubOrder.moveUp(defaultOrder, com.example.data.CardHubSlot.THIRD)
    val movedTwice = com.example.data.CardHubOrder.moveUp(movedOnce, com.example.data.CardHubSlot.THIRD)
    assertEquals(
      listOf(com.example.data.CardHubSlot.THIRD, com.example.data.CardHubSlot.CLASSIC, com.example.data.CardHubSlot.VISA),
      movedTwice
    )
    assertEquals(movedTwice, com.example.data.CardHubOrder.parse(com.example.data.CardHubOrder.encode(movedTwice)))

    val movedDown = com.example.data.CardHubOrder.moveDown(movedTwice, com.example.data.CardHubSlot.CLASSIC)
    assertEquals(
      listOf(com.example.data.CardHubSlot.THIRD, com.example.data.CardHubSlot.VISA, com.example.data.CardHubSlot.CLASSIC),
      movedDown
    )
    assertEquals(movedDown, com.example.data.CardHubOrder.moveUp(movedDown, com.example.data.CardHubSlot.THIRD))
    assertEquals(movedDown, com.example.data.CardHubOrder.moveDown(movedDown, com.example.data.CardHubSlot.CLASSIC))
    assertEquals(
      listOf(com.example.data.CardHubSlot.VISA, com.example.data.CardHubSlot.CLASSIC, com.example.data.CardHubSlot.THIRD),
      com.example.data.CardHubOrder.parse("[\"VISA\",\"UNKNOWN\",\"VISA\"]")
    )
  }
}
