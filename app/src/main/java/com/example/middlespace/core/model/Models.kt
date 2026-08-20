package com.example.middlespace.core.model

data class MarkerDefinition(
    val id: String,
    val version: Int,
    val imageUrl: String,
    val imageSha256: String,
    val physicalWidthMeters: Float,
    val coordinateFrame: String,
)

data class Place(
    val id: String,
    val slug: String,
    val name: String,
    val status: String,
    val representativeImageUrl: String,
    val publicMemoryCount: Int,
    val marker: MarkerDefinition?,
)

data class MemoryAnchor(
    val x: Float,
    val y: Float,
    val z: Float,
    val coordinateFrame: String,
    val markerId: String?,
)

data class Memory(
    val id: String,
    val authorNickname: String,
    val content: String,
    val status: String,
    val createdAt: String,
    val stickerType: String,
    val anchor: MemoryAnchor,
)

data class ProjectedMemory(
    val memory: Memory,
    val screenX: Float,
    val screenY: Float,
)
