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
    hasMask: Boolean = false,
    bundleId: String = "bundle_rookie"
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
            bundleId = bundleId,
            jacketColor = jacketColor,
            trimColor = trimColor,
            accentColor = accentColor,
            pos = ::pos
        )
        return
    }

    val skinShadow = Color(
        red = (skinTone.red * 0.80f).coerceIn(0f, 1f),
        green = (skinTone.green * 0.76f).coerceIn(0f, 1f),
        blue = (skinTone.blue * 0.74f).coerceIn(0f, 1f)
    )
    val lipTone = Color(
        red = (skinTone.red * 0.76f + 0.14f).coerceIn(0f, 1f),
        green = (skinTone.green * 0.52f).coerceIn(0f, 1f),
        blue = (skinTone.blue * 0.52f).coerceIn(0f, 1f)
    )

    // Ensure dark tactical gear retains rich 3D tonal contrast instead of pure black
    val jacketLit = Color(
        red = jacketColor.red.coerceAtLeast(0.14f),
        green = jacketColor.green.coerceAtLeast(0.17f),
        blue = jacketColor.blue.coerceAtLeast(0.22f)
    )
    val vestCol = Color(0xFF283345)
    val pants = Color(0xFF232D3E)
    val boots = Color(0xFF181E2A)
    val glove = Color(0xFF1B2230)

    val isIdleStance = kotlin.math.abs(legSwingDeg) < 0.5f

    // 1. Articulated Athletic Legs & Combat Boots (Natural Free Fire Combat Stance)
    listOf(-1f, 1f).forEach { side ->
        val lx = side * 0.125f
        val swingRad = Math.toRadians((side * legSwingDeg).toDouble()).toFloat()
        val footZ = if (isIdleStance) (if (side < 0f) 0.08f else -0.05f) else sin(swingRad) * 0.25f
        val kneeZ = if (isIdleStance) (if (side < 0f) 0.11f else 0.01f) else footZ * 0.58f + 0.04f

        val hip = pos(lx * 0.85f, 0.90f, 0f)
        val knee = pos(lx, 0.49f, kneeZ)
        val ankle = pos(lx * 1.06f, 0.13f, footZ)

        // Muscular Thigh + Tactical Holster Strap on Right Thigh
        gl.drawLimbSegment(vpMatrix, hip, knee, rx = 0.086f, rz = 0.092f, limbKind = 1, color = pants, specStrength = 0.14f)
        if (side > 0f) {
            val (hlx, hly, hlz) = pos(lx + 0.065f, 0.71f, kneeZ * 0.45f)
            gl.drawBox(vpMatrix, hlx, hly, hlz, 0.045f, 0.12f, 0.082f, rotYDeg = yawDeg, color = Color(0xFF141923), specStrength = 0.35f)
            val (hsx, hsy, hsz) = pos(lx, 0.72f, kneeZ * 0.45f)
            gl.drawBox(vpMatrix, hsx, hsy, hsz, 0.175f, 0.025f, 0.185f, rotYDeg = yawDeg, color = trimColor, specStrength = 0.4f)
        }

        // Calf + Sleek Beveled Knee Pad (not a giant ball!)
        gl.drawLimbSegment(vpMatrix, knee, ankle, rx = 0.066f, rz = 0.072f, limbKind = 2, color = pants, specStrength = 0.14f)
        val (kpx, kpy, kpz) = pos(lx, 0.49f, kneeZ + 0.066f)
        gl.drawBox(vpMatrix, kpx, kpy, kpz, 0.088f, 0.092f, 0.032f, rotYDeg = yawDeg, rotXDeg = -8f, color = vestCol, specStrength = 0.45f)
        val (kax, kay, kaz) = pos(lx, 0.49f, kneeZ + 0.082f)
        gl.drawBox(vpMatrix, kax, kay, kaz, 0.062f, 0.024f, 0.012f, rotYDeg = yawDeg, color = trimColor, specStrength = 0.55f)

        // Sculpted Combat Boot + Sole
        val (bx, by, bz) = pos(lx * 1.06f, 0.08f, footZ + 0.035f)
        gl.drawHeroBoot(vpMatrix, bx, by, bz, rx = 0.074f, height = 0.16f * scaleY, rz = 0.125f, rotYDeg = yawDeg - side * 7f, color = boots, specStrength = 0.38f)
        val (slx, sly, slz) = pos(lx * 1.06f, 0.015f, footZ + 0.042f)
        gl.drawBox(vpMatrix, slx, sly, slz, 0.115f, 0.028f, 0.23f, rotYDeg = yawDeg - side * 7f, color = Color(0xFF0C1018), specStrength = 0.1f)
    }

    // 2. Pelvis & Tactical Utility Belt with Pouches
    val (px, py, pz) = pos(0f, 0.93f, 0.01f)
    gl.drawSphere(vpMatrix, px, py, pz, rx = 0.175f, ry = 0.095f, rz = 0.125f, rotYDeg = yawDeg, color = pants, specStrength = 0.15f)
    val (blx, bly, blz) = pos(0f, 0.99f, 0.01f)
    gl.drawBox(vpMatrix, blx, bly, blz, 0.355f, 0.068f * scaleY, 0.245f, rotYDeg = yawDeg, color = Color(0xFF141A24), specStrength = 0.42f)
    val (bkx, bky, bkz) = pos(0f, 0.99f, 0.135f)
    gl.drawBox(vpMatrix, bkx, bky, bkz, 0.072f, 0.048f, 0.020f, rotYDeg = yawDeg, color = accentColor, specStrength = 0.8f)

    // 3. Athletic Sculpted V-Tapered Torso, Tactical Kevlar Vest & Collar
    val (tx, ty, tz) = pos(0f, 1.27f + breathOffset, 0.01f)
    gl.drawHeroTorso(
        vpMatrix, tx, ty, tz,
        rx = 0.242f, height = 0.56f * scaleY, rz = 0.142f,
        rotYDeg = yawDeg, color = jacketLit, specStrength = 0.26f, rimStrength = 0.38f
    )
    // Angled Tactical Armor Chest Rig (Clean layered plate, not a sphere!)
    val (vx, vy, vz) = pos(0f, 1.33f + breathOffset, 0.035f)
    gl.drawHeroTorso(
        vpMatrix, vx, vy, vz,
        rx = 0.205f, height = 0.36f * scaleY, rz = 0.132f,
        rotYDeg = yawDeg, color = vestCol, specStrength = 0.48f, rimStrength = 0.40f
    )
    // Diagonal Tactical Chest Sling Strap & Core Emblem
    val (stx, sty, stz) = pos(0f, 1.33f + breathOffset, 0.152f)
    gl.drawBox(vpMatrix, stx, sty, stz, 0.042f, 0.34f, 0.018f, rotYDeg = yawDeg, rotZDeg = 32f, color = trimColor, specStrength = 0.6f)
    val (cxEm, cyEm, czEm) = pos(0f, 1.40f + breathOffset, 0.162f)
    gl.drawBox(vpMatrix, cxEm, cyEm, czEm, 0.056f, 0.056f, 0.018f, rotYDeg = yawDeg, rotZDeg = 45f, color = accentColor, specStrength = 0.85f)
    // Back Tactical Pack
    val (bpx, bpy, bpz) = pos(0f, 1.34f + breathOffset, -0.145f)
    gl.drawBox(vpMatrix, bpx, bpy, bpz, 0.21f, 0.27f * scaleY, 0.085f, rotYDeg = yawDeg, color = vestCol, specStrength = 0.35f)
    // Jacket Collar
    val (clx, cly, clz) = pos(0f, 1.54f + breathOffset, -0.01f)
    gl.drawEllipsoidCylinder(vpMatrix, clx, cly, clz, rx = 0.105f, height = 0.068f * scaleY, rz = 0.098f, rotYDeg = yawDeg, color = trimColor, specStrength = 0.4f)

    // 4. Articulated 2-Segment Arms (Shoulder -> Elbow -> Wrist/Glove LOCKED ONTO GUN!)
    val lShoulder = pos(-0.235f, 1.46f + breathOffset, 0f)
    val rShoulder = pos(0.235f, 1.46f + breathOffset, 0f)

    val lElbow: Triple<Float, Float, Float>
    val lHand: Triple<Float, Float, Float>
    val rElbow: Triple<Float, Float, Float>
    val rHand: Triple<Float, Float, Float>

    if (emotePose) {
        lElbow = pos(-0.34f, 1.62f + breathOffset, 0.08f)
        lHand = pos(-0.24f, 1.84f + breathOffset, 0.14f)
        rElbow = pos(0.30f, 1.26f + breathOffset, 0.08f)
        rHand = pos(0.16f, 1.21f + breathOffset, 0.22f)
    } else if (hasWeapon) {
        // Two-handed tactical rifle grip!
        rElbow = pos(0.30f, 1.25f + breathOffset, 0.04f)
        rHand = pos(0.14f, 1.19f + breathOffset, 0.22f)
        lElbow = pos(-0.26f, 1.22f + breathOffset, 0.13f)
        lHand = pos(-0.02f, 1.23f + breathOffset, 0.41f)
    } else {
        val armSwing = legSwingDeg * 0.008f
        lElbow = pos(-0.27f, 1.23f + breathOffset, -armSwing)
        lHand = pos(-0.28f, 1.00f + breathOffset, -armSwing * 1.6f + 0.04f)
        rElbow = pos(0.27f, 1.23f + breathOffset, armSwing)
        rHand = pos(0.28f, 1.00f + breathOffset, armSwing * 1.6f + 0.04f)
    }

    // Layered Sleek Shoulder Pauldron Armor (angled plates instead of big cartoon balls!)
    listOf(-1f to lShoulder, 1f to rShoulder).forEach { (side, sh) ->
        gl.drawSphere(vpMatrix, sh.first, sh.second, sh.third, rx = 0.068f, ry = 0.066f, rz = 0.068f, rotYDeg = yawDeg, color = jacketLit)
        val (pdx, pdy, pdz) = pos(side * 0.255f, 1.49f + breathOffset, 0f)
        gl.drawBox(vpMatrix, pdx, pdy, pdz, 0.088f, 0.046f, 0.118f, rotYDeg = yawDeg, rotZDeg = side * -24f, color = trimColor, specStrength = 0.55f)
    }

    // Upper Arms + Elbows + Forearms + Gloves
    gl.drawLimbSegment(vpMatrix, lShoulder, lElbow, rx = 0.058f, rz = 0.060f, limbKind = 0, color = jacketLit)
    gl.drawSphere(vpMatrix, lElbow.first, lElbow.second, lElbow.third, rx = 0.048f, ry = 0.048f, rz = 0.048f, rotYDeg = yawDeg, color = vestCol)
    gl.drawLimbSegment(vpMatrix, lElbow, lHand, rx = 0.048f, rz = 0.050f, limbKind = 0, color = jacketLit)
    gl.drawSphere(vpMatrix, lHand.first, lHand.second, lHand.third, rx = 0.044f, ry = 0.040f, rz = 0.052f, rotYDeg = yawDeg, color = glove, specStrength = 0.35f)

    gl.drawLimbSegment(vpMatrix, rShoulder, rElbow, rx = 0.058f, rz = 0.060f, limbKind = 0, color = jacketLit)
    gl.drawSphere(vpMatrix, rElbow.first, rElbow.second, rElbow.third, rx = 0.048f, ry = 0.048f, rz = 0.048f, rotYDeg = yawDeg, color = vestCol)
    gl.drawLimbSegment(vpMatrix, rElbow, rHand, rx = 0.048f, rz = 0.050f, limbKind = 0, color = jacketLit)
    gl.drawSphere(vpMatrix, rHand.first, rHand.second, rHand.third, rx = 0.044f, ry = 0.040f, rz = 0.052f, rotYDeg = yawDeg, color = glove, specStrength = 0.35f)

    // 5. Realistic Multi-Part 3D Free Fire Weapon Held Securely Between Both Hands
    if (hasWeapon) {
        val gunYaw = if (emotePose) yawDeg - 16f else yawDeg - 26f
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

    // 6. Realistic Sculpted Human Neck, Jawline & Free Fire Hero Face (1:7.5 Proportions!)
    val (nx, ny, nz) = pos(0f, 1.56f + breathOffset, 0f)
    gl.drawCylinder(vpMatrix, nx, ny, nz, radius = 0.054f, height = 0.11f * scaleY, color = skinShadow, specStrength = 0.12f)

    val (hx, hy, hz) = pos(0f, 1.69f + breathOffset, 0.01f)
    gl.drawHeroHead(
        vpMatrix, hx, hy, hz,
        rx = 0.106f, height = 0.242f * scaleY, rz = 0.118f,
        rotYDeg = yawDeg, color = skinTone, specStrength = 0.14f, rimStrength = 0.34f
    )

    // Ears
    listOf(-1f, 1f).forEach { side ->
        val (erx, ery, erz) = pos(side * 0.104f, 1.69f + breathOffset, -0.01f)
        gl.drawSphere(vpMatrix, erx, ery, erz, rx = 0.016f, ry = 0.032f, rz = 0.020f, rotYDeg = yawDeg, color = skinShadow, specStrength = 0.1f)
    }

    // Flush Realistic Almond Eyes + Upper Eyelashes + Sculpted Eyebrows (no bulging balls!)
    listOf(-1f, 1f).forEach { side ->
        val exOff = side * 0.041f
        val (skx, sky, skz) = pos(exOff, 1.716f + breathOffset, 0.104f)
        gl.drawBox(vpMatrix, skx, sky, skz, 0.044f, 0.018f, 0.008f, rotYDeg = yawDeg, color = skinShadow, specStrength = 0.08f)

        // Almond sclera flush in eye socket
        val (sclx, scly, sclz) = pos(exOff, 1.714f + breathOffset, 0.109f)
        gl.drawBox(vpMatrix, sclx, scly, sclz, 0.036f, 0.012f, 0.006f, rotYDeg = yawDeg, color = Color(0xFFF3F6FC), specStrength = 0.4f)
        // Iris & Pupil
        val (irx, iry, irz) = pos(exOff, 1.714f + breathOffset, 0.112f)
        gl.drawSphere(vpMatrix, irx, iry, irz, rx = 0.009f, ry = 0.008f, rz = 0.004f, rotYDeg = yawDeg, color = Color(0xFF284870), specStrength = 0.5f)
        val (ppx, ppy, ppz) = pos(exOff, 1.714f + breathOffset, 0.114f)
        gl.drawSphere(vpMatrix, ppx, ppy, ppz, rx = 0.0045f, ry = 0.0045f, rz = 0.003f, rotYDeg = yawDeg, color = Color(0xFF0A0D14), specStrength = 0.7f)
        // Crisp Upper Eyelid Liner + Fierce Angled Eyebrow
        val (elx, ely, elz) = pos(exOff, 1.721f + breathOffset, 0.112f)
        gl.drawBox(vpMatrix, elx, ely, elz, 0.038f, 0.004f, 0.006f, rotYDeg = yawDeg, color = Color(0xFF14141C))
        val (ebx, eby, ebz) = pos(exOff, 1.737f + breathOffset, 0.111f)
        gl.drawBox(vpMatrix, ebx, eby, ebz, 0.046f, 0.008f, 0.010f, rotYDeg = yawDeg, rotZDeg = side * -12f, color = hairColor)
    }

    // Sleek Translucent Tactical Aviator Sunglasses
    if (hasGlasses) {
        listOf(-1f, 1f).forEach { side ->
            val (lnx, lny, lnz) = pos(side * 0.043f, 1.715f + breathOffset, 0.123f)
            gl.drawBox(vpMatrix, lnx, lny, lnz, 0.058f, 0.028f, 0.007f, rotYDeg = yawDeg, rotZDeg = side * -5f, color = Color(0xFF091220), alpha = 0.55f, specStrength = 0.95f)
            val (rmx, rmy, rmz) = pos(side * 0.043f, 1.730f + breathOffset, 0.125f)
            gl.drawBox(vpMatrix, rmx, rmy, rmz, 0.062f, 0.005f, 0.008f, rotYDeg = yawDeg, color = accentColor, specStrength = 0.85f)
        }
        val (brx, bry, brz) = pos(0f, 1.723f + breathOffset, 0.125f)
        gl.drawBox(vpMatrix, brx, bry, brz, 0.026f, 0.005f, 0.007f, rotYDeg = yawDeg, color = accentColor, specStrength = 0.85f)
    }

    // Subtle Sculpted Nose Bridge (blending cleanly with skinTone, no weird dark ball!)
    val (nbx, nby, nbz) = pos(0f, 1.688f + breathOffset, 0.114f)
    gl.drawBox(vpMatrix, nbx, nby, nbz, 0.014f, 0.042f, 0.018f, rotYDeg = yawDeg, rotXDeg = -18f, color = skinTone, specStrength = 0.16f)

    // Lower Face: Either Sleek Tactical Ninja Gaiter Mask OR Subtle Natural Lips
    if (hasMask) {
        val (mx, my, mz) = pos(0f, 1.630f + breathOffset, 0.066f)
        gl.drawHeroTorso(
            vpMatrix, mx, my, mz,
            rx = 0.094f, height = 0.112f * scaleY, rz = 0.078f,
            rotYDeg = yawDeg, rotXDeg = 12f, color = Color(0xFF1A2232), specStrength = 0.35f
        )
        val (mfx, mfy, mfz) = pos(0f, 1.638f + breathOffset, 0.124f)
        gl.drawBox(vpMatrix, mfx, mfy, mfz, 0.056f, 0.010f, 0.008f, rotYDeg = yawDeg, color = accentColor, specStrength = 0.7f)
    } else {
        val (ulx, uly, ulz) = pos(0f, 1.638f + breathOffset, 0.112f)
        gl.drawBox(vpMatrix, ulx, uly, ulz, 0.042f, 0.008f, 0.008f, rotYDeg = yawDeg, color = lipTone, specStrength = 0.15f)
        val (mlx, mly, mlz) = pos(0f, 1.634f + breathOffset, 0.114f)
        gl.drawBox(vpMatrix, mlx, mly, mlz, 0.044f, 0.003f, 0.008f, rotYDeg = yawDeg, color = Color(0xFF4A2420))
    }

    // 7. Layered Sculpted Hair / Full Ballistic Helmet / Assassin Hood
    when (hairStyle) {
        CharacterHairStyle.HELMET -> {
            // Proper Tactical Ballistic Helmet hugging head + Translucent Curved Combat Visor
            val (hlx, hly, hlz) = pos(0f, 1.725f + breathOffset, -0.008f)
            gl.drawHeroHead(
                vpMatrix, hlx, hly, hlz,
                rx = 0.124f, height = 0.215f * scaleY, rz = 0.136f,
                rotYDeg = yawDeg, color = Color(0xFF2D3C4E), specStrength = 0.65f, rimStrength = 0.45f
            )
            // Helmet Crest Ridge
            val (crx, cry, crz) = pos(0f, 1.825f + breathOffset, 0f)
            gl.drawBox(vpMatrix, crx, cry, crz, 0.036f, 0.025f, 0.21f, rotYDeg = yawDeg, color = accentColor, specStrength = 0.85f)
            // Sleek Translucent Tactical Visor Shield over Eyes
            val (vrx, vry, vrz) = pos(0f, 1.720f + breathOffset, 0.126f)
            gl.drawBox(vpMatrix, vrx, vry, vrz, 0.185f, 0.052f, 0.016f, rotYDeg = yawDeg, rotXDeg = -10f, color = accentColor, alpha = 0.55f, specStrength = 0.95f)
        }
        CharacterHairStyle.HOODED -> {
            val (hdx, hdy, hdz) = pos(0f, 1.715f + breathOffset, -0.026f)
            gl.drawHeroHead(
                vpMatrix, hdx, hdy, hdz,
                rx = 0.128f, height = 0.245f * scaleY, rz = 0.138f,
                rotYDeg = yawDeg, color = jacketLit, specStrength = 0.22f
            )
            val (hrx, hry, hrz) = pos(0f, 1.815f + breathOffset, 0.04f)
            gl.drawBox(vpMatrix, hrx, hry, hrz, 0.17f, 0.022f, 0.12f, rotYDeg = yawDeg, rotXDeg = 16f, color = trimColor, specStrength = 0.4f)
        }
        CharacterHairStyle.MOHAWK -> {
            val (bsx, bsy, bsz) = pos(0f, 1.755f + breathOffset, -0.015f)
            gl.drawSphere(vpMatrix, bsx, bsy, bsz, rx = 0.106f, ry = 0.075f, rz = 0.118f, rotYDeg = yawDeg, color = Color(0xFF1A1E28))
            val (mhx, mhy, mhz) = pos(0f, 1.835f + breathOffset, 0.01f)
            gl.drawBox(vpMatrix, mhx, mhy, mhz, 0.042f, 0.075f, 0.195f, rotYDeg = yawDeg, rotXDeg = -8f, color = hairColor, specStrength = 0.35f)
        }
        CharacterHairStyle.PONYTAIL -> {
            val (hrx, hry, hrz) = pos(0f, 1.755f + breathOffset, -0.012f)
            gl.drawSphere(vpMatrix, hrx, hry, hrz, rx = 0.114f, ry = 0.082f, rz = 0.124f, rotYDeg = yawDeg, color = hairColor, specStrength = 0.25f)
            val pTop = pos(0f, 1.74f + breathOffset, -0.115f)
            val pTip = pos(0f, 1.50f + breathOffset, -0.225f)
            gl.drawLimbSegment(vpMatrix, pTop, pTip, rx = 0.042f, rz = 0.042f, limbKind = 2, color = hairColor, specStrength = 0.30f)
        }
        CharacterHairStyle.SPIKY -> {
            val (hrx, hry, hrz) = pos(0f, 1.762f + breathOffset, -0.012f)
            gl.drawSphere(vpMatrix, hrx, hry, hrz, rx = 0.115f, ry = 0.082f, rz = 0.125f, rotYDeg = yawDeg, color = hairColor, specStrength = 0.28f)
            val spikes = listOf(
                Triple(0f, 0.055f, 22f),
                Triple(-0.052f, 0.01f, -14f),
                Triple(0.052f, 0.01f, -14f),
                Triple(0f, -0.045f, -26f)
            )
            spikes.forEach { (sx, sz, rxDeg) ->
                val (spx, spy, spz) = pos(sx, 1.835f + breathOffset, sz)
                gl.drawCone(vpMatrix, spx, spy, spz, radius = 0.052f, height = 0.11f, rotYDeg = yawDeg, rotXDeg = rxDeg, color = hairColor, specStrength = 0.28f)
            }
        }
        CharacterHairStyle.SLICK -> {
            val (hrx, hry, hrz) = pos(0f, 1.762f + breathOffset, -0.015f)
            gl.drawSphere(vpMatrix, hrx, hry, hrz, rx = 0.114f, ry = 0.080f, rz = 0.124f, rotYDeg = yawDeg, color = hairColor, specStrength = 0.32f)
            val (qfx, qfy, qfz) = pos(-0.012f, 1.812f + breathOffset, 0.048f)
            gl.drawBox(vpMatrix, qfx, qfy, qfz, 0.145f, 0.042f, 0.135f, rotYDeg = yawDeg, rotXDeg = -14f, color = hairColor, specStrength = 0.35f)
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
    val isSpiderWeapon = weaponId.contains("spider") || weaponId.contains("symbiote") || weaponId.contains("venom")
    val darkSteel = when {
        weaponId.contains("symbiote") || weaponId.contains("venom") -> Color(0xFF10131C)
        weaponId.contains("spider2099") -> Color(0xFF13254D)
        weaponId.contains("spider") -> Color(0xFF7D111C)
        else -> Color(0xFF1D2636)
    }
    val gunMetal = if (isSpiderWeapon) Color(0xFF283448) else Color(0xFF3E4E68)
    val gripCol = Color(0xFF131822)
    val isSniper = weaponCategory == "SNIPER" || weaponId.contains("awm")
    val isShotgun = weaponCategory == "SHOTGUN" || weaponId.contains("m1887")
    val isSmg = weaponCategory == "SMG" || weaponId.contains("mp40")
    val isAk = weaponId.contains("ak47")
    val isGroza = weaponId.contains("groza")

    val by = 1.24f + breathOffset

    // Pistol Grip positioned cleanly inside Right Hand
    val (pgx, pgy, pgz) = pos(0.14f, by - 0.06f, 0.22f)
    gl.drawBox(vpMatrix, pgx, pgy, pgz, 0.036f, 0.125f * scaleY, 0.055f, rotYDeg = gunYaw, rotXDeg = -20f, color = gripCol, specStrength = 0.3f)

    // Buttstock
    if (isSmg) {
        val (stx, sty, stz) = pos(0.18f, by - 0.01f, 0.07f)
        gl.drawBox(vpMatrix, stx, sty, stz, 0.022f, 0.036f, 0.24f, rotYDeg = gunYaw, color = gunMetal, specStrength = 0.7f)
    } else if (isShotgun) {
        val (stx, sty, stz) = pos(0.18f, by - 0.04f, 0.09f)
        gl.drawBox(vpMatrix, stx, sty, stz, 0.044f, 0.078f, 0.22f, rotYDeg = gunYaw, rotXDeg = 20f, color = if (isSpiderWeapon) darkSteel else Color(0xFF6B4228), specStrength = 0.45f)
        val (lvx, lvy, lvz) = pos(0.14f, by - 0.08f, 0.23f)
        gl.drawBox(vpMatrix, lvx, lvy, lvz, 0.026f, 0.052f, 0.095f, rotYDeg = gunYaw, color = weaponAccent, specStrength = 0.85f)
    } else if (!isGroza) {
        val (stx, sty, stz) = pos(0.20f, by - 0.01f, 0.06f)
        gl.drawBox(vpMatrix, stx, sty, stz, 0.048f, 0.105f, 0.25f, rotYDeg = gunYaw, color = darkSteel, specStrength = 0.45f)
        val (stAx, stAy, stAz) = pos(0.20f, by + 0.035f, 0.06f)
        gl.drawBox(vpMatrix, stAx, stAy, stAz, 0.052f, 0.026f, 0.17f, rotYDeg = gunYaw, color = weaponAccent, specStrength = 0.85f)
    }

    // Main Receiver & Forend (angled across chest toward Left Hand)
    val recLen = when {
        isSniper -> 0.50f
        isShotgun -> 0.32f
        isSmg -> 0.34f
        else -> 0.42f
    }
    val (rx, ry, rz) = pos(0.05f, by + 0.01f, 0.33f)
    gl.drawBox(vpMatrix, rx, ry, rz, 0.054f, 0.082f, recLen, rotYDeg = gunYaw, color = darkSteel, specStrength = 0.55f)
    val (acx, acy, acz) = pos(0.04f, by + 0.02f, 0.35f)
    gl.drawBox(vpMatrix, acx, acy, acz, 0.060f, 0.038f, recLen * 0.78f, rotYDeg = gunYaw, color = weaponAccent, specStrength = 0.90f)
    if (isSpiderWeapon) {
        val (wcx, wcy, wcz) = pos(0.04f, by + 0.02f, 0.35f)
        gl.drawBox(vpMatrix, wcx, wcy, wcz, 0.064f, 0.012f, recLen * 0.56f, rotYDeg = gunYaw, color = Color(0xFFF5F8FF), specStrength = 0.95f)
    }

    // Magazine
    when {
        isSmg -> {
            val (mx, my, mz) = pos(0.01f, by - 0.13f, 0.40f)
            gl.drawBox(vpMatrix, mx, my, mz, 0.034f, 0.22f, 0.048f, rotYDeg = gunYaw, rotXDeg = -8f, color = if (isSpiderWeapon) weaponAccent else gripCol, specStrength = 0.65f)
        }
        isShotgun -> {
            val (utx, uty, utz) = pos(-0.04f, by - 0.03f, 0.50f)
            gl.drawCylinder(vpMatrix, utx, uty, utz, radius = 0.020f, height = 0.36f, rotYDeg = gunYaw, rotXDeg = 90f, color = gunMetal, specStrength = 0.75f)
        }
        isAk -> {
            val (m1x, m1y, m1z) = pos(0.03f, by - 0.08f, 0.36f)
            gl.drawBox(vpMatrix, m1x, m1y, m1z, 0.038f, 0.12f, 0.062f, rotYDeg = gunYaw, rotXDeg = 18f, color = weaponAccent, specStrength = 0.85f)
            val (m2x, m2y, m2z) = pos(0.02f, by - 0.17f, 0.40f)
            gl.drawBox(vpMatrix, m2x, m2y, m2z, 0.036f, 0.10f, 0.058f, rotYDeg = gunYaw, rotXDeg = 34f, color = gripCol, specStrength = 0.45f)
        }
        isGroza -> {
            val (mx, my, mz) = pos(0.16f, by - 0.10f, 0.14f)
            gl.drawBox(vpMatrix, mx, my, mz, 0.038f, 0.16f, 0.064f, rotYDeg = gunYaw, rotXDeg = 12f, color = weaponAccent, specStrength = 0.85f)
        }
        !isSniper -> {
            val (mx, my, mz) = pos(0.03f, by - 0.10f, 0.36f)
            gl.drawBox(vpMatrix, mx, my, mz, 0.038f, 0.15f, 0.064f, rotYDeg = gunYaw, rotXDeg = 14f, color = if (isSpiderWeapon) weaponAccent else gripCol, specStrength = 0.55f)
        }
        else -> {
            val (mx, my, mz) = pos(0.04f, by - 0.08f, 0.35f)
            gl.drawBox(vpMatrix, mx, my, mz, 0.040f, 0.095f, 0.078f, rotYDeg = gunYaw, color = weaponAccent, specStrength = 0.85f)
        }
    }

    // Barrel(s) + Muzzle Brake
    val barrelLen = when {
        isSniper -> 0.72f
        isShotgun -> 0.44f
        isSmg -> 0.32f
        else -> 0.44f
    }
    val barrelZ = 0.50f + barrelLen * 0.36f
    if (isShotgun) {
        val (b1x, b1y, b1z) = pos(-0.08f, by + 0.025f, barrelZ)
        gl.drawCylinder(vpMatrix, b1x, b1y, b1z, radius = 0.019f, height = barrelLen, rotYDeg = gunYaw, rotXDeg = 90f, color = gunMetal, specStrength = 0.8f)
        val (b2x, b2y, b2z) = pos(-0.04f, by + 0.025f, barrelZ)
        gl.drawCylinder(vpMatrix, b2x, b2y, b2z, radius = 0.019f, height = barrelLen, rotYDeg = gunYaw, rotXDeg = 90f, color = gunMetal, specStrength = 0.8f)
    } else {
        val (bx, bly, bz) = pos(-0.06f, by + 0.025f, barrelZ)
        gl.drawCylinder(vpMatrix, bx, bly, bz, radius = if (isSniper) 0.024f else 0.020f, height = barrelLen, rotYDeg = gunYaw, rotXDeg = 90f, color = gunMetal, specStrength = 0.8f)
        if (isSniper) {
            val (mbx, mby, mbz) = pos(-0.12f, by + 0.025f, barrelZ + barrelLen * 0.44f)
            gl.drawBox(vpMatrix, mbx, mby, mbz, 0.048f, 0.042f, 0.095f, rotYDeg = gunYaw, color = weaponAccent, specStrength = 0.9f)
        }
    }

    // Scope / Carry Handle / Optic
    if (isSniper) {
        val (scx, scy, scz) = pos(0.04f, by + 0.095f, 0.34f)
        gl.drawCylinder(vpMatrix, scx, scy, scz, radius = 0.032f, height = 0.32f, rotYDeg = gunYaw, rotXDeg = 90f, color = darkSteel, specStrength = 0.8f)
        val (slx, sly, slz) = pos(-0.02f, by + 0.095f, 0.48f)
        gl.drawSphere(vpMatrix, slx, sly, slz, rx = 0.030f, ry = 0.030f, rz = 0.014f, rotYDeg = gunYaw, color = weaponAccent, specStrength = 0.95f)
    } else if (isGroza) {
        val (chx, chy, chz) = pos(0.05f, by + 0.088f, 0.34f)
        gl.drawBox(vpMatrix, chx, chy, chz, 0.034f, 0.038f, 0.25f, rotYDeg = gunYaw, color = weaponAccent, specStrength = 0.85f)
    } else if (!isShotgun) {
        val (scx, scy, scz) = pos(0.06f, by + 0.075f, 0.31f)
        gl.drawBox(vpMatrix, scx, scy, scz, 0.038f, 0.042f, 0.095f, rotYDeg = gunYaw, color = weaponAccent, specStrength = 0.85f)
    }

    if (muzzleFlash) {
        val flashZ = barrelZ + barrelLen * 0.52f
        val (fx, fy, fz) = pos(-0.12f, by + 0.025f, flashZ)
        gl.drawSphere(vpMatrix, fx, fy, fz, rx = 0.11f, ry = 0.11f, rz = 0.16f, rotYDeg = gunYaw, color = Color(0xFFFFD54F))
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
    bundleId: String,
    jacketColor: Color,
    trimColor: Color,
    accentColor: Color,
    pos: (Float, Float, Float) -> Triple<Float, Float, Float>
) {
    val palette = when (bundleId) {
        "bundle_spider_symbiote" -> SpiderSuitPalette3D(
            Color(0xFF141821), Color(0xFF0C0E14), Color(0xFF10131C),
            Color(0xFFF6F8FF), Color(0xFFF8FBFF), Color(0xFF080A0F)
        )
        "bundle_iron_spider" -> SpiderSuitPalette3D(
            Color(0xFFC61A29), Color(0xFF8B0E18), Color(0xFF9C1220),
            Color(0xFFFFD54F), Color(0xFF00E5FF), Color(0xFFFFC107)
        )
        "bundle_ghost_spider" -> SpiderSuitPalette3D(
            Color(0xFFF2F5FA), Color(0xFFD5DCE8), Color(0xFF1A202E),
            Color(0xFFFF2E88), Color(0xFF00E5FF), Color(0xFFFF2E88)
        )
        "bundle_spider_2099" -> SpiderSuitPalette3D(
            Color(0xFFFF1744), Color(0xFFB71C1C), Color(0xFF0E2968),
            Color(0xFFFF1744), Color(0xFFFF5252), Color(0xFF081229)
        )
        "bundle_spider_stealth" -> SpiderSuitPalette3D(
            Color(0xFF1D262D), Color(0xFF12181E), Color(0xFF151C22),
            Color(0xFF00E676), Color(0xFF69F0AE), Color(0xFF0A1014)
        )
        "bundle_scarlet_spider" -> SpiderSuitPalette3D(
            Color(0xFFD91A2A), Color(0xFF960E1B), Color(0xFF1662C4),
            Color(0xFF0D111A), Color(0xFFF8FBFF), Color(0xFF0B0E15)
        )
        "bundle_antivenom_spider" -> SpiderSuitPalette3D(
            Color(0xFFF0F4FA), Color(0xFFCFD8E6), Color(0xFFE2E8F2),
            Color(0xFF11151E), Color(0xFFFF3B30), Color(0xFF11151E)
        )
        "bundle_rookie" -> SpiderSuitPalette3D(
            Color(0xFFD81B2A), Color(0xFF9E101C), Color(0xFF1448A8),
            Color(0xFF0E121B), Color(0xFFF8FBFF), Color(0xFF0E121B)
        )
        else -> {
            val priLit = Color(
                red = jacketColor.red.coerceAtLeast(0.14f),
                green = jacketColor.green.coerceAtLeast(0.16f),
                blue = jacketColor.blue.coerceAtLeast(0.20f)
            )
            SpiderSuitPalette3D(trimColor, priLit, priLit, accentColor, Color(0xFFF8FBFF), Color(0xFF0E121B))
        }
    }
    val (spiderRed, spiderDarkRed, spiderBlue, emblemCol, eyeWhite, eyeFrameCol) = palette
    val webBlack = emblemCol
    val webSilver = if (bundleId == "bundle_spider_symbiote") Color(0xFFB388FF) else accentColor

    val isIdleStance = kotlin.math.abs(legSwingDeg) < 0.5f

    // 1. Sculpted Spider-Man Legs & Combat Boots
    listOf(-1f, 1f).forEach { side ->
        val lx = side * 0.125f
        val swingRad = Math.toRadians((side * legSwingDeg).toDouble()).toFloat()
        val footZ = if (isIdleStance) (if (side < 0f) 0.08f else -0.05f) else sin(swingRad) * 0.25f
        val kneeZ = if (isIdleStance) (if (side < 0f) 0.11f else 0.01f) else footZ * 0.58f + 0.04f

        val hip = pos(lx * 0.85f, 0.90f, 0f)
        val knee = pos(lx, 0.49f, kneeZ)
        val ankle = pos(lx * 1.06f, 0.13f, footZ)

        // Muscular Thighs + Knee Chevron
        gl.drawLimbSegment(vpMatrix, hip, knee, rx = 0.084f, rz = 0.090f, limbKind = 1, color = spiderBlue, specStrength = 0.34f, rimStrength = 0.40f)
        val (kpx, kpy, kpz) = pos(lx, 0.49f, kneeZ + 0.064f)
        gl.drawBox(vpMatrix, kpx, kpy, kpz, 0.072f, 0.075f, 0.024f, rotYDeg = yawDeg, color = spiderRed, specStrength = 0.38f)

        // Lower Calves + Boot Cuff + Contoured Spider Boots
        gl.drawLimbSegment(vpMatrix, knee, ankle, rx = 0.064f, rz = 0.070f, limbKind = 2, color = spiderRed, specStrength = 0.32f, rimStrength = 0.40f)
        val (wbx, wby, wbz) = pos(lx, 0.42f, kneeZ * 0.85f)
        gl.drawBox(vpMatrix, wbx, wby, wbz, 0.125f, 0.024f, 0.135f, rotYDeg = yawDeg, color = webBlack, specStrength = 0.35f)

        val (bx, by, bz) = pos(lx * 1.06f, 0.08f, footZ + 0.035f)
        gl.drawHeroBoot(vpMatrix, bx, by, bz, rx = 0.072f, height = 0.16f * scaleY, rz = 0.122f, rotYDeg = yawDeg - side * 7f, color = spiderRed, specStrength = 0.38f)
        val (slx, sly, slz) = pos(lx * 1.06f, 0.015f, footZ + 0.042f)
        gl.drawBox(vpMatrix, slx, sly, slz, 0.112f, 0.026f, 0.225f, rotYDeg = yawDeg - side * 7f, color = eyeFrameCol)
    }

    // 2. Pelvis & Spider Waist Belt
    val (px, py, pz) = pos(0f, 0.93f, 0.01f)
    gl.drawSphere(vpMatrix, px, py, pz, rx = 0.172f, ry = 0.095f, rz = 0.122f, rotYDeg = yawDeg, color = spiderBlue, specStrength = 0.32f)
    val (blx, bly, blz) = pos(0f, 0.985f, 0.01f)
    gl.drawBox(vpMatrix, blx, bly, blz, 0.345f, 0.062f * scaleY, 0.240f, rotYDeg = yawDeg, color = spiderRed, specStrength = 0.38f)
    val (bkx, bky, bkz) = pos(0f, 0.985f, 0.132f)
    gl.drawBox(vpMatrix, bkx, bky, bkz, 0.065f, 0.045f, 0.018f, rotYDeg = yawDeg, color = webBlack)

    // 3. Athletic Sculpted Spider-Suit Torso + 8-Legged Chest/Back Spider Emblems
    val (tx, ty, tz) = pos(0f, 1.27f + breathOffset, 0.01f)
    gl.drawHeroTorso(
        vpMatrix, tx, ty, tz,
        rx = 0.240f, height = 0.56f * scaleY, rz = 0.140f,
        rotYDeg = yawDeg, color = spiderBlue, specStrength = 0.34f, rimStrength = 0.44f
    )
    // Chest Yoke & Abs Core
    val (cxY, cyY, czY) = pos(0f, 1.38f + breathOffset, 0.026f)
    gl.drawHeroTorso(
        vpMatrix, cxY, cyY, czY,
        rx = 0.215f, height = 0.31f * scaleY, rz = 0.138f,
        rotYDeg = yawDeg, color = spiderRed, specStrength = 0.36f, rimStrength = 0.44f
    )
    val (abx, aby, abz) = pos(0f, 1.13f + breathOffset, 0.036f)
    gl.drawBox(vpMatrix, abx, aby, abz, 0.145f, 0.24f * scaleY, 0.135f, rotYDeg = yawDeg, color = spiderRed, specStrength = 0.34f)
    // Neckline Collar
    val (clx, cly, clz) = pos(0f, 1.54f + breathOffset, -0.01f)
    gl.drawEllipsoidCylinder(vpMatrix, clx, cly, clz, rx = 0.095f, height = 0.06f * scaleY, rz = 0.092f, rotYDeg = yawDeg, color = spiderDarkRed)

    // Subtle Webbing Ribs across Chest
    listOf(-0.065f, 0.065f).forEach { sx ->
        val (wx, wy, wz) = pos(sx, 1.39f + breathOffset, 0.162f)
        gl.drawBox(vpMatrix, wx, wy, wz, 0.008f, 0.20f, 0.010f, rotYDeg = yawDeg, rotZDeg = if (sx < 0) -14f else 14f, color = webBlack)
    }

    // Crisp 8-Legged Spider Emblem on Chest & Back
    listOf(0.172f, -0.142f).forEach { zOff ->
        val (sbx, sby, sbz) = pos(0f, 1.37f + breathOffset, zOff)
        gl.drawSphere(vpMatrix, sbx, sby, sbz, rx = 0.024f, ry = 0.038f, rz = 0.012f, rotYDeg = yawDeg, color = webBlack)
        val (shx, shy, shz) = pos(0f, 1.415f + breathOffset, zOff)
        gl.drawSphere(vpMatrix, shx, shy, shz, rx = 0.016f, ry = 0.018f, rz = 0.010f, rotYDeg = yawDeg, color = webBlack)
        listOf(-1f, 1f).forEach { side ->
            val legConfigs = listOf(
                Triple(0.044f, 1.442f, 48f),
                Triple(0.056f, 1.400f, 22f),
                Triple(0.054f, 1.348f, -24f),
                Triple(0.040f, 1.310f, -52f)
            )
            legConfigs.forEach { (ox, oy, ang) ->
                val (lx, ly, lz) = pos(side * ox, oy + breathOffset, zOff)
                gl.drawBox(vpMatrix, lx, ly, lz, 0.062f, 0.009f, 0.010f, rotYDeg = yawDeg, rotZDeg = side * ang, color = webBlack)
            }
        }
    }

    // 4. Articulated 2-Segment Spider-Man Arms + Wrist Web-Shooters
    val lShoulder = pos(-0.235f, 1.46f + breathOffset, 0f)
    val rShoulder = pos(0.235f, 1.46f + breathOffset, 0f)
    val lElbow: Triple<Float, Float, Float>
    val lHand: Triple<Float, Float, Float>
    val rElbow: Triple<Float, Float, Float>
    val rHand: Triple<Float, Float, Float>

    if (emotePose) {
        lElbow = pos(-0.34f, 1.62f + breathOffset, 0.08f)
        lHand = pos(-0.24f, 1.84f + breathOffset, 0.14f)
        rElbow = pos(0.30f, 1.26f + breathOffset, 0.08f)
        rHand = pos(0.16f, 1.21f + breathOffset, 0.22f)
    } else if (hasWeapon) {
        rElbow = pos(0.30f, 1.25f + breathOffset, 0.04f)
        rHand = pos(0.14f, 1.19f + breathOffset, 0.22f)
        lElbow = pos(-0.26f, 1.22f + breathOffset, 0.13f)
        lHand = pos(-0.02f, 1.23f + breathOffset, 0.41f)
    } else {
        val armSwing = legSwingDeg * 0.008f
        lElbow = pos(-0.27f, 1.23f + breathOffset, -armSwing)
        lHand = pos(-0.28f, 1.00f + breathOffset, -armSwing * 1.6f + 0.04f)
        rElbow = pos(0.27f, 1.23f + breathOffset, armSwing)
        rHand = pos(0.28f, 1.00f + breathOffset, armSwing * 1.6f + 0.04f)
    }

    listOf(lShoulder, rShoulder).forEach { sh ->
        gl.drawSphere(vpMatrix, sh.first, sh.second, sh.third, rx = 0.068f, ry = 0.064f, rz = 0.068f, rotYDeg = yawDeg, color = spiderRed, specStrength = 0.35f)
    }
    gl.drawLimbSegment(vpMatrix, lShoulder, lElbow, rx = 0.056f, rz = 0.058f, limbKind = 0, color = spiderBlue, specStrength = 0.34f)
    gl.drawSphere(vpMatrix, lElbow.first, lElbow.second, lElbow.third, rx = 0.046f, ry = 0.046f, rz = 0.046f, rotYDeg = yawDeg, color = spiderRed)
    gl.drawLimbSegment(vpMatrix, lElbow, lHand, rx = 0.046f, rz = 0.048f, limbKind = 0, color = spiderRed, specStrength = 0.34f)
    gl.drawSphere(vpMatrix, lHand.first, lHand.second, lHand.third, rx = 0.042f, ry = 0.038f, rz = 0.048f, rotYDeg = yawDeg, color = spiderRed)

    gl.drawLimbSegment(vpMatrix, rShoulder, rElbow, rx = 0.056f, rz = 0.058f, limbKind = 0, color = spiderBlue, specStrength = 0.34f)
    gl.drawSphere(vpMatrix, rElbow.first, rElbow.second, rElbow.third, rx = 0.046f, ry = 0.046f, rz = 0.046f, rotYDeg = yawDeg, color = spiderRed)
    gl.drawLimbSegment(vpMatrix, rElbow, rHand, rx = 0.046f, rz = 0.048f, limbKind = 0, color = spiderRed, specStrength = 0.34f)
    gl.drawSphere(vpMatrix, rHand.first, rHand.second, rHand.third, rx = 0.042f, ry = 0.038f, rz = 0.048f, rotYDeg = yawDeg, color = spiderRed)

    // Sleek Wrist Web-Shooter Cuffs & Nozzles
    listOf(lHand to lElbow, rHand to rElbow).forEach { (hnd, elb) ->
        val wx = hnd.first * 0.78f + elb.first * 0.22f
        val wy = hnd.second * 0.78f + elb.second * 0.22f
        val wz = hnd.third * 0.78f + elb.third * 0.22f
        gl.drawBox(vpMatrix, wx, wy, wz, 0.096f, 0.026f, 0.096f, rotYDeg = yawDeg, color = eyeFrameCol, specStrength = 0.6f)
        gl.drawBox(vpMatrix, wx, wy, wz + 0.048f, 0.032f, 0.018f, 0.030f, rotYDeg = yawDeg, color = webSilver, specStrength = 0.9f)
    }

    // 5. Weapon
    if (hasWeapon) {
        val gunYaw = if (emotePose) yawDeg - 16f else yawDeg - 26f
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

    // 6. Sculpted Spider-Man Mask Head (1:7.5 Proportions) + Web Seams + Expressive Eyes
    val (nx, ny, nz) = pos(0f, 1.56f + breathOffset, 0f)
    gl.drawCylinder(vpMatrix, nx, ny, nz, radius = 0.054f, height = 0.11f * scaleY, color = spiderDarkRed)

    val (hx, hy, hz) = pos(0f, 1.69f + breathOffset, 0.01f)
    gl.drawHeroHead(
        vpMatrix, hx, hy, hz,
        rx = 0.106f, height = 0.242f * scaleY, rz = 0.118f,
        rotYDeg = yawDeg, color = spiderRed, specStrength = 0.34f, rimStrength = 0.44f
    )

    // Mask Webbing Seams
    val (cwbx, cwby, cwbz) = pos(0f, 1.725f + breathOffset, 0.118f)
    gl.drawBox(vpMatrix, cwbx, cwby, cwbz, 0.008f, 0.145f, 0.010f, rotYDeg = yawDeg, color = webBlack)
    val (crwx, crwy, crwz) = pos(0f, 1.812f + breathOffset, 0.01f)
    gl.drawBox(vpMatrix, crwx, crwy, crwz, 0.010f, 0.010f, 0.21f, rotYDeg = yawDeg, color = webBlack)
    val (hwbx, hwby, hwbz) = pos(0f, 1.675f + breathOffset, 0.118f)
    gl.drawBox(vpMatrix, hwbx, hwby, hwbz, 0.14f, 0.007f, 0.010f, rotYDeg = yawDeg, color = webBlack)

    // Sharp Flush Expressive Spider-Man Eye Lenses with Framed Borders
    listOf(-1f, 1f).forEach { side ->
        val exOff = side * 0.044f
        val tilt = side * 22f
        val (frx, fry, frz) = pos(exOff, 1.716f + breathOffset, 0.112f)
        gl.drawBox(vpMatrix, frx, fry, frz, 0.064f, 0.036f, 0.014f, rotYDeg = yawDeg, rotZDeg = tilt, color = eyeFrameCol, specStrength = 0.5f)
        val (fcx, fcy, fcz) = pos(side * 0.025f, 1.707f + breathOffset, 0.113f)
        gl.drawSphere(vpMatrix, fcx, fcy, fcz, rx = 0.019f, ry = 0.017f, rz = 0.012f, rotYDeg = yawDeg, color = eyeFrameCol)

        val (eyx, eyy, eyz) = pos(exOff, 1.716f + breathOffset, 0.119f)
        gl.drawBox(vpMatrix, eyx, eyy, eyz, 0.048f, 0.022f, 0.010f, rotYDeg = yawDeg, rotZDeg = tilt, color = eyeWhite, specStrength = 0.90f)
        val (ecx, ecy, ecz) = pos(side * 0.028f, 1.709f + breathOffset, 0.120f)
        gl.drawSphere(vpMatrix, ecx, ecy, ecz, rx = 0.013f, ry = 0.011f, rz = 0.009f, rotYDeg = yawDeg, color = eyeWhite, specStrength = 0.90f)
    }
}

private data class SpiderSuitPalette3D(
    val primary: Color,
    val darkPrimary: Color,
    val secondary: Color,
    val emblem: Color,
    val eyeWhite: Color,
    val eyeFrame: Color
)
