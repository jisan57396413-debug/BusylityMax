package com.example.engine3d

import android.opengl.GLES20
import android.opengl.Matrix
import androidx.compose.ui.graphics.Color
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class GlLitRendererHelper {
    private var program = 0
    private var uMvpHandle = 0
    private var uModelHandle = 0
    private var uColorHandle = 0
    private var uLightDirHandle = 0
    private var uFogColorHandle = 0
    private var uFogDensityHandle = 0
    private var uCamPosHandle = 0
    private var aPosHandle = 0
    private var aNormalHandle = 0

    private lateinit var cubeBuffer: FloatBuffer
    private lateinit var cylinderBuffer: FloatBuffer
    private lateinit var taperedTorsoBuffer: FloatBuffer
    private lateinit var limbBuffer: FloatBuffer
    private lateinit var sphereBuffer: FloatBuffer
    private lateinit var coneBuffer: FloatBuffer
    private var cylinderVertCount = 0
    private var taperedTorsoVertCount = 0
    private var limbVertCount = 0
    private var sphereVertCount = 0
    private var coneVertCount = 0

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
            varying float vDist;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vNormalWorld = mat3(uModelMatrix) * aNormal;
                vDist = length(worldPos.xyz - uCamPos);
                gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
            }
        """.trimIndent()

        val fs = """
            precision mediump float;
            uniform vec4 uColor;
            uniform vec3 uLightDir;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            varying vec3 vNormalWorld;
            varying float vDist;
            void main() {
                vec3 n = normalize(vNormalWorld);
                float ndl = max(dot(n, normalize(uLightDir)), 0.0);
                float rim = pow(1.0 - abs(n.z), 2.0) * 0.12;
                float hemi = clamp(n.y * 0.20 + 0.80, 0.55, 1.15);
                float shade = (0.40 + 0.60 * ndl) * hemi + rim;
                vec3 lit = uColor.rgb * shade;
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
        aPosHandle = GLES20.glGetAttribLocation(program, "aPosition")
        aNormalHandle = GLES20.glGetAttribLocation(program, "aNormal")

        cubeBuffer = buildUnitCube()
        buildFrustumCylinder(16, 1f, 1f).let {
            cylinderBuffer = it.first
            cylinderVertCount = it.second
        }
        // Athletic V-shape torso (wide shoulders at top=1.0, slim waist at bottom=0.68)
        buildFrustumCylinder(18, 1.0f, 0.68f).let {
            taperedTorsoBuffer = it.first
            taperedTorsoVertCount = it.second
        }
        // Tapered arm/leg limb (top=1.0, ankle/wrist=0.72)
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
        alpha: Float = 1f
    ) {
        setTransform(x, y, z, sx, sy, sz, rotYDeg, rotXDeg, rotZDeg)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        drawGeometry(cubeBuffer, 36, color, alpha)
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
        alpha: Float = 1f
    ) {
        setTransform(x, y, z, radius, height, radius, rotYDeg, rotXDeg, rotZDeg)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        drawGeometry(cylinderBuffer, cylinderVertCount, color, alpha)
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
        alpha: Float = 1f
    ) {
        setTransform(x, y, z, rx, height, rz, rotYDeg, rotXDeg, rotZDeg)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        when {
            taperedTorso -> drawGeometry(taperedTorsoBuffer, taperedTorsoVertCount, color, alpha)
            taperedLimb -> drawGeometry(limbBuffer, limbVertCount, color, alpha)
            else -> drawGeometry(cylinderBuffer, cylinderVertCount, color, alpha)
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
        alpha: Float = 1f
    ) {
        setTransform(x, y, z, rx, ry, rz, rotYDeg, rotXDeg, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        drawGeometry(sphereBuffer, sphereVertCount, color, alpha)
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
        alpha: Float = 1f
    ) {
        setTransform(x, y, z, radius, height, radius, rotYDeg, rotXDeg, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        drawGeometry(coneBuffer, coneVertCount, color, alpha)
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

    private fun drawGeometry(buffer: FloatBuffer, vertCount: Int, color: Color, alpha: Float) {
        GLES20.glUniformMatrix4fv(uMvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelHandle, 1, false, modelMatrix, 0)
        GLES20.glUniform4f(uColorHandle, color.red, color.green, color.blue, alpha)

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
