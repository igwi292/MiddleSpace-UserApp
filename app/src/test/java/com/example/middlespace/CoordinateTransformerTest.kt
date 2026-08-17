package com.example.middlespace

import com.example.middlespace.core.ar.CoordinateTransformer
import com.example.middlespace.core.model.MemoryAnchor
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class CoordinateTransformerTest {
    @Test
    fun markerLocalToArCore_mapsAxes() {
        val anchor = MemoryAnchor(0.2f, 0.3f, 0.4f, "marker_local_v2", "marker")
        assertArrayEquals(
            floatArrayOf(0.2f, 0.4f, -0.3f),
            CoordinateTransformer.markerLocalToArCore(anchor),
            0.0001f,
        )
    }

    @Test
    fun conversion_roundTrips() {
        val original = MemoryAnchor(-0.7f, 0.25f, 1.1f, "marker_local_v2", "marker")
        val ar = CoordinateTransformer.markerLocalToArCore(original)
        val restored = CoordinateTransformer.arCoreToMarkerLocal(ar[0], ar[1], ar[2], "marker")
        assertEquals(original, restored)
    }
}
