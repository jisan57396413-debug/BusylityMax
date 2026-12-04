package com.example.engine3d

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.CharacterBundle
import com.example.data.CharacterHairStyle
import com.example.data.GameCharacter
import com.example.data.WeaponSkin
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun Lobby3DStage(
    character: GameCharacter,
    bundle: CharacterBundle,
    weapon: WeaponSkin,
    emoteTrigger: Int,
    modifier: Modifier = Modifier
) {
    var rotationDeg by remember { mutableFloatStateOf(22f) }

    val renderer = remember { Lobby3DRenderer() }

    LaunchedEffect(character, bundle, weapon) {
        renderer.updateLoadout(character, bundle, weapon)
    }

    LaunchedEffect(emoteTrigger) {
        if (emoteTrigger > 0) {
            renderer.triggerEmote()
        }
    }

    LaunchedEffect(rotationDeg) {
        renderer.userYawDeg = rotationDeg
    }

    AndroidView(
        factory = { ctx: Context ->
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(2)
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            }
        },
        update = { view ->
            renderer.updateLoadout(character, bundle, weapon)
            renderer.userYawDeg = rotationDeg
            view.onResume()
        },
        modifier = modifier.pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                rotationDeg += dragAmount.x * 0.65f
            }
        }
    )

    DisposableEffect(Unit) {
        onDispose { }
    }
}

private class Lobby3DRenderer : GLSurfaceView.Renderer {
    private val gl = GlLitRendererHelper()
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)

    @Volatile
    var userYawDeg: Float = 22f

    @Volatile
    private var currentCharacter: GameCharacter? = null

    @Volatile
    private var currentBundle: CharacterBundle? = null

    @Volatile
    private var currentWeapon: WeaponSkin? = null

    @Volatile
    private var emoteTimer: Float = 0f

    private var startNs = System.nanoTime()
    private var lastNs = startNs

    fun updateLoadout(character: GameCharacter, bundle: CharacterBundle, weapon: WeaponSkin) {
        currentCharacter = character
        currentBundle = bundle
        currentWeapon = weapon
    }

    fun triggerEmote() {
        emoteTimer = 1.25f
    }

    override fun onSurfaceCreated(unused: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.08f, 0.11f, 0.18f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        gl.initGl()
        gl.setEnvironment(
            lx = 0.55f,
            ly = 0.72f,
            lz = 0.42f,
            fR = 0.15f,
            fG = 0.12f,
            fB = 0.14f,
            fDensity = 0.018f
        )
    }

    override fun onSurfaceChanged(unused: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val ratio = width.toFloat() / height.coerceAtLeast(1)
        Matrix.perspectiveM(projMatrix, 0, 44f, ratio, 0.5f, 180f)
    }

    override fun onDrawFrame(unused: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
        lastNs = now
        val elapsed = (now - startNs) / 1_000_000_000f

        if (emoteTimer > 0f) {
            emoteTimer = (emoteTimer - dt).coerceAtLeast(0f)
        }

        // Clean minimalist tactical backdrop (only the 3D character)
        GLES20.glClearColor(0.055f, 0.085f, 0.145f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val camX = 0f
        val camY = 1.65f
        val camZ = 4.95f
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, 1.18f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        gl.beginFrame(camX, camY, camZ)

        val char = currentCharacter ?: return
        val bundle = currentBundle ?: return
        val weapon = currentWeapon ?: return

        // Subtle soft shadow disc directly under the character's boots
        gl.drawCylinder(vpMatrix, 0f, 0.0f, 0f, 0.68f, 0.015f, color = Color(0xFF020408), alpha = 0.65f)

        // 3D Articulated Character Only
        val emoteProgress = if (emoteTimer > 0f) (1.25f - emoteTimer) / 1.25f else 0f
        val jumpY = if (emoteTimer > 0f) abs(sin(emoteProgress * PI.toFloat() * 2f)) * 0.45f else 0f
        val spinEmote = if (emoteTimer > 0f) emoteProgress * 360f else 0f
        val breath = sin(elapsed * 2.4f) * 0.025f
        val yaw = userYawDeg + spinEmote

        drawLobby3DCharacter(
            yawDeg = yaw,
            baseY = 0.02f + jumpY,
            breath = breath,
            emotePose = emoteTimer > 0f,
            char = char,
            bundle = bundle,
            weapon = weapon
        )
    }

    private fun drawLobby3DCharacter(
        yawDeg: Float,
        baseY: Float,
        breath: Float,
        emotePose: Boolean,
        char: GameCharacter,
        bundle: CharacterBundle,
        weapon: WeaponSkin
    ) {
        val rad = Math.toRadians(yawDeg.toDouble()).toFloat()
        val sinY = sin(rad)
        val cosY = cos(rad)

        fun worldPos(lx: Float, ly: Float, lz: Float): Triple<Float, Float, Float> {
            val wx = lx * cosY + lz * sinY
            val wz = -lx * sinY + lz * cosY
            return Triple(wx, baseY + ly, wz)
        }

        val jacket = bundle.primaryColor
        val trim = bundle.secondaryColor
        val accent = char.accentColor
        val pants = Color(0xFF1B2330)
        val boots = Color(0xFF10141C)

        // Boots & Legs
        listOf(-0.18f, 0.18f).forEach { lx ->
            val (bx, by, bz) = worldPos(lx, 0.11f, 0.03f)
            gl.drawBox(vpMatrix, bx, by, bz, 0.20f, 0.22f, 0.30f, rotYDeg = yawDeg, color = boots)
            val (px, py, pz) = worldPos(lx, 0.56f, 0f)
            gl.drawBox(vpMatrix, px, py, pz, 0.21f, 0.72f, 0.22f, rotYDeg = yawDeg, color = pants)
            val (kx, ky, kz) = worldPos(lx, 0.52f, 0.10f)
            gl.drawBox(vpMatrix, kx, ky, kz, 0.16f, 0.12f, 0.06f, rotYDeg = yawDeg, color = trim)
        }

        // Waist Belt
        val (wx, wy, wz) = worldPos(0f, 0.94f, 0f)
        gl.drawBox(vpMatrix, wx, wy, wz, 0.54f, 0.11f, 0.30f, rotYDeg = yawDeg, color = Color(0xFF121722))
        val (bx, by, bz) = worldPos(0f, 0.94f, 0.16f)
        gl.drawBox(vpMatrix, bx, by, bz, 0.14f, 0.08f, 0.04f, rotYDeg = yawDeg, color = accent)

        // Torso & Tactical Vest
        val (tx, ty, tz) = worldPos(0f, 1.34f + breath, 0f)
        gl.drawBox(vpMatrix, tx, ty, tz, 0.58f, 0.72f, 0.32f, rotYDeg = yawDeg, color = jacket)
        val (vx, vy, vz) = worldPos(0f, 1.38f + breath, 0.04f)
        gl.drawBox(vpMatrix, vx, vy, vz, 0.44f, 0.46f, 0.32f, rotYDeg = yawDeg, color = Color(0xFF1D2638))
        val (cx, cy, cz) = worldPos(0f, 1.44f + breath, 0.21f)
        gl.drawBox(vpMatrix, cx, cy, cz, 0.12f, 0.12f, 0.04f, rotYDeg = yawDeg, color = accent)

        // Shoulders & Arms
        val armRaise = if (emotePose) -38f else 18f
        val (slx, sly, slz) = worldPos(-0.37f, 1.40f + breath, 0.08f)
        gl.drawBox(vpMatrix, slx, sly, slz, 0.17f, 0.56f, 0.18f, rotYDeg = yawDeg, rotXDeg = armRaise, color = jacket)
        val (srx, sry, srz) = worldPos(0.37f, 1.40f + breath, 0.14f)
        gl.drawBox(vpMatrix, srx, sry, srz, 0.17f, 0.54f, 0.18f, rotYDeg = yawDeg, rotXDeg = -55f, color = trim)

        // Held 3D Rifle in Right Hand
        val (gx, gy, gz) = worldPos(0.24f, 1.28f + breath, 0.44f)
        gl.drawBox(vpMatrix, gx, gy, gz, 0.09f, 0.13f, 0.92f, rotYDeg = yawDeg - 18f, rotXDeg = 12f, color = Color(0xFF181F2C))
        val (gax, gay, gaz) = worldPos(0.24f, 1.31f + breath, 0.46f)
        gl.drawBox(vpMatrix, gax, gay, gaz, 0.10f, 0.06f, 0.48f, rotYDeg = yawDeg - 18f, rotXDeg = 12f, color = weapon.bulletColor)

        // Neck & Head
        val (nx, ny, nz) = worldPos(0f, 1.75f + breath, 0f)
        gl.drawCylinder(vpMatrix, nx, ny, nz, 0.09f, 0.14f, color = char.skinTone)
        val (hx, hy, hz) = worldPos(0f, 1.98f + breath, 0f)
        gl.drawBox(vpMatrix, hx, hy, hz, 0.34f, 0.36f, 0.34f, rotYDeg = yawDeg, color = char.skinTone)

        // Glasses / Visor / Mask
        if (char.hasGlasses) {
            val (ex, ey, ez) = worldPos(0f, 2.01f + breath, 0.18f)
            gl.drawBox(vpMatrix, ex, ey, ez, 0.30f, 0.09f, 0.04f, rotYDeg = yawDeg, color = accent)
        } else {
            val (ex1, ey1, ez1) = worldPos(-0.08f, 2.01f + breath, 0.175f)
            val (ex2, ey2, ez2) = worldPos(0.08f, 2.01f + breath, 0.175f)
            gl.drawBox(vpMatrix, ex1, ey1, ez1, 0.06f, 0.04f, 0.02f, rotYDeg = yawDeg, color = Color(0xFF101522))
            gl.drawBox(vpMatrix, ex2, ey2, ez2, 0.06f, 0.04f, 0.02f, rotYDeg = yawDeg, color = Color(0xFF101522))
        }
        if (char.hasMask) {
            val (mx, my, mz) = worldPos(0f, 1.88f + breath, 0.175f)
            gl.drawBox(vpMatrix, mx, my, mz, 0.30f, 0.14f, 0.05f, rotYDeg = yawDeg, color = Color(0xFF161D2B))
        }

        // Hair / Helmet / Hood
        when (char.hairStyle) {
            CharacterHairStyle.HELMET -> {
                val (hlx, hly, hlz) = worldPos(0f, 2.09f + breath, -0.01f)
                gl.drawBox(vpMatrix, hlx, hly, hlz, 0.39f, 0.22f, 0.40f, rotYDeg = yawDeg, color = Color(0xFF39495B))
                val (vfx, vfy, vfz) = worldPos(0f, 2.04f + breath, 0.19f)
                gl.drawBox(vpMatrix, vfx, vfy, vfz, 0.32f, 0.06f, 0.05f, rotYDeg = yawDeg, color = accent)
            }
            CharacterHairStyle.HOODED -> {
                val (hdx, hdy, hdz) = worldPos(0f, 2.04f + breath, -0.03f)
                gl.drawBox(vpMatrix, hdx, hdy, hdz, 0.41f, 0.38f, 0.39f, rotYDeg = yawDeg, color = jacket)
            }
            CharacterHairStyle.MOHAWK -> {
                val (mhx, mhy, mhz) = worldPos(0f, 2.21f + breath, 0f)
                gl.drawBox(vpMatrix, mhx, mhy, mhz, 0.11f, 0.18f, 0.36f, rotYDeg = yawDeg, color = char.hairColor)
            }
            CharacterHairStyle.PONYTAIL -> {
                val (hrx, hry, hrz) = worldPos(0f, 2.16f + breath, 0f)
                gl.drawBox(vpMatrix, hrx, hry, hrz, 0.36f, 0.12f, 0.36f, rotYDeg = yawDeg, color = char.hairColor)
                val (ptx, pty, ptz) = worldPos(0f, 1.98f + breath, -0.24f)
                gl.drawBox(vpMatrix, ptx, pty, ptz, 0.12f, 0.34f, 0.12f, rotYDeg = yawDeg, rotXDeg = 20f, color = char.hairColor)
            }
            else -> {
                val (hrx, hry, hrz) = worldPos(0f, 2.16f + breath, 0f)
                gl.drawBox(vpMatrix, hrx, hry, hrz, 0.37f, 0.14f, 0.37f, rotYDeg = yawDeg, color = char.hairColor)
            }
        }
    }
}
