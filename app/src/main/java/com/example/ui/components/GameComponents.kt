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
    onExchangeClick: () -> Unit = {}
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
            onGoldClick = onExchangeClick,
            onDiamondClick = onExchangeClick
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

        val displayRes = when {
            preferBundleArt && bundle.artworkRes != null -> bundle.artworkRes
            character.artworkRes != null -> character.artworkRes
            bundle.artworkRes != null -> bundle.artworkRes
            else -> null
        }

        if (displayRes != null) {
            Image(
                painter = painterResource(id = displayRes),
                contentDescription = character.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .offset(y = (floatY + extraJump).dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(
                        width = 1.5.dp,
                        color = (if (bundle.artworkRes != null) bundle.secondaryColor else character.accentColor).copy(alpha = 0.78f),
                        shape = RoundedCornerShape(16.dp)
                    )
            )
        } else {
            RealisticCharacterCanvas(
                character = character,
                bundle = if (preferBundleArt) bundle else null,
                modifier = Modifier
                    .fillMaxSize()
                    .offset(y = (floatY + extraJump).dp)
            )
        }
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

        // Eyes & Eyebrows (or Tactical Shades)
        val eyeY = headTop + headH * 0.48f
        if (character.hasGlasses) {
            // Sleek tactical eyewear
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(highlightCol, Color(0xFF0E1726), highlightCol)),
                topLeft = Offset(cx - headW * 0.44f, eyeY - headH * 0.09f),
                size = Size(headW * 0.88f, headH * 0.21f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.65f),
                topLeft = Offset(cx - headW * 0.36f, eyeY - headH * 0.05f),
                size = Size(headW * 0.25f, headH * 0.04f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        } else {
            // Realistic Eyes & Sharp Eyebrows
            listOf(-1f, 1f).forEach { dir ->
                val ex = cx + dir * headW * 0.20f
                drawOval(
                    color = Color.White,
                    topLeft = Offset(ex - headW * 0.11f, eyeY - headH * 0.055f),
                    size = Size(headW * 0.22f, headH * 0.11f)
                )
                drawCircle(
                    color = Color(0xFF1F2A44),
                    radius = headW * 0.055f,
                    center = Offset(ex, eyeY)
                )
                drawCircle(
                    color = Color.White,
                    radius = headW * 0.018f,
                    center = Offset(ex - 2f, eyeY - 2f)
                )
                drawLine(
                    color = character.hairColor,
                    start = Offset(ex - headW * 0.12f, eyeY - headH * 0.10f),
                    end = Offset(ex + headW * 0.12f, eyeY - headH * 0.13f * dir * 0.4f - headH * 0.08f),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Nose bridge shadow
        drawLine(
            color = skinShadow,
            start = Offset(cx, eyeY + headH * 0.04f),
            end = Offset(cx - 2f, eyeY + headH * 0.20f),
            strokeWidth = 2.8f,
            cap = StrokeCap.Round
        )

        // Tactical Half-Mask or Mouth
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
            drawLine(
                color = Color(0xFF8D5542),
                start = Offset(cx - headW * 0.14f, headTop + headH * 0.77f),
                end = Offset(cx + headW * 0.14f, headTop + headH * 0.76f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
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
                // Ponytail flowing behind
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
        }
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
        val cy = h * 0.52f

        drawRoundRect(
            color = Color(0xFF222D4A),
            topLeft = Offset(w * 0.18f, cy - h * 0.14f),
            size = Size(w * 0.54f, h * 0.24f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = weapon.bulletColor,
            topLeft = Offset(w * 0.22f, cy - h * 0.08f),
            size = Size(w * 0.45f, h * 0.09f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = Color(0xFF8FA4CC),
            topLeft = Offset(w * 0.70f, cy - h * 0.09f),
            size = Size(w * 0.22f, h * 0.10f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = weapon.rarity.color,
            topLeft = Offset(w * 0.06f, cy - h * 0.10f),
            size = Size(w * 0.14f, h * 0.22f),
            cornerRadius = CornerRadius(5f, 5f)
        )
        drawRoundRect(
            color = weapon.bulletColor.copy(alpha = 0.9f),
            topLeft = Offset(w * 0.42f, cy + h * 0.08f),
            size = Size(w * 0.10f, h * 0.24f),
            cornerRadius = CornerRadius(4f, 4f)
        )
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
