package com.example.engine3d

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.GameModeType
import com.example.game.BattleEngine
import com.example.game.DropState
import com.example.game.LootType
import com.example.game.MatchHudSnapshot
import com.example.game.VehicleObj
import com.example.game.VehicleType
import com.example.ui.theme.BooyahCrimson
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.SquadEmerald
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private const val WORLD_SCALE = 18f

data class ProjectedHitLabel(
    val xPx: Float,
    val yPx: Float,
    val text: String,
    val color: Color
)

class BattleController(val engine: BattleEngine) {
    @Volatile var joyX: Float = 0f
    @Volatile var joyY: Float = 0f
    @Volatile var isFiring: Boolean = false
    @Volatile var camYawRad: Float = engine.player.angle
    @Volatile var camPitchRad: Float = 0.24f

    private val actions = ConcurrentLinkedQueue<() -> Unit>()

    fun enqueue(action: () -> Unit) {
        actions.add(action)
    }

    fun drainActions() {
        while (true) {
            val next = actions.poll() ?: break
            next()
        }
    }
}

@Composable
fun Battle3DViewport(
    controller: BattleController,
    onHudFrame: (MatchHudSnapshot, List<ProjectedHitLabel>) -> Unit,
    modifier: Modifier = Modifier
) {
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val renderer = remember(controller) {
        Battle3DRenderer(controller) { hud, labels ->
            mainHandler.post { onHudFrame(hud, labels) }
        }
    }
    var glViewRef by remember { mutableStateOf<GLSurfaceView?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, glViewRef) {
        val view = glViewRef
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> view?.onResume()
                Lifecycle.Event.ON_PAUSE -> view?.onPause()
                else -> Unit
            }
        }
        if (view != null) {
            lifecycleOwner.lifecycle.addObserver(observer)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                view.onResume()
            }
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mainHandler.removeCallbacksAndMessages(null)
            view?.onPause()
        }
    }

    AndroidView(
        factory = { ctx: Context ->
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(2)
                preserveEGLContextOnPause = true
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                glViewRef = this
            }
        },
        modifier = modifier
    )
}

private class Battle3DRenderer(
    private val controller: BattleController,
    private val onHudFrame: (MatchHudSnapshot, List<ProjectedHitLabel>) -> Unit
) : GLSurfaceView.Renderer {

    private val gl = GlLitRendererHelper()
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val tempVecIn = FloatArray(4)
    private val tempVecOut = FloatArray(4)

    private var viewW = 1280
    private var viewH = 720
    private var currentFov = 58f
    private var lastNs = System.nanoTime()
    private var elapsed = 0f

    override fun onSurfaceCreated(unused: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.36f, 0.58f, 0.80f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        gl.initGl()
        gl.setEnvironment(
            lx = 0.45f,
            ly = 0.88f,
            lz = 0.35f,
            fR = 0.56f,
            fG = 0.72f,
            fB = 0.85f,
            fDensity = 0.0026f
        )
    }

    override fun onSurfaceChanged(unused: GL10?, width: Int, height: Int) {
        viewW = width.coerceAtLeast(1)
        viewH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewW, viewH)
        updateProjection(currentFov)
    }

    private fun updateProjection(fovDeg: Float) {
        val ratio = viewW.toFloat() / viewH.coerceAtLeast(1)
        Matrix.perspectiveM(projMatrix, 0, fovDeg, ratio, 0.4f, 450f)
    }

    override fun onDrawFrame(unused: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
        lastNs = now
        elapsed += dt

        val engine = controller.engine
        controller.drainActions()
        engine.step(
            dtSec = dt,
            moveDirX = controller.joyX,
            moveDirY = controller.joyY,
            isFiring = controller.isFiring,
            manualAimX = 0f,
            manualAimY = 0f,
            camYawRad = controller.camYawRad
        )

        val targetFov = when {
            engine.player.dropState == DropState.IN_PLANE -> 64f
            engine.isScoped -> 32f
            else -> 58f
        }
        if (abs(currentFov - targetFov) > 0.3f) {
            currentFov += (targetFov - currentFov) * (dt * 12f).coerceAtMost(1f)
            updateProjection(currentFov)
        }

        // Sky & Atmospheric Clear
        GLES20.glClearColor(0.45f, 0.68f, 0.88f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val p = engine.player
        val px = p.x / WORLD_SCALE
        val pz = p.y / WORLD_SCALE
        val pyJump = p.jumpHeight / WORLD_SCALE
        val pyAlt = p.altitude / WORLD_SCALE
        val crouchDrop = if (p.isCrouched) 0.45f else 0f

        val yaw = controller.camYawRad
        val pitch = controller.camPitchRad.coerceIn(-0.25f, 0.85f)
        val forwardX = cos(yaw)
        val forwardZ = sin(yaw)
        val rightX = -sin(yaw)
        val rightZ = cos(yaw)

        val camX: Float
        val camY: Float
        val camZ: Float
        val targetX: Float
        val targetY: Float
        val targetZ: Float

        when (p.dropState) {
            DropState.IN_PLANE -> {
                val planeGx = engine.planeX / WORLD_SCALE
                val planeGz = engine.planeY / WORLD_SCALE
                val planeGy = engine.planeAltitude / WORLD_SCALE
                val planeCamDist = 11.2f
                targetX = planeGx
                targetY = planeGy - 1.6f
                targetZ = planeGz
                camX = planeGx - forwardX * planeCamDist * cos(pitch)
                camZ = planeGz - forwardZ * planeCamDist * cos(pitch)
                camY = (planeGy + 4.4f + sin(pitch) * 6.5f).coerceAtLeast(8.0f)
            }
            DropState.PARACHUTING -> {
                val paraDist = 7.8f
                targetX = px + forwardX * 4.2f
                targetY = pyAlt + 1.25f
                targetZ = pz + forwardZ * 4.2f
                camX = px - forwardX * paraDist * cos(pitch) + rightX * 0.55f
                camZ = pz - forwardZ * paraDist * cos(pitch) + rightZ * 0.55f
                camY = (pyAlt + 3.8f + sin(pitch) * paraDist * 0.72f).coerceAtLeast(1.2f)
            }
            DropState.LANDED -> {
                val isDriving = p.inVehicleId != null
                val camDist = when {
                    isDriving -> 7.6f
                    engine.isScoped -> 2.1f
                    else -> 5.0f
                }
                val shoulderRight = when {
                    isDriving -> 0f
                    engine.isScoped -> 0.52f
                    else -> 0.78f
                }
                val camHeight = if (isDriving) 3.15f else (2.25f - crouchDrop)
                targetY = if (isDriving) 1.35f else (pyJump + 1.45f - crouchDrop)
                targetX = px + forwardX * (if (isDriving) 3.2f else 4.5f) + rightX * shoulderRight * 0.4f
                targetZ = pz + forwardZ * (if (isDriving) 3.2f else 4.5f) + rightZ * shoulderRight * 0.4f
                camX = px - forwardX * camDist * cos(pitch) + rightX * shoulderRight
                camZ = pz - forwardZ * camDist * cos(pitch) + rightZ * shoulderRight
                camY = (pyJump + camHeight + sin(pitch) * camDist * 0.65f).coerceAtLeast(0.55f)
            }
        }

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, targetX, targetY, targetZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        gl.beginFrame(camX, camY, camZ)

        drawBermudaTerrain(engine)
        val cullRadius = if (p.dropState == DropState.LANDED) 185f else 300f
        drawBuildingsAndTrees(engine, px, pz, cullRadius)
        drawVehicles(engine, px, pz, cullRadius)
        drawGlooWalls(engine)
        drawLootDrops(engine)
        if (engine.mode == GameModeType.BR_RANKED && engine.planeProgress < 1f) {
            drawDropPlane(engine)
        }
        drawCombatants(engine, yaw)
        drawProjectiles(engine)
        drawSafeZoneAndWaypoint(engine, yaw)

        // Project floating damage text coordinates into 2D screen pixels
        val labels = ArrayList<ProjectedHitLabel>(engine.hitTexts.size)
        for (i in 0 until engine.hitTexts.size) {
            val ht = engine.hitTexts[i]
            val wx = ht.x / WORLD_SCALE
            val wz = ht.y / WORLD_SCALE
            val wy = 2.4f + (0.75f - ht.ttl) * 1.4f
            tempVecIn[0] = wx
            tempVecIn[1] = wy
            tempVecIn[2] = wz
            tempVecIn[3] = 1f
            Matrix.multiplyMV(tempVecOut, 0, vpMatrix, 0, tempVecIn, 0)
            if (tempVecOut[3] > 0.1f) {
                val ndcX = tempVecOut[0] / tempVecOut[3]
                val ndcY = tempVecOut[1] / tempVecOut[3]
                if (ndcX in -1.1f..1.1f && ndcY in -1.1f..1.1f) {
                    val sx = (ndcX * 0.5f + 0.5f) * viewW
                    val sy = (1f - (ndcY * 0.5f + 0.5f)) * viewH
                    labels.add(ProjectedHitLabel(sx, sy, ht.text, ht.color))
                }
            }
        }

        onHudFrame(engine.hudSnapshot(), labels)
    }

    private fun drawDropPlane(engine: BattleEngine) {
        val gx = engine.planeX / WORLD_SCALE
        val gz = engine.planeY / WORLD_SCALE
        val gy = engine.planeAltitude / WORLD_SCALE
        val planeYawDeg = 90f - Math.toDegrees(engine.planeAngle.toDouble()).toFloat()
        val rad = Math.toRadians(planeYawDeg.toDouble()).toFloat()
        val sinY = sin(rad)
        val cosY = cos(rad)

        fun pPos(lx: Float, ly: Float, lz: Float): Triple<Float, Float, Float> {
            val wx = gx + lx * cosY + lz * sinY
            val wz = gz - lx * sinY + lz * cosY
            return Triple(wx, gy + ly, wz)
        }

        // Main transport fuselage
        gl.drawEllipsoidCylinder(vpMatrix, gx, gy, gz, rx = 0.72f, height = 5.6f, rz = 0.72f, rotYDeg = planeYawDeg, rotXDeg = 90f, color = Color(0xFF394658))
        // Nose cone & cockpit glass
        val (nx, ny, nz) = pPos(0f, -0.02f, 3.2f)
        gl.drawCone(vpMatrix, nx, ny, nz, radius = 0.66f, height = 1.55f, rotYDeg = planeYawDeg, rotXDeg = 90f, color = FlameOrange)
        val (cxp, cyp, czp) = pPos(0f, 0.45f, 2.15f)
        gl.drawSphere(vpMatrix, cxp, cyp, czp, rx = 0.46f, ry = 0.34f, rz = 0.68f, rotYDeg = planeYawDeg, color = DiamondCyan)

        // Swept main wings + Gold racing stripes
        val (wx, wy, wz) = pPos(0f, 0.12f, 0.35f)
        gl.drawBox(vpMatrix, wx, wy, wz, 7.6f, 0.15f, 1.55f, rotYDeg = planeYawDeg, color = Color(0xFF4F5E75))
        val (wsx, wsy, wsz) = pPos(0f, 0.21f, 0.20f)
        gl.drawBox(vpMatrix, wsx, wsy, wsz, 7.65f, 0.05f, 0.32f, rotYDeg = planeYawDeg, color = GoldCoin)

        // Twin wing engines + spinning propellers
        val propSpin = elapsed * 1440f
        listOf(-2.05f, 2.05f).forEach { sideX ->
            val (ex, ey, ez) = pPos(sideX, -0.14f, 0.85f)
            gl.drawCylinder(vpMatrix, ex, ey, ez, radius = 0.26f, height = 1.1f, rotYDeg = planeYawDeg, rotXDeg = 90f, color = Color(0xFF1F2735))
            val (prx, pry, prz) = pPos(sideX, -0.14f, 1.48f)
            gl.drawBox(vpMatrix, prx, pry, prz, 1.15f, 0.08f, 0.06f, rotYDeg = planeYawDeg, rotXDeg = propSpin, color = DiamondCyan)
        }

        // Tail stabilizer & vertical fin
        val (thx, thy, thz) = pPos(0f, 0.12f, -2.55f)
        gl.drawBox(vpMatrix, thx, thy, thz, 2.8f, 0.12f, 0.72f, rotYDeg = planeYawDeg, color = Color(0xFF4F5E75))
        val (tvx, tvy, tvz) = pPos(0f, 0.85f, -2.55f)
        gl.drawBox(vpMatrix, tvx, tvy, tvz, 0.14f, 1.45f, 0.85f, rotYDeg = planeYawDeg, rotXDeg = -18f, color = FlameOrange)

        // Glowing belly drop hatch beacon
        val (bhx, bhy, bhz) = pPos(0f, -0.68f, -0.6f)
        gl.drawSphere(vpMatrix, bhx, bhy, bhz, rx = 0.24f, ry = 0.12f, rz = 0.42f, rotYDeg = planeYawDeg, color = SquadEmerald)
    }

    private fun drawBermudaTerrain(engine: BattleEngine) {
        val ww = engine.worldWidth / WORLD_SCALE
        val wh = engine.worldHeight / WORLD_SCALE
        val cx = ww / 2f
        val cz = wh / 2f

        // Surrounding Bermuda Ocean
        gl.drawBox(vpMatrix, cx, -0.55f, cz, ww + 180f, 0.35f, wh + 180f, color = Color(0xFF195880))
        // Sandy Island Coast Rim
        gl.drawBox(vpMatrix, cx, -0.30f, cz, ww + 8f, 0.28f, wh + 8f, color = Color(0xFFC7B284))

        // Main Terrain Grass / Tactical Floor
        val floorColor = when (engine.mode) {
            GameModeType.BR_RANKED -> Color(0xFF3E6B3E)
            GameModeType.CS_RANKED -> Color(0xFF4B5563)
            GameModeType.LONE_WOLF -> Color(0xFF433C4B)
            GameModeType.TRAINING -> Color(0xFF476942)
        }
        gl.drawBox(vpMatrix, cx, -0.15f, cz, ww, 0.30f, wh, color = floorColor)

        if (engine.mode == GameModeType.BR_RANKED) {
            // Dirt terrain zones around Peak & Pochinok
            gl.drawBox(vpMatrix, cx * 0.55f, 0.01f, cz * 0.55f, 38f, 0.02f, 28f, rotYDeg = 15f, color = Color(0xFF695A42))
            gl.drawBox(vpMatrix, cx * 1.42f, 0.01f, cz * 1.38f, 42f, 0.02f, 30f, rotYDeg = -18f, color = Color(0xFF695A42))

            // Cross-island & perimeter Asphalt Highways
            val roadX = ww * 0.48f
            val roadZ = wh * 0.48f
            val loopLeft = ww * 0.20f
            val loopRight = ww * 0.79f
            val loopTop = wh * 0.19f
            val loopBottom = wh * 0.79f

            gl.drawBox(vpMatrix, roadX, 0.02f, cz, 6.8f, 0.03f, wh, color = Color(0xFF2F3640))
            gl.drawBox(vpMatrix, cx, 0.025f, roadZ, ww, 0.03f, 6.8f, color = Color(0xFF2F3640))
            gl.drawBox(vpMatrix, loopLeft, 0.02f, cz, 4.6f, 0.025f, wh * 0.68f, color = Color(0xFF343C47))
            gl.drawBox(vpMatrix, loopRight, 0.02f, cz, 4.6f, 0.025f, wh * 0.68f, color = Color(0xFF343C47))
            gl.drawBox(vpMatrix, cx, 0.022f, loopTop, ww * 0.68f, 0.025f, 4.6f, color = Color(0xFF343C47))
            gl.drawBox(vpMatrix, cx, 0.022f, loopBottom, ww * 0.68f, 0.025f, 4.6f, color = Color(0xFF343C47))

            // Dashed Road Center Stripes
            var d = 3f
            while (d < wh) {
                gl.drawBox(vpMatrix, roadX, 0.045f, d, 0.28f, 0.02f, 2.2f, color = Color(0xFFE8BE4A))
                d += 6.5f
            }
            var dx = 3f
            while (dx < ww) {
                gl.drawBox(vpMatrix, dx, 0.048f, roadZ, 2.2f, 0.02f, 0.28f, color = Color(0xFFE8BE4A))
                dx += 6.5f
            }
        }

        // POI Concrete Compound Pads
        engine.mapPois.forEach { poi ->
            gl.drawBox(
                vpMatrix,
                poi.x / WORLD_SCALE,
                0.02f,
                poi.y / WORLD_SCALE,
                if (poi.isMajor) 18f else 11f,
                0.04f,
                if (poi.isMajor) 18f else 11f,
                color = Color(0xFF596270)
            )
        }
    }

    private fun drawBuildingsAndTrees(engine: BattleEngine, playerX: Float, playerZ: Float, cullRadius: Float) {
        val windowGlass = Color(0xFF7EC8E3)
        val trimDark = Color(0xFF1B2432)
        for (i in 0 until engine.obstacles.size) {
            val ob = engine.obstacles[i]
            val bx = (ob.x + ob.w * 0.5f) / WORLD_SCALE
            val bz = (ob.y + ob.h * 0.5f) / WORLD_SCALE
            if (hypot(bx - playerX, bz - playerZ) > cullRadius) continue

            val bw = ob.w / WORLD_SCALE
            val bd = ob.h / WORLD_SCALE
            val bh = ob.height / WORLD_SCALE

            if (ob.isTree) {
                gl.drawCylinder(vpMatrix, bx, bh * 0.22f, bz, 0.38f, bh * 0.44f, color = Color(0xFF5D4037))
                gl.drawCone(vpMatrix, bx, bh * 0.56f, bz, bw * 0.62f, bh * 0.48f, color = Color(0xFF235232))
                gl.drawCone(vpMatrix, bx, bh * 0.84f, bz, bw * 0.44f, bh * 0.40f, color = Color(0xFF337045))
            } else {
                // Concrete foundation slab
                gl.drawBox(vpMatrix, bx, 0.16f, bz, bw + 0.65f, 0.32f, bd + 0.65f, color = Color(0xFF3A424E))
                // Main multi-story building body
                gl.drawBox(vpMatrix, bx, bh * 0.5f, bz, bw, bh, bd, color = ob.wallColor)
                // Ground-floor dark doorway frames on front/back faces
                gl.drawBox(vpMatrix, bx, 1.05f, bz, 1.25f, 2.0f, bd + 0.12f, color = Color(0xFF261E1B))
                // Multi-floor glowing glass windows bands
                val floors = if (bh > 6.5f) 2 else 1
                for (fl in 0 until floors) {
                    val wy = if (floors == 2) bh * (0.42f + fl * 0.30f) else bh * 0.56f
                    gl.drawBox(vpMatrix, bx, wy, bz, bw + 0.10f, bh * 0.16f, bd * 0.72f, color = windowGlass)
                    gl.drawBox(vpMatrix, bx, wy, bz, bw * 0.72f, bh * 0.16f, bd + 0.10f, color = windowGlass)
                    gl.drawBox(vpMatrix, bx, wy + bh * 0.11f, bz, bw + 0.16f, 0.12f, bd + 0.16f, color = trimDark)
                }
                // Stepped Roof Slab & Parapet Trim
                gl.drawBox(vpMatrix, bx, bh + 0.22f, bz, bw + 0.55f, 0.44f, bd + 0.55f, color = ob.roofColor)
                gl.drawBox(vpMatrix, bx, bh + 0.56f, bz, bw * 0.65f, 0.26f, bd * 0.65f, color = trimDark)

                if (ob.isTower) {
                    gl.drawBox(vpMatrix, bx, bh + 1.55f, bz, bw * 0.56f, 2.3f, bd * 0.56f, color = ob.wallColor)
                    gl.drawBox(vpMatrix, bx, bh + 1.95f, bz, bw * 0.60f, 0.55f, bd * 0.60f, color = GoldCoin)
                    gl.drawCone(vpMatrix, bx, bh + 3.6f, bz, bw * 0.46f, 2.2f, color = ob.roofColor)
                }
            }
        }
    }

    private fun drawVehicles(engine: BattleEngine, playerX: Float, playerZ: Float, cullRadius: Float) {
        for (i in 0 until engine.vehicles.size) {
            val v = engine.vehicles[i]
            val vx = v.x / WORLD_SCALE
            val vz = v.y / WORLD_SCALE
            if (hypot(vx - playerX, vz - playerZ) > cullRadius) continue

            val rotYDeg = 90f - Math.toDegrees(v.angle.toDouble()).toFloat()
            val rad = Math.toRadians(rotYDeg.toDouble()).toFloat()
            val sinY = sin(rad)
            val cosY = cos(rad)
            fun vPos(lx: Float, ly: Float, lz: Float): Triple<Float, Float, Float> {
                val wx = vx + lx * cosY + lz * sinY
                val wz = vz - lx * sinY + lz * cosY
                return Triple(wx, ly, wz)
            }

            val bodyCol = if (v.destroyed) Color(0xFF282C34) else v.type.bodyColor
            val accentCol = if (v.destroyed) Color(0xFF3E4451) else v.type.accentColor

            // Vehicle shadow
            gl.drawCylinder(vpMatrix, vx, 0.03f, vz, 1.45f, 0.02f, color = Color.Black, alpha = 0.42f)

            if (v.type == VehicleType.CYBER_BIKE) {
                gl.drawBox(vpMatrix, vx, 0.65f, vz, 0.46f, 0.52f, 2.15f, rotYDeg = rotYDeg, color = bodyCol)
                val (cx, cy, cz) = vPos(0f, 1.05f, 0.35f)
                gl.drawBox(vpMatrix, cx, cy, cz, 0.42f, 0.42f, 0.72f, rotYDeg = rotYDeg, color = DiamondCyan)
                listOf(-0.85f, 0.85f).forEach { zOff ->
                    val (wx, wy, wz) = vPos(0f, 0.42f, zOff)
                    gl.drawCylinder(vpMatrix, wx, wy, wz, radius = 0.42f, height = 0.24f, rotYDeg = rotYDeg, rotXDeg = v.wheelSpinDeg, color = Color(0xFF181C24))
                }
            } else {
                val isMonster = v.type == VehicleType.MONSTER_TRUCK
                val chassisY = if (isMonster) 1.08f else 0.72f
                val chassisH = if (isMonster) 0.82f else 0.64f
                val bodyW = if (isMonster) 2.25f else 1.85f
                val bodyL = if (isMonster) 3.85f else 3.65f
                val wheelRadius = if (isMonster) 0.72f else 0.46f

                // Lower chassis + Hood/Trunk
                gl.drawBox(vpMatrix, vx, chassisY, vz, bodyW, chassisH, bodyL, rotYDeg = rotYDeg, color = bodyCol)
                // Cabin & windshield
                val (cabX, cabY, cabZ) = vPos(0f, chassisY + chassisH * 0.72f, -0.15f)
                gl.drawBox(vpMatrix, cabX, cabY, cabZ, bodyW * 0.84f, 0.62f, bodyL * 0.48f, rotYDeg = rotYDeg, color = DiamondCyan)
                val (roofX, roofY, roofZ) = vPos(0f, chassisY + chassisH * 1.18f, -0.18f)
                gl.drawBox(vpMatrix, roofX, roofY, roofZ, bodyW * 0.80f, 0.14f, bodyL * 0.42f, rotYDeg = rotYDeg, color = accentCol)

                // Headlights & Taillights
                if (!v.destroyed) {
                    listOf(-0.56f, 0.56f).forEach { xOff ->
                        val (hx, hy, hz) = vPos(xOff, chassisY + 0.05f, bodyL * 0.51f)
                        gl.drawBox(vpMatrix, hx, hy, hz, 0.34f, 0.18f, 0.08f, rotYDeg = rotYDeg, color = GoldCoin)
                        val (tx, ty, tz) = vPos(xOff, chassisY + 0.05f, -bodyL * 0.51f)
                        gl.drawBox(vpMatrix, tx, ty, tz, 0.34f, 0.18f, 0.08f, rotYDeg = rotYDeg, color = BooyahCrimson)
                    }
                }

                // 4 Wheels
                val axleX = bodyW * 0.50f
                val axleZ = bodyL * 0.34f
                listOf(-axleX, axleX).forEach { wxOff ->
                    listOf(-axleZ, axleZ).forEach { wzOff ->
                        val (wx, wy, wz) = vPos(wxOff, wheelRadius, wzOff)
                        gl.drawCylinder(
                            vpMatrix,
                            wx,
                            wy,
                            wz,
                            radius = wheelRadius,
                            height = 0.32f,
                            rotYDeg = rotYDeg + 90f,
                            rotXDeg = 90f,
                            color = Color(0xFF151922)
                        )
                    }
                }
            }
        }
    }

    private fun drawGlooWalls(engine: BattleEngine) {
        for (i in 0 until engine.glooWalls.size) {
            val g = engine.glooWalls[i]
            val gx = g.x / WORLD_SCALE
            val gz = g.y / WORLD_SCALE
            val deg = -Math.toDegrees(g.angleRad.toDouble()).toFloat() + 90f
            gl.drawBox(vpMatrix, gx, 1.15f, gz, 3.8f, 2.3f, 0.48f, rotYDeg = deg, color = DiamondCyan, alpha = 0.84f)
            gl.drawBox(vpMatrix, gx, 2.32f, gz, 3.9f, 0.12f, 0.54f, rotYDeg = deg, color = Color.White, alpha = 0.9f)
        }
    }

    private fun drawLootDrops(engine: BattleEngine) {
        val bob = sin(elapsed * 3.8f) * 0.14f
        val spin = elapsed * 58f
        for (i in 0 until engine.lootDrops.size) {
            val d = engine.lootDrops[i]
            val lx = d.x / WORLD_SCALE
            val lz = d.y / WORLD_SCALE
            val col = when (d.type) {
                LootType.MEDKIT -> SquadEmerald
                LootType.ARMOR, LootType.GLOO_WALL -> DiamondCyan
                LootType.WEAPON -> FlameOrange
                LootType.GOLD_CRATE -> GoldCoin
            }
            gl.drawBox(vpMatrix, lx, 0.45f + bob, lz, 0.72f, 0.56f, 0.72f, rotYDeg = spin, color = col)
            gl.drawBox(vpMatrix, lx, 0.04f, lz, 1.0f, 0.03f, 1.0f, color = col, alpha = 0.35f)
        }
    }

    private fun drawCombatants(engine: BattleEngine, camYawRad: Float) {
        val billboardYaw = -Math.toDegrees(camYawRad.toDouble()).toFloat() + 90f
        for (i in 0 until engine.combatants.size) {
            val c = engine.combatants[i]
            if (!c.alive || c.dropState == DropState.IN_PLANE) continue
            val drivingVehicle = c.inVehicleId?.let { vid -> engine.vehicles.firstOrNull { it.id == vid && !it.destroyed } }
            if (drivingVehicle != null && drivingVehicle.type != VehicleType.CYBER_BIKE) continue

            val cx = c.x / WORLD_SCALE
            val cz = c.y / WORLD_SCALE
            val bikeOffset = if (drivingVehicle?.type == VehicleType.CYBER_BIKE) 0.55f else 0f
            val baseY = (c.altitude + c.jumpHeight) / WORLD_SCALE + bikeOffset

            // Ground shadow
            val shadowAlpha = (0.38f - (c.altitude / 550f) * 0.24f).coerceAtLeast(0.12f)
            gl.drawCylinder(vpMatrix, cx, 0.03f, cz, 0.55f, 0.02f, color = Color.Black, alpha = shadowAlpha)

            // 3D Parachute Canopy + Suspension Cords for Player & Parachuting NPCs!
            if (c.dropState == DropState.PARACHUTING) {
                val canopyColor = if (c.isPlayer) FlameOrange else c.accentColor
                val stripeColor = if (c.isPlayer) GoldCoin else BooyahCrimson
                // Curved parachute canopy
                gl.drawSphere(vpMatrix, cx, baseY + 3.65f, cz, rx = 1.95f, ry = 0.72f, rz = 1.35f, rotYDeg = billboardYaw, color = canopyColor)
                gl.drawSphere(vpMatrix, cx, baseY + 3.72f, cz, rx = 1.15f, ry = 0.76f, rz = 1.37f, rotYDeg = billboardYaw, color = stripeColor)
                // Suspension cords
                listOf(-0.85f, 0.85f).forEach { sx ->
                    gl.drawBox(vpMatrix, cx + sx * 0.55f, baseY + 2.55f, cz, 0.03f, 2.15f, 0.03f, rotYDeg = billboardYaw, color = Color(0xFFDDE5F0))
                }
            }

            val rotY = 90f - Math.toDegrees(c.angle.toDouble()).toFloat()
            val scaleY = if (c.isCrouched) 0.72f else 1f
            val legSwing = if (c.dropState == DropState.PARACHUTING) sin(elapsed * 4f + c.id) * 8f else sin(c.walkPhase) * 26f

            drawSculptedCharacter3D(
                gl = gl,
                vpMatrix = vpMatrix,
                cx = cx,
                baseY = baseY,
                cz = cz,
                yawDeg = rotY,
                scaleY = scaleY,
                breathOffset = 0f,
                legSwingDeg = legSwing,
                emotePose = false,
                hasWeapon = c.hasWeapon,
                muzzleFlash = c.muzzleFlashTimer > 0f,
                skinTone = c.skinTone,
                jacketColor = c.bodyColor,
                trimColor = Color(0xFF3A4960),
                accentColor = c.accentColor,
                hairColor = c.hairColor,
                weaponAccent = c.weapon.bulletColor,
                weaponId = c.weapon.id,
                weaponCategory = c.weapon.category,
                hairStyle = c.hairStyle,
                hasGlasses = c.hasGlasses,
                hasMask = c.hasMask,
                bundleId = c.bundleId
            )

            // Billboarded 3D HP bar above landed enemies & allies
            if (!c.isPlayer) {
                val hpRatio = (c.hp / c.maxHp).coerceIn(0.02f, 1f)
                val barCol = if (c.isFriendly) SquadEmerald else BooyahCrimson
                gl.drawBox(vpMatrix, cx, baseY + 2.48f, cz, 1.15f, 0.13f, 0.08f, rotYDeg = billboardYaw, color = Color(0xFF101520))
                gl.drawBox(vpMatrix, cx, baseY + 2.48f, cz, 1.10f * hpRatio, 0.09f, 0.10f, rotYDeg = billboardYaw, color = barCol)
            }
        }
    }

    private fun drawProjectiles(engine: BattleEngine) {
        for (i in 0 until engine.projectiles.size) {
            val b = engine.projectiles[i]
            val bx = b.x / WORLD_SCALE
            val bz = b.y / WORLD_SCALE
            val by = (b.z / WORLD_SCALE).coerceAtLeast(0.75f)
            val deg = 90f - Math.toDegrees(kotlin.math.atan2(b.vy.toDouble(), b.vx.toDouble())).toFloat()
            gl.drawBox(vpMatrix, bx, by, bz, 0.14f, 0.14f, 1.25f, rotYDeg = deg, color = b.color)
        }
    }

    private fun drawSafeZoneAndWaypoint(engine: BattleEngine, camYawRad: Float) {
        if (engine.mode == GameModeType.BR_RANKED) {
            val zx = engine.zoneCenterX / WORLD_SCALE
            val zz = engine.zoneCenterY / WORLD_SCALE
            val zr = engine.zoneRadius / WORLD_SCALE
            val segments = 36
            val step = (2.0 * PI / segments).toFloat()
            val segLen = 2f * zr * sin(step * 0.5f) * 1.06f
            for (i in 0 until segments) {
                val a = i * step
                val wx = zx + cos(a) * zr
                val wz = zz + sin(a) * zr
                val deg = -Math.toDegrees(a.toDouble()).toFloat()
                gl.drawBox(vpMatrix, wx, 14f, wz, 0.35f, 28f, segLen, rotYDeg = deg, color = DiamondCyan, alpha = 0.24f)
            }
        }

        // Waypoint Sky Beam if player pinned a location on the Bermuda Map
        val wx = engine.mapWaypointX
        val wy = engine.mapWaypointY
        if (wx != null && wy != null) {
            val mx = wx / WORLD_SCALE
            val mz = wy / WORLD_SCALE
            gl.drawCylinder(vpMatrix, mx, 18f, mz, 0.45f, 36f, rotYDeg = elapsed * 45f, color = GoldCoin, alpha = 0.55f)
            gl.drawBox(vpMatrix, mx, 1.2f, mz, 0.8f, 0.8f, 0.8f, rotYDeg = elapsed * 90f, color = FlameOrange)
        }
        @Suppress("UNUSED_VARIABLE")
        val unusedYaw = camYawRad
    }
}
