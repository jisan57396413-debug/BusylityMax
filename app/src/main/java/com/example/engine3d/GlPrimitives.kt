package com.example.engine3d

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

data class LoftRing(
    val y: Float,
    val rx: Float,
    val rz: Float,
    val offsetZ: Float = 0f,
    val chestBulge: Float = 0f
)

class GlLitRendererHelper {
    private var program = 0
    private var uMvpHandle = 0
    private var uModelHandle = 0
    private var uColorHandle = 0
    private var uLightDirHandle = 0
    private var uFogColorHandle = 0
    private var uFogDensityHandle = 0
    private var uCamPosHandle = 0
    private var uSpecStrengthHandle = 0
    private var uRimStrengthHandle = 0
    private var aPosHandle = 0
    private var aNormalHandle = 0

    // Fullscreen Textured Background Quad (for Lobby photo backdrop)
    private var bgProgram = 0
    private var bgPosHandle = 0
    private var bgTexCoordHandle = 0
    private var bgTextureUniformHandle = 0
    private var bgTextureId = 0
    private var bgAspectRatio = 16f / 9f
    private var bgQuadBuffer: FloatBuffer? = null
    private var lastBgCropRatio = -1f

    private lateinit var cubeBuffer: FloatBuffer
    private lateinit var cylinderBuffer: FloatBuffer
    private lateinit var taperedTorsoBuffer: FloatBuffer
    private lateinit var limbBuffer: FloatBuffer
    private lateinit var sphereBuffer: FloatBuffer
    private lateinit var coneBuffer: FloatBuffer

    // Sculpted Free Fire Hero Anatomical Meshes
    private lateinit var heroTorsoBuffer: FloatBuffer
    private lateinit var heroHeadBuffer: FloatBuffer
    private lateinit var heroThighBuffer: FloatBuffer
    private lateinit var heroCalfBuffer: FloatBuffer
    private lateinit var heroArmBuffer: FloatBuffer
    private lateinit var heroBootBuffer: FloatBuffer

    private var cylinderVertCount = 0
    private var taperedTorsoVertCount = 0
    private var limbVertCount = 0
    private var sphereVertCount = 0
    private var coneVertCount = 0
    private var heroTorsoVertCount = 0
    private var heroHeadVertCount = 0
    private var heroThighVertCount = 0
    private var heroCalfVertCount = 0
    private var heroArmVertCount = 0
    private var heroBootVertCount = 0

    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var lightX = 0.45f
    private var lightY = 0.85f
    private var lightZ = 0.35f
    private var fogR = 0.12f
    private var fogG = 0.18f
    private var fogB = 0.28f
    private var fogDensity = 0.008f

    fun initGl() {
        val vs = """
            uniform mat4 uMVPMatrix;
            uniform mat4 uModelMatrix;
            uniform vec3 uCamPos;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            varying vec3 vNormalWorld;
            varying vec3 vWorldPos;
            varying float vDist;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vNormalWorld = mat3(uModelMatrix) * aNormal;
                vDist = length(worldPos.xyz - uCamPos);
                gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
            }
        """.trimIndent()

        val fs = """
            precision mediump float;
            uniform vec4 uColor;
            uniform vec3 uLightDir;
            uniform vec3 uCamPos;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uSpecStrength;
            uniform float uRimStrength;
            varying vec3 vNormalWorld;
            varying vec3 vWorldPos;
            varying float vDist;
            void main() {
                vec3 n = normalize(vNormalWorld);
                vec3 l = normalize(uLightDir);
                vec3 v = normalize(uCamPos - vWorldPos);

                // 3-Point Studio Lighting: Key Light + Warm/Cool Fill + Back Rim
                float ndl = max(dot(n, l), 0.0);
                vec3 fillDir = normalize(vec3(-l.x * 0.85, 0.35, -l.z * 0.6 + 0.5));
                float fill = max(dot(n, fillDir), 0.0) * 0.34;
                float hemi = clamp(n.y * 0.22 + 0.78, 0.56, 1.14);

                // Blinn-Phong Specular Highlight
                vec3 h = normalize(l + v);
                float spec = pow(max(dot(n, h), 0.0), 28.0) * uSpecStrength;

                // Free Fire Max Hero Fresnel Edge Rim
                float fresnel = pow(1.0 - max(dot(n, v), 0.0), 2.4);
                vec3 rimCol = vec3(0.45, 0.78, 1.0) * fresnel * uRimStrength;

                float diffuse = (0.38 + 0.62 * ndl + fill) * hemi;
                vec3 lit = uColor.rgb * diffuse + vec3(spec) + rimCol;

                float fogFactor = 1.0 - clamp(exp(-pow(vDist * uFogDensity, 1.6)), 0.0, 1.0);
                vec3 finalRgb = mix(lit, uFogColor, fogFactor);
                gl_FragColor = vec4(finalRgb, uColor.a);
            }
        """.trimIndent()

        val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, vs)
        val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fs)
        program = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vertexShader)
            GLES20.glAttachShader(it, fragmentShader)
            GLES20.glLinkProgram(it)
        }

        uMvpHandle = GLES20.glGetUniformLocation(program, "uMVPMatrix")
        uModelHandle = GLES20.glGetUniformLocation(program, "uModelMatrix")
        uColorHandle = GLES20.glGetUniformLocation(program, "uColor")
        uLightDirHandle = GLES20.glGetUniformLocation(program, "uLightDir")
        uFogColorHandle = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogDensityHandle = GLES20.glGetUniformLocation(program, "uFogDensity")
        uCamPosHandle = GLES20.glGetUniformLocation(program, "uCamPos")
        uSpecStrengthHandle = GLES20.glGetUniformLocation(program, "uSpecStrength")
        uRimStrengthHandle = GLES20.glGetUniformLocation(program, "uRimStrength")
        aPosHandle = GLES20.glGetAttribLocation(program, "aPosition")
        aNormalHandle = GLES20.glGetAttribLocation(program, "aNormal")

        val bgVs = """
            attribute vec2 aPosition;
            attribute vec2 aTexCoord;
            varying vec2 vTexCoord;
            void main() {
                vTexCoord = aTexCoord;
                gl_Position = vec4(aPosition, 0.0, 1.0);
            }
        """.trimIndent()
        val bgFs = """
            precision mediump float;
            uniform sampler2D uTexture;
            varying vec2 vTexCoord;
            void main() {
                vec4 tex = texture2D(uTexture, vTexCoord);
                float edgeDarken = mix(0.84, 0.96, clamp(vTexCoord.y, 0.0, 1.0));
                gl_FragColor = vec4(tex.rgb * edgeDarken, 1.0);
            }
        """.trimIndent()
        val bgVShader = compileShader(GLES20.GL_VERTEX_SHADER, bgVs)
        val bgFShader = compileShader(GLES20.GL_FRAGMENT_SHADER, bgFs)
        bgProgram = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, bgVShader)
            GLES20.glAttachShader(it, bgFShader)
            GLES20.glLinkProgram(it)
        }
        bgPosHandle = GLES20.glGetAttribLocation(bgProgram, "aPosition")
        bgTexCoordHandle = GLES20.glGetAttribLocation(bgProgram, "aTexCoord")
        bgTextureUniformHandle = GLES20.glGetUniformLocation(bgProgram, "uTexture")

        cubeBuffer = buildUnitCube()
        buildFrustumCylinder(16, 1f, 1f).let {
            cylinderBuffer = it.first
            cylinderVertCount = it.second
        }
        buildFrustumCylinder(18, 1.0f, 0.68f).let {
            taperedTorsoBuffer = it.first
            taperedTorsoVertCount = it.second
        }
        buildFrustumCylinder(14, 1.0f, 0.72f).let {
            limbBuffer = it.first
            limbVertCount = it.second
        }
        buildUnitSphere(14, 18).let {
            sphereBuffer = it.first
            sphereVertCount = it.second
        }
        buildUnitCone(16).let {
            coneBuffer = it.first
            coneVertCount = it.second
        }

        // Sculpted athletic V-tapered torso (normalized y = -0.5..0.5)
        buildLoftedMesh(
            rings = listOf(
                LoftRing(-0.50f, 0.74f, 0.66f, offsetZ = 0.00f),
                LoftRing(-0.34f, 0.66f, 0.62f, offsetZ = 0.02f),
                LoftRing(-0.12f, 0.72f, 0.70f, offsetZ = 0.05f),
                LoftRing(0.14f, 0.92f, 0.84f, offsetZ = 0.08f, chestBulge = 0.16f),
                LoftRing(0.32f, 1.04f, 0.86f, offsetZ = 0.06f, chestBulge = 0.18f),
                LoftRing(0.44f, 0.94f, 0.72f, offsetZ = 0.00f),
                LoftRing(0.50f, 0.56f, 0.52f, offsetZ = -0.02f)
            ),
            segments = 20
        ).let {
            heroTorsoBuffer = it.first
            heroTorsoVertCount = it.second
        }

        // Sculpted human head & jawline (chin -> jaw -> cheeks -> brow -> crown)
        buildLoftedMesh(
            rings = listOf(
                LoftRing(-0.50f, 0.24f, 0.26f, offsetZ = 0.10f),
                LoftRing(-0.42f, 0.44f, 0.52f, offsetZ = 0.14f),
                LoftRing(-0.26f, 0.68f, 0.72f, offsetZ = 0.08f),
                LoftRing(-0.08f, 0.86f, 0.88f, offsetZ = 0.04f),
                LoftRing(0.10f, 0.94f, 0.96f, offsetZ = 0.02f),
                LoftRing(0.26f, 0.92f, 0.98f, offsetZ = -0.02f),
                LoftRing(0.40f, 0.76f, 0.84f, offsetZ = -0.04f),
                LoftRing(0.50f, 0.34f, 0.38f, offsetZ = -0.05f)
            ),
            segments = 20
        ).let {
            heroHeadBuffer = it.first
            heroHeadVertCount = it.second
        }

        // Muscular Thigh (hip -> quad bulge -> tapered knee)
        buildLoftedMesh(
            rings = listOf(
                LoftRing(-0.50f, 0.74f, 0.74f),
                LoftRing(-0.22f, 0.84f, 0.86f, offsetZ = 0.04f),
                LoftRing(0.10f, 0.98f, 1.00f, offsetZ = 0.06f),
                LoftRing(0.36f, 1.04f, 1.02f),
                LoftRing(0.50f, 0.96f, 0.94f)
            ),
            segments = 16
        ).let {
            heroThighBuffer = it.first
            heroThighVertCount = it.second
        }

        // Muscular Calf (knee -> gastrocnemius curve -> slim ankle)
        buildLoftedMesh(
            rings = listOf(
                LoftRing(-0.50f, 0.62f, 0.66f),
                LoftRing(-0.25f, 0.70f, 0.74f, offsetZ = -0.04f),
                LoftRing(0.08f, 0.94f, 1.00f, offsetZ = -0.06f),
                LoftRing(0.34f, 0.90f, 0.92f, offsetZ = 0.02f),
                LoftRing(0.50f, 0.82f, 0.84f)
            ),
            segments = 16
        ).let {
            heroCalfBuffer = it.first
            heroCalfVertCount = it.second
        }

        // Athletic Arm Segment (smooth shoulder/elbow -> bicep/forearm taper -> wrist)
        buildLoftedMesh(
            rings = listOf(
                LoftRing(-0.50f, 0.70f, 0.70f),
                LoftRing(-0.18f, 0.82f, 0.84f),
                LoftRing(0.16f, 0.98f, 1.00f),
                LoftRing(0.38f, 0.96f, 0.96f),
                LoftRing(0.50f, 0.82f, 0.82f)
            ),
            segments = 14
        ).let {
            heroArmBuffer = it.first
            heroArmVertCount = it.second
        }

        // Contoured Combat Boot (sole -> toe/heel -> ankle collar)
        buildLoftedMesh(
            rings = listOf(
                LoftRing(-0.50f, 0.96f, 1.04f, offsetZ = 0.08f),
                LoftRing(-0.22f, 1.00f, 1.08f, offsetZ = 0.12f),
                LoftRing(0.05f, 0.90f, 0.92f, offsetZ = 0.04f),
                LoftRing(0.32f, 0.74f, 0.68f, offsetZ = -0.08f),
                LoftRing(0.50f, 0.68f, 0.62f, offsetZ = -0.10f)
            ),
            segments = 16
        ).let {
            heroBootBuffer = it.first
            heroBootVertCount = it.second
        }
    }

    fun setEnvironment(
        lx: Float,
        ly: Float,
        lz: Float,
        fR: Float,
        fG: Float,
        fB: Float,
        fDensity: Float
    ) {
        lightX = lx
        lightY = ly
        lightZ = lz
        fogR = fR
        fogG = fG
        fogB = fB
        fogDensity = fDensity
    }

    fun loadBackgroundTexture(context: Context, @DrawableRes resId: Int) {
        val options = BitmapFactory.Options().apply { inScaled = false }
        val bitmap = BitmapFactory.decodeResource(context.resources, resId, options) ?: return
        bgAspectRatio = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1)

        val texIds = IntArray(1)
        GLES20.glGenTextures(1, texIds, 0)
        bgTextureId = texIds[0]
        if (bgTextureId != 0) {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, bgTextureId)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        }
        bitmap.recycle()
        lastBgCropRatio = -1f
    }

    fun drawBackgroundQuad(viewWidth: Int, viewHeight: Int) {
        if (bgTextureId == 0 || bgProgram == 0 || viewWidth <= 0 || viewHeight <= 0) return

        val viewAspect = viewWidth.toFloat() / viewHeight.coerceAtLeast(1)
        if (bgQuadBuffer == null || kotlin.math.abs(viewAspect - lastBgCropRatio) > 0.002f) {
            lastBgCropRatio = viewAspect
            var u0 = 0f
            var u1 = 1f
            var v0 = 0f
            var v1 = 1f
            if (viewAspect > bgAspectRatio) {
                val scale = bgAspectRatio / viewAspect
                val pad = (1f - scale) * 0.5f
                v0 = pad
                v1 = 1f - pad
            } else {
                val scale = viewAspect / bgAspectRatio
                val pad = (1f - scale) * 0.5f
                u0 = pad
                u1 = 1f - pad
            }
            // Note: Android Bitmap top is v = 0, bottom is v = 1
            val verts = floatArrayOf(
                -1f, -1f, u0, v1,
                1f, -1f, u1, v1,
                1f, 1f, u1, v0,
                -1f, -1f, u0, v1,
                1f, 1f, u1, v0,
                -1f, 1f, u0, v0
            )
            bgQuadBuffer = toFloatBuffer(verts)
        }

        val buf = bgQuadBuffer ?: return
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)

        GLES20.glUseProgram(bgProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, bgTextureId)
        GLES20.glUniform1i(bgTextureUniformHandle, 0)

        val stride = 4 * 4
        buf.position(0)
        GLES20.glEnableVertexAttribArray(bgPosHandle)
        GLES20.glVertexAttribPointer(bgPosHandle, 2, GLES20.GL_FLOAT, false, stride, buf)

        buf.position(2)
        GLES20.glEnableVertexAttribArray(bgTexCoordHandle)
        GLES20.glVertexAttribPointer(bgTexCoordHandle, 2, GLES20.GL_FLOAT, false, stride, buf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
        GLES20.glDisableVertexAttribArray(bgPosHandle)
        GLES20.glDisableVertexAttribArray(bgTexCoordHandle)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)

        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    fun beginFrame(camX: Float, camY: Float, camZ: Float) {
        GLES20.glUseProgram(program)
        GLES20.glUniform3f(uLightDirHandle, lightX, lightY, lightZ)
        GLES20.glUniform3f(uFogColorHandle, fogR, fogG, fogB)
        GLES20.glUniform1f(uFogDensityHandle, fogDensity)
        GLES20.glUniform3f(uCamPosHandle, camX, camY, camZ)
    }

    fun drawBox(
        vpMatrix: FloatArray,
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        rotZDeg: Float = 0f,
        color: Color,
        alpha: Float = 1f,
        specStrength: Float = 0.25f,
        rimStrength: Float = 0.26f
    ) {
        setTransform(x, y, z, sx, sy, sz, rotYDeg, rotXDeg, rotZDeg)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        drawGeometry(cubeBuffer, 36, color, alpha, specStrength, rimStrength)
    }

    fun drawCylinder(
        vpMatrix: FloatArray,
        x: Float,
        y: Float,
        z: Float,
        radius: Float,
        height: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        rotZDeg: Float = 0f,
        color: Color,
        alpha: Float = 1f,
        specStrength: Float = 0.25f,
        rimStrength: Float = 0.24f
    ) {
        setTransform(x, y, z, radius, height, radius, rotYDeg, rotXDeg, rotZDeg)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        drawGeometry(cylinderBuffer, cylinderVertCount, color, alpha, specStrength, rimStrength)
    }

    fun drawEllipsoidCylinder(
        vpMatrix: FloatArray,
        x: Float,
        y: Float,
        z: Float,
        rx: Float,
        height: Float,
        rz: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        rotZDeg: Float = 0f,
        taperedTorso: Boolean = false,
        taperedLimb: Boolean = false,
        color: Color,
        alpha: Float = 1f,
        specStrength: Float = 0.24f,
        rimStrength: Float = 0.30f
    ) {
        setTransform(x, y, z, rx, height, rz, rotYDeg, rotXDeg, rotZDeg)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        when {
            taperedTorso -> drawGeometry(taperedTorsoBuffer, taperedTorsoVertCount, color, alpha, specStrength, rimStrength)
            taperedLimb -> drawGeometry(limbBuffer, limbVertCount, color, alpha, specStrength, rimStrength)
            else -> drawGeometry(cylinderBuffer, cylinderVertCount, color, alpha, specStrength, rimStrength)
        }
    }

    fun drawHeroTorso(
        vpMatrix: FloatArray,
        x: Float,
        y: Float,
        z: Float,
        rx: Float,
        height: Float,
        rz: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        rotZDeg: Float = 0f,
        color: Color,
        alpha: Float = 1f,
        specStrength: Float = 0.28f,
        rimStrength: Float = 0.36f
    ) {
        setTransform(x, y, z, rx, height, rz, rotYDeg, rotXDeg, rotZDeg)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        drawGeometry(heroTorsoBuffer, heroTorsoVertCount, color, alpha, specStrength, rimStrength)
    }

    fun drawHeroHead(
        vpMatrix: FloatArray,
        x: Float,
        y: Float,
        z: Float,
        rx: Float,
        height: Float,
        rz: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        color: Color,
        specStrength: Float = 0.14f,
        rimStrength: Float = 0.32f
    ) {
        setTransform(x, y, z, rx, height, rz, rotYDeg, rotXDeg, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        drawGeometry(heroHeadBuffer, heroHeadVertCount, color, 1f, specStrength, rimStrength)
    }

    fun drawHeroBoot(
        vpMatrix: FloatArray,
        x: Float,
        y: Float,
        z: Float,
        rx: Float,
        height: Float,
        rz: Float,
        rotYDeg: Float = 0f,
        color: Color,
        specStrength: Float = 0.32f,
        rimStrength: Float = 0.26f
    ) {
        setTransform(x, y, z, rx, height, rz, rotYDeg, 0f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        drawGeometry(heroBootBuffer, heroBootVertCount, color, 1f, specStrength, rimStrength)
    }

    /**
     * Connects two world-space joint coordinates cleanly with a sculpted anatomical limb segment
     * (aligning local +Y axis from start -> end so shoulders, elbows, hands, hips, and knees never detach!).
     */
    fun drawLimbSegment(
        vpMatrix: FloatArray,
        start: Triple<Float, Float, Float>,
        end: Triple<Float, Float, Float>,
        rx: Float,
        rz: Float = rx,
        limbKind: Int = 0, // 0 = arm, 1 = thigh, 2 = calf
        color: Color,
        specStrength: Float = 0.20f,
        rimStrength: Float = 0.30f
    ) {
        val dx = end.first - start.first
        val dy = end.second - start.second
        val dz = end.third - start.third
        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.02f)

        val mx = (start.first + end.first) * 0.5f
        val my = (start.second + end.second) * 0.5f
        val mz = (start.third + end.third) * 0.5f

        val ux = dx / len
        val uy = dy / len
        val uz = dz / len

        // Align local +Y to (ux, uy, uz) via axis-angle rotation from (0,1,0)
        val dot = uy.coerceIn(-1f, 1f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, mx, my, mz)
        val ax = uz
        val az = -ux
        val aLen = hypot(ax, az)
        if (aLen > 1e-4f) {
            val angleDeg = Math.toDegrees(kotlin.math.acos(dot.toDouble())).toFloat()
            Matrix.rotateM(modelMatrix, 0, angleDeg, ax / aLen, 0f, az / aLen)
        } else if (dot < 0f) {
            Matrix.rotateM(modelMatrix, 0, 180f, 1f, 0f, 0f)
        }
        Matrix.scaleM(modelMatrix, 0, rx, len, rz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        when (limbKind) {
            1 -> drawGeometry(heroThighBuffer, heroThighVertCount, color, 1f, specStrength, rimStrength)
            2 -> drawGeometry(heroCalfBuffer, heroCalfVertCount, color, 1f, specStrength, rimStrength)
            else -> drawGeometry(heroArmBuffer, heroArmVertCount, color, 1f, specStrength, rimStrength)
        }
    }

    fun drawSphere(
        vpMatrix: FloatArray,
        x: Float,
        y: Float,
        z: Float,
        rx: Float,
        ry: Float = rx,
        rz: Float = rx,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        color: Color,
        alpha: Float = 1f,
        specStrength: Float = 0.22f,
        rimStrength: Float = 0.28f
    ) {
        setTransform(x, y, z, rx, ry, rz, rotYDeg, rotXDeg, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        drawGeometry(sphereBuffer, sphereVertCount, color, alpha, specStrength, rimStrength)
    }

    fun drawCone(
        vpMatrix: FloatArray,
        x: Float,
        y: Float,
        z: Float,
        radius: Float,
        height: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        color: Color,
        alpha: Float = 1f,
        specStrength: Float = 0.16f,
        rimStrength: Float = 0.22f
    ) {
        setTransform(x, y, z, radius, height, radius, rotYDeg, rotXDeg, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        drawGeometry(coneBuffer, coneVertCount, color, alpha, specStrength, rimStrength)
    }

    private fun setTransform(
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        rotYDeg: Float,
        rotXDeg: Float,
        rotZDeg: Float
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (rotYDeg != 0f) Matrix.rotateM(modelMatrix, 0, rotYDeg, 0f, 1f, 0f)
        if (rotXDeg != 0f) Matrix.rotateM(modelMatrix, 0, rotXDeg, 1f, 0f, 0f)
        if (rotZDeg != 0f) Matrix.rotateM(modelMatrix, 0, rotZDeg, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
    }

    private fun drawGeometry(
        buffer: FloatBuffer,
        vertCount: Int,
        color: Color,
        alpha: Float,
        specStrength: Float,
        rimStrength: Float
    ) {
        GLES20.glUniformMatrix4fv(uMvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelHandle, 1, false, modelMatrix, 0)
        GLES20.glUniform4f(uColorHandle, color.red, color.green, color.blue, alpha)
        GLES20.glUniform1f(uSpecStrengthHandle, specStrength)
        GLES20.glUniform1f(uRimStrengthHandle, rimStrength)

        val stride = 6 * 4
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(aPosHandle)
        GLES20.glVertexAttribPointer(aPosHandle, 3, GLES20.GL_FLOAT, false, stride, buffer)

        buffer.position(3)
        GLES20.glEnableVertexAttribArray(aNormalHandle)
        GLES20.glVertexAttribPointer(aNormalHandle, 3, GLES20.GL_FLOAT, false, stride, buffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertCount)
        GLES20.glDisableVertexAttribArray(aPosHandle)
        GLES20.glDisableVertexAttribArray(aNormalHandle)
    }

    private fun compileShader(type: Int, code: String): Int {
        return GLES20.glCreateShader(type).also { shader ->
            GLES20.glShaderSource(shader, code)
            GLES20.glCompileShader(shader)
        }
    }

    private fun toFloatBuffer(arr: FloatArray): FloatBuffer {
        return ByteBuffer.allocateDirect(arr.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(arr)
                position(0)
            }
    }

    private fun buildLoftedMesh(rings: List<LoftRing>, segments: Int): Pair<FloatBuffer, Int> {
        val list = ArrayList<Float>((rings.size - 1) * segments * 6 * 6 + segments * 12 * 6)
        val step = (2.0 * PI / segments).toFloat()

        fun ringPoint(r: LoftRing, angle: Float): Triple<Float, Float, Float> {
            val c = cos(angle)
            val s = sin(angle)
            val bulge = if (s > 0f && r.chestBulge > 0f) r.chestBulge * s * (0.6f + 0.4f * absCos(c)) else 0f
            return Triple(c * r.rx, r.y, s * r.rz + r.offsetZ + bulge)
        }

        fun ringNormal(rIdx: Int, angle: Float): Triple<Float, Float, Float> {
            val r = rings[rIdx]
            val c = cos(angle)
            val s = sin(angle)
            val prev = rings[(rIdx - 1).coerceAtLeast(0)]
            val next = rings[(rIdx + 1).coerceAtMost(rings.lastIndex)]
            val dr = ((next.rx - prev.rx) + (next.rz - prev.rz)) * 0.5f
            val dy = (next.y - prev.y).coerceAtLeast(0.02f)
            val slope = -dr / dy
            val nx = c / r.rx.coerceAtLeast(0.1f)
            val nz = s / r.rz.coerceAtLeast(0.1f)
            val ny = slope
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
            return Triple(nx / len, ny / len, nz / len)
        }

        for (ri in 0 until rings.lastIndex) {
            val r0 = rings[ri]
            val r1 = rings[ri + 1]
            for (si in 0 until segments) {
                val a0 = si * step
                val a1 = (si + 1) * step

                val p00 = ringPoint(r0, a0)
                val p01 = ringPoint(r0, a1)
                val p10 = ringPoint(r1, a0)
                val p11 = ringPoint(r1, a1)

                val n00 = ringNormal(ri, a0)
                val n01 = ringNormal(ri, a1)
                val n10 = ringNormal(ri + 1, a0)
                val n11 = ringNormal(ri + 1, a1)

                addVert(list, p00.first, p00.second, p00.third, n00.first, n00.second, n00.third)
                addVert(list, p01.first, p01.second, p01.third, n01.first, n01.second, n01.third)
                addVert(list, p11.first, p11.second, p11.third, n11.first, n11.second, n11.third)

                addVert(list, p00.first, p00.second, p00.third, n00.first, n00.second, n00.third)
                addVert(list, p11.first, p11.second, p11.third, n11.first, n11.second, n11.third)
                addVert(list, p10.first, p10.second, p10.third, n10.first, n10.second, n10.third)
            }
        }

        // Bottom & top caps
        val bot = rings.first()
        val top = rings.last()
        for (si in 0 until segments) {
            val a0 = si * step
            val a1 = (si + 1) * step
            val b0 = ringPoint(bot, a0)
            val b1 = ringPoint(bot, a1)
            addVert(list, 0f, bot.y, bot.offsetZ, 0f, -1f, 0f)
            addVert(list, b1.first, b1.second, b1.third, 0f, -1f, 0f)
            addVert(list, b0.first, b0.second, b0.third, 0f, -1f, 0f)

            val t0 = ringPoint(top, a0)
            val t1 = ringPoint(top, a1)
            addVert(list, 0f, top.y, top.offsetZ, 0f, 1f, 0f)
            addVert(list, t0.first, t0.second, t0.third, 0f, 1f, 0f)
            addVert(list, t1.first, t1.second, t1.third, 0f, 1f, 0f)
        }

        return toFloatBuffer(list.toFloatArray()) to (list.size / 6)
    }

    private fun absCos(v: Float): Float = if (v < 0f) -v else v

    private fun buildUnitCube(): FloatBuffer {
        val v = floatArrayOf(
            // Front (+Z)
            -0.5f, -0.5f, 0.5f, 0f, 0f, 1f,
            0.5f, -0.5f, 0.5f, 0f, 0f, 1f,
            0.5f, 0.5f, 0.5f, 0f, 0f, 1f,
            -0.5f, -0.5f, 0.5f, 0f, 0f, 1f,
            0.5f, 0.5f, 0.5f, 0f, 0f, 1f,
            -0.5f, 0.5f, 0.5f, 0f, 0f, 1f,
            // Back (-Z)
            0.5f, -0.5f, -0.5f, 0f, 0f, -1f,
            -0.5f, -0.5f, -0.5f, 0f, 0f, -1f,
            -0.5f, 0.5f, -0.5f, 0f, 0f, -1f,
            0.5f, -0.5f, -0.5f, 0f, 0f, -1f,
            -0.5f, 0.5f, -0.5f, 0f, 0f, -1f,
            0.5f, 0.5f, -0.5f, 0f, 0f, -1f,
            // Left (-X)
            -0.5f, -0.5f, -0.5f, -1f, 0f, 0f,
            -0.5f, -0.5f, 0.5f, -1f, 0f, 0f,
            -0.5f, 0.5f, 0.5f, -1f, 0f, 0f,
            -0.5f, -0.5f, -0.5f, -1f, 0f, 0f,
            -0.5f, 0.5f, 0.5f, -1f, 0f, 0f,
            -0.5f, 0.5f, -0.5f, -1f, 0f, 0f,
            // Right (+X)
            0.5f, -0.5f, 0.5f, 1f, 0f, 0f,
            0.5f, -0.5f, -0.5f, 1f, 0f, 0f,
            0.5f, 0.5f, -0.5f, 1f, 0f, 0f,
            0.5f, -0.5f, 0.5f, 1f, 0f, 0f,
            0.5f, 0.5f, -0.5f, 1f, 0f, 0f,
            0.5f, 0.5f, 0.5f, 1f, 0f, 0f,
            // Top (+Y)
            -0.5f, 0.5f, 0.5f, 0f, 1f, 0f,
            0.5f, 0.5f, 0.5f, 0f, 1f, 0f,
            0.5f, 0.5f, -0.5f, 0f, 1f, 0f,
            -0.5f, 0.5f, 0.5f, 0f, 1f, 0f,
            0.5f, 0.5f, -0.5f, 0f, 1f, 0f,
            -0.5f, 0.5f, -0.5f, 0f, 1f, 0f,
            // Bottom (-Y)
            -0.5f, -0.5f, -0.5f, 0f, -1f, 0f,
            0.5f, -0.5f, -0.5f, 0f, -1f, 0f,
            0.5f, -0.5f, 0.5f, 0f, -1f, 0f,
            -0.5f, -0.5f, -0.5f, 0f, -1f, 0f,
            0.5f, -0.5f, 0.5f, 0f, -1f, 0f,
            -0.5f, -0.5f, 0.5f, 0f, -1f, 0f
        )
        return toFloatBuffer(v)
    }

    private fun buildFrustumCylinder(segments: Int, topR: Float, botR: Float): Pair<FloatBuffer, Int> {
        val list = ArrayList<Float>(segments * 12 * 6)
        val step = (2.0 * PI / segments).toFloat()
        val slopeY = (botR - topR)
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0)
            val s0 = sin(a0)
            val c1 = cos(a1)
            val s1 = sin(a1)

            val bx0 = c0 * botR
            val bz0 = s0 * botR
            val bx1 = c1 * botR
            val bz1 = s1 * botR
            val tx0 = c0 * topR
            val tz0 = s0 * topR
            val tx1 = c1 * topR
            val tz1 = s1 * topR

            val nLen0 = hypot(c0, slopeY).coerceAtLeast(0.01f)
            val n0y = slopeY / nLen0
            val n0x = c0 / nLen0
            val n0z = s0 / nLen0

            val nLen1 = hypot(c1, slopeY).coerceAtLeast(0.01f)
            val n1y = slopeY / nLen1
            val n1x = c1 / nLen1
            val n1z = s1 / nLen1

            addVert(list, bx0, -0.5f, bz0, n0x, n0y, n0z)
            addVert(list, bx1, -0.5f, bz1, n1x, n1y, n1z)
            addVert(list, tx1, 0.5f, tz1, n1x, n1y, n1z)
            addVert(list, bx0, -0.5f, bz0, n0x, n0y, n0z)
            addVert(list, tx1, 0.5f, tz1, n1x, n1y, n1z)
            addVert(list, tx0, 0.5f, tz0, n0x, n0y, n0z)

            addVert(list, 0f, 0.5f, 0f, 0f, 1f, 0f)
            addVert(list, tx0, 0.5f, tz0, 0f, 1f, 0f)
            addVert(list, tx1, 0.5f, tz1, 0f, 1f, 0f)

            addVert(list, 0f, -0.5f, 0f, 0f, -1f, 0f)
            addVert(list, bx1, -0.5f, bz1, 0f, -1f, 0f)
            addVert(list, bx0, -0.5f, bz0, 0f, -1f, 0f)
        }
        return toFloatBuffer(list.toFloatArray()) to (list.size / 6)
    }

    private fun buildUnitSphere(stacks: Int, slices: Int): Pair<FloatBuffer, Int> {
        val list = ArrayList<Float>(stacks * slices * 6 * 6)
        for (i in 0 until stacks) {
            val phi0 = (PI * i / stacks - PI / 2.0).toFloat()
            val phi1 = (PI * (i + 1) / stacks - PI / 2.0).toFloat()
            val y0 = sin(phi0)
            val r0 = cos(phi0)
            val y1 = sin(phi1)
            val r1 = cos(phi1)
            for (j in 0 until slices) {
                val th0 = (2.0 * PI * j / slices).toFloat()
                val th1 = (2.0 * PI * (j + 1) / slices).toFloat()
                val c0 = cos(th0)
                val s0 = sin(th0)
                val c1 = cos(th1)
                val s1 = sin(th1)

                val p00x = r0 * c0; val p00z = r0 * s0
                val p01x = r0 * c1; val p01z = r0 * s1
                val p10x = r1 * c0; val p10z = r1 * s0
                val p11x = r1 * c1; val p11z = r1 * s1

                addVert(list, p00x, y0, p00z, p00x, y0, p00z)
                addVert(list, p01x, y0, p01z, p01x, y0, p01z)
                addVert(list, p11x, y1, p11z, p11x, y1, p11z)

                addVert(list, p00x, y0, p00z, p00x, y0, p00z)
                addVert(list, p11x, y1, p11z, p11x, y1, p11z)
                addVert(list, p10x, y1, p10z, p10x, y1, p10z)
            }
        }
        return toFloatBuffer(list.toFloatArray()) to (list.size / 6)
    }

    private fun buildUnitCone(segments: Int): Pair<FloatBuffer, Int> {
        val list = ArrayList<Float>(segments * 6 * 6)
        val step = (2.0 * PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val x0 = cos(a0)
            val z0 = sin(a0)
            val x1 = cos(a1)
            val z1 = sin(a1)
            val xm = (x0 + x1) * 0.5f
            val zm = (z0 + z1) * 0.5f
            addVert(list, x0, -0.5f, z0, x0, 0.45f, z0)
            addVert(list, x1, -0.5f, z1, x1, 0.45f, z1)
            addVert(list, 0f, 0.5f, 0f, xm, 0.45f, zm)

            addVert(list, 0f, -0.5f, 0f, 0f, -1f, 0f)
            addVert(list, x1, -0.5f, z1, 0f, -1f, 0f)
            addVert(list, x0, -0.5f, z0, 0f, -1f, 0f)
        }
        return toFloatBuffer(list.toFloatArray()) to (list.size / 6)
    }

    private fun addVert(
        out: MutableList<Float>,
        x: Float,
        y: Float,
        z: Float,
        nx: Float,
        ny: Float,
        nz: Float
    ) {
        out.add(x)
        out.add(y)
        out.add(z)
        out.add(nx)
        out.add(ny)
        out.add(nz)
    }
}
