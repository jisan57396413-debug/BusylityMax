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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.CharacterBundle
import com.example.data.GameCharacter
import com.example.data.WeaponSkin
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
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
    var glViewRef by remember { mutableStateOf<GLSurfaceView?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val appContext = LocalContext.current.applicationContext

    val renderer = remember { Lobby3DRenderer(appContext) }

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
        update = {
            renderer.updateLoadout(character, bundle, weapon)
            renderer.userYawDeg = rotationDeg
        },
        modifier = modifier.pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                rotationDeg += dragAmount.x * 0.65f
            }
        }
    )
}

private class Lobby3DRenderer(
    private val appContext: Context
) : GLSurfaceView.Renderer {
    private val gl = GlLitRendererHelper()
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private var viewWidth = 1280
    private var viewHeight = 720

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
        gl.loadBackgroundTexture(appContext, R.drawable.bg_lobby_spiderman)
        gl.setEnvironment(
            lx = 0.45f,
            ly = 0.72f,
            lz = 0.85f,
            fR = 0.06f,
            fG = 0.09f,
            fB = 0.16f,
            fDensity = 0.010f
        )
    }

    override fun onSurfaceChanged(unused: GL10?, width: Int, height: Int) {
        viewWidth = width.coerceAtLeast(1)
        viewHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
        val ratio = viewWidth.toFloat() / viewHeight
        Matrix.perspectiveM(projMatrix, 0, 40f, ratio, 0.5f, 180f)
    }

    override fun onDrawFrame(unused: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
        lastNs = now
        val elapsed = (now - startNs) / 1_000_000_000f

        if (emoteTimer > 0f) {
            emoteTimer = (emoteTimer - dt).coerceAtLeast(0f)
        }

        // Render attached Spider-Man cityscape lobby image behind the 3D character
        GLES20.glClearColor(0.062f, 0.094f, 0.162f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        gl.drawBackgroundQuad(viewWidth, viewHeight)

        val camX = 0f
        val camY = 1.32f
        val camZ = 3.55f
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, 0.96f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        gl.beginFrame(camX, camY, camZ)

        val char = currentCharacter ?: return
        val bundle = currentBundle ?: return
        val weapon = currentWeapon ?: return

        // Subtle soft shadow + rim disc directly under the character's boots
        gl.drawCylinder(vpMatrix, 0f, 0.006f, 0f, 0.62f, 0.012f, color = Color(0xFF03060C), alpha = 0.72f, specStrength = 0.08f, rimStrength = 0.10f)
        gl.drawCylinder(vpMatrix, 0f, 0.002f, 0f, 0.67f, 0.004f, color = bundle.secondaryColor, alpha = 0.30f, specStrength = 0.40f, rimStrength = 0.55f)

        // 3D Articulated Character Only
        val emoteProgress = if (emoteTimer > 0f) (1.25f - emoteTimer) / 1.25f else 0f
        val jumpY = if (emoteTimer > 0f) abs(sin(emoteProgress * PI.toFloat() * 2f)) * 0.40f else 0f
        val spinEmote = if (emoteTimer > 0f) emoteProgress * 360f else 0f
        val breath = sin(elapsed * 2.4f) * 0.018f
        val yaw = userYawDeg + spinEmote

        drawSculptedCharacter3D(
            gl = gl,
            vpMatrix = vpMatrix,
            cx = 0f,
            baseY = 0.02f + jumpY,
            cz = 0f,
            yawDeg = yaw,
            scaleY = 1.0f,
            breathOffset = breath,
            emotePose = emoteTimer > 0f,
            hasWeapon = true,
            skinTone = char.skinTone,
            jacketColor = bundle.primaryColor,
            trimColor = bundle.secondaryColor,
            accentColor = char.accentColor,
            hairColor = char.hairColor,
            weaponAccent = weapon.bulletColor,
            weaponId = weapon.id,
            weaponCategory = weapon.category,
            hairStyle = char.hairStyle,
            hasGlasses = char.hasGlasses,
            hasMask = char.hasMask,
            bundleId = bundle.id
        )
    }
}
