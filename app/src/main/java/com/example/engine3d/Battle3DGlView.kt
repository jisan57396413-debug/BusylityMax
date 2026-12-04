package com.example.engine3d

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.GameModeType
import com.example.game.BattleEngine
import com.example.game.Combatant
import com.example.game.LootType
import com.example.game.MatchHudSnapshot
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
    val renderer = remember(controller) {
        Battle3DRenderer(controller, onHudFrame)
    }

    AndroidView(
        factory = { ctx: Context ->
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(2)
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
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
            fDensity = 0.0068f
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
        Matrix.perspectiveM(projMatrix, 0, fovDeg, ratio, 0.4f, 260f)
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

        val targetFov = if (engine.isScoped) 32f else 58f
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
        val crouchDrop = if (p.isCrouched) 0.45f else 0f
        val dropAlt = if (engine.dropTimerSec > 0f) (engine.dropTimerSec / 2.2f) * 24f else 0f

        val yaw = controller.camYawRad
        val pitch = controller.camPitchRad.coerceIn(-0.25f, 0.85f)
        val forwardX = cos(yaw)
        val forwardZ = sin(yaw)
        val rightX = -sin(yaw)
        val rightZ = cos(yaw)

        val camDist = when {
            engine.dropTimerSec > 0f -> 9.0f
            engine.isScoped -> 2.1f
            else -> 5.0f
        }
        val shoulderRight = if (engine.isScoped) 0.52f else 0.78f
        val camHeight = if (engine.dropTimerSec > 0f) 4.2f else 2.25f - crouchDrop

        val targetY = pyJump + dropAlt + 1.45f - crouchDrop
        val targetX = px + forwardX * 4.5f + rightX * shoulderRight * 0.4f
        val targetZ = pz + forwardZ * 4.5f + rightZ * shoulderRight * 0.4f

        val camX = px - forwardX * camDist * cos(pitch) + rightX * shoulderRight
        val camZ = pz - forwardZ * camDist * cos(pitch) + rightZ * shoulderRight
        val camY = (pyJump + dropAlt + camHeight + sin(pitch) * camDist * 0.65f).coerceAtLeast(0.55f)

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, targetX, targetY, targetZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        gl.beginFrame(camX, camY, camZ)

        drawBermudaTerrain(engine)
        drawBuildingsAndTrees(engine, px, pz)
        drawGlooWalls(engine)
        drawLootDrops(engine)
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
            gl.drawBox(vpMatrix, cx * 0.55f, 0.01f, cz * 0.55f, 26f, 0.02f, 20f, rotYDeg = 15f, color = Color(0xFF695A42))
            gl.drawBox(vpMatrix, cx * 1.42f, 0.01f, cz * 1.38f, 30f, 0.02f, 22f, rotYDeg = -18f, color = Color(0xFF695A42))

            // Cross-island Asphalt Highways
            val roadX = ww * 0.48f
            val roadZ = wh * 0.48f
            gl.drawBox(vpMatrix, roadX, 0.02f, cz, 6.2f, 0.03f, wh, color = Color(0xFF2F3640))
            gl.drawBox(vpMatrix, cx, 0.025f, roadZ, ww, 0.03f, 6.2f, color = Color(0xFF2F3640))

            // Dashed Road Center Stripes
            var d = 3f
            while (d < wh) {
                gl.drawBox(vpMatrix, roadX, 0.045f, d, 0.28f, 0.02f, 2.2f, color = Color(0xFFE8BE4A))
                d += 6f
            }
            var dx = 3f
            while (dx < ww) {
                gl.drawBox(vpMatrix, dx, 0.048f, roadZ, 2.2f, 0.02f, 0.28f, color = Color(0xFFE8BE4A))
                dx += 6f
            }
        }

        // POI Concrete Compound Pads
        engine.mapPois.forEach { poi ->
            gl.drawBox(
                vpMatrix,
                poi.x / WORLD_SCALE,
                0.02f,
                poi.y / WORLD_SCALE,
                if (poi.isMajor) 14f else 9f,
                0.04f,
                if (poi.isMajor) 14f else 9f,
                color = Color(0xFF596270)
            )
        }
    }

    private fun drawBuildingsAndTrees(engine: BattleEngine, playerX: Float, playerZ: Float) {
        for (i in 0 until engine.obstacles.size) {
            val ob = engine.obstacles[i]
            val bx = (ob.x + ob.w * 0.5f) / WORLD_SCALE
            val bz = (ob.y + ob.h * 0.5f) / WORLD_SCALE
            if (hypot(bx - playerX, bz - playerZ) > 145f) continue

            val bw = ob.w / WORLD_SCALE
            val bd = ob.h / WORLD_SCALE
            val bh = ob.height / WORLD_SCALE

            if (ob.isTree) {
                // Trunk + 2-tier Pine Foliage Cone
                gl.drawCylinder(vpMatrix, bx, bh * 0.22f, bz, 0.35f, bh * 0.44f, color = Color(0xFF5D4037))
                gl.drawCone(vpMatrix, bx, bh * 0.56f, bz, bw * 0.58f, bh * 0.48f, color = Color(0xFF235232))
                gl.drawCone(vpMatrix, bx, bh * 0.82f, bz, bw * 0.42f, bh * 0.38f, color = Color(0xFF337045))
            } else {
                // Building Main Walls
                gl.drawBox(vpMatrix, bx, bh * 0.5f, bz, bw, bh, bd, color = ob.wallColor)
                // Dark Window Bands
                gl.drawBox(vpMatrix, bx, bh * 0.62f, bz, bw + 0.08f, bh * 0.16f, bd + 0.08f, color = Color(0xFF1B2432))
                // Roof Slab / Overhang
                gl.drawBox(vpMatrix, bx, bh + 0.18f, bz, bw + 0.45f, 0.36f, bd + 0.45f, color = ob.roofColor)

                if (ob.isTower) {
                    // Free Fire Clock Tower Upper Spire & Clock Face!
                    gl.drawBox(vpMatrix, bx, bh + 1.4f, bz, bw * 0.56f, 2.2f, bd * 0.56f, color = ob.wallColor)
                    gl.drawBox(vpMatrix, bx, bh + 1.8f, bz, bw * 0.59f, 0.55f, bd * 0.59f, color = GoldCoin)
                    gl.drawCone(vpMatrix, bx, bh + 3.4f, bz, bw * 0.44f, 2.0f, color = ob.roofColor)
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
            if (!c.alive) continue

            val cx = c.x / WORLD_SCALE
            val cz = c.y / WORLD_SCALE
            val dropAlt = if (c.isPlayer && engine.dropTimerSec > 0f) (engine.dropTimerSec / 2.2f) * 24f else 0f
            val baseY = (c.jumpHeight / WORLD_SCALE) + dropAlt

            // Ground shadow
            gl.drawCylinder(vpMatrix, cx, 0.03f, cz, 0.55f, 0.02f, color = Color.Black, alpha = 0.38f)

            // Parachute canopy while dropping in BR!
            if (c.isPlayer && engine.dropTimerSec > 0f) {
                gl.drawCone(vpMatrix, cx, baseY + 3.6f, cz, 2.2f, 1.1f, color = FlameOrange)
                gl.drawCone(vpMatrix, cx, baseY + 3.55f, cz, 1.6f, 0.95f, color = GoldCoin)
            }

            drawCombatantMesh(c, cx, baseY, cz)

            // Billboarded 3D HP bar above enemies & allies
            if (!c.isPlayer) {
                val hpRatio = (c.hp / c.maxHp).coerceIn(0.02f, 1f)
                val barCol = if (c.isFriendly) SquadEmerald else BooyahCrimson
                gl.drawBox(vpMatrix, cx, baseY + 2.65f, cz, 1.15f, 0.14f, 0.08f, rotYDeg = billboardYaw, color = Color(0xFF101520))
                gl.drawBox(vpMatrix, cx, baseY + 2.65f, cz, 1.10f * hpRatio, 0.10f, 0.10f, rotYDeg = billboardYaw, color = barCol)
            }
        }
    }

    private fun drawCombatantMesh(c: Combatant, cx: Float, baseY: Float, cz: Float) {
        // BattleEngine angle: 0 rad points along +X, PI/2 points along +Z.
        // In our mesh, "forward" is +Z, so rotYDeg = 90 - deg(c.angle)
        val rotY = 90f - Math.toDegrees(c.angle.toDouble()).toFloat()
        val rad = Math.toRadians(rotY.toDouble()).toFloat()
        val sinY = sin(rad)
        val cosY = cos(rad)
        val crouchScale = if (c.isCrouched) 0.72f else 1f
        val swing = sin(c.walkPhase) * 24f

        fun pos(lx: Float, ly: Float, lz: Float): Triple<Float, Float, Float> {
            val wx = cx + lx * cosY + lz * sinY
            val wz = cz - lx * sinY + lz * cosY
            return Triple(wx, baseY + ly * crouchScale, wz)
        }

        // Legs
        val (l1x, l1y, l1z) = pos(-0.16f, 0.44f, 0f)
        gl.drawBox(vpMatrix, l1x, l1y, l1z, 0.19f, 0.85f * crouchScale, 0.21f, rotYDeg = rotY, rotXDeg = swing, color = Color(0xFF1C2330))
        val (l2x, l2y, l2z) = pos(0.16f, 0.44f, 0f)
        gl.drawBox(vpMatrix, l2x, l2y, l2z, 0.19f, 0.85f * crouchScale, 0.21f, rotYDeg = rotY, rotXDeg = -swing, color = Color(0xFF1C2330))

        // Torso + Armor Accent
        val (tx, ty, tz) = pos(0f, 1.24f, 0f)
        gl.drawBox(vpMatrix, tx, ty, tz, 0.54f, 0.68f * crouchScale, 0.30f, rotYDeg = rotY, color = c.bodyColor)
        val (ax, ay, az) = pos(0f, 1.26f, 0.05f)
        gl.drawBox(vpMatrix, ax, ay, az, 0.40f, 0.40f * crouchScale, 0.28f, rotYDeg = rotY, color = c.accentColor)

        // Arms
        val (alx, aly, alz) = pos(-0.35f, 1.26f, 0.10f)
        gl.drawBox(vpMatrix, alx, aly, alz, 0.16f, 0.50f * crouchScale, 0.17f, rotYDeg = rotY, rotXDeg = -48f, color = c.bodyColor)
        val (arx, ary, arz) = pos(0.35f, 1.26f, 0.14f)
        gl.drawBox(vpMatrix, arx, ary, arz, 0.16f, 0.50f * crouchScale, 0.17f, rotYDeg = rotY, rotXDeg = -62f, color = c.bodyColor)

        // Weapon barrel
        val (gx, gy, gz) = pos(0.24f, 1.24f, 0.46f)
        gl.drawBox(vpMatrix, gx, gy, gz, 0.09f, 0.12f, 0.86f, rotYDeg = rotY, color = Color(0xFF141820))
        val (gex, gey, gez) = pos(0.24f, 1.27f, 0.48f)
        gl.drawBox(vpMatrix, gex, gey, gez, 0.10f, 0.05f, 0.45f, rotYDeg = rotY, color = c.weapon.bulletColor)

        // Muzzle Flash
        if (c.muzzleFlashTimer > 0f) {
            val (fx, fy, fz) = pos(0.24f, 1.26f, 0.96f)
            gl.drawBox(vpMatrix, fx, fy, fz, 0.26f, 0.26f, 0.26f, rotYDeg = rotY + 35f, color = GoldCoin)
        }

        // Head & Helmet/Band
        val (hx, hy, hz) = pos(0f, 1.82f, 0f)
        gl.drawBox(vpMatrix, hx, hy, hz, 0.32f, 0.34f, 0.32f, rotYDeg = rotY, color = c.skinTone)
        val (hbx, hby, hbz) = pos(0f, 1.97f, 0f)
        gl.drawBox(vpMatrix, hbx, hby, hbz, 0.35f, 0.13f, 0.35f, rotYDeg = rotY, color = c.accentColor)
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
