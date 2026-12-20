package com.example.nova

import com.example.nova.shield.ApkFacts
import com.example.nova.shield.Detection
import com.example.nova.shield.Finding
import com.example.nova.shield.Hashing
import com.example.nova.shield.KnownApps
import com.example.nova.shield.Level
import com.example.nova.shield.LocalRules
import com.example.nova.shield.UrlTools
import com.example.nova.shield.Verdicts
import com.example.nova.shield.VtReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShieldLogicTest {

    private fun facts(
        label: String = "Cool App",
        pkg: String = "com.cool.app",
        permissions: List<String> = emptyList(),
        accessibility: Boolean = false,
        admin: Boolean = false,
        listener: Boolean = false,
        payloads: List<String> = emptyList(),
        signer: String? = "abc",
        installedSigners: List<String>? = null
    ) = ApkFacts(
        packageName = pkg, label = label, versionName = "1.0", permissions = permissions,
        accessibilityService = accessibility, deviceAdmin = admin, notificationListener = listener,
        debuggable = false, targetSdk = 33, signerSha256 = signer, signerSubject = "CN=Real Dev",
        installedSignerSha256 = installedSigners, embeddedPayloads = payloads, dexCount = 1
    )

    private fun report(malicious: Int = 0, suspicious: Int = 0, harmless: Int = 0, undetected: Int = 60) =
        VtReport(malicious, suspicious, harmless, undetected, emptyList(), "")

    // ---------------------------------------------------------------- verdicts

    @Test
    fun cleanReportAndQuietAppIsClean() {
        val v = Verdicts.decide(report(), LocalRules.evaluate(facts()), null)
        assertEquals(Level.CLEAN, v.level)
    }

    @Test
    fun noAntivirusAnswerIsUnknownNotClean() {
        val v = Verdicts.decide(null, LocalRules.evaluate(facts()), null)
        assertEquals(Level.UNKNOWN, v.level)
    }

    @Test
    fun reportWithNoEnginesCountsAsUnknown() {
        val v = Verdicts.decide(report(undetected = 0), emptyList(), null)
        assertEquals(Level.UNKNOWN, v.level)
    }

    @Test
    fun fiveOrMoreEnginesMeansDangerous() {
        assertEquals(Level.DANGEROUS, Verdicts.decide(report(malicious = 5), emptyList(), null).level)
        assertEquals(Level.DANGEROUS, Verdicts.decide(report(malicious = 30), emptyList(), null).level)
    }

    @Test
    fun oneToFourEnginesMeansSuspicious() {
        assertEquals(Level.SUSPICIOUS, Verdicts.decide(report(malicious = 1), emptyList(), null).level)
        assertEquals(Level.SUSPICIOUS, Verdicts.decide(report(malicious = 4), emptyList(), null).level)
    }

    @Test
    fun manySuspiciousFlagsMeansCaution() {
        assertEquals(Level.CAUTION, Verdicts.decide(report(suspicious = 3), emptyList(), null).level)
        assertEquals(Level.CLEAN, Verdicts.decide(report(suspicious = 2), emptyList(), null).level)
    }

    @Test
    fun badWebsiteRaisesTheLevel() {
        val v = Verdicts.decide(report(), emptyList(), report(malicious = 4))
        assertEquals(Level.SUSPICIOUS, v.level)
        val mild = Verdicts.decide(report(), emptyList(), report(malicious = 1))
        assertEquals(Level.CAUTION, mild.level)
    }

    @Test
    fun theWorstSignalWins() {
        val findings = listOf(Finding(100, "Fake update", "x", blocker = true))
        assertEquals(Level.DANGEROUS, Verdicts.decide(report(), findings, null).level)
    }

    @Test
    fun reasonsAreCappedAndHeadlineMatchesLevel() {
        val many = (1..20).map { Finding(15, "Thing $it", "detail") }
        val v = Verdicts.decide(report(malicious = 9), many, null)
        assertTrue(v.reasons.size <= 6)
        assertTrue(v.headline.startsWith("Dangerous"))
    }

    // ---------------------------------------------------------------- local rules

    @Test
    fun differentSignerThanInstalledAppIsABlocker() {
        val f = LocalRules.evaluate(facts(signer = "new", installedSigners = listOf("old")))
        assertTrue(f.any { it.blocker })
    }

    @Test
    fun sameSignerAsInstalledAppIsFine() {
        val f = LocalRules.evaluate(facts(signer = "same", installedSigners = listOf("same")))
        assertFalse(f.any { it.blocker })
    }

    @Test
    fun bankingTrojanPermissionsScoreHigh() {
        val f = facts(
            permissions = listOf(
                "android.permission.RECEIVE_SMS", "android.permission.READ_SMS",
                "android.permission.SYSTEM_ALERT_WINDOW", "android.permission.REQUEST_INSTALL_PACKAGES"
            ),
            accessibility = true, listener = true
        )
        val v = Verdicts.decide(report(), LocalRules.evaluate(f), null)
        assertTrue(v.level.ordinal >= Level.SUSPICIOUS.ordinal)
    }

    @Test
    fun hiddenCodeFilesAreFlagged() {
        val f = LocalRules.evaluate(facts(payloads = listOf("assets/payload.dex")))
        assertTrue(f.any { it.title.startsWith("Hides code") })
    }

    @Test
    fun noReadableSignatureIsFlagged() {
        val f = LocalRules.evaluate(facts(signer = null))
        assertTrue(f.any { it.title.startsWith("No readable signature") })
    }

    // ---------------------------------------------------------------- imitation apps

    @Test
    fun gbWhatsAppIsACopy() {
        assertEquals("WhatsApp", KnownApps.impersonates("GBWhatsApp", "com.gbwhatsapp"))
    }

    @Test
    fun realWhatsAppAndBusinessAreNotCopies() {
        assertNull(KnownApps.impersonates("WhatsApp", "com.whatsapp"))
        assertNull(KnownApps.impersonates("WhatsApp Business", "com.whatsapp.w4b"))
    }

    @Test
    fun unrelatedAppIsNotACopy() {
        assertNull(KnownApps.impersonates("Cool App", "com.cool.app"))
    }

    @Test
    fun telegramXIsNotFlagged() {
        assertNull(KnownApps.impersonates("Telegram X", "org.thunderdog.challegram"))
    }

    // ---------------------------------------------------------------- helpers

    @Test
    fun sha256MatchesKnownValue() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            Hashing.sha256("abc".toByteArray())
        )
    }

    @Test
    fun shortHashKeepsBothEnds() {
        val h = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        assertEquals("ba7816bf…f20015ad", Hashing.short(h))
    }

    @Test
    fun urlIsFoundInSharedTextAndTrimmed() {
        assertEquals(
            "https://example.com/app.apk",
            UrlTools.extractUrl("Get it here: https://example.com/app.apk.")
        )
        assertNull(UrlTools.extractUrl("no link in this message"))
    }

    @Test
    fun virusTotalUrlIdHasNoPaddingAndIsUrlSafe() {
        assertEquals("aHR0cHM6Ly9leGFtcGxlLmNvbS8", UrlTools.vtUrlId("https://example.com/"))
        assertEquals("aHR0cHM6Ly94LnRlc3QvYT9iPT4-Pj8_Pw", UrlTools.vtUrlId("https://x.test/a?b=>>>???"))
    }

    @Test
    fun onlyHttpsCounts() {
        assertTrue(UrlTools.isHttps("https://a.b/c"))
        assertFalse(UrlTools.isHttps("http://a.b/c"))
    }

    @Test
    fun fileNameComesFromHeaderOrAddressAndIsSafe() {
        assertEquals("my-app.apk", UrlTools.fileName("https://x.test/dl?id=1", "attachment; filename=\"my-app.apk\""))
        assertEquals("game.apk", UrlTools.fileName("https://x.test/files/game.apk", null))
        assertEquals("download.apk", UrlTools.fileName("https://x.test/", null))
        // path separators never survive, so a hostile header can't point outside the cache folder
        assertEquals("etc_passwd", UrlTools.fileName("https://x.test/a", "attachment; filename=\"/etc/passwd\""))
        assertEquals("evil.apk", UrlTools.fileName("https://x.test/a", "attachment; filename=\"../../evil.apk\""))
    }

    @Test
    fun hostIsExtracted() {
        assertEquals("example.com", UrlTools.host("https://example.com/a/b.apk"))
        assertEquals("", UrlTools.host("not a url"))
    }

    @Test
    fun detectionRecordKeepsItsFields() {
        val d = Detection("EngineX", "Android.Trojan.Foo")
        assertEquals("EngineX", d.engine)
        assertEquals("Android.Trojan.Foo", d.result)
    }
}
