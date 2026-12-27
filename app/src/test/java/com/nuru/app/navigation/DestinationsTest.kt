package com.nuru.app.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class DestinationsTest {
    @Test
    fun topLevelRoutesAreUnique() {
        val routes = topLevelDestinations.map { it.route }
        assertEquals(routes.size, routes.toSet().size)
        assertEquals(4, topLevelDestinations.size)
    }

    @Test
    fun homeIsTopLevel() {
        assertEquals(NuruRoutes.HOME, topLevelDestinations.first().route)
    }
}
