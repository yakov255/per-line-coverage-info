package com.github.yakov255.perlinecoverageinfo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ComponentConfigTest {

    private val raketa = ComponentEntry("raketa", "raketa")

    @Test
    fun `job prefixes are derived from the component job token`() {
        assertEquals("test:behat:raketa", raketa.jobPrefix)
        assertEquals("test:behat:coverage:raketa", raketa.coverageJobPrefix)
    }

    @Test
    fun `dedicated coverage jobs are preferred over legacy behat jobs`() {
        val names = listOf(
            "test:behat:raketa-8.5: [sprint:1]",
            "test:behat:coverage:raketa-8.5: [sprint:1]",
            "test:behat:raketa-8.5: [sprint:2]",
            "test:behat:coverage:raketa-8.5: [sprint:2]",
            "test:phpunit-8.5",
        )

        val selected = ComponentConfig.selectCoverageJobNames(names, raketa)

        assertEquals(
            listOf(
                "test:behat:coverage:raketa-8.5: [sprint:1]",
                "test:behat:coverage:raketa-8.5: [sprint:2]",
            ),
            selected,
        )
    }

    @Test
    fun `legacy behat jobs are used only when no coverage job exists`() {
        val names = listOf(
            "test:behat:raketa-8.5: [sprint:1]",
            "test:behat:raketa-8.5: [sprint:2]",
            "test:phpunit-8.5",
        )

        val selected = ComponentConfig.selectCoverageJobNames(names, raketa)

        assertEquals(
            listOf(
                "test:behat:raketa-8.5: [sprint:1]",
                "test:behat:raketa-8.5: [sprint:2]",
            ),
            selected,
        )
    }

    @Test
    fun `jobs of other components are not selected`() {
        val names = listOf(
            "test:behat:coverage:avia-8.5: [sprint:1]",
            "test:behat:avia-8.5: [sprint:1]",
        )

        assertTrue(ComponentConfig.selectCoverageJobNames(names, raketa).isEmpty())
    }

    @Test
    fun `raketa requests its own and the light coverage jobs`() {
        val entry = ComponentConfig.allEntries().single { it.serviceDir == "raketa" }

        assertEquals(
            listOf("test:behat:coverage:raketa", "test:behat:coverage:light", "test:behat:raketa"),
            entry.jobPrefixes,
        )
        val coverageJobs = listOf(
            "test:behat:coverage:raketa-8.5: [sprint:1]",
            "test:behat:coverage:light-8.5: [sprint:1]",
        )
        assertEquals(
            coverageJobs,
            ComponentConfig.selectCoverageJobNames(
                coverageJobs + "test:behat-light-8.5: [sprint:1]" + "test:behat:coverage:avia-8.5: [sprint:1]",
                entry,
            ),
        )
    }

    @Test
    fun `components without extra jobs keep their two prefixes`() {
        val hotels = ComponentConfig.allEntries().single { it.serviceDir == "api/hotels" }
        assertEquals(listOf("test:behat:coverage:hotels", "test:behat:hotels"), hotels.jobPrefixes)
    }

    @Test
    fun `a project opened inside app light uses the raketa component`() {
        val gitRoot = File("/repo")

        for (path in listOf("/repo", "/repo/app/light", "/repo/app/light/raketa")) {
            assertEquals(path, "raketa", ComponentConfig.detectComponent(path, gitRoot)?.serviceDir)
        }
        assertEquals(null, ComponentConfig.detectComponent("/repo/app/lighthouse", gitRoot))
    }

    @Test
    fun `coverage and legacy matchers are mutually exclusive`() {
        val coverageJob = "test:behat:coverage:raketa-8.5: [sprint:1]"
        val legacyJob = "test:behat:raketa-8.5: [sprint:1]"

        assertTrue(raketa.matchesCoverageJobName(coverageJob))
        assertFalse(raketa.matchesLegacyJobName(coverageJob))

        assertTrue(raketa.matchesLegacyJobName(legacyJob))
        assertFalse(raketa.matchesCoverageJobName(legacyJob))
    }
}
