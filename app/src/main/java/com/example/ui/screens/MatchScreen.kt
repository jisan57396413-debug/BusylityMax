package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameCatalog
import com.example.data.GameModeType
import com.example.data.MatchHistoryEntity
import com.example.data.PlayerProfileEntity
import com.example.game.BattleEngine
import com.example.game.LootType
import com.example.ui.theme.BooyahCrimson
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.CardSlate
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.MythicGold
import com.example.ui.theme.NightNavy
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.hypot

@Composable
fun MatchScreen(
    mode: GameModeType,
    profile: PlayerProfileEntity,
    matchSummary: MatchHistoryEntity?,
    onMatchCompleted: (placement: Int, totalTeams: Int, kills: Int, damage: Int, roundsWon: Int) -> Unit,
    onExitToLobby: () -> Unit
) {
    val engine = remember(mode, profile.equippedCharacterId) {
        BattleEngine(
            mode = mode,
            playerName = profile.nickname,
            bundleId = profile.equippedBundleId,
            equippedWeaponId = profile.equippedWeaponId,
            characterId = profile.equippedCharacterId
        )
    }

    var frameTick by remember { mutableLongStateOf(0L) }
    var hud by remember { mutableStateOf(engine.hudSnapshot()) }
    var joyVec by remember { mutableStateOf(Offset.Zero) }
    var aimVec by remember { mutableStateOf(Offset.Zero) }
    var isFiring by remember { mutableStateOf(false) }
    var showQuitConfirm by remember { mutableStateOf(false) }
    var resultReported by remember { mutableStateOf(false) }

    BackHandler {
        if (mode == GameModeType.TRAINING && !resultReported) {
            resultReported = true
            onMatchCompleted(1, 1, hud.kills, hud.damage, 0)
        } else if (!hud.matchFinished) {
            showQuitConfirm = true
        }
    }

    LaunchedEffect(engine) {
        var lastNanos = 0L
        while (!engine.matchFinished) {
            withFrameNanos { now ->
                if (lastNanos == 0L) lastNanos = now
                val dt = (now - lastNanos) / 1_000_000_000f
                lastNanos = now
                engine.step(
                    dtSec = dt,
                    moveDirX = joyVec.x,
                    moveDirY = joyVec.y,
                    isFiring = isFiring,
                    manualAimX = aimVec.x,
                    manualAimY = aimVec.y
                )
                hud = engine.hudSnapshot()
                frameTick = now
            }
        }
        if (!resultReported) {
            resultReported = true
            onMatchCompleted(
                engine.finalPlacement,
                if (mode == GameModeType.BR_RANKED) engine.combatants.size else 2,
                engine.kills,
                engine.totalDamage,
                engine.csYouScore
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // FULL-SCREEN REALISTIC TACTICAL BATTLEGROUND ARENA CANVAS
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick
            val p = engine.player
            val camX = p.x - size.width / 2f
            val camY = p.y - size.height / 2f

            val floorColor = when (mode) {
                GameModeType.BR_RANKED -> Color(0xFF233827)
                GameModeType.CS_RANKED -> Color(0xFF232934)
                GameModeType.LONE_WOLF -> Color(0xFF28222B)
                GameModeType.TRAINING -> Color(0xFF283A2A)
            }
            drawRect(color = floorColor)

            // Realistic Asphalt Roads, Dirt Tracks & Compound Pads in BR Ranked
            if (mode == GameModeType.BR_RANKED) {
                // Dirt terrain patches
                drawOval(
                    color = Color(0xFF3E3629).copy(alpha = 0.55f),
                    topLeft = Offset(engine.worldWidth * 0.2f - camX, engine.worldHeight * 0.25f - camY),
                    size = Size(520f, 380f)
                )
                drawOval(
                    color = Color(0xFF3E3629).copy(alpha = 0.55f),
                    topLeft = Offset(engine.worldWidth * 0.58f - camX, engine.worldHeight * 0.6f - camY),
                    size = Size(600f, 420f)
                )
                // Asphalt highway cross-roads
                val roadX = engine.worldWidth * 0.48f - camX
                val roadY = engine.worldHeight * 0.48f - camY
                drawRect(Color(0xFF2E343F), Offset(roadX, -camY), Size(124f, engine.worldHeight))
                drawRect(Color(0xFF2E343F), Offset(-camX, roadY), Size(engine.worldWidth, 124f))
                // Dashed highway center line
                var dash = 0f
                while (dash < engine.worldHeight) {
                    drawRect(
                        color = Color(0xFFD9B24C).copy(alpha = 0.65f),
                        topLeft = Offset(roadX + 59f, dash - camY),
                        size = Size(6f, 42f)
                    )
                    dash += 84f
                }
                var dashX = 0f
                while (dashX < engine.worldWidth) {
                    drawRect(
                        color = Color(0xFFD9B24C).copy(alpha = 0.65f),
                        topLeft = Offset(dashX - camX, roadY + 59f),
                        size = Size(42f, 6f)
                    )
                    dashX += 84f
                }
            }

            // Subtle tactical sector grid
            val step = 160f
            val startX = -((camX % step) + step) % step
            val startY = -((camY % step) + step) % step
            var gx = startX
            while (gx < size.width) {
                drawLine(Color.White.copy(alpha = 0.035f), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1.5f)
                gx += step
            }
            var gy = startY
            while (gy < size.height) {
                drawLine(Color.White.copy(alpha = 0.035f), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.5f)
                gy += step
            }

            // World Boundary
            drawRect(
                color = BooyahCrimson.copy(alpha = 0.85f),
                topLeft = Offset(-camX, -camY),
                size = Size(engine.worldWidth, engine.worldHeight),
                style = Stroke(width = 8f)
            )

            // Safe Zone Electric Storm Ring (BR)
            if (mode == GameModeType.BR_RANKED) {
                drawCircle(
                    color = DiamondCyan.copy(alpha = 0.10f),
                    radius = engine.zoneRadius,
                    center = Offset(engine.zoneCenterX - camX, engine.zoneCenterY - camY)
                )
                drawCircle(
                    color = DiamondCyan.copy(alpha = 0.78f),
                    radius = engine.zoneRadius,
                    center = Offset(engine.zoneCenterX - camX, engine.zoneCenterY - camY),
                    style = Stroke(width = 5f)
                )
            }

            // Loot Crates
            engine.lootDrops.forEach { drop ->
                val sx = drop.x - camX
                val sy = drop.y - camY
                val col = when (drop.type) {
                    LootType.MEDKIT -> SquadEmerald
                    LootType.ARMOR, LootType.GLOO_WALL -> DiamondCyan
                    LootType.WEAPON -> FlameOrange
                    LootType.GOLD_CRATE -> GoldCoin
                }
                drawCircle(color = col.copy(alpha = 0.22f), radius = 22f, center = Offset(sx, sy))
                drawRoundRect(
                    color = Color(0xFF1F242D),
                    topLeft = Offset(sx - 11f, sy - 11f),
                    size = Size(22f, 22f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = col,
                    topLeft = Offset(sx - 11f, sy - 11f),
                    size = Size(22f, 22f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 2.5f)
                )
            }

            // Realistic Tactical Compounds, Concrete Buildings & Foliage
            engine.obstacles.forEach { ob ->
                val ox = ob.x - camX
                val oy = ob.y - camY
                if (ob.isTree) {
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.36f),
                        radius = ob.w * 0.54f,
                        center = Offset(ox + ob.w / 2f + 9f, oy + ob.h / 2f + 11f)
                    )
                    drawCircle(color = Color(0xFF173122), radius = ob.w * 0.52f, center = Offset(ox + ob.w / 2f, oy + ob.h / 2f))
                    drawCircle(color = Color(0xFF264D34), radius = ob.w * 0.38f, center = Offset(ox + ob.w * 0.44f, oy + ob.h * 0.40f))
                    drawCircle(color = Color(0xFF3E754F).copy(alpha = 0.6f), radius = ob.w * 0.20f, center = Offset(ox + ob.w * 0.38f, oy + ob.h * 0.34f))
                } else {
                    // Long directional sun cast shadow
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.42f),
                        topLeft = Offset(ox + 10f, oy + 12f),
                        size = Size(ob.w, ob.h),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    // Concrete roof slab
                    drawRoundRect(
                        color = Color(0xFF3C4452),
                        topLeft = Offset(ox, oy),
                        size = Size(ob.w, ob.h),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    // Raised roof parapet & metallic AC / crate detail
                    drawRoundRect(
                        color = Color(0xFF566275),
                        topLeft = Offset(ox + 6f, oy + 6f),
                        size = Size(ob.w - 12f, ob.h - 12f),
                        cornerRadius = CornerRadius(4f, 4f),
                        style = Stroke(width = 3f)
                    )
                    drawLine(
                        color = Color(0xFF2B313C),
                        start = Offset(ox + 12f, oy + 12f),
                        end = Offset(ox + ob.w - 12f, oy + ob.h - 12f),
                        strokeWidth = 2.5f
                    )
                }
            }

            // Gloo Walls
            engine.glooWalls.forEach { g ->
                val gxPos = g.x - camX
                val gyPos = g.y - camY
                rotate(degrees = Math.toDegrees(g.angleRad.toDouble()).toFloat() + 90f, pivot = Offset(gxPos, gyPos)) {
                    drawRoundRect(
                        color = DiamondCyan.copy(alpha = 0.85f),
                        topLeft = Offset(gxPos - 36f, gyPos - 10f),
                        size = Size(72f, 20f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(gxPos - 36f, gyPos - 10f),
                        size = Size(72f, 20f),
                        cornerRadius = CornerRadius(8f, 8f),
                        style = Stroke(width = 2.5f)
                    )
                }
            }

            // Realistic Top-Down Combatant Silhouettes
            engine.combatants.filter { it.alive }.forEach { c ->
                val cx = c.x - camX
                val cy = c.y - camY

                drawCircle(color = Color.Black.copy(alpha = 0.44f), radius = 23f, center = Offset(cx + 4f, cy + 7f))

                if (c.isPlayer) {
                    if (hud.skillActive) {
                        drawCircle(color = GoldCoin.copy(alpha = 0.40f), radius = 38f, center = Offset(cx, cy), style = Stroke(width = 3.5f))
                    }
                    drawCircle(color = GoldCoin.copy(alpha = 0.22f), radius = 29f, center = Offset(cx, cy))
                } else if (c.isFriendly) {
                    drawCircle(color = SquadEmerald.copy(alpha = 0.28f), radius = 26f, center = Offset(cx, cy))
                }

                val deg = Math.toDegrees(c.angle.toDouble()).toFloat()
                rotate(degrees = deg, pivot = Offset(cx, cy)) {
                    drawRoundRect(
                        color = Color(0xFF1A202C),
                        topLeft = Offset(cx - 21f, cy - 12f),
                        size = Size(12f, 24f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = c.bodyColor,
                        topLeft = Offset(cx - 11f, cy - 19f),
                        size = Size(22f, 38f),
                        cornerRadius = CornerRadius(9f, 9f)
                    )
                    drawRoundRect(
                        color = c.skinTone,
                        topLeft = Offset(cx + 2f, cy - 15f),
                        size = Size(14f, 6f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    drawRoundRect(
                        color = c.skinTone,
                        topLeft = Offset(cx + 2f, cy + 9f),
                        size = Size(14f, 6f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    drawRoundRect(
                        color = Color(0xFF10151F),
                        topLeft = Offset(cx + 8f, cy - 3.5f),
                        size = Size(28f, 7f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    drawRoundRect(
                        color = c.weapon.bulletColor,
                        topLeft = Offset(cx + 12f, cy - 1.5f),
                        size = Size(15f, 3f),
                        cornerRadius = CornerRadius(1.5f, 1.5f)
                    )
                }

                drawCircle(color = c.skinTone, radius = 11.5f, center = Offset(cx, cy))
                drawCircle(color = NightNavy, radius = 11.5f, center = Offset(cx, cy), style = Stroke(width = 2.5f))
                drawCircle(color = c.accentColor, radius = 7f, center = Offset(cx, cy))

                if (!c.isPlayer) {
                    val hpRatio = (c.hp / c.maxHp).coerceIn(0f, 1f)
                    drawRect(NightNavy, Offset(cx - 20f, cy - 31f), Size(40f, 6f))
                    drawRect(
                        color = if (c.isFriendly) SquadEmerald else BooyahCrimson,
                        topLeft = Offset(cx - 19f, cy - 30f),
                        size = Size(38f * hpRatio, 4f)
                    )
                }
            }

            // Realistic High-Velocity Bullet Tracer Streaks
            engine.projectiles.forEach { b ->
                val bx = b.x - camX
                val by = b.y - camY
                val spd = hypot(b.vx, b.vy).coerceAtLeast(1f)
                val tx = bx - (b.vx / spd) * 26f
                val ty = by - (b.vy / spd) * 26f
                drawLine(
                    color = b.color,
                    start = Offset(tx, ty),
                    end = Offset(bx, by),
                    strokeWidth = 4.2f
                )
                drawCircle(color = Color.White, radius = 3.2f, center = Offset(bx, by))
            }

            // Floating Damage Numbers
            engine.hitTexts.forEach { ht ->
                val hx = ht.x - camX
                val hy = ht.y - camY
                drawContext.canvas.nativeCanvas.drawText(
                    ht.text,
                    hx,
                    hy,
                    android.graphics.Paint().apply {
                        color = ht.color.toArgb()
                        textSize = 30f
                        isFakeBoldText = true
                        textAlign = android.graphics.Paint.Align.CENTER
                        setShadowLayer(4f, 0f, 2f, android.graphics.Color.BLACK)
                    }
                )
            }
        }

        // TOP HUD OVERLAY (Full-screen clean padding)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NightNavy.copy(alpha = 0.78f),
                border = BorderStroke(1.5.dp, BorderGlow),
                modifier = Modifier.size(86.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                    val sx = size.width / engine.worldWidth
                    val sy = size.height / engine.worldHeight
                    if (mode == GameModeType.BR_RANKED) {
                        drawCircle(
                            color = DiamondCyan.copy(alpha = 0.65f),
                            radius = engine.zoneRadius * sx,
                            center = Offset(engine.zoneCenterX * sx, engine.zoneCenterY * sy),
                            style = Stroke(width = 2f)
                        )
                    }
                    engine.combatants.filter { it.alive }.forEach { c ->
                        drawCircle(
                            color = when {
                                c.isPlayer -> GoldCoin
                                c.isFriendly -> SquadEmerald
                                else -> BooyahCrimson
                            },
                            radius = if (c.isPlayer) 4f else 2.4f,
                            center = Offset(c.x * sx, c.y * sy)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TacticalSlate.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (mode == GameModeType.CS_RANKED) {
                        Text(
                            text = "R${hud.csRound} • YOU ${hud.csYouScore} : ${hud.csEnemyScore} ENEMY",
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldCoin
                        )
                    } else {
                        Text(
                            text = "ALIVE ${hud.aliveCount}",
                            style = MaterialTheme.typography.labelLarge,
                            color = DiamondCyan
                        )
                    }
                    Text(
                        text = "KILLS ${hud.kills}",
                        style = MaterialTheme.typography.labelLarge,
                        color = BooyahCrimson
                    )
                }
            }

            IconButton(
                onClick = {
                    if (mode == GameModeType.TRAINING && !resultReported) {
                        resultReported = true
                        onMatchCompleted(1, 1, hud.kills, hud.damage, 0)
                    } else {
                        showQuitConfirm = true
                    }
                },
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(TacticalSlate.copy(alpha = 0.85f))
                    .testTag("match_exit_button")
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Exit match", tint = TextPrimary)
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (hud.dropTimerSec > 0f) {
                Surface(color = FlameOrange, shape = RoundedCornerShape(12.dp)) {
                    Text(
                        text = "PARACHUTE LANDING ON BERMUDA...",
                        style = MaterialTheme.typography.labelLarge,
                        color = NightNavy,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
            if (hud.zoneWarning) {
                Surface(color = BooyahCrimson, shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = "OUTSIDE SAFE ZONE! MOVE INSIDE RING!",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
            hud.killFeedBanner?.let { banner ->
                Surface(color = GoldCoin, shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.labelLarge,
                        color = NightNavy,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // BOTTOM TOUCH CONTROLS + HP / AMMO + ACTIVE CHARACTER SKILL BUTTON
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            VirtualJoystickPad(
                label = "MOVE",
                accent = DiamondCyan,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(126.dp)
                    .testTag("move_joystick"),
                onVectorChanged = { joyVec = it }
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NightNavy.copy(alpha = 0.86f),
                border = BorderStroke(1.dp, BorderGlow),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width(178.dp)
                    .padding(bottom = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = hud.weaponName,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = GoldCoin,
                            maxLines = 1
                        )
                        Text(
                            text = if (hud.isReloading) "RELOAD..." else "${hud.ammo}/${hud.magSize}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DiamondCyan
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (hud.armor / 100f).coerceIn(0f, 1f) },
                        color = DiamondCyan,
                        trackColor = CardSlate,
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape)
                    )
                    LinearProgressIndicator(
                        progress = { (hud.hp.toFloat() / hud.maxHp.toFloat()).coerceIn(0f, 1f) },
                        color = if (hud.hp > 40) SquadEmerald else BooyahCrimson,
                        trackColor = CardSlate,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                    )
                    Text(
                        text = "HP ${hud.hp}/${hud.maxHp}  •  ARMOR ${hud.armor}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TextPrimary
                    )
                }
            }

            Column(
                modifier = Modifier.align(Alignment.BottomEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    ActionUtilityButton(
                        label = if (hud.skillCooldownSec > 0) "${hud.skillCooldownSec}s" else "SKILL",
                        icon = Icons.Filled.Bolt,
                        tint = if (hud.skillCooldownSec > 0) TextSecondary else MythicGold,
                        testTag = "skill_button",
                        onClick = { engine.activateCharacterSkill() }
                    )
                    ActionUtilityButton(
                        label = "${hud.medkits}",
                        icon = Icons.Filled.LocalHospital,
                        tint = SquadEmerald,
                        testTag = "medkit_button",
                        onClick = { engine.useMedkit() }
                    )
                    ActionUtilityButton(
                        label = "${hud.glooWalls}",
                        icon = Icons.Filled.Shield,
                        tint = DiamondCyan,
                        testTag = "gloo_button",
                        onClick = { engine.deployGlooWall() }
                    )
                    ActionUtilityButton(
                        label = "R",
                        icon = Icons.Filled.Refresh,
                        tint = GoldCoin,
                        testTag = "reload_button",
                        onClick = { engine.triggerReload() }
                    )
                }

                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(if (isFiring) BooyahCrimson else FlameOrange)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isFiring = true
                                    tryAwaitRelease()
                                    isFiring = false
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { isFiring = true },
                                onDragEnd = {
                                    isFiring = false
                                    aimVec = Offset.Zero
                                },
                                onDragCancel = {
                                    isFiring = false
                                    aimVec = Offset.Zero
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val diff = change.position - center
                                    val d = hypot(diff.x, diff.y)
                                    aimVec = if (d > 8f) Offset(diff.x / d, diff.y / d) else Offset.Zero
                                }
                            )
                        }
                        .testTag("fire_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.MyLocation, contentDescription = "Fire", tint = NightNavy, modifier = Modifier.size(30.dp))
                        Text("FIRE", style = MaterialTheme.typography.labelSmall, color = NightNavy, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        if (hud.showCsShop) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NightNavy.copy(alpha = 0.85f))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = TacticalSlate,
                    border = BorderStroke(2.dp, DiamondCyan),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("CS SHOP • ROUND ${hud.csRound}", style = MaterialTheme.typography.titleLarge, color = DiamondCyan)
                            Text("CASH: $${hud.csCash}", style = MaterialTheme.typography.titleLarge, color = GoldCoin)
                        }
                        LazyColumn(
                            modifier = Modifier.height(250.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                Surface(
                                    color = CardSlate,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            engine.csBuyArmorAndGloo()
                                            hud = engine.hudSnapshot()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Armor Vest + 2 Gloo + Medkit", color = SquadEmerald, style = MaterialTheme.typography.titleMedium)
                                        Text("$400", color = GoldCoin, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                            items(GameCatalog.weapons) { w ->
                                Surface(
                                    color = CardSlate,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, w.rarity.color.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            engine.csBuyWeapon(w)
                                            hud = engine.hudSnapshot()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(w.name, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                                            Text("DMG ${w.damage * w.pelletCount} • ${w.category}", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text("$${w.csPrice}", color = GoldCoin, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = {
                                engine.closeCsShop()
                                hud = engine.hudSnapshot()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = FlameOrange, contentColor = NightNavy),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("FIGHT ROUND ${hud.csRound}!", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        }

        if (matchSummary != null) {
            val isBooyah = matchSummary.placement == 1
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NightNavy.copy(alpha = 0.9f))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = TacticalSlate,
                    border = BorderStroke(2.dp, if (isBooyah) MythicGold else BorderGlow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (isBooyah) "BOOYAH!" else "MATCH OVER • #${matchSummary.placement}",
                            style = MaterialTheme.typography.displaySmall,
                            color = if (isBooyah) MythicGold else BooyahCrimson
                        )
                        Text(
                            text = "${mode.title} • ${mode.mapName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = DiamondCyan
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ResultMetric("KILLS", "${matchSummary.kills}", BooyahCrimson)
                            ResultMetric("DAMAGE", "${matchSummary.damage}", FlameOrange)
                            ResultMetric("RANK", if (matchSummary.rankDelta >= 0) "+${matchSummary.rankDelta}" else "${matchSummary.rankDelta}", SquadEmerald)
                        }

                        Surface(
                            color = CardSlate,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(26.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "+${matchSummary.goldEarned} GOLD EARNED!",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = GoldCoin
                                )
                            }
                        }

                        if (matchSummary.diamondsEarned > 0) {
                            Text(
                                text = "+${matchSummary.diamondsEarned} BOOYAH! DIAMONDS",
                                style = MaterialTheme.typography.labelLarge,
                                color = DiamondCyan
                            )
                        }

                        Button(
                            onClick = onExitToLobby,
                            colors = ButtonDefaults.buttonColors(containerColor = FlameOrange, contentColor = NightNavy),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("return_lobby_button")
                        ) {
                            Text("BACK TO LOBBY", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        }
    }

    if (showQuitConfirm) {
        AlertDialog(
            onDismissRequest = { showQuitConfirm = false },
            containerColor = TacticalSlate,
            title = { Text("LEAVE MATCH?", color = BooyahCrimson, style = MaterialTheme.typography.titleLarge) },
            text = { Text("Leaving early forfeits placement bonus, though you keep base match progress.", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showQuitConfirm = false
                        onExitToLobby()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BooyahCrimson, contentColor = TextPrimary)
                ) {
                    Text("EXIT")
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuitConfirm = false }) {
                    Text("RESUME", color = GoldCoin)
                }
            }
        )
    }
}

@Composable
private fun VirtualJoystickPad(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onVectorChanged: (Offset) -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(NightNavy.copy(alpha = 0.45f))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onVectorChanged(Offset.Zero)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onVectorChanged(Offset.Zero)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxR = size.width * 0.36f
                        val raw = change.position - center
                        val dist = hypot(raw.x, raw.y)
                        val clamped = if (dist > maxR) raw * (maxR / dist) else raw
                        knobOffset = clamped
                        onVectorChanged(Offset(clamped.x / maxR, clamped.y / maxR))
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = accent.copy(alpha = 0.55f),
                radius = size.minDimension * 0.46f,
                style = Stroke(width = 3f)
            )
            drawCircle(
                color = accent.copy(alpha = 0.85f),
                radius = size.minDimension * 0.19f,
                center = center + knobOffset
            )
        }
        if (knobOffset == Offset.Zero) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = TextSecondary,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)
            )
        }
    }
}

@Composable
private fun ActionUtilityButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = TacticalSlate.copy(alpha = 0.88f),
        border = BorderStroke(1.5.dp, tint.copy(alpha = 0.8f)),
        modifier = Modifier
            .size(50.dp)
            .testTag(testTag)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextPrimary)
        }
    }
}

@Composable
private fun ResultMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
