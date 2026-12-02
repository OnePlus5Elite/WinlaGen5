package com.winlator.cmod.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterCoreTest {
    @Test fun semanticVersionComparison() {
        assertTrue(AppMetadata.compareVersions("v1.10.0", "v1.9.0") > 0)
        assertEquals(0, AppMetadata.compareVersions("v1.0", "1.0.0"))
        assertTrue(AppMetadata.compareVersions("1.3.0", "1.3.0-beta.2") > 0)
        assertTrue(AppMetadata.compareVersions("1.3.0-beta.10", "1.3.0-beta.2") > 0)
        assertTrue(AppMetadata.compareVersions("1.3.0-beta.2", "1.3.0-alpha.9") > 0)
        assertEquals(0, AppMetadata.compareVersions("v1.2.3+build.9", "1.2.3+other"))
        assertFalse(AppMetadata.isValidVersion("release-1"))
    }

    @Test fun stableVersionsOutrankTheirPrereleases() {
        assertFalse(AppMetadata.isNewerTag("v1.0.0", "1.0.0"))
        assertTrue(AppMetadata.isNewerTag("v1.0.1", "1.0.0"))
        assertTrue(AppMetadata.isNewerTag("v1.0.0-beta.2", "1.0.0-beta.1"))
        assertFalse(AppMetadata.isNewerTag("v1.0.0-beta.1", "1.0.0"))
        assertTrue(AppMetadata.isNewerTag("v1.0.0", "1.0.0-beta.2"))
    }

    @Test fun legacyFivePointZeroMigratesToForkOne() {
        assertTrue(AppMetadata.isNewerTag("v1.0.0", "5.0"))
        assertTrue(AppMetadata.isNewerTag("v1.0.0-beta.1", "5.0"))
        assertFalse(AppMetadata.isNewerTag("v0.1.2", "5.0"))
        assertFalse(AppMetadata.isNewerTag("v1.0.0", "5.1"))
    }

    @Test fun artifactRangesStayContiguousAndExact() {
        val ranges = ActionsArtifactTransfer.spans(11, 4)
        assertEquals(11L, ranges.sumOf { it.length })
        assertEquals(0L, ranges.first().start)
        assertEquals(10L, ranges.last().end)
        assertTrue(ranges.zipWithNext().all { (left, right) -> left.end + 1 == right.start })
        assertTrue(ActionsArtifactTransfer.rangeMatches("bytes 2-5/11", 2, 5, 11))
        assertFalse(ActionsArtifactTransfer.rangeMatches("bytes 0-5/11", 2, 5, 11))
    }
}
