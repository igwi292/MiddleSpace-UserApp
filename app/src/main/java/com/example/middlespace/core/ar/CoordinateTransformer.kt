package com.example.middlespace.core.ar

import com.example.middlespace.core.model.MemoryAnchor

object CoordinateTransformer {
    /** Backend anchor x/y/z -> app-internal ARCore image axes. */
    fun markerLocalToArCore(anchor: MemoryAnchor): FloatArray =
        floatArrayOf(anchor.x, anchor.z, -anchor.y)

    /** App-internal ARCore image axes -> Backend anchor x/y/z. */
    fun arCoreToMarkerLocal(
        x: Float,
        y: Float,
        z: Float,
    ): MemoryAnchor = MemoryAnchor(
        x = x,
        y = -z,
        z = y,
    )
}
