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
    weaponId: String = "wpn_scar_titan",
    weaponCategory: String = "AR",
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

    if (hairStyle == CharacterHairStyle.SPIDER_MASK) {
        drawSpiderMan3D(
            gl = gl,
            vpMatrix = vpMatrix,
            yawDeg = yawDeg,
            scaleY = scaleY,
            breathOffset = breathOffset,
            legSwingDeg = legSwingDeg,
            emotePose = emotePose,
            hasWeapon = hasWeapon,
            muzzleFlash = muzzleFlash,
            weaponAccent = weaponAccent,
            weaponId = weaponId,
            weaponCategory = weaponCategory,
            pos = ::pos
        )
        return
    }

    val skinShadow = Color(
        red = (skinTone.red * 0.78f).coerceIn(0f, 1f),
        green = (skinTone.green * 0.74f).coerceIn(0f, 1f),
        blue = (skinTone.blue * 0.72f).coerceIn(0f, 1f)
    )
    val lipTone = Color(
        red = (skinTone.red * 0.72f + 0.14f).coerceIn(0f, 1f),
        green = (skinTone.green * 0.50f).coerceIn(0f, 1f),
        blue = (skinTone.blue * 0.50f).coerceIn(0f, 1f)
    )

    val pants = Color(0xFF1A2230)
    val boots = Color(0xFF10141C)
    val glove = Color(0xFF161B25)

    // 1. Sculpted Legs, Knees & Rounded Combat Boots
    listOf(-1f, 1f).forEach { side ->
        val lx = side * 0.145f
        val swing = side * legSwingDeg
        val swingRad = Math.toRadians(swing.toDouble()).toFloat()
        val footZ = sin(swingRad) * 0.24f

        val (bx, by, bz) = pos(lx, 0.08f, 0.04f + footZ)
        gl.drawSphere(vpMatrix, bx, by, bz, rx = 0.095f, ry = 0.085f, rz = 0.145f, rotYDeg = yawDeg, color = boots)
        val (cfx, cfy, cfz) = pos(lx, 0.30f, footZ * 0.65f)
        gl.drawEllipsoidCylinder(vpMatrix, cfx, cfy, cfz, rx = 0.082f, height = 0.36f * scaleY, rz = 0.088f, rotYDeg = yawDeg, rotXDeg = swing * 0.7f, taperedLimb = true, color = pants)
        val (knx, kny, knz) = pos(lx, 0.50f, 0.05f + footZ * 0.4f)
        gl.drawSphere(vpMatrix, knx, kny, knz, rx = 0.088f, ry = 0.08f, rz = 0.088f, rotYDeg = yawDeg, color = pants)
        val (kpx, kpy, kpz) = pos(lx, 0.50f, 0.11f + footZ * 0.4f)
        gl.drawSphere(vpMatrix, kpx, kpy, kpz, rx = 0.068f, ry = 0.068f, rz = 0.036f, rotYDeg = yawDeg, color = trimColor)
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
    val (vx, vy, vz) = pos(0f, 1.37f + breathOffset, 0.03f)
    gl.drawSphere(vpMatrix, vx, vy, vz, rx = 0.22f, ry = 0.22f, rz = 0.155f, rotYDeg = yawDeg, color = Color(0xFF1B2334))
    val (cxEm, cyEm, czEm) = pos(0f, 1.43f + breathOffset, 0.175f)
    gl.drawSphere(vpMatrix, cxEm, cyEm, czEm, rx = 0.05f, ry = 0.05f, rz = 0.025f, rotYDeg = yawDeg, color = accentColor)
    val (clx, cly, clz) = pos(0f, 1.63f + breathOffset, 0f)
    gl.drawEllipsoidCylinder(vpMatrix, clx, cly, clz, rx = 0.145f, height = 0.09f * scaleY, rz = 0.125f, rotYDeg = yawDeg, color = trimColor)

    // 4. Spherical Shoulders, Cylindrical Arms & Tactical Gloves
    val leftArmPitch = if (emotePose) -125f else if (hasWeapon) -34f else -legSwingDeg * 0.8f
    val rightArmPitch = if (emotePose) -35f else if (hasWeapon) -58f else legSwingDeg * 0.8f

    val (lsx, lsy, lsz) = pos(-0.30f, 1.56f + breathOffset, 0f)
    gl.drawSphere(vpMatrix, lsx, lsy, lsz, rx = 0.095f, ry = 0.092f, rz = 0.092f, rotYDeg = yawDeg, color = trimColor)
    val (lax, lay, laz) = pos(-0.32f, 1.38f + breathOffset, if (hasWeapon) 0.08f else 0f)
    gl.drawEllipsoidCylinder(vpMatrix, lax, lay, laz, rx = 0.074f, height = 0.34f * scaleY, rz = 0.074f, rotYDeg = yawDeg, rotXDeg = leftArmPitch, taperedLimb = true, color = jacketColor)
    val (lhx, lhy, lhz) = pos(if (hasWeapon) -0.14f else -0.34f, 1.24f + breathOffset, if (hasWeapon) 0.28f else 0.03f)
    gl.drawSphere(vpMatrix, lhx, lhy, lhz, rx = 0.062f, ry = 0.062f, rz = 0.068f, rotYDeg = yawDeg, color = glove)

    val (rsx, rsy, rsz) = pos(0.30f, 1.56f + breathOffset, 0f)
    gl.drawSphere(vpMatrix, rsx, rsy, rsz, rx = 0.095f, ry = 0.092f, rz = 0.092f, rotYDeg = yawDeg, color = trimColor)
    val (rax, ray, raz) = pos(0.32f, 1.38f + breathOffset, if (hasWeapon) 0.12f else 0f)
    gl.drawEllipsoidCylinder(vpMatrix, rax, ray, raz, rx = 0.074f, height = 0.34f * scaleY, rz = 0.074f, rotYDeg = yawDeg, rotXDeg = rightArmPitch, taperedLimb = true, color = jacketColor)
    val (rhx, rhy, rhz) = pos(if (hasWeapon) 0.19f else 0.34f, 1.24f + breathOffset, if (hasWeapon) 0.24f else 0.03f)
    gl.drawSphere(vpMatrix, rhx, rhy, rhz, rx = 0.062f, ry = 0.062f, rz = 0.068f, rotYDeg = yawDeg, color = glove)

    // 5. Realistic Multi-Part 3D Free Fire Weapons (Category & Skin Accurate)
    if (hasWeapon) {
        val gunYaw = if (emotePose) yawDeg - 18f else yawDeg - 6f
        drawSculptedWeapon3D(
            gl = gl,
            vpMatrix = vpMatrix,
            gunYaw = gunYaw,
            breathOffset = breathOffset,
            scaleY = scaleY,
            weaponId = weaponId,
            weaponCategory = weaponCategory,
            weaponAccent = weaponAccent,
            muzzleFlash = muzzleFlash,
            pos = ::pos
        )
    }

    // 6. Neck & Detailed Human Head + Jawline + Eyes + Eyebrows + Nose + Lips
    val (nx, ny, nz) = pos(0f, 1.69f + breathOffset, 0f)
    gl.drawCylinder(vpMatrix, nx, ny, nz, radius = 0.072f, height = 0.14f * scaleY, color = skinShadow)

    // Cranium + Sculpted Jaw/Chin
    val (hx, hy, hz) = pos(0f, 1.89f + breathOffset, 0.01f)
    gl.drawSphere(vpMatrix, hx, hy, hz, rx = 0.152f, ry = 0.172f * scaleY, rz = 0.165f, rotYDeg = yawDeg, color = skinTone)
    val (jwx, jwy, jwz) = pos(0f, 1.77f + breathOffset, 0.045f)
    gl.drawSphere(vpMatrix, jwx, jwy, jwz, rx = 0.108f, ry = 0.088f * scaleY, rz = 0.125f, rotYDeg = yawDeg, color = skinTone)

    // Ears
    listOf(-1f, 1f).forEach { side ->
        val (erx, ery, erz) = pos(side * 0.155f, 1.88f + breathOffset, -0.01f)
        gl.drawSphere(vpMatrix, erx, ery, erz, rx = 0.028f, ry = 0.048f, rz = 0.032f, rotYDeg = yawDeg, color = skinShadow)
    }

    // Realistic Eyes (Sclera + Colored Iris + Dark Pupil + Specular Glint + Sharp Eyebrows)
    listOf(-1f, 1f).forEach { side ->
        val exOff = side * 0.056f
        // Subtle brow/eye socket depth
        val (skx, sky, skz) = pos(exOff, 1.915f + breathOffset, 0.150f)
        gl.drawSphere(vpMatrix, skx, sky, skz, rx = 0.038f, ry = 0.025f, rz = 0.015f, rotYDeg = yawDeg, color = skinShadow)
        // White sclera
        val (sclx, scly, sclz) = pos(exOff, 1.912f + breathOffset, 0.162f)
        gl.drawSphere(vpMatrix, sclx, scly, sclz, rx = 0.031f, ry = 0.018f, rz = 0.014f, rotYDeg = yawDeg, color = Color(0xFFF6F8FC))
        // Iris
        val (irx, iry, irz) = pos(exOff, 1.912f + breathOffset, 0.170f)
        gl.drawSphere(vpMatrix, irx, iry, irz, rx = 0.017f, ry = 0.016f, rz = 0.011f, rotYDeg = yawDeg, color = Color(0xFF28466E))
        // Pupil
        val (ppx, ppy, ppz) = pos(exOff, 1.912f + breathOffset, 0.176f)
        gl.drawSphere(vpMatrix, ppx, ppy, ppz, rx = 0.009f, ry = 0.009f, rz = 0.008f, rotYDeg = yawDeg, color = Color(0xFF0A0D14))
        // Catchlight glint
        val (glx, gly, glz) = pos(exOff - 0.007f, 1.918f + breathOffset, 0.180f)
        gl.drawSphere(vpMatrix, glx, gly, glz, rx = 0.004f, ry = 0.004f, rz = 0.004f, rotYDeg = yawDeg, color = Color.White)
        // Angled Eyebrow
        val (ebx, eby, ebz) = pos(exOff, 1.948f + breathOffset, 0.162f)
        gl.drawBox(vpMatrix, ebx, eby, ebz, 0.068f, 0.015f, 0.018f, rotYDeg = yawDeg, rotZDeg = side * -10f, color = hairColor)
    }

    // Optional Sleek Semi-Translucent Tactical Aviators (Eyes remain clearly visible behind lenses!)
    if (hasGlasses) {
        listOf(-1f, 1f).forEach { side ->
            val (lnx, lny, lnz) = pos(side * 0.060f, 1.912f + breathOffset, 0.186f)
            gl.drawSphere(vpMatrix, lnx, lny, lnz, rx = 0.046f, ry = 0.025f, rz = 0.010f, rotYDeg = yawDeg, color = Color(0xFF0C1420), alpha = 0.42f)
            // Thin metallic top rim
            val (rmx, rmy, rmz) = pos(side * 0.060f, 1.936f + breathOffset, 0.188f)
            gl.drawBox(vpMatrix, rmx, rmy, rmz, 0.088f, 0.008f, 0.012f, rotYDeg = yawDeg, color = accentColor)
        }
        // Nose bridge bar
        val (brx, bry, brz) = pos(0f, 1.926f + breathOffset, 0.189f)
        gl.drawBox(vpMatrix, brx, bry, brz, 0.036f, 0.008f, 0.010f, rotYDeg = yawDeg, color = accentColor)
    }

    // Sculpted Nose Bridge & Tip
    val (nbx, nby, nbz) = pos(0f, 1.872f + breathOffset, 0.168f)
    gl.drawSphere(vpMatrix, nbx, nby, nbz, rx = 0.018f, ry = 0.034f, rz = 0.024f, rotYDeg = yawDeg, color = skinTone)
    val (ntx, nty, ntz) = pos(0f, 1.848f + breathOffset, 0.178f)
    gl.drawSphere(vpMatrix, ntx, nty, ntz, rx = 0.022f, ry = 0.018f, rz = 0.020f, rotYDeg = yawDeg, color = skinShadow)

    // Mouth / Sculpted Lips OR Tactical Respirator Half-Mask
    if (hasMask) {
        val (mx, my, mz) = pos(0f, 1.79f + breathOffset, 0.132f)
        gl.drawSphere(vpMatrix, mx, my, mz, rx = 0.125f, ry = 0.068f, rz = 0.068f, rotYDeg = yawDeg, color = Color(0xFF151C28))
        val (mfx, mfy, mfz) = pos(0f, 1.785f + breathOffset, 0.194f)
        gl.drawSphere(vpMatrix, mfx, mfy, mfz, rx = 0.036f, ry = 0.028f, rz = 0.016f, rotYDeg = yawDeg, color = accentColor)
    } else {
        // Upper & Lower Lips + Mouth Line
        val (ulx, uly, ulz) = pos(0f, 1.805f + breathOffset, 0.160f)
        gl.drawSphere(vpMatrix, ulx, uly, ulz, rx = 0.044f, ry = 0.013f, rz = 0.016f, rotYDeg = yawDeg, color = lipTone)
        val (llx, lly, llz) = pos(0f, 1.788f + breathOffset, 0.158f)
        gl.drawSphere(vpMatrix, llx, lly, llz, rx = 0.038f, ry = 0.012f, rz = 0.015f, rotYDeg = yawDeg, color = lipTone)
        val (mlx, mly, mlz) = pos(0f, 1.797f + breathOffset, 0.168f)
        gl.drawBox(vpMatrix, mlx, mly, mlz, 0.072f, 0.006f, 0.010f, rotYDeg = yawDeg, color = Color(0xFF4A2420))
    }

    // 7. Sculpted Hair / Tactical Helmet / Hood / Ponytail
    when (hairStyle) {
        CharacterHairStyle.HELMET -> {
            val (hlx, hly, hlz) = pos(0f, 1.96f + breathOffset, -0.01f)
            gl.drawSphere(vpMatrix, hlx, hly, hlz, rx = 0.180f, ry = 0.135f, rz = 0.190f, rotYDeg = yawDeg, color = Color(0xFF39495B))
            val (vrx, vry, vrz) = pos(0f, 1.97f + breathOffset, 0.155f)
            gl.drawBox(vpMatrix, vrx, vry, vrz, 0.24f, 0.03f, 0.05f, rotYDeg = yawDeg, color = accentColor)
        }
        CharacterHairStyle.HOODED -> {
            val (hdx, hdy, hdz) = pos(0f, 1.92f + breathOffset, -0.045f)
            gl.drawSphere(vpMatrix, hdx, hdy, hdz, rx = 0.188f, ry = 0.195f, rz = 0.190f, rotYDeg = yawDeg, color = jacketColor)
        }
        CharacterHairStyle.MOHAWK -> {
            val (mhx, mhy, mhz) = pos(0f, 2.04f + breathOffset, 0f)
            gl.drawSphere(vpMatrix, mhx, mhy, mhz, rx = 0.048f, ry = 0.11f, rz = 0.165f, rotYDeg = yawDeg, color = hairColor)
        }
        CharacterHairStyle.PONYTAIL -> {
            val (hrx, hry, hrz) = pos(0f, 1.98f + breathOffset, -0.015f)
            gl.drawSphere(vpMatrix, hrx, hry, hrz, rx = 0.162f, ry = 0.115f, rz = 0.172f, rotYDeg = yawDeg, color = hairColor)
            val (ptx, pty, ptz) = pos(0f, 1.84f + breathOffset, -0.19f)
            gl.drawEllipsoidCylinder(vpMatrix, ptx, pty, ptz, rx = 0.055f, height = 0.30f, rz = 0.055f, rotYDeg = yawDeg, rotXDeg = 22f, taperedLimb = true, color = hairColor)
        }
        CharacterHairStyle.SPIKY -> {
            val (hrx, hry, hrz) = pos(0f, 1.99f + breathOffset, -0.015f)
            gl.drawSphere(vpMatrix, hrx, hry, hrz, rx = 0.164f, ry = 0.118f, rz = 0.174f, rotYDeg = yawDeg, color = hairColor)
            val (sp1x, sp1y, sp1z) = pos(0f, 2.11f + breathOffset, 0.04f)
            gl.drawCone(vpMatrix, sp1x, sp1y, sp1z, radius = 0.08f, height = 0.14f, rotYDeg = yawDeg, rotXDeg = 18f, color = hairColor)
            val (sp2x, sp2y, sp2z) = pos(-0.08f, 2.08f + breathOffset, -0.02f)
            gl.drawCone(vpMatrix, sp2x, sp2y, sp2z, radius = 0.065f, height = 0.12f, rotYDeg = yawDeg, rotXDeg = -14f, color = hairColor)
            val (sp3x, sp3y, sp3z) = pos(0.08f, 2.08f + breathOffset, -0.02f)
            gl.drawCone(vpMatrix, sp3x, sp3y, sp3z, radius = 0.065f, height = 0.12f, rotYDeg = yawDeg, rotXDeg = -14f, color = hairColor)
        }
        CharacterHairStyle.SLICK -> {
            val (hrx, hry, hrz) = pos(0f, 1.99f + breathOffset, -0.02f)
            gl.drawSphere(vpMatrix, hrx, hry, hrz, rx = 0.165f, ry = 0.115f, rz = 0.175f, rotYDeg = yawDeg, color = hairColor)
            val (qfx, qfy, qfz) = pos(-0.02f, 2.06f + breathOffset, 0.06f)
            gl.drawSphere(vpMatrix, qfx, qfy, qfz, rx = 0.11f, ry = 0.055f, rz = 0.105f, rotYDeg = yawDeg, color = hairColor)
        }
        CharacterHairStyle.SPIDER_MASK -> Unit
    }
}

private fun drawSculptedWeapon3D(
    gl: GlLitRendererHelper,
    vpMatrix: FloatArray,
    gunYaw: Float,
    breathOffset: Float,
    scaleY: Float,
    weaponId: String,
    weaponCategory: String,
    weaponAccent: Color,
    muzzleFlash: Boolean,
    pos: (Float, Float, Float) -> Triple<Float, Float, Float>
) {
    val darkSteel = Color(0xFF1A2230)
    val gunMetal = Color(0xFF2E3A4E)
    val gripCol = Color(0xFF12161E)
    val isSniper = weaponCategory == "SNIPER" || weaponId.contains("awm")
    val isShotgun = weaponCategory == "SHOTGUN" || weaponId.contains("m1887")
    val isSmg = weaponCategory == "SMG" || weaponId.contains("mp40")
    val isAk = weaponId.contains("ak47")
    val isGroza = weaponId.contains("groza")

    val by = 1.25f + breathOffset

    // Pistol Grip
    val (pgx, pgy, pgz) = pos(0.14f, by - 0.10f, 0.24f)
    gl.drawBox(vpMatrix, pgx, pgy, pgz, 0.042f, 0.15f * scaleY, 0.065f, rotYDeg = gunYaw, rotXDeg = -22f, color = gripCol)

    // Buttstock (except sawed-off/compact or skeletal)
    if (isSmg) {
        // Folding skeletal MP40 wire stock
        val (stx, sty, stz) = pos(0.14f, by - 0.02f, 0.05f)
        gl.drawBox(vpMatrix, stx, sty, stz, 0.025f, 0.04f, 0.28f, rotYDeg = gunYaw, color = gunMetal)
    } else if (isShotgun) {
        // Curved M1887 lever stock
        val (stx, sty, stz) = pos(0.14f, by - 0.06f, 0.08f)
        gl.drawBox(vpMatrix, stx, sty, stz, 0.05f, 0.09f, 0.26f, rotYDeg = gunYaw, rotXDeg = 22f, color = Color(0xFF5D3A24))
        // Lever loop
        val (lvx, lvy, lvz) = pos(0.14f, by - 0.11f, 0.25f)
        gl.drawBox(vpMatrix, lvx, lvy, lvz, 0.03f, 0.06f, 0.11f, rotYDeg = gunYaw, color = weaponAccent)
    } else if (!isGroza) {
        // Full tactical AR / Sniper buttstock
        val (stx, sty, stz) = pos(0.14f, by - 0.02f, 0.04f)
        gl.drawBox(vpMatrix, stx, sty, stz, 0.055f, 0.12f, 0.30f, rotYDeg = gunYaw, color = darkSteel)
        val (stAx, stAy, stAz) = pos(0.14f, by + 0.03f, 0.04f)
        gl.drawBox(vpMatrix, stAx, stAy, stAz, 0.058f, 0.03f, 0.20f, rotYDeg = gunYaw, color = weaponAccent)
    }

    // Main Receiver & Forend
    val recLen = when {
        isSniper -> 0.56f
        isShotgun -> 0.36f
        isSmg -> 0.38f
        else -> 0.46f
    }
    val (rx, ry, rz) = pos(0.14f, by, 0.36f)
    gl.drawBox(vpMatrix, rx, ry, rz, 0.062f, 0.095f, recLen, rotYDeg = gunYaw, color = darkSteel)
    // Glowing Evo Skin Accent Core Side-Rails
    val (acx, acy, acz) = pos(0.14f, by + 0.01f, 0.38f)
    gl.drawBox(vpMatrix, acx, acy, acz, 0.068f, 0.042f, recLen * 0.78f, rotYDeg = gunYaw, color = weaponAccent)

    // Magazine
    when {
        isSmg -> {
            // Long straight MP40 stick magazine
            val (mx, my, mz) = pos(0.14f, by - 0.16f, 0.44f)
            gl.drawBox(vpMatrix, mx, my, mz, 0.038f, 0.25f, 0.055f, rotYDeg = gunYaw, rotXDeg = -8f, color = gripCol)
        }
        isShotgun -> {
            // Under-barrel tube
            val (utx, uty, utz) = pos(0.13f, by - 0.04f, 0.58f)
            gl.drawCylinder(vpMatrix, utx, uty, utz, radius = 0.022f, height = 0.42f, rotYDeg = gunYaw, rotXDeg = 90f, color = gunMetal)
        }
        isAk -> {
            // Iconic curved AK banana mag
            val (m1x, m1y, m1z) = pos(0.14f, by - 0.10f, 0.40f)
            gl.drawBox(vpMatrix, m1x, m1y, m1z, 0.044f, 0.14f, 0.072f, rotYDeg = gunYaw, rotXDeg = 18f, color = weaponAccent)
            val (m2x, m2y, m2z) = pos(0.14f, by - 0.20f, 0.44f)
            gl.drawBox(vpMatrix, m2x, m2y, m2z, 0.042f, 0.12f, 0.068f, rotYDeg = gunYaw, rotXDeg = 34f, color = gripCol)
        }
        isGroza -> {
            // Bullpup rear magazine behind grip
            val (mx, my, mz) = pos(0.14f, by - 0.12f, 0.14f)
            gl.drawBox(vpMatrix, mx, my, mz, 0.044f, 0.18f, 0.072f, rotYDeg = gunYaw, rotXDeg = 12f, color = weaponAccent)
        }
        !isSniper -> {
            val (mx, my, mz) = pos(0.14f, by - 0.12f, 0.40f)
            gl.drawBox(vpMatrix, mx, my, mz, 0.044f, 0.17f, 0.072f, rotYDeg = gunYaw, rotXDeg = 14f, color = gripCol)
        }
        else -> {
            // Sniper box mag
            val (mx, my, mz) = pos(0.14f, by - 0.09f, 0.38f)
            gl.drawBox(vpMatrix, mx, my, mz, 0.046f, 0.11f, 0.088f, rotYDeg = gunYaw, color = weaponAccent)
        }
    }

    // Barrel(s) + Muzzle Brake
    val barrelLen = when {
        isSniper -> 0.78f
        isShotgun -> 0.50f
        isSmg -> 0.36f
        else -> 0.48f
    }
    val barrelZ = 0.54f + barrelLen * 0.38f
    if (isShotgun) {
        // Double Over/Under or Side-by-Side Twin Barrels!
        val (b1x, b1y, b1z) = pos(0.122f, by + 0.015f, barrelZ)
        gl.drawCylinder(vpMatrix, b1x, b1y, b1z, radius = 0.021f, height = barrelLen, rotYDeg = gunYaw, rotXDeg = 90f, color = gunMetal)
        val (b2x, b2y, b2z) = pos(0.158f, by + 0.015f, barrelZ)
        gl.drawCylinder(vpMatrix, b2x, b2y, b2z, radius = 0.021f, height = barrelLen, rotYDeg = gunYaw, rotXDeg = 90f, color = gunMetal)
    } else {
        val (bx, bly, bz) = pos(0.14f, by + 0.018f, barrelZ)
        gl.drawCylinder(vpMatrix, bx, bly, bz, radius = if (isSniper) 0.026f else 0.022f, height = barrelLen, rotYDeg = gunYaw, rotXDeg = 90f, color = gunMetal)
        if (isSniper) {
            // Heavy AWM Muzzle Brake
            val (mbx, mby, mbz) = pos(0.14f, by + 0.018f, barrelZ + barrelLen * 0.48f)
            gl.drawBox(vpMatrix, mbx, mby, mbz, 0.055f, 0.048f, 0.11f, rotYDeg = gunYaw, color = weaponAccent)
        }
    }

    // Scope / Carry Handle / Top Rail Sight
    if (isSniper) {
        val (scx, scy, scz) = pos(0.14f, by + 0.095f, 0.36f)
        gl.drawCylinder(vpMatrix, scx, scy, scz, radius = 0.036f, height = 0.36f, rotYDeg = gunYaw, rotXDeg = 90f, color = darkSteel)
        val (slx, sly, slz) = pos(0.14f, by + 0.095f, 0.54f)
        gl.drawSphere(vpMatrix, slx, sly, slz, rx = 0.034f, ry = 0.034f, rz = 0.015f, rotYDeg = gunYaw, color = weaponAccent)
    } else if (isGroza) {
        val (chx, chy, chz) = pos(0.14f, by + 0.088f, 0.36f)
        gl.drawBox(vpMatrix, chx, chy, chz, 0.038f, 0.042f, 0.28f, rotYDeg = gunYaw, color = weaponAccent)
    } else if (!isShotgun) {
        val (scx, scy, scz) = pos(0.14f, by + 0.075f, 0.34f)
        gl.drawBox(vpMatrix, scx, scy, scz, 0.042f, 0.048f, 0.11f, rotYDeg = gunYaw, color = weaponAccent)
    }

    if (muzzleFlash) {
        val flashZ = barrelZ + barrelLen * 0.55f
        val (fx, fy, fz) = pos(0.14f, by + 0.018f, flashZ)
        gl.drawSphere(vpMatrix, fx, fy, fz, rx = 0.12f, ry = 0.12f, rz = 0.18f, rotYDeg = gunYaw, color = Color(0xFFFFD54F))
    }
}

private fun drawSpiderMan3D(
    gl: GlLitRendererHelper,
    vpMatrix: FloatArray,
    yawDeg: Float,
    scaleY: Float,
    breathOffset: Float,
    legSwingDeg: Float,
    emotePose: Boolean,
    hasWeapon: Boolean,
    muzzleFlash: Boolean,
    weaponAccent: Color,
    weaponId: String,
    weaponCategory: String,
    pos: (Float, Float, Float) -> Triple<Float, Float, Float>
) {
    val spiderRed = Color(0xFFD61A28)
    val spiderDarkRed = Color(0xFF9C101B)
    val spiderBlue = Color(0xFF103E92)
    val webBlack = Color(0xFF0E121B)
    val eyeWhite = Color(0xFFF8FBFF)
    val webSilver = Color(0xFFD0E3FA)

    // 1. Athletic Legs & Red Spider-Boots with Web-Seam Bands
    listOf(-1f, 1f).forEach { side ->
        val lx = side * 0.142f
        val swing = side * legSwingDeg
        val swingRad = Math.toRadians(swing.toDouble()).toFloat()
        val footZ = sin(swingRad) * 0.24f

        // Crimson Spider Boots & Sole
        val (bx, by, bz) = pos(lx, 0.075f, 0.045f + footZ)
        gl.drawSphere(vpMatrix, bx, by, bz, rx = 0.092f, ry = 0.080f, rz = 0.142f, rotYDeg = yawDeg, color = spiderRed)
        val (slx, sly, slz) = pos(lx, 0.025f, 0.045f + footZ)
        gl.drawBox(vpMatrix, slx, sly, slz, 0.14f, 0.032f, 0.24f, rotYDeg = yawDeg, color = webBlack)

        // Crimson Lower Calf + Black Web Cuff Band
        val (cfx, cfy, cfz) = pos(lx, 0.30f, footZ * 0.65f)
        gl.drawEllipsoidCylinder(vpMatrix, cfx, cfy, cfz, rx = 0.080f, height = 0.36f * scaleY, rz = 0.085f, rotYDeg = yawDeg, rotXDeg = swing * 0.7f, taperedLimb = true, color = spiderRed)
        val (wbx, wby, wbz) = pos(lx, 0.44f, footZ * 0.5f)
        gl.drawEllipsoidCylinder(vpMatrix, wbx, wby, wbz, rx = 0.085f, height = 0.032f * scaleY, rz = 0.090f, rotYDeg = yawDeg, color = webBlack)

        // Royal Blue Knees & Red Chevron Knee Guard
        val (knx, kny, knz) = pos(lx, 0.50f, 0.045f + footZ * 0.4f)
        gl.drawSphere(vpMatrix, knx, kny, knz, rx = 0.086f, ry = 0.078f, rz = 0.086f, rotYDeg = yawDeg, color = spiderBlue)
        val (kpx, kpy, kpz) = pos(lx, 0.50f, 0.105f + footZ * 0.4f)
        gl.drawSphere(vpMatrix, kpx, kpy, kpz, rx = 0.058f, ry = 0.056f, rz = 0.028f, rotYDeg = yawDeg, color = spiderRed)

        // Royal Blue Muscular Thighs
        val (thx, thy, thz) = pos(lx, 0.72f, footZ * 0.2f)
        gl.drawEllipsoidCylinder(vpMatrix, thx, thy, thz, rx = 0.102f, height = 0.42f * scaleY, rz = 0.108f, rotYDeg = yawDeg, rotXDeg = swing, taperedLimb = true, color = spiderBlue)
    }

    // 2. Pelvis & Red Spider Waist Belt
    val (px, py, pz) = pos(0f, 0.94f, 0f)
    gl.drawSphere(vpMatrix, px, py, pz, rx = 0.215f, ry = 0.12f, rz = 0.148f, rotYDeg = yawDeg, color = spiderBlue)
    val (blx, bly, blz) = pos(0f, 0.99f, 0f)
    gl.drawEllipsoidCylinder(vpMatrix, blx, bly, blz, rx = 0.205f, height = 0.085f * scaleY, rz = 0.145f, rotYDeg = yawDeg, color = spiderRed)
    val (bkx, bky, bkz) = pos(0f, 0.99f, 0.148f)
    gl.drawBox(vpMatrix, bkx, bky, bkz, 0.075f, 0.055f, 0.025f, rotYDeg = yawDeg, color = webBlack)

    // 3. Athletic Spider-Suit Torso (Blue Base + Red Chest Yoke + Front & Back Spider Emblems!)
    val (tx, ty, tz) = pos(0f, 1.32f + breathOffset, 0f)
    gl.drawEllipsoidCylinder(
        vpMatrix, tx, ty, tz,
        rx = 0.275f, height = 0.62f * scaleY, rz = 0.162f,
        rotYDeg = yawDeg, taperedTorso = true, color = spiderBlue
    )
    // Crimson Chest Yoke & Abs Panel
    val (chy, chz) = Pair(1.42f + breathOffset, 0.025f)
    val (chx, _, _) = pos(0f, chy, chz)
    gl.drawSphere(vpMatrix, chx, pos(0f, chy, chz).second, pos(0f, chy, chz).third, rx = 0.24f, ry = 0.20f, rz = 0.155f, rotYDeg = yawDeg, color = spiderRed)
    val (abx, aby, abz) = pos(0f, 1.18f + breathOffset, 0.05f)
    gl.drawBox(vpMatrix, abx, aby, abz, 0.18f, 0.28f * scaleY, 0.125f, rotYDeg = yawDeg, color = spiderRed)
    // Crimson Upper Back Panel
    val (bkpx, bkpy, bkpz) = pos(0f, 1.43f + breathOffset, -0.04f)
    gl.drawSphere(vpMatrix, bkpx, bkpy, bkpz, rx = 0.22f, ry = 0.19f, rz = 0.135f, rotYDeg = yawDeg, color = spiderRed)
    // Neckline Collar
    val (clx, cly, clz) = pos(0f, 1.63f + breathOffset, 0f)
    gl.drawEllipsoidCylinder(vpMatrix, clx, cly, clz, rx = 0.14f, height = 0.08f * scaleY, rz = 0.12f, rotYDeg = yawDeg, color = spiderDarkRed)

    // Subtle Webbing Lines across Chest
    listOf(-0.08f, 0.08f).forEach { sx ->
        val (wx, wy, wz) = pos(sx, 1.46f + breathOffset, 0.168f)
        gl.drawBox(vpMatrix, wx, wy, wz, 0.010f, 0.22f, 0.012f, rotYDeg = yawDeg, rotZDeg = if (sx < 0) -14f else 14f, color = webBlack)
    }

    // Iconic 8-Legged Black Spider Emblem on Chest (z = +0.182f) and Back (z = -0.172f)
    listOf(0.180f, -0.172f).forEach { zOff ->
        val emCol = if (zOff > 0f) webBlack else Color(0xFF0A0D14)
        val (sbx, sby, sbz) = pos(0f, 1.41f + breathOffset, zOff)
        gl.drawSphere(vpMatrix, sbx, sby, sbz, rx = 0.032f, ry = 0.048f, rz = 0.018f, rotYDeg = yawDeg, color = emCol)
        val (shx, shy, shz) = pos(0f, 1.465f + breathOffset, zOff)
        gl.drawSphere(vpMatrix, shx, shy, shz, rx = 0.022f, ry = 0.024f, rz = 0.016f, rotYDeg = yawDeg, color = emCol)
        listOf(-1f, 1f).forEach { side ->
            // Upper 2 legs pointing up-outward, Lower 2 legs pointing down-outward
            val legConfigs = listOf(
                Triple(0.056f, 1.495f, 48f),
                Triple(0.068f, 1.445f, 22f),
                Triple(0.066f, 1.385f, -24f),
                Triple(0.050f, 1.340f, -52f)
            )
            legConfigs.forEach { (ox, oy, ang) ->
                val (lx, ly, lz) = pos(side * ox, oy + breathOffset, zOff)
                gl.drawBox(vpMatrix, lx, ly, lz, 0.075f, 0.012f, 0.012f, rotYDeg = yawDeg, rotZDeg = side * ang, color = emCol)
            }
        }
    }

    // 4. Sculpted Spider-Suit Arms, Red Gauntlets & Wrist Web-Shooters
    val leftArmPitch = if (emotePose) -125f else if (hasWeapon) -34f else -legSwingDeg * 0.8f
    val rightArmPitch = if (emotePose) -35f else if (hasWeapon) -58f else legSwingDeg * 0.8f

    val (lsx, lsy, lsz) = pos(-0.295f, 1.56f + breathOffset, 0f)
    gl.drawSphere(vpMatrix, lsx, lsy, lsz, rx = 0.094f, ry = 0.090f, rz = 0.090f, rotYDeg = yawDeg, color = spiderRed)
    val (lax, lay, laz) = pos(-0.315f, 1.38f + breathOffset, if (hasWeapon) 0.08f else 0f)
    gl.drawEllipsoidCylinder(vpMatrix, lax, lay, laz, rx = 0.072f, height = 0.34f * scaleY, rz = 0.072f, rotYDeg = yawDeg, rotXDeg = leftArmPitch, taperedLimb = true, color = spiderBlue)
    val (lfx, lfy, lfz) = pos(if (hasWeapon) -0.18f else -0.33f, 1.28f + breathOffset, if (hasWeapon) 0.21f else 0.02f)
    gl.drawSphere(vpMatrix, lfx, lfy, lfz, rx = 0.066f, ry = 0.085f, rz = 0.066f, rotYDeg = yawDeg, rotXDeg = leftArmPitch, color = spiderRed)
    val (lhx, lhy, lhz) = pos(if (hasWeapon) -0.14f else -0.34f, 1.24f + breathOffset, if (hasWeapon) 0.28f else 0.03f)
    gl.drawSphere(vpMatrix, lhx, lhy, lhz, rx = 0.060f, ry = 0.060f, rz = 0.065f, rotYDeg = yawDeg, color = spiderRed)
    // Left Wrist Web-Shooter Cuff & Nozzle
    val (lwx, lwy, lwz) = pos(if (hasWeapon) -0.16f else -0.34f, 1.27f + breathOffset, if (hasWeapon) 0.24f else 0.03f)
    gl.drawBox(vpMatrix, lwx, lwy, lwz, 0.132f, 0.036f, 0.132f, rotYDeg = yawDeg, color = webBlack)
    val (lnx, lny, lnz) = pos(if (hasWeapon) -0.16f else -0.34f, 1.26f + breathOffset, if (hasWeapon) 0.31f else 0.095f)
    gl.drawBox(vpMatrix, lnx, lny, lnz, 0.042f, 0.025f, 0.045f, rotYDeg = yawDeg, color = webSilver)

    val (rsx, rsy, rsz) = pos(0.295f, 1.56f + breathOffset, 0f)
    gl.drawSphere(vpMatrix, rsx, rsy, rsz, rx = 0.094f, ry = 0.090f, rz = 0.090f, rotYDeg = yawDeg, color = spiderRed)
    val (rax, ray, raz) = pos(0.315f, 1.38f + breathOffset, if (hasWeapon) 0.12f else 0f)
    gl.drawEllipsoidCylinder(vpMatrix, rax, ray, raz, rx = 0.072f, height = 0.34f * scaleY, rz = 0.072f, rotYDeg = yawDeg, rotXDeg = rightArmPitch, taperedLimb = true, color = spiderBlue)
    val (rfx, rfy, rfz) = pos(if (hasWeapon) 0.22f else 0.33f, 1.28f + breathOffset, if (hasWeapon) 0.19f else 0.02f)
    gl.drawSphere(vpMatrix, rfx, rfy, rfz, rx = 0.066f, ry = 0.085f, rz = 0.066f, rotYDeg = yawDeg, rotXDeg = rightArmPitch, color = spiderRed)
    val (rhx, rhy, rhz) = pos(if (hasWeapon) 0.19f else 0.34f, 1.24f + breathOffset, if (hasWeapon) 0.24f else 0.03f)
    gl.drawSphere(vpMatrix, rhx, rhy, rhz, rx = 0.060f, ry = 0.060f, rz = 0.065f, rotYDeg = yawDeg, color = spiderRed)
    // Right Wrist Web-Shooter Cuff & Nozzle
    val (rwx, rwy, rwz) = pos(if (hasWeapon) 0.21f else 0.34f, 1.27f + breathOffset, if (hasWeapon) 0.21f else 0.03f)
    gl.drawBox(vpMatrix, rwx, rwy, rwz, 0.132f, 0.036f, 0.132f, rotYDeg = yawDeg, color = webBlack)
    val (rnx, rny, rnz) = pos(if (hasWeapon) 0.21f else 0.34f, 1.26f + breathOffset, if (hasWeapon) 0.28f else 0.095f)
    gl.drawBox(vpMatrix, rnx, rny, rnz, 0.042f, 0.025f, 0.045f, rotYDeg = yawDeg, color = webSilver)

    // 5. Equipped Free Fire Weapon
    if (hasWeapon) {
        val gunYaw = if (emotePose) yawDeg - 18f else yawDeg - 6f
        drawSculptedWeapon3D(
            gl = gl,
            vpMatrix = vpMatrix,
            gunYaw = gunYaw,
            breathOffset = breathOffset,
            scaleY = scaleY,
            weaponId = weaponId,
            weaponCategory = weaponCategory,
            weaponAccent = weaponAccent,
            muzzleFlash = muzzleFlash,
            pos = pos
        )
    }

    // 6. Full Crimson Sculpted Spider-Man Mask Head + Web Seams + Expressive White Angular Eyes
    val (nx, ny, nz) = pos(0f, 1.69f + breathOffset, 0f)
    gl.drawCylinder(vpMatrix, nx, ny, nz, radius = 0.072f, height = 0.14f * scaleY, color = spiderDarkRed)

    val (hx, hy, hz) = pos(0f, 1.89f + breathOffset, 0.01f)
    gl.drawSphere(vpMatrix, hx, hy, hz, rx = 0.152f, ry = 0.172f * scaleY, rz = 0.165f, rotYDeg = yawDeg, color = spiderRed)
    val (jwx, jwy, jwz) = pos(0f, 1.77f + breathOffset, 0.045f)
    gl.drawSphere(vpMatrix, jwx, jwy, jwz, rx = 0.106f, ry = 0.088f * scaleY, rz = 0.125f, rotYDeg = yawDeg, color = spiderRed)

    // Mask Webbing Seams (Center Bridge + Crown + Cheek Webs)
    val (cwbx, cwby, cwbz) = pos(0f, 1.94f + breathOffset, 0.168f)
    gl.drawBox(vpMatrix, cwbx, cwby, cwbz, 0.010f, 0.21f, 0.012f, rotYDeg = yawDeg, color = webBlack)
    val (crwx, crwy, crwz) = pos(0f, 2.055f + breathOffset, 0.03f)
    gl.drawBox(vpMatrix, crwx, crwy, crwz, 0.012f, 0.014f, 0.28f, rotYDeg = yawDeg, color = webBlack)
    val (hwbx, hwby, hwbz) = pos(0f, 1.87f + breathOffset, 0.168f)
    gl.drawBox(vpMatrix, hwbx, hwby, hwbz, 0.20f, 0.009f, 0.012f, rotYDeg = yawDeg, color = webBlack)
    val (lwbx, lwby, lwbz) = pos(0f, 1.80f + breathOffset, 0.162f)
    gl.drawBox(vpMatrix, lwbx, lwby, lwbz, 0.15f, 0.008f, 0.012f, rotYDeg = yawDeg, color = webBlack)

    // Iconic Slanted Expressive White Spider-Man Eye Lenses with Thick Black Frames!
    listOf(-1f, 1f).forEach { side ->
        val exOff = side * 0.064f
        val tilt = side * 22f
        // Thick black outer angular eye frame + rounded inner corner
        val (frx, fry, frz) = pos(exOff, 1.918f + breathOffset, 0.160f)
        gl.drawBox(vpMatrix, frx, fry, frz, 0.092f, 0.052f, 0.024f, rotYDeg = yawDeg, rotZDeg = tilt, color = webBlack)
        val (fcx, fcy, fcz) = pos(side * 0.036f, 1.906f + breathOffset, 0.162f)
        gl.drawSphere(vpMatrix, fcx, fcy, fcz, rx = 0.028f, ry = 0.025f, rz = 0.020f, rotYDeg = yawDeg, color = webBlack)
        // Bright white reflective inner lens
        val (eyx, eyy, eyz) = pos(exOff, 1.918f + breathOffset, 0.172f)
        gl.drawBox(vpMatrix, eyx, eyy, eyz, 0.068f, 0.032f, 0.018f, rotYDeg = yawDeg, rotZDeg = tilt, color = eyeWhite)
        val (ecx, ecy, ecz) = pos(side * 0.040f, 1.908f + breathOffset, 0.173f)
        gl.drawSphere(vpMatrix, ecx, ecy, ecz, rx = 0.019f, ry = 0.016f, rz = 0.015f, rotYDeg = yawDeg, color = eyeWhite)
    }
}
