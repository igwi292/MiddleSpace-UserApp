package com.example.middlespace.core.ar

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.SystemClock
import android.view.Surface
import com.example.middlespace.core.model.MarkerDefinition
import com.example.middlespace.core.model.Memory
import com.example.middlespace.core.model.MemoryAnchor
import com.example.middlespace.core.model.ProjectedMemory
import com.example.middlespace.core.model.ProjectedStoreAnchor
import com.example.middlespace.core.model.StoreAnchor
import com.google.ar.core.Anchor
import com.google.ar.core.ArCoreApk
import com.google.ar.core.AugmentedImage
import com.google.ar.core.AugmentedImageDatabase
import com.google.ar.core.Config
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.TrackingState
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.exp

@SuppressLint("ViewConstructor")
class ArCoreSurfaceView(
    private val activity: Activity,
    marker: MarkerDefinition,
    markerBitmap: Bitmap,
    memories: List<Memory>,
    storeAnchors: List<StoreAnchor>,
    private val listener: Listener,
) : GLSurfaceView(activity) {
    interface Listener {
        fun onTrackingMessage(message: String)
        fun onProjectedMemories(memories: List<ProjectedMemory>)
        fun onProjectedStoreAnchors(anchors: List<ProjectedStoreAnchor>)
        fun onPlacement(anchor: MemoryAnchor?)
        fun onError(message: String)
    }

    private val renderer = ArRenderer(marker, memories, storeAnchors, listener) { callback ->
        activity.runOnUiThread(callback)
    }.also { renderer ->
        renderer.rotationProvider = {
            @Suppress("DEPRECATION")
            activity.windowManager.defaultDisplay?.rotation ?: Surface.ROTATION_0
        }
    }
    private val bitmap = markerBitmap
    private var session: Session? = null
    private var resumed = false
    private var installRequested = false

    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    fun onHostResume() {
        if (resumed) return
        try {
            if (session == null) {
                val availability = ArCoreApk.getInstance().checkAvailability(activity)
                if (availability.isTransient) {
                    postDelayed({ onHostResume() }, 200)
                    return
                }
                if (!availability.isSupported) {
                    listener.onError("이 기기는 ARCore를 지원하지 않습니다.")
                    return
                }
                when (ArCoreApk.getInstance().requestInstall(activity, !installRequested)) {
                    ArCoreApk.InstallStatus.INSTALL_REQUESTED -> {
                        installRequested = true
                        listener.onTrackingMessage("Google Play AR 서비스를 설치한 뒤 돌아와 주세요.")
                        return
                    }
                    ArCoreApk.InstallStatus.INSTALLED -> Unit
                }
                session = Session(activity).also { newSession ->
                    val database = AugmentedImageDatabase(newSession)
                    database.addImage(
                        renderer.marker.trackingKey,
                        bitmap,
                        renderer.marker.physicalWidthMeters,
                    )
                    val config = Config(newSession).apply {
                        augmentedImageDatabase = database
                        updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
                        // 기본값 FIXED 초점에서는 가까운 마커가 흐려져 인식이 잘 안 된다.
                        focusMode = Config.FocusMode.AUTO
                    }
                    newSession.configure(config)
                    renderer.session = newSession
                }
            }
            session?.resume()
            super.onResume()
            resumed = true
        } catch (error: Exception) {
            listener.onError(error.message ?: "AR 세션을 시작하지 못했습니다.")
        }
    }

    fun onHostPause() {
        if (!resumed) return
        super.onPause()
        session?.pause()
        resumed = false
    }

    fun close() {
        onHostPause()
        renderer.close()
        session?.close()
        session = null
    }

    fun updateContent(memories: List<Memory>, storeAnchors: List<StoreAnchor>) {
        renderer.memories = memories
        renderer.storeAnchors = storeAnchors
    }

    fun requestPlacement(x: Float, y: Float) {
        renderer.placementRequest.set(x to y)
    }

    private class ArRenderer(
        val marker: MarkerDefinition,
        memories: List<Memory>,
        storeAnchors: List<StoreAnchor>,
        private val listener: Listener,
        private val runOnMain: ((() -> Unit) -> Unit),
    ) : Renderer {
        private val background = CameraBackgroundRenderer()
        private var markerRoot: Anchor? = null
        private var viewportWidth = 1
        private var viewportHeight = 1
        private var lastTrackedAt = 0L
        private var projectionIsEmpty = true
        private var anchorProjectionIsEmpty = true
        private var lastTrackingMessage: String? = null
        private val smoothedPositions = mutableMapOf<String, SmoothedPosition>()
        @Volatile var session: Session? = null
        @Volatile var memories: List<Memory> = memories
        @Volatile var storeAnchors: List<StoreAnchor> = storeAnchors
        val placementRequest = AtomicReference<Pair<Float, Float>?>(null)
        var rotationProvider: () -> Int = { Surface.ROTATION_0 }

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            GLES20.glClearColor(0f, 0f, 0f, 1f)
            background.createOnGlThread()
            session?.setCameraTextureName(background.textureId)
        }

        override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
            viewportWidth = width
            viewportHeight = height
            GLES20.glViewport(0, 0, width, height)
            val rotation = activityRotation()
            session?.setDisplayGeometry(rotation, width, height)
        }

        override fun onDrawFrame(gl: GL10?) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            val currentSession = session ?: return
            try {
                currentSession.setDisplayGeometry(
                    activityRotation(),
                    viewportWidth,
                    viewportHeight,
                )
                if (background.textureId != -1) currentSession.setCameraTextureName(background.textureId)
                val frame = currentSession.update()
                background.draw(frame)

                frame.getUpdatedTrackables(AugmentedImage::class.java).forEach { image ->
                    when {
                        image.trackingState == TrackingState.STOPPED -> {
                            markerRoot?.detach()
                            markerRoot = null
                        }
                        image.trackingState == TrackingState.TRACKING &&
                            image.trackingMethod == AugmentedImage.TrackingMethod.FULL_TRACKING &&
                            markerRoot == null -> {
                            markerRoot = image.createAnchor(image.centerPose)
                        }
                    }
                }

                val root = markerRoot
                val now = SystemClock.elapsedRealtime()
                if (root == null || root.trackingState != TrackingState.TRACKING) {
                    postTracking("마커 이미지가 화면의 25% 이상 보이도록 비춰 주세요.")
                    if (lastTrackedAt == 0L || now - lastTrackedAt >= TRACKING_LOSS_GRACE_MS) {
                        clearProjected()
                    }
                    placementRequest.set(null)
                    return
                }

                lastTrackedAt = now
                postTracking("마커 추적 중 · 화면을 눌러 메모 위치를 선택하세요.")
                placementRequest.getAndSet(null)?.let { (x, y) ->
                    val hit = frame.hitTest(x, y).firstOrNull()
                    val anchor = hit?.hitPose?.let { worldPose ->
                        val local = root.pose.inverse().compose(worldPose)
                        CoordinateTransformer.arCoreToMarkerLocal(
                            local.tx(), local.ty(), local.tz(),
                        )
                    }
                    runOnMain { listener.onPlacement(anchor) }
                }

                val projected = projectMemories(
                    frame.camera.viewMatrix(),
                    frame.camera.projectionMatrix(),
                    root.pose,
                )
                postProjected(smooth(projected, SystemClock.elapsedRealtimeNanos()))
                postProjectedStoreAnchors(
                    projectStoreAnchors(
                        frame.camera.viewMatrix(),
                        frame.camera.projectionMatrix(),
                        root.pose,
                    ),
                )
            } catch (error: Exception) {
                runOnMain { listener.onError(error.message ?: "AR 프레임 처리에 실패했습니다.") }
            }
        }

        private fun projectMemories(
            view: FloatArray,
            projection: FloatArray,
            rootPose: Pose,
        ): List<ProjectedMemory> {
            val viewProjection = FloatArray(16)
            Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0)
            return memories.mapNotNull { memory ->
                val local = CoordinateTransformer.markerLocalToArCore(memory.anchor)
                val world = rootPose.compose(Pose.makeTranslation(local[0], local[1], local[2]))
                val point = floatArrayOf(world.tx(), world.ty(), world.tz(), 1f)
                val clip = FloatArray(4)
                Matrix.multiplyMV(clip, 0, viewProjection, 0, point, 0)
                if (clip[3] <= 0f) return@mapNotNull null
                val ndcX = clip[0] / clip[3]
                val ndcY = clip[1] / clip[3]
                if (ndcX !in -1.2f..1.2f || ndcY !in -1.2f..1.2f) return@mapNotNull null
                ProjectedMemory(
                    memory,
                    (ndcX + 1f) * 0.5f * viewportWidth,
                    (1f - ndcY) * 0.5f * viewportHeight,
                )
            }
        }

        private fun projectStoreAnchors(
            view: FloatArray,
            projection: FloatArray,
            rootPose: Pose,
        ): List<ProjectedStoreAnchor> {
            val viewProjection = FloatArray(16)
            Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0)
            return storeAnchors.mapNotNull { anchor ->
                val local = CoordinateTransformer.markerLocalToArCore(
                    MemoryAnchor(anchor.x, anchor.y, anchor.z),
                )
                val world = rootPose.compose(Pose.makeTranslation(local[0], local[1], local[2]))
                val point = floatArrayOf(world.tx(), world.ty(), world.tz(), 1f)
                val clip = FloatArray(4)
                Matrix.multiplyMV(clip, 0, viewProjection, 0, point, 0)
                if (clip[3] <= 0f) return@mapNotNull null
                val ndcX = clip[0] / clip[3]
                val ndcY = clip[1] / clip[3]
                if (ndcX !in -1.2f..1.2f || ndcY !in -1.2f..1.2f) return@mapNotNull null
                ProjectedStoreAnchor(
                    anchor = anchor,
                    screenX = (ndcX + 1f) * 0.5f * viewportWidth,
                    screenY = (1f - ndcY) * 0.5f * viewportHeight,
                )
            }
        }

        private fun smooth(
            projected: List<ProjectedMemory>,
            nowNanos: Long,
        ): List<ProjectedMemory> {
            val visibleIds = projected.mapTo(mutableSetOf()) { it.memory.id }
            smoothedPositions.keys.retainAll(visibleIds)
            return projected.map { item ->
                val previous = smoothedPositions[item.memory.id]
                if (previous == null) {
                    smoothedPositions[item.memory.id] = SmoothedPosition(
                        x = item.screenX,
                        y = item.screenY,
                        updatedAtNanos = nowNanos,
                    )
                    item
                } else {
                    val elapsedSeconds = ((nowNanos - previous.updatedAtNanos).coerceAtLeast(0L) / 1_000_000_000.0)
                    val alpha = (1.0 - exp(-elapsedSeconds / SMOOTHING_TIME_CONSTANT_SECONDS)).toFloat()
                    previous.x += (item.screenX - previous.x) * alpha
                    previous.y += (item.screenY - previous.y) * alpha
                    previous.updatedAtNanos = nowNanos
                    item.copy(screenX = previous.x, screenY = previous.y)
                }
            }
        }

        private fun com.google.ar.core.Camera.viewMatrix() = FloatArray(16).also { getViewMatrix(it, 0) }
        private fun com.google.ar.core.Camera.projectionMatrix() = FloatArray(16).also {
            getProjectionMatrix(it, 0, 0.1f, 100f)
        }

        private fun postTracking(message: String) {
            if (lastTrackingMessage == message) return
            lastTrackingMessage = message
            runOnMain { listener.onTrackingMessage(message) }
        }

        private fun postProjected(value: List<ProjectedMemory>) {
            if (value.isEmpty() && projectionIsEmpty) return
            projectionIsEmpty = value.isEmpty()
            runOnMain { listener.onProjectedMemories(value) }
        }

        private fun postProjectedStoreAnchors(value: List<ProjectedStoreAnchor>) {
            if (value.isEmpty() && anchorProjectionIsEmpty) return
            anchorProjectionIsEmpty = value.isEmpty()
            runOnMain { listener.onProjectedStoreAnchors(value) }
        }

        private fun clearProjected() {
            smoothedPositions.clear()
            postProjected(emptyList())
            postProjectedStoreAnchors(emptyList())
        }

        private fun activityRotation(): Int = rotationProvider()

        fun close() {
            markerRoot?.detach()
            markerRoot = null
            smoothedPositions.clear()
        }

        private data class SmoothedPosition(
            var x: Float,
            var y: Float,
            var updatedAtNanos: Long,
        )

        private companion object {
            const val TRACKING_LOSS_GRACE_MS = 250L
            const val SMOOTHING_TIME_CONSTANT_SECONDS = 0.060
        }
    }
}
