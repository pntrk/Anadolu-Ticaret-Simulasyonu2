package com.example.map

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProvinceGeometryTest {

    private lateinit var context: Context
    private lateinit var provinces: List<ProvinceGeometry>

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Context>()
        ProvinceRepository.clearCache()
        provinces = ProvinceRepository.getProvincesSync(context)
    }

    @Test
    fun `test all 81 provinces are loaded with valid geometry`() {
        assertEquals("Turkey must have exactly 81 provinces", 81, provinces.size)
        val plates = provinces.map { it.plate }.toSet()
        assertEquals("All plate numbers from 1 to 81 must be present", 81, plates.size)
        for (i in 1..81) {
            assertTrue("Missing plate number: $i", plates.contains(i))
        }
    }

    @Test
    fun `test hit test for at least 10 provinces including multipart provinces`() {
        val testCases = listOf(
            // Plate, Name, Test Coordinate (X, Y)
            Triple(1, "Adana", Offset(514.03f, 333.08f)),
            Triple(6, "Ankara", Offset(357.38f, 172.94f)),
            Triple(7, "Antalya", Offset(257.26f, 370.38f)),
            Triple(16, "Bursa", Offset(176.31f, 134.28f)),
            Triple(21, "Diyarbakır", Offset(767.82f, 284.23f)),
            Triple(25, "Erzurum", Offset(817.49f, 150.71f)),
            Triple(27, "Gaziantep", Offset(605.07f, 356.95f)),
            Triple(34, "İstanbul", Offset(171.16f, 73.67f)),
            Triple(35, "İzmir", Offset(65.12f, 238.85f)),
            Triple(42, "Konya", Offset(362.56f, 304.22f)),
            Triple(61, "Trabzon", Offset(730.81f, 102.98f)),
            Triple(77, "Yalova", Offset(185.41f, 107.82f)),
            Triple(79, "Kilis", Offset(595.78f, 376.12f))
        )

        for ((expectedPlate, name, coord) in testCases) {
            val province = ProvinceRepository.findHitProvince(coord.x, coord.y, provinces, tolerance = 10f)
            assertNotNull("Province at coordinate ($coord) for $name should be found", province)
            assertEquals("Expected $name (plate $expectedPlate) at $coord", expectedPlate, province?.plate)
        }
    }

    @Test
    fun `test multipart province Canakkale has 3 distinct vector path segments`() {
        val canakkale = provinces.find { it.plate == 17 }
        assertNotNull("Çanakkale must exist", canakkale)
        assertEquals("Çanakkale must have 3 distinct vector path segments", 3, canakkale?.paths?.size)

        // Centroid must be within Çanakkale bounding box
        val centroidHit = ProvinceRepository.findHitProvince(canakkale!!.centroid.x, canakkale.centroid.y, provinces, tolerance = 10f)
        assertEquals("Çanakkale centroid must resolve to Çanakkale (17)", 17, centroidHit?.plate)
    }

    @Test
    fun `test small province tolerance fallback for Yalova and Kilis`() {
        val yalova = provinces.find { it.plate == 77 }!!

        // A coordinate slightly outside Yalova's northern coastline (into the Marmara Sea)
        val outsideYalovaX = yalova.centroid.x
        val outsideYalovaY = yalova.bbox.top - 2f // 2 map units north in the sea

        // Exact hit test without tolerance must return null
        val exactHit = ProvinceRepository.findHitProvince(outsideYalovaX, outsideYalovaY, provinces, tolerance = 0f)
        assertTrue(exactHit == null)

        // With tolerance radius, it must gracefully snap to Yalova
        val toleranceHit = ProvinceRepository.findHitProvince(outsideYalovaX, outsideYalovaY, provinces, tolerance = 15f)
        assertNotNull("Tolerance hit test should find small province within radius", toleranceHit)
        assertEquals("Should match Yalova with tolerance", 77, toleranceHit?.plate)
    }

    @Test
    fun `test TurkeyMapState zoom and pan clamp constraints`() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val state = TurkeyMapState(scope)

        // Set container size: 1080x1920 mobile viewport
        state.updateContainerSize(IntSize(1080, 1920))

        // 1. Zoom clamping limits: scale cannot exceed 8.0x or drop below 1.0x
        state.onZoom(15.0f, Offset(540f, 960f))
        assertEquals(8.0f, state.scale, 0.001f)

        state.onZoom(0.01f, Offset(540f, 960f))
        assertEquals(1.0f, state.scale, 0.001f)

        // 2. Pan boundaries: extreme drag cannot push map off-screen
        state.scale = 2.0f
        // Try extreme positive pan
        state.onPan(Offset(50000f, 50000f))
        val maxOffset = state.offset
        assertTrue("Offset X must be bounded", maxOffset.x < 5000f)
        assertTrue("Offset Y must be bounded", maxOffset.y < 5000f)

        // Try extreme negative pan
        state.onPan(Offset(-100000f, -100000f))
        val minOffset = state.offset
        assertTrue("Offset X must not disappear off-screen", minOffset.x > -5000f)
        assertTrue("Offset Y must not disappear off-screen", minOffset.y > -5000f)
    }

    @Test
    fun `test screenToMap and mapToScreen inverse transformation`() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val state = TurkeyMapState(scope)
        state.updateContainerSize(IntSize(1000, 800))
        state.scale = 2.5f
        state.offset = Offset(50f, -30f)

        val originalMapPoint = Offset(500f, 250f)
        val screenPoint = state.mapToScreen(originalMapPoint)
        val convertedBackMapPoint = state.screenToMap(screenPoint)

        assertEquals("X coordinate should invert accurately", originalMapPoint.x, convertedBackMapPoint.x, 0.01f)
        assertEquals("Y coordinate should invert accurately", originalMapPoint.y, convertedBackMapPoint.y, 0.01f)
    }
}
