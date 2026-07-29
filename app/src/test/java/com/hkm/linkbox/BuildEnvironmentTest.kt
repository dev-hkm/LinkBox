package com.hkm.linkbox

import org.junit.Assert.assertEquals
import org.junit.Test

class BuildEnvironmentTest {
    @Test
    fun testDiscoveryRunsLinkBoxSentinel() {
        assertEquals("LinkBox", "Link" + "Box")
    }
}
