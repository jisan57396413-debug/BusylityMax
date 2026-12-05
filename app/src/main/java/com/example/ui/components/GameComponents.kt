package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CharacterBundle
import com.example.data.CharacterHairStyle
import com.example.data.GameCatalog
import com.example.data.GameCharacter
import com.example.data.WeaponSkin
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.NightNavy
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TextPrimary

@Composable
fun CurrencyBar(
    gold: Int,
    diamonds: Int,
    onGoldClick: () -> Unit,
    onDiamondClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CurrencyPill(
            value = gold,
            iconTint = GoldCoin,
            isDiamond = false,
            onClick = onGoldClick,
            testTag = "gold_pill"
        )
        CurrencyPill(
            value = diamonds,
            iconTint = DiamondCyan,
            isDiamond = true,
            onClick = onDiamondClick,
            testTag = "diamond_pill"
        )
    }
}

@Composable
private fun CurrencyPill(
    value: Int,
    iconTint: Color,
    isDiamond: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = TacticalSlate.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, iconTint.copy(alpha = 0.55f)),
        modifier = Modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (isDiamond) Icons.Filled.Diamond else Icons.Filled.MonetizationOn,
                contentDescription = if (isDiamond) "Diamonds" else "Gold",
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = formatNumber(value),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = TextPrimary,
                maxLines = 1
            )
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Add currency",
                    tint = iconTint,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
fun SubScreenTopBar(
    title: String,
    gold: Int,
    diamonds: Int,
    onBack: () -> Unit,
    onGoldClick: () -> Unit = {},
    onDiamondClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(NightNavy.copy(alpha = 0.96f), TacticalSlate.copy(alpha = 0.85f))
                )
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .testTag("back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = TextPrimary
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = FlameOrange,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        CurrencyBar(
            gold = gold,
            diamonds = diamonds,
            onGoldClick = onGoldClick,
            onDiamondClick = onDiamondClick
        )
    }
}

@Composable
fun BundleCharacterShowcase(
    bundle: CharacterBundle,
    modifier: Modifier = Modifier,
    character: GameCharacter = GameCatalog.characters.first(),
    emoteBounce: Boolean = false,
    showPedestal: Boolean = true,
    preferBundleArt: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "character_idle")
    val floatY by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float"
    )

    val extraJump = if (emoteBounce) -16f else 0f

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (showPedestal) {
            Box(
                modifier = Modifier
                    .size(230.dp)
                    .align(Alignment.Center)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                character.accentColor.copy(alpha = 0.34f),
                                bundle.secondaryColor.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    )
            )
        }

        RealisticCharacterCanvas(
            character = character,
            bundle = if (preferBundleArt) bundle else null,
            modifier = Modifier
                .fillMaxSize()
                .offset(y = (floatY + extraJump).dp)
        )
    }
}

@Composable
fun RealisticCharacterCanvas(
    character: GameCharacter,
    bundle: CharacterBundle? = null,
    modifier: Modifier = Modifier
) {
    val jacketMain = bundle?.primaryColor ?: character.jacketColor
    val jacketTrim = bundle?.secondaryColor ?: character.accentColor
    val highlightCol = bundle?.accentColor ?: character.accentColor
    val skin = character.skinTone
    val skinShadow = Color(
        red = (skin.red * 0.78f).coerceIn(0f, 1f),
        green = (skin.green * 0.75f).coerceIn(0f, 1f),
        blue = (skin.blue * 0.75f).coerceIn(0f, 1f)
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        if (character.hairStyle == CharacterHairStyle.SPIDER_MASK) {
            drawSpiderMan2D(w, h, cx, highlightCol, bundle)
            return@Canvas
        }

        // Ground contact shadow
        drawOval(
            brush = Brush.radialGradient(
                listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(cx, h * 0.93f),
                radius = w * 0.28f
            ),
            topLeft = Offset(cx - w * 0.28f, h * 0.88f),
            size = Size(w * 0.56f, h * 0.09f)
        )

        // Back-slung Tactical Rifle silhouette for realism
        rotate(degrees = -26f, pivot = Offset(cx, h * 0.42f)) {
            drawRoundRect(
                color = Color(0xFF1A202E),
                topLeft = Offset(cx - w * 0.04f, h * 0.16f),
                size = Size(w * 0.075f, h * 0.46f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = highlightCol.copy(alpha = 0.85f),
                topLeft = Offset(cx - w * 0.025f, h * 0.28f),
                size = Size(w * 0.045f, h * 0.12f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }

        // Legs (Anatomically tapered tactical pants with 3D lighting)
        val pantsBrush = Brush.horizontalGradient(
            listOf(Color(0xFF141B29), Color(0xFF28344B), Color(0xFF121824))
        )
        listOf(-1f, 1f).forEach { dir ->
            val lx = if (dir < 0) cx - w * 0.165f else cx + w * 0.035f
            drawRoundRect(
                brush = pantsBrush,
                topLeft = Offset(lx, h * 0.58f),
                size = Size(w * 0.13f, h * 0.28f),
                cornerRadius = CornerRadius(14f, 14f)
            )
            // Knee pad armor
            drawRoundRect(
                color = jacketTrim.copy(alpha = 0.85f),
                topLeft = Offset(lx + w * 0.015f, h * 0.69f),
                size = Size(w * 0.10f, h * 0.055f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            // Combat Boots with metallic toe cap
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF2B3242), Color(0xFF0E131D))),
                topLeft = Offset(lx - w * 0.01f, h * 0.83f),
                size = Size(w * 0.15f, h * 0.085f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawLine(
                color = jacketTrim,
                start = Offset(lx, h * 0.86f),
                end = Offset(lx + w * 0.13f, h * 0.86f),
                strokeWidth = 3.5f
            )
        }

        // Tactical Waist Belt & Buckle
        drawRoundRect(
            color = Color(0xFF101520),
            topLeft = Offset(cx - w * 0.18f, h * 0.555f),
            size = Size(w * 0.36f, h * 0.042f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = highlightCol,
            topLeft = Offset(cx - w * 0.045f, h * 0.558f),
            size = Size(w * 0.09f, h * 0.036f),
            cornerRadius = CornerRadius(5f, 5f)
        )

        // Athletic Torso / Tactical Jacket with sculpted shoulders
        val torsoPath = Path().apply {
            moveTo(cx - w * 0.22f, h * 0.32f)
            lineTo(cx + w * 0.22f, h * 0.32f)
            lineTo(cx + w * 0.17f, h * 0.56f)
            lineTo(cx - w * 0.17f, h * 0.56f)
            close()
        }
        drawPath(
            path = torsoPath,
            brush = Brush.verticalGradient(
                listOf(jacketMain.copy(alpha = 0.98f), jacketMain.copy(alpha = 0.78f), Color(0xFF101624))
            )
        )
        drawPath(
            path = torsoPath,
            color = jacketTrim.copy(alpha = 0.85f),
            style = Stroke(width = 3.5f)
        )

        // Kevlar Chest Rig & Straps
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF242E44), Color(0xFF131926))),
            topLeft = Offset(cx - w * 0.14f, h * 0.35f),
            size = Size(w * 0.28f, h * 0.18f),
            cornerRadius = CornerRadius(14f, 14f)
        )
        // Diagonal tactical chest strap
        drawLine(
            color = jacketTrim,
            start = Offset(cx - w * 0.14f, h * 0.33f),
            end = Offset(cx + w * 0.14f, h * 0.54f),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )
        // Glowing Core / Dog-tag emblem
        drawCircle(
            color = highlightCol,
            radius = w * 0.035f,
            center = Offset(cx, h * 0.43f)
        )

        // Muscular Arms & Tactical Gloves
        listOf(-1f, 1f).forEach { dir ->
            val armX = if (dir < 0) cx - w * 0.29f else cx + w * 0.19f
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(jacketMain, jacketTrim.copy(alpha = 0.45f), skinShadow)),
                topLeft = Offset(armX, h * 0.325f),
                size = Size(w * 0.10f, h * 0.23f),
                cornerRadius = CornerRadius(18f, 18f)
            )
            // Shoulder armor pauldron
            drawCircle(
                color = jacketTrim,
                radius = w * 0.055f,
                center = Offset(armX + w * 0.05f, h * 0.34f)
            )
            // Glove
            drawRoundRect(
                color = Color(0xFF141923),
                topLeft = Offset(armX + w * 0.01f, h * 0.525f),
                size = Size(w * 0.08f, h * 0.065f),
                cornerRadius = CornerRadius(10f, 10f)
            )
        }

        // Neck with realistic chin shadow
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(skinShadow, skin)),
            topLeft = Offset(cx - w * 0.055f, h * 0.255f),
            size = Size(w * 0.11f, h * 0.085f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        // Jacket Collar
        drawPath(
            path = Path().apply {
                moveTo(cx - w * 0.11f, h * 0.31f)
                lineTo(cx, h * 0.35f)
                lineTo(cx + w * 0.11f, h * 0.31f)
                lineTo(cx + w * 0.08f, h * 0.27f)
                lineTo(cx - w * 0.08f, h * 0.27f)
                close()
            },
            color = jacketTrim
        )

        // Sculpted Realistic Head & Jawline
        val headTop = h * 0.10f
        val headW = w * 0.23f
        val headH = h * 0.18f
        val facePath = Path().apply {
            moveTo(cx - headW * 0.5f, headTop + headH * 0.30f)
            quadraticTo(cx - headW * 0.52f, headTop, cx, headTop)
            quadraticTo(cx + headW * 0.52f, headTop, cx + headW * 0.5f, headTop + headH * 0.30f)
            lineTo(cx + headW * 0.43f, headTop + headH * 0.72f)
            quadraticTo(cx, headTop + headH * 1.05f, cx, headTop + headH * 0.96f)
            quadraticTo(cx, headTop + headH * 1.05f, cx - headW * 0.43f, headTop + headH * 0.72f)
            close()
        }
        drawPath(
            path = facePath,
            brush = Brush.radialGradient(
                colors = listOf(skin, skinShadow),
                center = Offset(cx - headW * 0.1f, headTop + headH * 0.4f),
                radius = headW * 0.8f
            )
        )

        // Ears
        drawCircle(skinShadow, radius = w * 0.022f, center = Offset(cx - headW * 0.51f, headTop + headH * 0.52f))
        drawCircle(skinShadow, radius = w * 0.022f, center = Offset(cx + headW * 0.51f, headTop + headH * 0.52f))

        // Eyes & Eyebrows (Translucent Tactical Shades keep eyes visible!)
        val eyeY = headTop + headH * 0.47f
        listOf(-1f, 1f).forEach { dir ->
            val ex = cx + dir * headW * 0.21f
            // Subtle eye socket shadow
            drawOval(
                color = skinShadow.copy(alpha = 0.55f),
                topLeft = Offset(ex - headW * 0.135f, eyeY - headH * 0.08f),
                size = Size(headW * 0.27f, headH * 0.15f)
            )
            // Almond Sclera
            drawOval(
                color = Color(0xFFF6F8FC),
                topLeft = Offset(ex - headW * 0.12f, eyeY - headH * 0.06f),
                size = Size(headW * 0.24f, headH * 0.115f)
            )
            // Iris & Pupil & Catchlight
            drawCircle(
                color = Color(0xFF28466E),
                radius = headW * 0.062f,
                center = Offset(ex, eyeY)
            )
            drawCircle(
                color = Color(0xFF0A0D14),
                radius = headW * 0.032f,
                center = Offset(ex, eyeY)
            )
            drawCircle(
                color = Color.White,
                radius = headW * 0.018f,
                center = Offset(ex - headW * 0.025f, eyeY - headH * 0.02f)
            )
            // Sharp Upper Eyelid Line
            drawArc(
                color = Color(0xFF1A1822),
                startAngle = 190f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(ex - headW * 0.125f, eyeY - headH * 0.065f),
                size = Size(headW * 0.25f, headH * 0.10f),
                style = Stroke(width = 3.2f, cap = StrokeCap.Round)
            )
            // Expressive Angled Eyebrow
            drawLine(
                color = character.hairColor,
                start = Offset(ex - headW * 0.13f, eyeY - headH * 0.115f + (if (dir > 0) 2f else -1f)),
                end = Offset(ex + headW * 0.13f, eyeY - headH * 0.115f + (if (dir < 0) 2f else -1f)),
                strokeWidth = 4.2f,
                cap = StrokeCap.Round
            )
        }

        if (character.hasGlasses) {
            // Sleek semi-transparent tactical aviator shades (eyes clearly visible underneath)
            listOf(-1f, 1f).forEach { dir ->
                val gx = cx + dir * headW * 0.22f
                drawRoundRect(
                    color = Color(0xFF0A1424).copy(alpha = 0.42f),
                    topLeft = Offset(gx - headW * 0.18f, eyeY - headH * 0.095f),
                    size = Size(headW * 0.36f, headH * 0.20f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = highlightCol.copy(alpha = 0.9f),
                    topLeft = Offset(gx - headW * 0.18f, eyeY - headH * 0.095f),
                    size = Size(headW * 0.36f, headH * 0.20f),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(width = 2.4f)
                )
            }
            drawLine(
                color = highlightCol,
                start = Offset(cx - headW * 0.04f, eyeY - headH * 0.03f),
                end = Offset(cx + headW * 0.04f, eyeY - headH * 0.03f),
                strokeWidth = 3f
            )
        }

        // Sculpted Nose Bridge, Tip Highlight & Nostrils
        drawLine(
            color = skinShadow,
            start = Offset(cx - 1.5f, eyeY + headH * 0.02f),
            end = Offset(cx - 2.5f, eyeY + headH * 0.21f),
            strokeWidth = 2.8f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.18f),
            radius = headW * 0.04f,
            center = Offset(cx, eyeY + headH * 0.19f)
        )
        drawCircle(skinShadow, radius = 2.2f, center = Offset(cx - headW * 0.055f, eyeY + headH * 0.225f))
        drawCircle(skinShadow, radius = 2.2f, center = Offset(cx + headW * 0.055f, eyeY + headH * 0.225f))

        // Tactical Half-Mask or Sculpted Realistic Lips & Chin
        if (character.hasMask) {
            val maskPath = Path().apply {
                moveTo(cx - headW * 0.43f, headTop + headH * 0.62f)
                lineTo(cx, headTop + headH * 0.56f)
                lineTo(cx + headW * 0.43f, headTop + headH * 0.62f)
                lineTo(cx + headW * 0.36f, headTop + headH * 0.88f)
                lineTo(cx, headTop + headH * 0.99f)
                lineTo(cx - headW * 0.36f, headTop + headH * 0.88f)
                close()
            }
            drawPath(path = maskPath, color = Color(0xFF171E2E))
            drawPath(path = maskPath, color = highlightCol, style = Stroke(width = 2.5f))
        } else {
            val mouthY = headTop + headH * 0.77f
            val lipShade = Color(0xFF9E5A4C)
            // Upper Cupid's Bow Lip
            val upperLip = Path().apply {
                moveTo(cx - headW * 0.16f, mouthY)
                quadraticTo(cx - headW * 0.06f, mouthY - headH * 0.042f, cx, mouthY - headH * 0.022f)
                quadraticTo(cx + headW * 0.06f, mouthY - headH * 0.042f, cx + headW * 0.16f, mouthY)
                close()
            }
            drawPath(upperLip, color = lipShade)
            // Fuller Lower Lip
            drawOval(
                color = Color(0xFFB87062),
                topLeft = Offset(cx - headW * 0.13f, mouthY),
                size = Size(headW * 0.26f, headH * 0.052f)
            )
            // Crisp Mouth Parting Line
            drawLine(
                color = Color(0xFF4D221D),
                start = Offset(cx - headW * 0.15f, mouthY),
                end = Offset(cx + headW * 0.15f, mouthY),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )
            // Subtle chin contour shadow
            drawArc(
                color = skinShadow.copy(alpha = 0.55f),
                startAngle = 25f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(cx - headW * 0.12f, headTop + headH * 0.85f),
                size = Size(headW * 0.24f, headH * 0.08f),
                style = Stroke(width = 2.4f, cap = StrokeCap.Round)
            )
        }

        // Detailed Hair / Helmet / Hood
        when (character.hairStyle) {
            CharacterHairStyle.SPIKY -> {
                val hairPath = Path().apply {
                    moveTo(cx - headW * 0.52f, headTop + headH * 0.32f)
                    lineTo(cx - headW * 0.58f, headTop + headH * 0.02f)
                    lineTo(cx - headW * 0.22f, headTop - headH * 0.16f)
                    lineTo(cx, headTop - headH * 0.22f)
                    lineTo(cx + headW * 0.26f, headTop - headH * 0.15f)
                    lineTo(cx + headW * 0.60f, headTop + headH * 0.04f)
                    lineTo(cx + headW * 0.50f, headTop + headH * 0.32f)
                    quadraticTo(cx, headTop + headH * 0.16f, cx - headW * 0.52f, headTop + headH * 0.32f)
                    close()
                }
                drawPath(hairPath, color = character.hairColor)
            }
            CharacterHairStyle.SLICK -> {
                val hairPath = Path().apply {
                    moveTo(cx - headW * 0.52f, headTop + headH * 0.30f)
                    quadraticTo(cx - headW * 0.48f, headTop - headH * 0.16f, cx + headW * 0.08f, headTop - headH * 0.12f)
                    quadraticTo(cx + headW * 0.55f, headTop - headH * 0.06f, cx + headW * 0.50f, headTop + headH * 0.30f)
                    quadraticTo(cx, headTop + headH * 0.15f, cx - headW * 0.52f, headTop + headH * 0.30f)
                    close()
                }
                drawPath(hairPath, color = character.hairColor)
            }
            CharacterHairStyle.PONYTAIL -> {
                drawOval(
                    color = character.hairColor,
                    topLeft = Offset(cx + headW * 0.25f, headTop + headH * 0.05f),
                    size = Size(headW * 0.42f, headH * 0.72f)
                )
                drawArc(
                    color = character.hairColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - headW * 0.54f, headTop - headH * 0.08f),
                    size = Size(headW * 1.08f, headH * 0.66f)
                )
            }
            CharacterHairStyle.MOHAWK -> {
                drawRoundRect(
                    color = character.hairColor,
                    topLeft = Offset(cx - headW * 0.16f, headTop - headH * 0.20f),
                    size = Size(headW * 0.32f, headH * 0.44f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
            }
            CharacterHairStyle.HOODED -> {
                drawArc(
                    brush = Brush.verticalGradient(listOf(jacketMain, jacketTrim.copy(alpha = 0.6f))),
                    startAngle = 170f,
                    sweepAngle = 200f,
                    useCenter = true,
                    topLeft = Offset(cx - headW * 0.68f, headTop - headH * 0.14f),
                    size = Size(headW * 1.36f, headH * 0.92f)
                )
            }
            CharacterHairStyle.HELMET -> {
                drawArc(
                    brush = Brush.verticalGradient(listOf(Color(0xFF455A64), Color(0xFF1C2630))),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - headW * 0.60f, headTop - headH * 0.12f),
                    size = Size(headW * 1.20f, headH * 0.74f)
                )
                drawLine(
                    color = highlightCol,
                    start = Offset(cx - headW * 0.54f, headTop + headH * 0.24f),
                    end = Offset(cx + headW * 0.54f, headTop + headH * 0.24f),
                    strokeWidth = 4f
                )
            }
            CharacterHairStyle.SPIDER_MASK -> Unit
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSpiderMan2D(
    w: Float,
    h: Float,
    cx: Float,
    highlightCol: Color,
    bundle: CharacterBundle? = null
) {
    val palette = when (bundle?.id) {
        "bundle_spider_symbiote" -> SpiderSuitPalette2D(
            Color(0xFF141821), Color(0xFF0A0C12), Color(0xFF10131C),
            Color(0xFFF6F8FF), Color(0xFFF8FBFF), Color(0xFF080A0F)
        )
        "bundle_iron_spider" -> SpiderSuitPalette2D(
            Color(0xFFC61A29), Color(0xFF8B0E18), Color(0xFF9C1220),
            Color(0xFFFFD54F), Color(0xFF00E5FF), Color(0xFFFFC107)
        )
        "bundle_ghost_spider" -> SpiderSuitPalette2D(
            Color(0xFFF2F5FA), Color(0xFFD5DCE8), Color(0xFF1A202E),
            Color(0xFFFF2E88), Color(0xFF00E5FF), Color(0xFFFF2E88)
        )
        "bundle_spider_2099" -> SpiderSuitPalette2D(
            Color(0xFFFF1744), Color(0xFFB71C1C), Color(0xFF0E2968),
            Color(0xFFFF1744), Color(0xFFFF5252), Color(0xFF081229)
        )
        "bundle_spider_stealth" -> SpiderSuitPalette2D(
            Color(0xFF1D262D), Color(0xFF12181E), Color(0xFF151C22),
            Color(0xFF00E676), Color(0xFF69F0AE), Color(0xFF0A1014)
        )
        "bundle_scarlet_spider" -> SpiderSuitPalette2D(
            Color(0xFFD91A2A), Color(0xFF960E1B), Color(0xFF1662C4),
            Color(0xFF0D111A), Color(0xFFF8FBFF), Color(0xFF0B0E15)
        )
        "bundle_antivenom_spider" -> SpiderSuitPalette2D(
            Color(0xFFF0F4FA), Color(0xFFCFD8E6), Color(0xFFE2E8F2),
            Color(0xFF11151E), Color(0xFFFF3B30), Color(0xFF11151E)
        )
        null, "bundle_rookie" -> SpiderSuitPalette2D(
            Color(0xFFD61A28), Color(0xFF9C101B), Color(0xFF103E92),
            Color(0xFF0E121B), Color(0xFFF8FBFF), Color(0xFF0E121B)
        )
        else -> {
            val darkPrim = Color(
                red = (bundle.primaryColor.red * 0.72f).coerceIn(0f, 1f),
                green = (bundle.primaryColor.green * 0.72f).coerceIn(0f, 1f),
                blue = (bundle.primaryColor.blue * 0.72f).coerceIn(0f, 1f)
            )
            SpiderSuitPalette2D(bundle.secondaryColor, darkPrim, bundle.primaryColor, bundle.accentColor, Color(0xFFF8FBFF), Color(0xFF0E121B))
        }
    }
    val (spiderRed, spiderDarkRed, spiderBlue, emblemCol, eyeWhite, eyeFrameCol) = palette
    val webBlack = emblemCol

    // Ground contact shadow
    drawOval(
        brush = Brush.radialGradient(
            listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent),
            center = Offset(cx, h * 0.93f),
            radius = w * 0.28f
        ),
        topLeft = Offset(cx - w * 0.28f, h * 0.88f),
        size = Size(w * 0.56f, h * 0.09f)
    )

    // Back-slung Tactical Rifle silhouette
    rotate(degrees = -26f, pivot = Offset(cx, h * 0.42f)) {
        drawRoundRect(
            color = Color(0xFF1A202E),
            topLeft = Offset(cx - w * 0.04f, h * 0.16f),
            size = Size(w * 0.075f, h * 0.46f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = highlightCol.copy(alpha = 0.85f),
            topLeft = Offset(cx - w * 0.025f, h * 0.28f),
            size = Size(w * 0.045f, h * 0.12f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }

    // Spider-Suit Legs (Blue thighs + Red boots with web cuffs)
    listOf(-1f, 1f).forEach { dir ->
        val lx = if (dir < 0) cx - w * 0.165f else cx + w * 0.035f
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF0A2861), spiderBlue, Color(0xFF0A2861))),
            topLeft = Offset(lx, h * 0.58f),
            size = Size(w * 0.13f, h * 0.17f),
            cornerRadius = CornerRadius(14f, 14f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(spiderRed, spiderDarkRed)),
            topLeft = Offset(lx - w * 0.005f, h * 0.72f),
            size = Size(w * 0.14f, h * 0.19f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawLine(
            color = webBlack,
            start = Offset(lx, h * 0.75f),
            end = Offset(lx + w * 0.13f, h * 0.75f),
            strokeWidth = 3f
        )
        drawLine(
            color = webBlack,
            start = Offset(lx, h * 0.83f),
            end = Offset(lx + w * 0.13f, h * 0.83f),
            strokeWidth = 2.5f
        )
    }

    // Red Spider Belt
    drawRoundRect(
        color = spiderRed,
        topLeft = Offset(cx - w * 0.18f, h * 0.555f),
        size = Size(w * 0.36f, h * 0.042f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawRoundRect(
        color = webBlack,
        topLeft = Offset(cx - w * 0.04f, h * 0.558f),
        size = Size(w * 0.08f, h * 0.036f),
        cornerRadius = CornerRadius(5f, 5f)
    )

    // Athletic Blue Base Torso + Crimson Spider-Man Chest Yoke
    val torsoPath = Path().apply {
        moveTo(cx - w * 0.22f, h * 0.32f)
        lineTo(cx + w * 0.22f, h * 0.32f)
        lineTo(cx + w * 0.17f, h * 0.56f)
        lineTo(cx - w * 0.17f, h * 0.56f)
        close()
    }
    drawPath(path = torsoPath, color = spiderBlue)

    val redYoke = Path().apply {
        moveTo(cx - w * 0.22f, h * 0.32f)
        lineTo(cx + w * 0.22f, h * 0.32f)
        lineTo(cx + w * 0.14f, h * 0.44f)
        lineTo(cx + w * 0.075f, h * 0.56f)
        lineTo(cx - w * 0.075f, h * 0.56f)
        lineTo(cx - w * 0.14f, h * 0.44f)
        close()
    }
    drawPath(
        path = redYoke,
        brush = Brush.verticalGradient(listOf(spiderRed, spiderDarkRed))
    )

    // Chest Webbing Grid
    listOf(-0.07f, 0f, 0.07f).forEach { ox ->
        drawLine(
            color = webBlack.copy(alpha = 0.65f),
            start = Offset(cx + w * ox * 0.7f, h * 0.32f),
            end = Offset(cx + w * ox, h * 0.55f),
            strokeWidth = 2f
        )
    }

    // Iconic 8-Legged Black Spider Emblem on Chest
    drawOval(
        color = webBlack,
        topLeft = Offset(cx - w * 0.028f, h * 0.395f),
        size = Size(w * 0.056f, h * 0.068f)
    )
    listOf(-1f, 1f).forEach { dir ->
        drawLine(webBlack, Offset(cx + dir * w * 0.02f, h * 0.415f), Offset(cx + dir * w * 0.075f, h * 0.370f), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(webBlack, Offset(cx + dir * w * 0.025f, h * 0.425f), Offset(cx + dir * w * 0.085f, h * 0.405f), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(webBlack, Offset(cx + dir * w * 0.025f, h * 0.435f), Offset(cx + dir * w * 0.085f, h * 0.460f), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(webBlack, Offset(cx + dir * w * 0.02f, h * 0.445f), Offset(cx + dir * w * 0.070f, h * 0.490f), strokeWidth = 3f, cap = StrokeCap.Round)
    }

    // Arms (Blue Upper + Red Gauntlets + Web-Shooters)
    listOf(-1f, 1f).forEach { dir ->
        val armX = if (dir < 0) cx - w * 0.29f else cx + w * 0.19f
        drawRoundRect(
            color = spiderBlue,
            topLeft = Offset(armX, h * 0.325f),
            size = Size(w * 0.10f, h * 0.14f),
            cornerRadius = CornerRadius(16f, 16f)
        )
        drawCircle(color = spiderRed, radius = w * 0.055f, center = Offset(armX + w * 0.05f, h * 0.34f))
        drawRoundRect(
            color = spiderRed,
            topLeft = Offset(armX + w * 0.005f, h * 0.445f),
            size = Size(w * 0.09f, h * 0.14f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        // Wrist Web-Shooter Band
        drawRoundRect(
            color = webBlack,
            topLeft = Offset(armX + w * 0.002f, h * 0.495f),
            size = Size(w * 0.096f, h * 0.025f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }

    // Red Neck
    drawRoundRect(
        color = spiderDarkRed,
        topLeft = Offset(cx - w * 0.055f, h * 0.255f),
        size = Size(w * 0.11f, h * 0.085f),
        cornerRadius = CornerRadius(8f, 8f)
    )

    // Full Crimson Spider-Man Mask Head
    val headTop = h * 0.10f
    val headW = w * 0.23f
    val headH = h * 0.18f
    val maskHead = Path().apply {
        moveTo(cx - headW * 0.5f, headTop + headH * 0.30f)
        quadraticTo(cx - headW * 0.52f, headTop, cx, headTop)
        quadraticTo(cx + headW * 0.52f, headTop, cx + headW * 0.5f, headTop + headH * 0.30f)
        lineTo(cx + headW * 0.43f, headTop + headH * 0.72f)
        quadraticTo(cx, headTop + headH * 1.04f, cx, headTop + headH * 0.96f)
        quadraticTo(cx, headTop + headH * 1.04f, cx - headW * 0.43f, headTop + headH * 0.72f)
        close()
    }
    drawPath(
        path = maskHead,
        brush = Brush.radialGradient(
            colors = listOf(spiderRed, spiderDarkRed),
            center = Offset(cx - headW * 0.1f, headTop + headH * 0.4f),
            radius = headW * 0.85f
        )
    )

    // Radial Web Pattern across Mask
    val webCenter = Offset(cx, headTop + headH * 0.52f)
    listOf(-70f, -35f, 0f, 35f, 70f, 130f, -130f).forEach { deg ->
        val r = Math.toRadians(deg.toDouble())
        drawLine(
            color = webBlack.copy(alpha = 0.55f),
            start = webCenter,
            end = Offset(
                cx + kotlin.math.sin(r).toFloat() * headW * 0.46f,
                webCenter.y - kotlin.math.cos(r).toFloat() * headH * 0.46f
            ),
            strokeWidth = 1.8f
        )
    }
    drawCircle(
        color = webBlack.copy(alpha = 0.45f),
        radius = headW * 0.28f,
        center = webCenter,
        style = Stroke(width = 1.6f)
    )

    // Iconic Angular Thick-Rimmed Spider-Man Eyes!
    val eyeY = headTop + headH * 0.47f
    listOf(-1f, 1f).forEach { dir ->
        val outerEye = Path().apply {
            moveTo(cx + dir * headW * 0.09f, eyeY + headH * 0.04f)
            lineTo(cx + dir * headW * 0.40f, eyeY - headH * 0.14f)
            quadraticTo(cx + dir * headW * 0.44f, eyeY + headH * 0.06f, cx + dir * headW * 0.20f, eyeY + headH * 0.10f)
            close()
        }
        drawPath(outerEye, color = eyeFrameCol)

        val innerEye = Path().apply {
            moveTo(cx + dir * headW * 0.13f, eyeY + headH * 0.03f)
            lineTo(cx + dir * headW * 0.36f, eyeY - headH * 0.09f)
            quadraticTo(cx + dir * headW * 0.38f, eyeY + headH * 0.04f, cx + dir * headW * 0.21f, eyeY + headH * 0.07f)
            close()
        }
        drawPath(innerEye, color = eyeWhite)
    }
}

@Composable
fun CartoonWeaponPreview(
    weapon: WeaponSkin,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.48f
        val skinGlow = weapon.bulletColor
        val skinTrim = weapon.rarity.color
        val darkMetal = Color(0xFF141A24)
        val steelBrush = Brush.verticalGradient(listOf(Color(0xFF455570), Color(0xFF1E2634), Color(0xFF10151E)))
        val skinBrush = Brush.horizontalGradient(listOf(skinTrim, skinGlow, skinTrim.copy(alpha = 0.7f)))

        // Free Fire Evo/Mythic Radial Aura Glow behind the weapon
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(skinGlow.copy(alpha = 0.36f), skinTrim.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(w * 0.50f, cy),
                radius = w * 0.46f
            ),
            topLeft = Offset(w * 0.04f, h * 0.06f),
            size = Size(w * 0.92f, h * 0.88f)
        )

        rotate(degrees = -5f, pivot = Offset(w * 0.5f, cy)) {
            when {
                // 1. AWM - CYBER FANG (Long Precision Sniper + Giant 8X Scope + Bipod + Muzzle Brake)
                weapon.id.contains("awm") || weapon.category == "SNIPER" -> {
                    // Thumbhole Sniper Stock with Cheek Rest
                    val stockPath = Path().apply {
                        moveTo(w * 0.04f, cy - h * 0.05f)
                        lineTo(w * 0.25f, cy - h * 0.08f)
                        lineTo(w * 0.26f, cy + h * 0.16f)
                        lineTo(w * 0.15f, cy + h * 0.22f)
                        lineTo(w * 0.04f, cy + h * 0.19f)
                        close()
                    }
                    drawPath(stockPath, brush = steelBrush)
                    drawRoundRect(skinGlow, Offset(w * 0.08f, cy - h * 0.11f), Size(w * 0.12f, h * 0.055f), CornerRadius(4f, 4f))

                    // Pistol Grip & Box Magazine
                    drawRoundRect(darkMetal, Offset(w * 0.23f, cy + h * 0.06f), Size(w * 0.06f, h * 0.24f), CornerRadius(5f, 5f))
                    drawRoundRect(skinBrush, Offset(w * 0.35f, cy + h * 0.07f), Size(w * 0.10f, h * 0.17f), CornerRadius(4f, 4f))

                    // Long Chassis Receiver
                    drawRoundRect(steelBrush, Offset(w * 0.22f, cy - h * 0.09f), Size(w * 0.38f, h * 0.17f), CornerRadius(6f, 6f))
                    drawRoundRect(skinBrush, Offset(w * 0.26f, cy - h * 0.03f), Size(w * 0.31f, h * 0.06f), CornerRadius(3f, 3f))

                    // Bolt Handle
                    drawCircle(skinGlow, radius = h * 0.04f, center = Offset(w * 0.31f, cy - h * 0.02f))

                    // Heavy Fluted Barrel + Rectangular Muzzle Brake
                    drawRoundRect(Color(0xFF7D8DA6), Offset(w * 0.58f, cy - h * 0.05f), Size(w * 0.31f, h * 0.065f), CornerRadius(3f, 3f))
                    drawRoundRect(skinBrush, Offset(w * 0.87f, cy - h * 0.075f), Size(w * 0.09f, h * 0.115f), CornerRadius(3f, 3f))

                    // Folding Front Bipod
                    drawLine(Color(0xFF94A3B8), Offset(w * 0.56f, cy + h * 0.07f), Offset(w * 0.65f, cy + h * 0.34f), strokeWidth = 4f, cap = StrokeCap.Round)
                    drawLine(Color(0xFF64748B), Offset(w * 0.56f, cy + h * 0.07f), Offset(w * 0.50f, cy + h * 0.30f), strokeWidth = 3f, cap = StrokeCap.Round)

                    // Huge 8X Sniper Scope + Rings + Glowing Objective Lens
                    drawRoundRect(darkMetal, Offset(w * 0.32f, cy - h * 0.22f), Size(w * 0.04f, h * 0.14f))
                    drawRoundRect(darkMetal, Offset(w * 0.48f, cy - h * 0.22f), Size(w * 0.04f, h * 0.14f))
                    drawRoundRect(steelBrush, Offset(w * 0.25f, cy - h * 0.28f), Size(w * 0.34f, h * 0.105f), CornerRadius(6f, 6f))
                    drawRoundRect(skinGlow, Offset(w * 0.56f, cy - h * 0.295f), Size(w * 0.055f, h * 0.135f), CornerRadius(4f, 4f))
                }

                // 2. M1887 - TROPICAL BLAZE (Free Fire Iconic Double-Barrel Lever-Action Shotgun)
                weapon.id.contains("m1887") || weapon.category == "SHOTGUN" -> {
                    // Curved Lever-Action Wood/Gold Stock
                    val stockPath = Path().apply {
                        moveTo(w * 0.06f, cy + h * 0.22f)
                        quadraticTo(w * 0.14f, cy - h * 0.03f, w * 0.28f, cy - h * 0.06f)
                        lineTo(w * 0.30f, cy + h * 0.11f)
                        quadraticTo(w * 0.17f, cy + h * 0.16f, w * 0.12f, cy + h * 0.30f)
                        close()
                    }
                    drawPath(stockPath, brush = Brush.verticalGradient(listOf(Color(0xFF8C4A27), Color(0xFF421F10))))

                    // Lever-Action Loop Guard (Winchester 1887 signature!)
                    drawOval(
                        color = GoldCoin,
                        topLeft = Offset(w * 0.21f, cy + h * 0.09f),
                        size = Size(w * 0.14f, h * 0.17f),
                        style = Stroke(width = 4.2f)
                    )

                    // Engraved Receiver with Magma / Tropical Blaze Skin
                    drawRoundRect(steelBrush, Offset(w * 0.27f, cy - h * 0.10f), Size(w * 0.23f, h * 0.21f), CornerRadius(6f, 6f))
                    drawRoundRect(skinBrush, Offset(w * 0.30f, cy - h * 0.06f), Size(w * 0.17f, h * 0.11f), CornerRadius(4f, 4f))

                    // Twin Parallel Double Barrels + Under-tube + Heat Shield
                    drawRoundRect(Color(0xFF8A99B0), Offset(w * 0.49f, cy - h * 0.11f), Size(w * 0.43f, h * 0.065f), CornerRadius(3f, 3f))
                    drawRoundRect(Color(0xFF607088), Offset(w * 0.49f, cy - h * 0.03f), Size(w * 0.41f, h * 0.062f), CornerRadius(3f, 3f))
                    drawRoundRect(skinBrush, Offset(w * 0.49f, cy + h * 0.04f), Size(w * 0.26f, h * 0.075f), CornerRadius(5f, 5f))
                    // Flame Ember Accents
                    drawCircle(FlameOrange, radius = h * 0.042f, center = Offset(w * 0.42f, cy - h * 0.13f))
                    drawCircle(GoldCoin, radius = h * 0.03f, center = Offset(w * 0.72f, cy - h * 0.13f))
                }

                // 3. MP40 - COBRA NEON (Skeletal Stock, Slim Tube Receiver, Forward Stick Mag)
                weapon.id.contains("mp40") || weapon.category == "SMG" -> {
                    // Skeletal Folding Wire Stock
                    drawLine(Color(0xFF8899B4), Offset(w * 0.08f, cy + h * 0.02f), Offset(w * 0.26f, cy - h * 0.03f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                    drawLine(Color(0xFF607088), Offset(w * 0.08f, cy + h * 0.02f), Offset(w * 0.08f, cy + h * 0.20f), strokeWidth = 5f, cap = StrokeCap.Round)

                    // Angled Grip
                    rotate(degrees = 14f, pivot = Offset(w * 0.29f, cy + h * 0.08f)) {
                        drawRoundRect(darkMetal, Offset(w * 0.26f, cy + h * 0.06f), Size(w * 0.07f, h * 0.24f), CornerRadius(5f, 5f))
                    }

                    // Slim Stamped Receiver + Glowing Cobra Fang Striping
                    drawRoundRect(steelBrush, Offset(w * 0.24f, cy - h * 0.10f), Size(w * 0.40f, h * 0.17f), CornerRadius(7f, 7f))
                    drawRoundRect(skinBrush, Offset(w * 0.28f, cy - h * 0.05f), Size(w * 0.32f, h * 0.07f), CornerRadius(4f, 4f))

                    // Long Slender Stick Magazine
                    rotate(degrees = -7f, pivot = Offset(w * 0.50f, cy + h * 0.06f)) {
                        drawRoundRect(darkMetal, Offset(w * 0.47f, cy + h * 0.06f), Size(w * 0.068f, h * 0.36f), CornerRadius(4f, 4f))
                        drawRoundRect(skinGlow, Offset(w * 0.485f, cy + h * 0.12f), Size(w * 0.024f, h * 0.24f), CornerRadius(2f, 2f))
                    }

                    // Barrel Shroud + Under-Hook + Front Sight
                    drawRoundRect(Color(0xFF7D8DA6), Offset(w * 0.63f, cy - h * 0.06f), Size(w * 0.26f, h * 0.068f), CornerRadius(3f, 3f))
                    drawRoundRect(darkMetal, Offset(w * 0.72f, cy + h * 0.01f), Size(w * 0.06f, h * 0.065f), CornerRadius(2f, 2f))
                    drawRoundRect(skinGlow, Offset(w * 0.85f, cy - h * 0.12f), Size(w * 0.03f, h * 0.07f), CornerRadius(2f, 2f))
                }

                // 4. AK47 - BLUE DRAGON (Sloped Stock, Ribbed Receiver, Iconic Curved Banana Mag, Gas Tube)
                weapon.id.contains("ak47") -> {
                    // Iconic Sloped AK Stock
                    val akStock = Path().apply {
                        moveTo(w * 0.05f, cy - h * 0.02f)
                        lineTo(w * 0.24f, cy - h * 0.08f)
                        lineTo(w * 0.24f, cy + h * 0.09f)
                        lineTo(w * 0.05f, cy + h * 0.22f)
                        close()
                    }
                    drawPath(akStock, brush = skinBrush)

                    // Grip
                    rotate(degrees = 18f, pivot = Offset(w * 0.28f, cy + h * 0.08f)) {
                        drawRoundRect(darkMetal, Offset(w * 0.25f, cy + h * 0.07f), Size(w * 0.068f, h * 0.24f), CornerRadius(5f, 5f))
                    }

                    // Curved Banana Magazine!
                    val magPath = Path().apply {
                        moveTo(w * 0.43f, cy + h * 0.07f)
                        lineTo(w * 0.51f, cy + h * 0.07f)
                        quadraticTo(w * 0.55f, cy + h * 0.24f, w * 0.60f, cy + h * 0.37f)
                        lineTo(w * 0.51f, cy + h * 0.40f)
                        quadraticTo(w * 0.46f, cy + h * 0.25f, w * 0.43f, cy + h * 0.07f)
                        close()
                    }
                    drawPath(magPath, brush = skinBrush)

                    // Receiver + Dragon Scale Spikes on Top
                    drawRoundRect(steelBrush, Offset(w * 0.23f, cy - h * 0.11f), Size(w * 0.34f, h * 0.19f), CornerRadius(5f, 5f))
                    drawRoundRect(skinGlow, Offset(w * 0.28f, cy - h * 0.18f), Size(w * 0.12f, h * 0.07f), CornerRadius(4f, 4f))

                    // Upper Gas Tube + Handguard + Lower Barrel + Slanted AK Muzzle
                    drawRoundRect(skinBrush, Offset(w * 0.55f, cy - h * 0.10f), Size(w * 0.19f, h * 0.09f), CornerRadius(4f, 4f))
                    drawRoundRect(Color(0xFF7D8DA6), Offset(w * 0.56f, cy - h * 0.03f), Size(w * 0.34f, h * 0.06f), CornerRadius(3f, 3f))
                    drawRoundRect(skinGlow, Offset(w * 0.88f, cy - h * 0.09f), Size(w * 0.04f, h * 0.09f), CornerRadius(2f, 2f))
                }

                // 5. GROZA - ROYAL GOLD (Bullpup Rear Mag + Top Carry Handle Rail + Tactical Suppressor)
                weapon.id.contains("groza") -> {
                    // Bullpup Rear Receiver & Buttpad
                    drawRoundRect(steelBrush, Offset(w * 0.12f, cy - h * 0.10f), Size(w * 0.54f, h * 0.20f), CornerRadius(7f, 7f))
                    drawRoundRect(skinBrush, Offset(w * 0.16f, cy - h * 0.05f), Size(w * 0.46f, h * 0.09f), CornerRadius(4f, 4f))

                    // Bullpup Rear Magazine behind grip
                    rotate(degrees = 10f, pivot = Offset(w * 0.24f, cy + h * 0.09f)) {
                        drawRoundRect(skinBrush, Offset(w * 0.20f, cy + h * 0.08f), Size(w * 0.075f, h * 0.31f), CornerRadius(5f, 5f))
                    }
                    // Pistol Grip + Foregrip
                    rotate(degrees = 14f, pivot = Offset(w * 0.40f, cy + h * 0.09f)) {
                        drawRoundRect(darkMetal, Offset(w * 0.37f, cy + h * 0.08f), Size(w * 0.065f, h * 0.23f), CornerRadius(5f, 5f))
                    }
                    drawRoundRect(skinTrim, Offset(w * 0.56f, cy + h * 0.09f), Size(w * 0.055f, h * 0.18f), CornerRadius(4f, 4f))

                    // Iconic Groza Top Carry-Handle Bridge
                    drawRoundRect(skinBrush, Offset(w * 0.28f, cy - h * 0.24f), Size(w * 0.30f, h * 0.07f), CornerRadius(4f, 4f))
                    drawRoundRect(darkMetal, Offset(w * 0.30f, cy - h * 0.18f), Size(w * 0.04f, h * 0.09f))
                    drawRoundRect(darkMetal, Offset(w * 0.52f, cy - h * 0.18f), Size(w * 0.04f, h * 0.09f))

                    // Heavy Gold-Rimmed Suppressor Shroud
                    drawRoundRect(Color(0xFF283344), Offset(w * 0.65f, cy - h * 0.075f), Size(w * 0.25f, h * 0.125f), CornerRadius(5f, 5f))
                    drawRoundRect(skinGlow, Offset(w * 0.84f, cy - h * 0.075f), Size(w * 0.06f, h * 0.125f), CornerRadius(4f, 4f))
                }

                // 6. SCAR - TITAN & Default Tactical AR (UGG Adjustable Stock + EOTech Holographic Sight + Foregrip)
                else -> {
                    // Adjustable Tactical SCAR Stock
                    val scarStock = Path().apply {
                        moveTo(w * 0.05f, cy - h * 0.09f)
                        lineTo(w * 0.25f, cy - h * 0.10f)
                        lineTo(w * 0.25f, cy + h * 0.09f)
                        lineTo(w * 0.14f, cy + h * 0.14f)
                        lineTo(w * 0.05f, cy + h * 0.18f)
                        close()
                    }
                    drawPath(scarStock, brush = steelBrush)
                    drawRoundRect(skinGlow, Offset(w * 0.10f, cy - h * 0.12f), Size(w * 0.11f, h * 0.045f), CornerRadius(3f, 3f))

                    // Grip & Vertical Foregrip & Window Magazine
                    rotate(degrees = 15f, pivot = Offset(w * 0.30f, cy + h * 0.09f)) {
                        drawRoundRect(darkMetal, Offset(w * 0.27f, cy + h * 0.07f), Size(w * 0.065f, h * 0.23f), CornerRadius(5f, 5f))
                    }
                    rotate(degrees = -9f, pivot = Offset(w * 0.43f, cy + h * 0.09f)) {
                        drawRoundRect(skinBrush, Offset(w * 0.39f, cy + h * 0.08f), Size(w * 0.078f, h * 0.28f), CornerRadius(5f, 5f))
                    }
                    drawRoundRect(darkMetal, Offset(w * 0.58f, cy + h * 0.08f), Size(w * 0.05f, h * 0.17f), CornerRadius(4f, 4f))

                    // Monolithic Upper Receiver + Picatinny Rail
                    drawRoundRect(steelBrush, Offset(w * 0.24f, cy - h * 0.12f), Size(w * 0.44f, h * 0.20f), CornerRadius(6f, 6f))
                    drawRoundRect(skinBrush, Offset(w * 0.27f, cy - h * 0.05f), Size(w * 0.38f, h * 0.075f), CornerRadius(3f, 3f))

                    // Holographic Red-Dot Sight on Top Rail
                    drawRoundRect(darkMetal, Offset(w * 0.34f, cy - h * 0.23f), Size(w * 0.12f, h * 0.11f), CornerRadius(4f, 4f))
                    drawCircle(skinGlow, radius = h * 0.03f, center = Offset(w * 0.40f, cy - h * 0.18f))

                    // Precision Barrel & Flash Hider
                    drawRoundRect(Color(0xFF7D8DA6), Offset(w * 0.67f, cy - h * 0.055f), Size(w * 0.21f, h * 0.062f), CornerRadius(3f, 3f))
                    drawRoundRect(skinGlow, Offset(w * 0.86f, cy - h * 0.07f), Size(w * 0.065f, h * 0.092f), CornerRadius(3f, 3f))
                }
            }
            val isSpiderGun = weapon.id.contains("spider") || weapon.id.contains("symbiote") || weapon.id.contains("venom")
            if (isSpiderGun) {
                val webCol = if (weapon.id.contains("symbiote")) Color(0xFFF6F8FF) else skinGlow
                val webOrigin = Offset(w * 0.42f, cy - h * 0.01f)
                listOf(-35f, -12f, 14f, 38f, 165f, -155f).forEach { angDeg ->
                    val rad = Math.toRadians(angDeg.toDouble())
                    drawLine(
                        color = webCol.copy(alpha = 0.78f),
                        start = webOrigin,
                        end = Offset(
                            webOrigin.x + kotlin.math.cos(rad).toFloat() * w * 0.14f,
                            webOrigin.y + kotlin.math.sin(rad).toFloat() * h * 0.14f
                        ),
                        strokeWidth = 1.6f
                    )
                }
                drawCircle(
                    color = Color(0xFFF8FBFF).copy(alpha = 0.88f),
                    radius = h * 0.048f,
                    center = webOrigin
                )
                drawCircle(
                    color = darkMetal,
                    radius = h * 0.028f,
                    center = webOrigin
                )
            }
        }
    }
}

@Composable
fun RarityBadge(
    rarityLabel: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.18f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Text(
            text = rarityLabel,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

fun formatNumber(value: Int): String {
    return if (value >= 10_000) {
        String.format("%.1fk", value / 1000f)
    } else {
        "%,d".format(value)
    }
}

private data class SpiderSuitPalette2D(
    val primary: Color,
    val darkPrimary: Color,
    val secondary: Color,
    val emblem: Color,
    val eyeWhite: Color,
    val eyeFrame: Color
)
