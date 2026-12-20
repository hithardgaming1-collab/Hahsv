package com.example.nova

import com.example.nova.shield.Finding
import com.example.nova.shield.Level
import com.example.nova.shield.ScannerOpinion
import com.example.nova.shield.ScannerRules
import com.example.nova.shield.Stance
import com.example.nova.shield.Subject
import com.example.nova.shield.Verdicts
import com.example.nova.shield.VtReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The rules behind the extra scanners (MetaDefender, abuse.ch, Google Safe Browsing). */
class ScannerRulesTest {

    private fun vt(malicious: Int = 0, undetected: Int = 60) = VtReport(malicious, 0, 0, undetected, emptyList(), "")

    // ---------------------------------------------------------------- turning raw answers into opinions

    @Test
    fun engineCountsMapToStances() {
        assertEquals(Stance.CLEAN, ScannerRules.engines("MD", 0, 37).stance)
        assertEquals(Stance.SUSPICIOUS, ScannerRules.engines("MD", 1, 37).stance)
        assertEquals(Stance.SUSPICIOUS, ScannerRules.engines("MD", 4, 37).stance)
        assertEquals(Stance.MALICIOUS, ScannerRules.engines("MD", 5, 37).stance)
        assertEquals(Stance.MALICIOUS, ScannerRules.engines("MD", 30, 37).stance)
    }

    @Test
    fun noEngineAnswersMeansNotListed() {
        val o = ScannerRules.engines("MD", 0, 0)
        assertEquals(Stance.NOT_LISTED, o.stance)
        assertEquals(0, o.engines)
    }

    @Test
    fun engineOpinionKeepsItsCountsAndSubject() {
        val o = ScannerRules.engines("MD", 3, 40)
        assertEquals(Subject.FILE, o.subject)
        assertEquals(40, o.engines)
        assertEquals(3, o.flagged)
        assertTrue(o.summary.startsWith("3 of 40"))
    }

    @Test
    fun knownMalwareFileNamesTheFamilyWhenThereIsOne() {
        assertTrue(ScannerRules.knownMalwareFile("MalwareBazaar", "Hydra").summary.contains("(Hydra)"))
        assertFalse(ScannerRules.knownMalwareFile("MalwareBazaar", null).summary.contains("("))
        assertFalse(ScannerRules.knownMalwareFile("MalwareBazaar", "null").summary.contains("null"))
        assertFalse(ScannerRules.knownMalwareFile("MalwareBazaar", "  ").summary.contains("("))
    }

    @Test
    fun onlineMalwareLinkIsWorseThanAnOfflineOne() {
        assertEquals(Stance.MALICIOUS, ScannerRules.knownMalwareLink("URLhaus", "online").stance)
        assertEquals(Stance.MALICIOUS, ScannerRules.knownMalwareLink("URLhaus", "ONLINE").stance)
        assertEquals(Stance.SUSPICIOUS, ScannerRules.knownMalwareLink("URLhaus", "offline").stance)
        assertEquals(Stance.SUSPICIOUS, ScannerRules.knownMalwareLink("URLhaus", "unknown").stance)
        assertEquals(Subject.LINK, ScannerRules.knownMalwareLink("URLhaus", "online").subject)
    }

    @Test
    fun safeBrowsingThreatNamesBecomePlainWords() {
        assertEquals("malware", ScannerRules.safeBrowsingWords("MALWARE"))
        assertEquals("phishing or scams", ScannerRules.safeBrowsingWords("SOCIAL_ENGINEERING"))
        assertEquals("dangerous content", ScannerRules.safeBrowsingWords("SOMETHING_NEW"))
        val o = ScannerRules.webWarning("Google Safe Browsing", listOf("MALWARE", "MALWARE", "SOCIAL_ENGINEERING"))
        assertEquals("The website is flagged for malware and phishing or scams.", o.summary)
        assertEquals(Subject.LINK, o.subject)
    }

    // ---------------------------------------------------------------- how opinions change the verdict

    @Test
    fun noExtraScannersChangesNothing() {
        assertEquals(Level.CLEAN, Verdicts.decide(vt(), emptyList(), null, emptyList()).level)
        assertEquals(Level.UNKNOWN, Verdicts.decide(null, emptyList(), null, emptyList()).level)
    }

    @Test
    fun anotherEngineScannerCountsAsChecked() {
        val md = ScannerRules.engines("MetaDefender", 0, 37)
        val v = Verdicts.decide(null, emptyList(), null, listOf(md))
        assertEquals(Level.CLEAN, v.level)
        assertFalse(v.reasons.any { it.contains("No antivirus engines") })
    }

    @Test
    fun aListThatDoesNotKnowTheFileIsNotACheck() {
        val bazaar = ScannerRules.notListed("MalwareBazaar", Subject.FILE, "not listed")
        assertEquals(Level.UNKNOWN, Verdicts.decide(null, emptyList(), null, listOf(bazaar)).level)
    }

    @Test
    fun scannersThatFailedAreIgnored() {
        val broken = ScannerRules.failed("MetaDefender", Subject.FILE, "Couldn't reach MetaDefender.")
        assertEquals(Level.UNKNOWN, Verdicts.decide(null, emptyList(), null, listOf(broken)).level)
        assertEquals(Level.CLEAN, Verdicts.decide(vt(), emptyList(), null, listOf(broken)).level)
    }

    @Test
    fun aKnownMalwareFileIsDangerousEvenIfVirusTotalIsClean() {
        val bazaar = ScannerRules.knownMalwareFile("MalwareBazaar", "Hydra")
        val v = Verdicts.decide(vt(), emptyList(), null, listOf(bazaar))
        assertEquals(Level.DANGEROUS, v.level)
        assertTrue(v.reasons.any { it.startsWith("MalwareBazaar:") })
    }

    @Test
    fun knownMalwareFileMeansNotUnknownWhenVirusTotalHasNoAnswer() {
        val urlhaus = ScannerRules.knownMalwareFile("URLhaus", null)
        val v = Verdicts.decide(null, emptyList(), null, listOf(urlhaus))
        assertEquals(Level.DANGEROUS, v.level)
        assertFalse(v.reasons.any { it.contains("No antivirus engines") })
    }

    @Test
    fun aFewFlagsFromAnotherEngineScannerMeansSuspicious() {
        val md = ScannerRules.engines("MetaDefender", 2, 37)
        assertEquals(Level.SUSPICIOUS, Verdicts.decide(vt(), emptyList(), null, listOf(md)).level)
    }

    @Test
    fun manyFlagsFromAnotherEngineScannerMeansDangerous() {
        val md = ScannerRules.engines("MetaDefender", 12, 37)
        assertEquals(Level.DANGEROUS, Verdicts.decide(vt(), emptyList(), null, listOf(md)).level)
    }

    @Test
    fun signalsAboutTheWebsiteNeverBlockOnTheirOwn() {
        val online = ScannerRules.knownMalwareLink("URLhaus", "online")
        assertEquals(Level.SUSPICIOUS, Verdicts.decide(vt(), emptyList(), null, listOf(online)).level)
        val offline = ScannerRules.knownMalwareLink("URLhaus", "offline")
        assertEquals(Level.CAUTION, Verdicts.decide(vt(), emptyList(), null, listOf(offline)).level)
        val google = ScannerRules.webWarning("Google Safe Browsing", listOf("MALWARE"))
        assertEquals(Level.SUSPICIOUS, Verdicts.decide(vt(), emptyList(), null, listOf(google)).level)
    }

    @Test
    fun cleanWebsiteAnswerChangesNothing() {
        val clean = ScannerRules.clean("Google Safe Browsing", Subject.LINK, "fine")
        assertEquals(Level.CLEAN, Verdicts.decide(vt(), emptyList(), null, listOf(clean)).level)
    }

    @Test
    fun theWorstSignalAcrossAllScannersWins() {
        val mixed = listOf(
            ScannerRules.engines("MetaDefender", 0, 37),
            ScannerRules.notListed("MalwareBazaar", Subject.FILE, "not listed"),
            ScannerRules.knownMalwareLink("URLhaus", "offline")
        )
        assertEquals(Level.CAUTION, Verdicts.decide(vt(), emptyList(), null, mixed).level)
        val withBlocker = listOf(Finding(100, "Fake update", "x", blocker = true))
        assertEquals(Level.DANGEROUS, Verdicts.decide(vt(), withBlocker, null, mixed).level)
    }

    @Test
    fun reasonsStayCappedWithManyScanners() {
        val flags = listOf(
            ScannerRules.engines("MetaDefender", 9, 37),
            ScannerRules.knownMalwareFile("MalwareBazaar", "Hydra"),
            ScannerRules.knownMalwareFile("URLhaus", "Hydra"),
            ScannerRules.webWarning("Google Safe Browsing", listOf("MALWARE"))
        )
        val many = (1..20).map { Finding(15, "Thing $it", "detail") }
        val v = Verdicts.decide(vt(malicious = 9), many, vt(malicious = 5), flags)
        assertTrue(v.reasons.size <= 6)
        assertTrue(v.headline.startsWith("Dangerous"))
    }

    @Test
    fun opinionRecordKeepsItsFields() {
        val o = ScannerOpinion("X", Subject.LINK, Stance.CLEAN, "ok", engines = 3, flagged = 1, link = "https://x.test")
        assertEquals("X", o.scanner)
        assertEquals(3, o.engines)
        assertEquals("https://x.test", o.link)
    }
}
