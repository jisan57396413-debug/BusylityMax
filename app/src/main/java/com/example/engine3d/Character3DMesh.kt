package com.example.engine3d

import androidx.compose.ui.graphics.Color
import com.example.data.CharacterHairStyle
import kotlin.math.cos
import kotlin.math.sin

fun drawSculptedCharacter3D(
    gl: GlLitRendererHelper,
    vpMatrix: FloatArray,
    cx: Float,
    baseY: Float,
    cz: Float,
    yawDeg: Float,
    scaleY: Float = 1f,
    breathOffset: Float = 0f,
    legSwingDeg: Float = 0f,
    emotePose: Boolean = false,
    hasWeapon: Boolean = true,
    muzzleFlash: Boolean = false,
    skinTone: Color,
    jacketColor: Color,
    trimColor: Color,
    accentColor: Color,
    hairColor: Color,
    weaponAccent: Color,
    hairStyle: CharacterHairStyle = CharacterHairStyle.SLICK,
    hasGlasses: Boolean = false,
    hasMask: Boolean = false
) {
    val rad = Math.toRadians(yawDeg.toDouble()).toFloat()
    val sinY = sin(rad)
    val cosY = cos(rad)

    fun pos(lx: Float, ly: Float, lz: Float): Triple<Float, Float, Float> {
        val wx = cx + lx * cosY + lz * sinY
        val wz = cz - lx * sinY + lz * cosY
        return Triple(wx, baseY + ly * scaleY, wz)
    }

    val pants = Color(0xFF1A2230)
    val boots = Color(0xFF10141C)
    val glove = Color(0xFF161B25)

    // 1. Sculpted Legs, Knees & Rounded Combat Boots
    listOf(-1f, 1f).forEach { side ->
        val lx = side * 0.145f
        val swing = side * legSwingDeg
        val swingRad = Math.toRadians(swing.toDouble()).toFloat()
        val footZ = sin(swingRad) * 0.24f

        // Boot & Toe Cap
        val (bx, by, bz) = pos(lx, 0.08f, 0.04f + footZ)
        gl.drawSphere(vpMatrix, bx, by, bz, rx = 0.095f, ry = 0.085f, rz = 0.145f, rotYDeg = yawDeg, color = boots)
        // Ankle & Calf
        val (cfx, cfy, cfz) = pos(lx, 0.30f, footZ * 0.65f)
        gl.drawEllipsoidCylinder(vpMatrix, cfx, cfy, cfz, rx = 0.082f, height = 0.36f * scaleY, rz = 0.088f, rotYDeg = yawDeg, rotXDeg = swing * 0.7f, taperedLimb = true, color = pants)
        // Knee Joint & Tactical Knee Pad
        val (knx, kny, knz) = pos(lx, 0.50f, 0.05f + footZ * 0.4f)
        gl.drawSphere(vpMatrix, knx, kny, knz, rx = 0.088f, ry = 0.08f, rz = 0.088f, rotYDeg = yawDeg, color = pants)
        val (kpx, kpy, kpz) = pos(lx, 0.50f, 0.11f + footZ * 0.4f)
        gl.drawSphere(vpMatrix, kpx, kpy, kpz, rx = 0.068f, ry = 0.068f, rz = 0.036f, rotYDeg = yawDeg, color = trimColor)
        // Thigh
        val (thx, thy, thz) = pos(lx, 0.72f, footZ * 0.2f)
        gl.drawEllipsoidCylinder(vpMatrix, thx, thy, thz, rx = 0.105f, height = 0.42f * scaleY, rz = 0.112f, rotYDeg = yawDeg, rotXDeg = swing, taperedLimb = true, color = pants)
    }

    // 2. Pelvis & Tactical Belt
    val (px, py, pz) = pos(0f, 0.94f, 0f)
    gl.drawSphere(vpMatrix, px, py, pz, rx = 0.22f, ry = 0.12f, rz = 0.15f, rotYDeg = yawDeg, color = pants)
    val (blx, bly, blz) = pos(0f, 0.99f, 0f)
    gl.drawEllipsoidCylinder(vpMatrix, blx, bly, blz, rx = 0.21f, height = 0.09f * scaleY, rz = 0.145f, rotYDeg = yawDeg, color = Color(0xFF101520))
    val (bkx, bky, bkz) = pos(0f, 0.99f, 0.148f)
    gl.drawSphere(vpMatrix, bkx, bky, bkz, rx = 0.055f, ry = 0.042f, rz = 0.025f, rotYDeg = yawDeg, color = accentColor)

    // 3. Athletic V-Tapered Torso & Contoured Tactical Vest
    val (tx, ty, tz) = pos(0f, 1.32f + breathOffset, 0f)
    gl.drawEllipsoidCylinder(
        vpMatrix, tx, ty, tz,
        rx = 0.28f, height = 0.62f * scaleY, rz = 0.165f,
        rotYDeg = yawDeg, taperedTorso = true, color = jacketColor
    )
    // Contoured Chest Armor Plate
    val (vx, vy, vz) = pos(0f, 1.37f + breathOffset, 0.03f)
    gl.drawSphere(vpMatrix, vx, vy, vz, rx = 0.22f, ry = 0.22f, rz = 0.155f, rotYDeg = yawDeg, color = Color(0xFF1B2334))
    // Glowing Tactical Core Emblem
    val (cxEm, cyEm, czEm) = pos(0f, 1.43f + breathOffset, 0.175f)
    gl.drawSphere(vpMatrix, cxEm, cyEm, czEm, rx = 0.05f, ry = 0.05f, rz = 0.025f, rotYDeg = yawDeg, color = accentColor)
    // Collar
    val (clx, cly, clz) = pos(0f, 1.63f + breathOffset, 0f)
    gl.drawEllipsoidCylinder(vpMatrix, clx, cly, clz, rx = 0.145f, height = 0.09f * scaleY, rz = 0.125f, rotYDeg = yawDeg, color = trimColor)

    // 4. Spherical Shoulders, Cylindrical Arms & Tactical Gloves
    val leftArmPitch = if (emotePose) -125f else if (hasWeapon) -34f else -legSwingDeg * 0.8f
    val rightArmPitch = if (emotePose) -35f else if (hasWeapon) -58f else legSwingDeg * 0.8f

    // Left Shoulder + Arm
    val (lsx, lsy, lsz) = pos(-0.30f, 1.56f + breathOffset, 0f)
    gl.drawSphere(vpMatrix, lsx, lsy, lsz, rx = 0.095f, ry = 0.092f, rz = 0.092f, rotYDeg = yawDeg, color = trimColor)
    val (lax, lay, laz) = pos(-0.32f, 1.38f + breathOffset, if (hasWeapon) 0.08f else 0f)
    gl.drawEllipsoidCylinder(vpMatrix, lax, lay, laz, rx = 0.074f, height = 0.34f * scaleY, rz = 0.074f, rotYDeg = yawDeg, rotXDeg = leftArmPitch, taperedLimb = true, color = jacketColor)
    val (lhx, lhy, lhz) = pos(if (hasWeapon) -0.14f else -0.34f, 1.24f + breathOffset, if (hasWeapon) 0.28f else 0.03f)
    gl.drawSphere(vpMatrix, lhx, lhy, lhz, rx = 0.062f, ry = 0.062f, rz = 0.068f, rotYDeg = yawDeg, color = glove)

    // Right Shoulder + Arm
    val (rsx, rsy, rsz) = pos(0.30f, 1.56f + breathOffset, 0f)
    gl.drawSphere(vpMatrix, rsx, rsy, rsz, rx = 0.095f, ry = 0.092f, rz = 0.092f, rotYDeg = yawDeg, color = trimColor)
    val (rax, ray, raz) = pos(0.32f, 1.38f + breathOffset, if (hasWeapon) 0.12f else 0f)
    gl.drawEllipsoidCylinder(vpMatrix, rax, ray, raz, rx = 0.074f, height = 0.34f * scaleY, rz = 0.074f, rotYDeg = yawDeg, rotXDeg = rightArmPitch, taperedLimb = true, color = jacketColor)
    val (rhx, rhy, rhz) = pos(if (hasWeapon) 0.19f else 0.34f, 1.24f + breathOffset, if (hasWeapon) 0.24f else 0.03f)
    gl.drawSphere(vpMatrix, rhx, rhy, rhz, rx = 0.062f, ry = 0.062f, rz = 0.068f, rotYDeg = yawDeg, color = glove)

    // 5. Multi-Part 3D Tactical Rifle (when armed)
    if (hasWeapon) {
        val gunYaw = if (emotePose) yawDeg - 18f else yawDeg - 6f
        val (gx, gy, gz) = pos(0.14f, 1.25f + breathOffset, 0.36f)
        // Receiver body
        gl.drawBox(vpMatrix, gx, gy, gz, 0.065f, 0.095f, 0.42f, rotYDeg = gunYaw, color = Color(0xFF1A2230))
        // Barrel tube
        val (gbx, gby, gbz) = pos(0.11f, 1.27f + breathOffset, 0.64f)
        gl.drawCylinder(vpMatrix, gbx, gby, gbz, radius = 0.025f, height = 0.48f, rotYDeg = gunYaw, rotXDeg = 90f, color = Color(0xFF283244))
        // Glowing Weapon Skin Rail + Scope
        val (gsx, gsy, gsz) = pos(0.14f, 1.325f + breathOffset, 0.36f)
        gl.drawCylinder(vpMatrix, gsx, gsy, gsz, radius = 0.028f, height = 0.22f, rotYDeg = gunYaw, rotXDeg = 90f, color = weaponAccent)
        // Curved Magazine
        val (gmx, gmy, gmz) = pos(0.14f, 1.13f + breathOffset, 0.38f)
        gl.drawBox(vpMatrix, gmx, gmy, gmz, 0.045f, 0.16f, 0.075f, rotYDeg = gunYaw, rotXDeg = 18f, color = Color(0xFF12161E))

        if (muzzleFlash) {
            val (fx, fy, fz) = pos(0.10f, 1.27f + breathOffset, 0.92f)
            gl.drawSphere(vpMatrix, fx, fy, fz, rx = 0.12f, ry = 0.12f, rz = 0.18f, rotYDeg = gunYaw, color = Color(0xFFFFD54F))
        }
    }

    // 6. Smooth Neck & Sculpted Human Head (Ellipsoid + Jaw + Ears + Visor/Eyes)
    val (nx, ny, nz) = pos(0f, 1.69f + breathOffset, 0f)
    gl.drawCylinder(vpMatrix, nx, ny, nz, radius = 0.072f, height = 0.14f * scaleY, color = skinTone)

    val (hx, hy, hz) = pos(0f, 1.88f + breathOffset, 0.01f)
    gl.drawSphere(vpMatrix, hx, hy, hz, rx = 0.155f, ry = 0.185f * scaleY, rz = 0.168f, rotYDeg = yawDeg, color = skinTone)

    // Ears
    listOf(-1f, 1f).forEach { side ->
        val (erx, ery, erz) = pos(side * 0.155f, 1.87f + breathOffset, -0.01f)
        gl.drawSphere(vpMatrix, erx, ery, erz, rx = 0.028f, ry = 0.048f, rz = 0.032f, rotYDeg = yawDeg, color = skinTone)
    }

    // Sleek Glasses / Eyes
    if (hasGlasses) {
        val (vsx, vsy, vsz) = pos(0f, 1.90f + breathOffset, 0.155f)
        gl.drawSphere(vpMatrix, vsx, vsy, vsz, rx = 0.138f, ry = 0.042f, rz = 0.045f, rotYDeg = yawDeg, color = accentColor)
    } else {
        listOf(-1f, 1f).forEach { side ->
            val (ex, ey, ez) = pos(side * 0.056f, 1.90f + breathOffset, 0.158f)
            gl.drawSphere(vpMatrix, ex, ey, ez, rx = 0.025f, ry = 0.018f, rz = 0.014f, rotYDeg = yawDeg, color = Color(0xFF151C28))
        }
    }

    if (hasMask) {
        val (mx, my, mz) = pos(0f, 1.79f + breathOffset, 0.135f)
        gl.drawSphere(vpMatrix, mx, my, mz, rx = 0.135f, ry = 0.075f, rz = 0.068f, rotYDeg = yawDeg, color = Color(0xFF151C28))
    }

    // 7. Sculpted Hair / Tactical Helmet / Hood / Ponytail
    when (hairStyle) {
        CharacterHairStyle.HELMET -> {
            val (hlx, hly, hlz) = pos(0f, 1.95f + breathOffset, -0.01f)
            gl.drawSphere(vpMatrix, hlx, hly, hlz, rx = 0.185f, ry = 0.14f, rz = 0.195f, rotYDeg = yawDeg, color = Color(0xFF39495B))
            val (vrx, vry, vrz) = pos(0f, 1.92f + breathOffset, 0.165f)
            gl.drawSphere(vpMatrix, vrx, vry, vrz, rx = 0.145f, ry = 0.045f, rz = 0.045f, rotYDeg = yawDeg, color = accentColor)
        }
        CharacterHairStyle.HOODED -> {
            val (hdx, hdy, hdz) = pos(0f, 1.90f + breathOffset, -0.03f)
            gl.drawSphere(vpMatrix, hdx, hdy, hdz, rx = 0.195f, ry = 0.21f, rz = 0.205f, rotYDeg = yawDeg, color = jacketColor)
        }
        CharacterHairStyle.MOHAWK -> {
            val (mhx, mhy, mhz) = pos(0f, 2.04f + breathOffset, 0f)
            gl.drawSphere(vpMatrix, mhx, mhy, mhz, rx = 0.048f, ry = 0.11f, rz = 0.165f, rotYDeg = yawDeg, color = hairColor)
        }
        CharacterHairStyle.PONYTAIL -> {
            val (hrx, hry, hrz) = pos(0f, 1.97f + breathOffset, -0.01f)
            gl.drawSphere(vpMatrix, hrx, hry, hrz, rx = 0.166f, ry = 0.125f, rz = 0.175f, rotYDeg = yawDeg, color = hairColor)
            val (ptx, pty, ptz) = pos(0f, 1.84f + breathOffset, -0.19f)
            gl.drawEllipsoidCylinder(vpMatrix, ptx, pty, ptz, rx = 0.055f, height = 0.30f, rz = 0.055f, rotYDeg = yawDeg, rotXDeg = 22f, taperedLimb = true, color = hairColor)
        }
        CharacterHairStyle.SPIKY -> {
            val (hrx, hry, hrz) = pos(0f, 1.98f + breathOffset, -0.01f)
            gl.drawSphere(vpMatrix, hrx, hry, hrz, rx = 0.168f, ry = 0.125f, rz = 0.178f, rotYDeg = yawDeg, color = hairColor)
            val (sp1x, sp1y, sp1z) = pos(0f, 2.11f + breathOffset, 0.04f)
            gl.drawCone(vpMatrix, sp1x, sp1y, sp1z, radius = 0.08f, height = 0.14f, rotYDeg = yawDeg, rotXDeg = 18f, color = hairColor)
            val (sp2x, sp2y, sp2z) = pos(-0.08f, 2.08f + breathOffset, -0.02f)
            gl.drawCone(vpMatrix, sp2x, sp2y, sp2z, radius = 0.065f, height = 0.12f, rotYDeg = yawDeg, rotXDeg = -14f, color = hairColor)
            val (sp3x, sp3y, sp3z) = pos(0.08f, 2.08f + breathOffset, -0.02f)
            gl.drawCone(vpMatrix, sp3x, sp3y, sp3z, radius = 0.065f, height = 0.12f, rotYDeg = yawDeg, rotXDeg = -14f, color = hairColor)
        }
        CharacterHairStyle.SLICK -> {
            val (hrx, hry, hrz) = pos(0f, 1.98f + breathOffset, -0.015f)
            gl.drawSphere(vpMatrix, hrx, hry, hrz, rx = 0.168f, ry = 0.125f, rz = 0.18f, rotYDeg = yawDeg, color = hairColor)
        }
    }
}
