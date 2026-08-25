package com.example.middlespace.core.model

data class MarkerDefinition(
    /** App-internal ARCore image name. The Backend does not expose a marker id. */
    val trackingKey: String,
    val imageUrl: String,
    val targetsUrl: String,
    val physicalWidthMeters: Float,
)

data class Place(
    val id: String,
    val slug: String,
    val name: String,
    val status: String,
    val marker: MarkerDefinition?,
)

data class MemoryAnchor(
    val x: Float,
    val y: Float,
    val z: Float,
)

data class Memory(
    val id: String,
    val authorNickname: String,
    val content: String,
    val status: String,
    val createdAt: String,
    val stickerType: String,
    val anchor: MemoryAnchor,
    val aiKeywords: List<String>,
    val aiSentiment: String?,
)

data class StoreAnchor(
    val id: String,
    val type: String,
    val title: String,
    val body: String,
    val imageUrl: String?,
    val x: Float,
    val y: Float,
    val z: Float,
    val rotationY: Float,
    val scale: Float,
    val sortOrder: Int,
)

data class VibeKeyword(
    val tag: String,
    val count: Int,
)

data class PlaceVibe(
    val keywords: List<VibeKeyword> = emptyList(),
    val positiveRatio: Float = 0f,
    val neutralRatio: Float = 0f,
    val negativeRatio: Float = 0f,
) {
    val hasAnalysis: Boolean
        get() = keywords.isNotEmpty() || positiveRatio > 0f || neutralRatio > 0f || negativeRatio > 0f
}

data class ProjectedMemory(
    val memory: Memory,
    val screenX: Float,
    val screenY: Float,
)

data class ProjectedStoreAnchor(
    val anchor: StoreAnchor,
    val screenX: Float,
    val screenY: Float,
)
