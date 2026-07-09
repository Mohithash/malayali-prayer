package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.LocationProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QiblaCalculatorTest {
    @Test
    fun kozhikodeBearingPointsWestNorthWestTowardMakkah() {
        val bearing = QiblaCalculator.bearingDegrees(
            LocationProfile("kozhikode", "Kozhikode", 11.2588, 75.7804)
        )

        assertTrue(bearing in 285.0..295.0)
        assertEquals("W", QiblaCalculator.compassLabel(bearing))
    }

    @Test
    fun kozhikodeDistanceToKaabaIsAboutFourThousandKilometers() {
        val distanceKm = QiblaCalculator.distanceToKaabaKm(
            LocationProfile("kozhikode", "Kozhikode", 11.2588, 75.7804)
        )

        assertTrue(distanceKm in 3900.0..4100.0)
    }
}
