package com.example.middlespace.core.ar

import com.example.middlespace.core.model.MemoryAnchor

object CoordinateTransformer {
    /** Product marker_local_v2 (right, up, outward) -> ARCore image local (right, outward, down). */
    fun markerLocalToArCore(anchor: MemoryAnchor): FloatArray =
        floatArrayOf(anchor.x, anchor.z, -anchor.y)

    /** ARCore image local (right, outward, down) -> product marker_local_v2. */
    fun arCoreToMarkerLocal(
        x: Float,
        y: Float,
        z: Float,
        markerId: String,
    ): MemoryAnchor = MemoryAnchor(
        x = x,
        y = -z,
        z = y,
        coordinateFrame = "marker_local_v2",
        markerId = markerId,
    )
}
