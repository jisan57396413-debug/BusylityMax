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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Map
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.engine3d.Battle3DViewport
import com.example.engine3d.BattleController
import com.example.engine3d.ProjectedHitLabel
import com.example.game.BattleEngine
import com.example.game.DropState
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
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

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
    val controller = remember(engine) { BattleController(engine) }

    var hud by remember { mutableStateOf(engine.hudSnapshot()) }
    var hitLabels by remember { mutableStateOf<List<ProjectedHitLabel>>(emptyList()) }
    var isFiringUi by remember { mutableStateOf(false) }
    var showFullMap by remember { mutableStateOf(false) }
    var showQuitConfirm by remember { mutableStateOf(false) }
    var resultReported by remember { mutableStateOf(false) }

    BackHandler {
        when {
            showFullMap -> showFullMap = false
            mode == GameModeType.TRAINING && !resultReported -> {
                resultReported = true
                onMatchCompleted(1, 1, hud.kills, hud.damage, 0)
            }
            !hud.matchFinished -> showQuitConfirm = true
        }
    }

    LaunchedEffect(hud.matchFinished) {
        if (hud.matchFinished && !resultReported) {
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
        // 1. REAL-TIME 3D OPENGL ES TPS VIEWPORT
        Battle3DViewport(
            controller = controller,
            onHudFrame = { nextHud, labels ->
                hud = nextHud
                hitLabels = labels
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. FULL-SCREEN CAMERA LOOK TOUCH LAYER (Drag right/center to rotate 3D camera 360°)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(controller) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val sens = if (hud.isScoped) 0.0032f else 0.0056f
                        controller.camYawRad += dragAmount.x * sens
                        controller.camPitchRad = (controller.camPitchRad + dragAmount.y * sens * 0.7f)
                            .coerceIn(-0.22f, 0.78f)
                    }
                }
        )

        // 3. 3D PROJECTED DAMAGE NUMBERS + FREE FIRE CROSSHAIR RETICLE
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            if (hud.dropState == DropState.LANDED && hud.inVehicleName == null) {
                val gap = if (hud.isScoped) 7f else if (isFiringUi) 18f else 11f
                val len = if (hud.isScoped) 13f else 9f
                val retColor = if (hud.hitMarkerActive) BooyahCrimson else Color.White.copy(alpha = 0.90f)

                drawLine(retColor, Offset(cx - gap - len, cy), Offset(cx - gap, cy), strokeWidth = 2.6f)
                drawLine(retColor, Offset(cx + gap, cy), Offset(cx + gap + len, cy), strokeWidth = 2.6f)
                drawLine(retColor, Offset(cx, cy - gap - len), Offset(cx, cy - gap), strokeWidth = 2.6f)
                drawLine(retColor, Offset(cx, cy + gap), Offset(cx, cy + gap + len), strokeWidth = 2.6f)
                drawCircle(if (hud.hitMarkerActive) GoldCoin else FlameOrange, radius = 2.5f, center = Offset(cx, cy))

                if (hud.isScoped) {
                    drawCircle(
                        color = DiamondCyan.copy(alpha = 0.65f),
                        radius = 74f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.5f)
                    )
                }
            }

            if (hud.hitMarkerActive) {
                val xOff = 9f
                val xEnd = 18f
                drawLine(BooyahCrimson, Offset(cx - xEnd, cy - xEnd), Offset(cx - xOff, cy - xOff), strokeWidth = 3f)
                drawLine(BooyahCrimson, Offset(cx + xEnd, cy - xEnd), Offset(cx + xOff, cy - xOff), strokeWidth = 3f)
                drawLine(BooyahCrimson, Offset(cx - xEnd, cy + xEnd), Offset(cx - xOff, cy + xOff), strokeWidth = 3f)
                drawLine(BooyahCrimson, Offset(cx + xEnd, cy + xEnd), Offset(cx + xOff, cy + xOff), strokeWidth = 3f)
            }

            hitLabels.forEach { ht ->
                drawContext.canvas.nativeCanvas.drawText(
                    ht.text,
                    ht.xPx,
                    ht.yPx,
                    android.graphics.Paint().apply {
                        color = ht.color.toArgb()
                        textSize = 34f
                        isFakeBoldText = true
                        textAlign = android.graphics.Paint.Align.CENTER
                        setShadowLayer(5f, 0f, 2f, android.graphics.Color.BLACK)
                    }
                )
            }
        }

        // 4. TOP HUD: TAPPABLE FREE FIRE BERMUDA MINI-MAP + ALIVE/KILLS + EXIT
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Tappable Bermuda Mini-Map
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NightNavy.copy(alpha = 0.80f),
                    border = BorderStroke(1.5.dp, BorderGlow),
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showFullMap = true }
                        .testTag("minimap_button")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                            val sx = size.width / engine.worldWidth
                            val sy = size.height / engine.worldHeight

                            // Island terrain & road network
                            drawRect(Color(0xFF284733), size = size)
                            if (mode == GameModeType.BR_RANKED) {
                                drawRect(
                                    Color(0xFF475161),
                                    Offset(engine.worldWidth * 0.46f * sx, 0f),
                                    Size(size.width * 0.06f, size.height)
                                )
                                drawRect(
                                    Color(0xFF475161),
                                    Offset(0f, engine.worldHeight * 0.46f * sy),
                                    Size(size.width, size.height * 0.06f)
                                )
                                drawRect(
                                    color = Color(0xFF475161),
                                    topLeft = Offset(size.width * 0.19f, size.height * 0.18f),
                                    size = Size(size.width * 0.62f, size.height * 0.62f),
                                    style = Stroke(width = 2.5f)
                                )
                            }

                            // Buildings
                            engine.obstacles.forEach { ob ->
                                if (!ob.isTree) {
                                    drawRect(
                                        color = Color(0xFF9CA7B8),
                                        topLeft = Offset(ob.x * sx, ob.y * sy),
                                        size = Size((ob.w * sx).coerceAtLeast(3f), (ob.h * sy).coerceAtLeast(3f))
                                    )
                                }
                            }

                            // Vehicles
                            engine.vehicles.filter { !it.destroyed }.forEach { v ->
                                drawRect(
                                    color = DiamondCyan,
                                    topLeft = Offset(v.x * sx - 2.2f, v.y * sy - 2.2f),
                                    size = Size(4.4f, 4.4f)
                                )
                            }

                            // Current & Next Safe Zone
                            if (mode == GameModeType.BR_RANKED) {
                                drawCircle(
                                    color = DiamondCyan.copy(alpha = 0.8f),
                                    radius = engine.zoneRadius * sx,
                                    center = Offset(engine.zoneCenterX * sx, engine.zoneCenterY * sy),
                                    style = Stroke(width = 2f)
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.7f),
                                    radius = engine.nextZoneRadius * sx,
                                    center = Offset(engine.nextZoneCenterX * sx, engine.nextZoneCenterY * sy),
                                    style = Stroke(
                                        width = 1.5f,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))
                                    )
                                )
                            }

                            // Waypoint pin
                            val wx = engine.mapWaypointX
                            val wy = engine.mapWaypointY
                            if (wx != null && wy != null) {
                                drawCircle(GoldCoin, radius = 4f, center = Offset(wx * sx, wy * sy))
                            }

                            // Plane flight path & Drop Plane icon
                            if (mode == GameModeType.BR_RANKED && engine.planeProgress < 1f) {
                                drawLine(
                                    color = Color.White.copy(alpha = 0.6f),
                                    start = Offset(engine.planeStartX * sx, engine.planeStartY * sy),
                                    end = Offset(engine.planeEndX * sx, engine.planeEndY * sy),
                                    strokeWidth = 1.5f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                                )
                                drawCircle(
                                    color = GoldCoin,
                                    radius = 4.2f,
                                    center = Offset(engine.planeX * sx, engine.planeY * sy)
                                )
                            }

                            // Highlight nearby weapon crates when unarmed
                            if (hud.dropState == DropState.LANDED && !hud.hasWeapon) {
                                engine.lootDrops.forEach { drop ->
                                    if (drop.type == LootType.WEAPON) {
                                        drawCircle(FlameOrange, radius = 2.3f, center = Offset(drop.x * sx, drop.y * sy))
                                    }
                                }
                            }

                            // Combatants & Player FOV cone
                            val p = engine.player
                            if (p.dropState != DropState.IN_PLANE) {
                                val px = p.x * sx
                                val py = p.y * sy
                                val coneLen = 16f
                                val conePath = Path().apply {
                                    moveTo(px, py)
                                    lineTo(px + cos(controller.camYawRad - 0.42f) * coneLen, py + sin(controller.camYawRad - 0.42f) * coneLen)
                                    lineTo(px + cos(controller.camYawRad + 0.42f) * coneLen, py + sin(controller.camYawRad + 0.42f) * coneLen)
                                    close()
                                }
                                drawPath(conePath, GoldCoin.copy(alpha = 0.30f))
                            }

                            engine.combatants.filter { it.alive && it.dropState != DropState.IN_PLANE }.forEach { c ->
                                drawCircle(
                                    color = when {
                                        c.isPlayer -> GoldCoin
                                        c.isFriendly -> SquadEmerald
                                        else -> BooyahCrimson
                                    },
                                    radius = if (c.isPlayer) 3.8f else 2.2f,
                                    center = Offset(c.x * sx, c.y * sy)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Filled.Map,
                            contentDescription = "Open Bermuda Map",
                            tint = GoldCoin,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(3.dp)
                                .size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = NightNavy.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = "${hud.currentPoiName} • TAP MAP",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = GoldCoin,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Center Alive / Kills / CS Score Pill
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = TacticalSlate.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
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

            // Exit Button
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
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(TacticalSlate.copy(alpha = 0.85f))
                    .testTag("match_exit_button")
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Exit match", tint = TextPrimary)
            }
        }

        // Banners (Parachute, Safe Zone Warning, Kill Feed)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 46.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            when (hud.dropState) {
                DropState.IN_PLANE -> {
                    Surface(color = FlameOrange, shape = RoundedCornerShape(10.dp)) {
                        Text(
                            text = "DROP PLANE OVER ${hud.currentPoiName} • TAP EJECT TO JUMP!",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                            color = NightNavy,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
                DropState.PARACHUTING -> {
                    Surface(color = DiamondCyan, shape = RoundedCornerShape(10.dp)) {
                        Text(
                            text = "PARACHUTE DEPLOYED • STEER WITH JOYSTICK!",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                            color = NightNavy,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
                DropState.LANDED -> {
                    if (!hud.hasWeapon) {
                        Surface(color = FlameOrange, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                text = "UNARMED! RUN OVER AN ORANGE CRATE FOR A GUN!",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                color = NightNavy,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            if (hud.zoneWarning) {
                Surface(color = BooyahCrimson, shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = "OUTSIDE SAFE ZONE! MOVE INSIDE RING!",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            hud.killFeedBanner?.let { banner ->
                Surface(color = GoldCoin, shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                        color = NightNavy,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 5. BOTTOM 3D FREE FIRE CONTROLS & HUD
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            if (hud.dropState != DropState.IN_PLANE) {
                // Left: Virtual Movement / Parachute / Vehicle Steering Joystick
                VirtualJoystickPad(
                    label = when {
                        hud.inVehicleName != null -> "DRIVE"
                        hud.dropState == DropState.PARACHUTING -> "GLIDE"
                        else -> "MOVE"
                    },
                    accent = when {
                        hud.inVehicleName != null -> SquadEmerald
                        hud.dropState == DropState.PARACHUTING -> GoldCoin
                        else -> DiamondCyan
                    },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .size(116.dp)
                        .testTag("move_joystick"),
                    onVectorChanged = { vec ->
                        controller.joyX = vec.x
                        controller.joyY = vec.y
                    }
                )
            } else {
                // Plane Map Shortcut on Bottom-Left
                Button(
                    onClick = { showFullMap = true },
                    colors = ButtonDefaults.buttonColors(containerColor = TacticalSlate.copy(alpha = 0.9f), contentColor = GoldCoin),
                    border = BorderStroke(1.dp, GoldCoin),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PIN DROP ON MAP", style = MaterialTheme.typography.labelLarge)
                }
            }

            // Center: HP / Armor / Weapon Ammo OR Vehicle Telemetry Bar
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NightNavy.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, if (hud.inVehicleName != null) SquadEmerald else BorderGlow),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width(220.dp)
                    .padding(bottom = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val activeVehicleName = hud.inVehicleName
                    if (activeVehicleName != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = activeVehicleName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = SquadEmerald,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = "${hud.inVehicleSpeedKmh} KM/H",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldCoin,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (hud.inVehicleHp.toFloat() / hud.inVehicleMaxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                            color = FlameOrange,
                            trackColor = CardSlate,
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                        )
                        LinearProgressIndicator(
                            progress = { (hud.hp.toFloat() / hud.maxHp.toFloat()).coerceIn(0f, 1f) },
                            color = SquadEmerald,
                            trackColor = CardSlate,
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                        )
                        Text(
                            text = "CAR ${hud.inVehicleHp}/${hud.inVehicleMaxHp} • HP ${hud.hp}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextPrimary
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = hud.weaponName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (hud.hasWeapon) GoldCoin else FlameOrange,
                                maxLines = 1
                            )
                            Text(
                                text = when {
                                    !hud.hasWeapon -> "LOOT"
                                    hud.isReloading -> "RELOAD..."
                                    else -> "${hud.ammo}/${hud.magSize}"
                                },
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
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape)
                        )
                        Text(
                            text = "HP ${hud.hp}/${hud.maxHp} • ARMOR ${hud.armor}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextPrimary
                        )
                    }
                }
            }

            // Right: Plane EJECT OR Driving Controls OR On-Foot Combat Controls
            if (hud.dropState == DropState.IN_PLANE) {
                Button(
                    onClick = { controller.enqueue { engine.ejectFromPlane() } },
                    colors = ButtonDefaults.buttonColors(containerColor = FlameOrange, contentColor = NightNavy),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(94.dp)
                        .testTag("eject_plane_button")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = "Eject from plane", modifier = Modifier.size(28.dp))
                        Text("EJECT", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                    }
                }
            } else if (hud.dropState == DropState.LANDED && hud.inVehicleName != null) {
                Row(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { controller.enqueue { engine.toggleVehicleDrive() } },
                        colors = ButtonDefaults.buttonColors(containerColor = TacticalSlate.copy(alpha = 0.92f), contentColor = TextPrimary),
                        border = BorderStroke(1.5.dp, BooyahCrimson),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("vehicle_exit_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Exit Vehicle", tint = BooyahCrimson, modifier = Modifier.size(22.dp))
                            Text("EXIT", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextPrimary)
                        }
                    }

                    Button(
                        onClick = { controller.enqueue { engine.boostVehicle() } },
                        colors = ButtonDefaults.buttonColors(containerColor = FlameOrange, contentColor = NightNavy),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(84.dp)
                            .testTag("vehicle_boost_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Bolt, contentDescription = "Nitro Boost", modifier = Modifier.size(28.dp))
                            Text("TURBO", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            } else if (hud.dropState == DropState.LANDED) {
                Row(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (hud.nearbyVehicleName != null) {
                            Button(
                                onClick = { controller.enqueue { engine.toggleVehicleDrive() } },
                                colors = ButtonDefaults.buttonColors(containerColor = SquadEmerald, contentColor = NightNavy),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(42.dp)
                                    .testTag("vehicle_drive_button")
                            ) {
                                Icon(Icons.Filled.DirectionsCar, contentDescription = "Drive Vehicle", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("DRIVE ${hud.nearbyVehicleName}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            ActionUtilityButton(
                                label = if (hud.skillCooldownSec > 0) "${hud.skillCooldownSec}s" else "SKILL",
                                icon = Icons.Filled.Bolt,
                                tint = if (hud.skillCooldownSec > 0) TextSecondary else MythicGold,
                                testTag = "skill_button",
                                onClick = { controller.enqueue { engine.activateCharacterSkill() } }
                            )
                            ActionUtilityButton(
                                label = "${hud.medkits}",
                                icon = Icons.Filled.LocalHospital,
                                tint = SquadEmerald,
                                testTag = "medkit_button",
                                onClick = { controller.enqueue { engine.useMedkit() } }
                            )
                            ActionUtilityButton(
                                label = "${hud.glooWalls}",
                                icon = Icons.Filled.Shield,
                                tint = DiamondCyan,
                                testTag = "gloo_button",
                                onClick = { controller.enqueue { engine.deployGlooWall() } }
                            )
                            ActionUtilityButton(
                                label = "R",
                                icon = Icons.Filled.Refresh,
                                tint = GoldCoin,
                                testTag = "reload_button",
                                onClick = { controller.enqueue { engine.triggerReload() } }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            ActionUtilityButton(
                                label = if (hud.isScoped) "2X" else "AIM",
                                icon = Icons.Filled.CenterFocusStrong,
                                tint = if (hud.isScoped) FlameOrange else TextPrimary,
                                testTag = "scope_button",
                                onClick = { controller.enqueue { engine.toggleScope() } }
                            )
                            ActionUtilityButton(
                                label = if (hud.isCrouched) "UP" else "DUCK",
                                icon = Icons.Filled.KeyboardArrowDown,
                                tint = if (hud.isCrouched) GoldCoin else TextPrimary,
                                testTag = "crouch_button",
                                onClick = { controller.enqueue { engine.toggleCrouch() } }
                            )
                            ActionUtilityButton(
                                label = "JUMP",
                                icon = Icons.Filled.ArrowUpward,
                                tint = SquadEmerald,
                                testTag = "jump_button",
                                onClick = { controller.enqueue { engine.triggerJump() } }
                            )
                        }
                    }

                    // Big Free Fire-Style Fire Button (disabled appearance until gun looted)
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    !hud.hasWeapon -> CardSlate
                                    isFiringUi -> BooyahCrimson
                                    else -> FlameOrange
                                }
                            )
                            .pointerInput(controller, hud.hasWeapon) {
                                if (!hud.hasWeapon) return@pointerInput
                                detectTapGestures(
                                    onPress = {
                                        isFiringUi = true
                                        controller.isFiring = true
                                        tryAwaitRelease()
                                        isFiringUi = false
                                        controller.isFiring = false
                                    }
                                )
                            }
                            .pointerInput(controller, hud.hasWeapon) {
                                if (!hud.hasWeapon) return@pointerInput
                                detectDragGestures(
                                    onDragStart = {
                                        isFiringUi = true
                                        controller.isFiring = true
                                    },
                                    onDragEnd = {
                                        isFiringUi = false
                                        controller.isFiring = false
                                    },
                                    onDragCancel = {
                                        isFiringUi = false
                                        controller.isFiring = false
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val sens = if (hud.isScoped) 0.0036f else 0.0056f
                                        controller.camYawRad += dragAmount.x * sens
                                        controller.camPitchRad = (controller.camPitchRad + dragAmount.y * sens * 0.7f)
                                            .coerceIn(-0.22f, 0.78f)
                                    }
                                )
                            }
                            .testTag("fire_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Filled.MyLocation,
                                contentDescription = if (hud.hasWeapon) "Fire" else "Find weapon first",
                                tint = if (hud.hasWeapon) NightNavy else TextSecondary,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = if (hud.hasWeapon) "FIRE" else "NO GUN",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hud.hasWeapon) NightNavy else TextSecondary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        // 6. FULL-SCREEN FREE FIRE BERMUDA TACTICAL MAP OVERLAY
        if (showFullMap) {
            BermudaFullMapOverlay(
                engine = engine,
                camYawRad = controller.camYawRad,
                onSetWaypoint = { wx, wy -> controller.enqueue { engine.setWaypoint(wx, wy) } },
                onClearWaypoint = { controller.enqueue { engine.clearWaypoint() } },
                onClose = { showFullMap = false }
            )
        }

        // 7. CS SHOP OVERLAY (Landscape-friendly)
        if (hud.showCsShop) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NightNavy.copy(alpha = 0.88f))
                    .padding(horizontal = 36.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = TacticalSlate,
                    border = BorderStroke(2.dp, DiamondCyan),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item {
                                Surface(
                                    color = CardSlate,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            controller.enqueue { engine.csBuyArmorAndGloo() }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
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
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, w.rarity.color.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            controller.enqueue { engine.csBuyWeapon(w) }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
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
                            onClick = { controller.enqueue { engine.closeCsShop() } },
                            colors = ButtonDefaults.buttonColors(containerColor = FlameOrange, contentColor = NightNavy),
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            Text("FIGHT ROUND ${hud.csRound}!", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }

        // 8. MATCH RESULT OVERLAY (Landscape-friendly)
        if (matchSummary != null) {
            val isBooyah = matchSummary.placement == 1
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NightNavy.copy(alpha = 0.90f))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = TacticalSlate,
                    border = BorderStroke(2.dp, if (isBooyah) MythicGold else BorderGlow),
                    modifier = Modifier.width(460.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isBooyah) "BOOYAH!" else "MATCH OVER • #${matchSummary.placement}",
                            style = MaterialTheme.typography.headlineLarge,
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
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "+${matchSummary.goldEarned} GOLD EARNED!",
                                    style = MaterialTheme.typography.titleMedium,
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
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("return_lobby_button")
                        ) {
                            Text("BACK TO LOBBY", style = MaterialTheme.typography.titleMedium)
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
private fun BermudaFullMapOverlay(
    engine: BattleEngine,
    camYawRad: Float,
    onSetWaypoint: (Float, Float) -> Unit,
    onClearWaypoint: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NightNavy.copy(alpha = 0.92f))
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Square Tactical Bermuda Map Canvas
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF154566),
                border = BorderStroke(2.dp, GoldCoin.copy(alpha = 0.8f)),
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(engine) {
                            detectTapGestures { offset ->
                                val pad = size.width * 0.06f
                                val mapW = size.width - pad * 2f
                                val mapH = size.height - pad * 2f
                                val wx = ((offset.x - pad) / mapW) * engine.worldWidth
                                val wy = ((offset.y - pad) / mapH) * engine.worldHeight
                                onSetWaypoint(wx, wy)
                            }
                        }
                ) {
                    val pad = size.width * 0.06f
                    val mapW = size.width - pad * 2f
                    val mapH = size.height - pad * 2f
                    val sx = mapW / engine.worldWidth
                    val sy = mapH / engine.worldHeight

                    // Ocean grid
                    var gx = 0f
                    while (gx < size.width) {
                        drawLine(Color.White.copy(alpha = 0.06f), Offset(gx, 0f), Offset(gx, size.height), 1f)
                        drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, gx), Offset(size.width, gx), 1f)
                        gx += size.width / 8f
                    }

                    // Sandy island shoreline & Bermuda terrain
                    drawRoundRect(
                        color = Color(0xFFCBB483),
                        topLeft = Offset(pad - 6f, pad - 6f),
                        size = Size(mapW + 12f, mapH + 12f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    drawRoundRect(
                        color = Color(0xFF396141),
                        topLeft = Offset(pad, pad),
                        size = Size(mapW, mapH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )

                    // Highways & Perimeter Loop Road
                    if (engine.mode == GameModeType.BR_RANKED) {
                        drawRect(
                            color = Color(0xFF424B59),
                            topLeft = Offset(pad + engine.worldWidth * 0.46f * sx, pad),
                            size = Size(mapW * 0.055f, mapH)
                        )
                        drawRect(
                            color = Color(0xFF424B59),
                            topLeft = Offset(pad, pad + engine.worldHeight * 0.46f * sy),
                            size = Size(mapW, mapH * 0.055f)
                        )
                        drawRect(
                            color = Color(0xFF4B5565),
                            topLeft = Offset(pad + mapW * 0.19f, pad + mapH * 0.18f),
                            size = Size(mapW * 0.62f, mapH * 0.62f),
                            style = Stroke(width = 7f)
                        )
                    }

                    // Compounds / Buildings
                    engine.obstacles.forEach { ob ->
                        if (!ob.isTree) {
                            drawRect(
                                color = Color(0xFFA7B2C2),
                                topLeft = Offset(pad + ob.x * sx, pad + ob.y * sy),
                                size = Size((ob.w * sx).coerceAtLeast(5f), (ob.h * sy).coerceAtLeast(5f))
                            )
                        } else {
                            drawCircle(
                                color = Color(0xFF23442B),
                                radius = 3f,
                                center = Offset(pad + (ob.x + ob.w / 2f) * sx, pad + (ob.y + ob.h / 2f) * sy)
                            )
                        }
                    }

                    // Drivable Vehicles on Full Map
                    engine.vehicles.filter { !it.destroyed }.forEach { v ->
                        drawRect(
                            color = DiamondCyan,
                            topLeft = Offset(pad + v.x * sx - 5f, pad + v.y * sy - 5f),
                            size = Size(10f, 10f)
                        )
                    }

                    // Current Safe Zone + Next Safe Zone
                    if (engine.mode == GameModeType.BR_RANKED) {
                        drawCircle(
                            color = DiamondCyan,
                            radius = engine.zoneRadius * sx,
                            center = Offset(pad + engine.zoneCenterX * sx, pad + engine.zoneCenterY * sy),
                            style = Stroke(width = 3.5f)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = engine.nextZoneRadius * sx,
                            center = Offset(pad + engine.nextZoneCenterX * sx, pad + engine.nextZoneCenterY * sy),
                            style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                        )
                    }

                    // Named Free Fire POI Labels (PEAK, CLOCK TOWER, BIMA SAKTI, etc.)
                    val labelPaint = android.graphics.Paint().apply {
                        color = android.graphics.Color.WHITE
                        textSize = 21f
                        isFakeBoldText = true
                        textAlign = android.graphics.Paint.Align.CENTER
                        setShadowLayer(4f, 0f, 1.5f, android.graphics.Color.BLACK)
                    }
                    engine.mapPois.forEach { poi ->
                        val px = pad + poi.x * sx
                        val py = pad + poi.y * sy
                        drawCircle(GoldCoin.copy(alpha = 0.6f), radius = 4f, center = Offset(px, py))
                        drawContext.canvas.nativeCanvas.drawText(poi.name, px, py - 8f, labelPaint)
                    }

                    // Waypoint Marker
                    val wx = engine.mapWaypointX
                    val wy = engine.mapWaypointY
                    if (wx != null && wy != null) {
                        val px = pad + wx * sx
                        val py = pad + wy * sy
                        drawCircle(GoldCoin, radius = 9f, center = Offset(px, py))
                        drawCircle(NightNavy, radius = 4f, center = Offset(px, py))
                    }

                    // Plane Flight Path & Live Plane Marker on Full Map
                    if (engine.mode == GameModeType.BR_RANKED && engine.planeProgress < 1f) {
                        drawLine(
                            color = GoldCoin.copy(alpha = 0.85f),
                            start = Offset(pad + engine.planeStartX * sx, pad + engine.planeStartY * sy),
                            end = Offset(pad + engine.planeEndX * sx, pad + engine.planeEndY * sy),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                        )
                        val plX = pad + engine.planeX * sx
                        val plY = pad + engine.planeY * sy
                        drawCircle(FlameOrange, radius = 10f, center = Offset(plX, plY))
                        drawCircle(Color.White, radius = 4.5f, center = Offset(plX, plY))
                    }

                    // Weapon Crate markers on Full Map
                    engine.lootDrops.forEach { drop ->
                        if (drop.type == LootType.WEAPON) {
                            drawCircle(
                                color = FlameOrange.copy(alpha = 0.7f),
                                radius = 3.5f,
                                center = Offset(pad + drop.x * sx, pad + drop.y * sy)
                            )
                        }
                    }

                    // Player & Friendly Teammates
                    engine.combatants.filter { it.alive && it.isFriendly && it.dropState != DropState.IN_PLANE }.forEach { c ->
                        val px = pad + c.x * sx
                        val py = pad + c.y * sy
                        if (c.isPlayer) {
                            val dirX = cos(camYawRad)
                            val dirY = sin(camYawRad)
                            val tip = Offset(px + dirX * 14f, py + dirY * 14f)
                            val left = Offset(px - dirX * 7f - dirY * 7f, py - dirY * 7f + dirX * 7f)
                            val right = Offset(px - dirX * 7f + dirY * 7f, py - dirY * 7f - dirX * 7f)
                            val arrow = Path().apply {
                                moveTo(tip.x, tip.y)
                                lineTo(left.x, left.y)
                                lineTo(right.x, right.y)
                                close()
                            }
                            drawPath(arrow, GoldCoin)
                        } else {
                            drawCircle(SquadEmerald, radius = 5f, center = Offset(px, py))
                        }
                    }
                }
            }

            // Right Map Legend & Controls
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("BERMUDA TACTICAL MAP", style = MaterialTheme.typography.headlineMedium, color = GoldCoin)
                Text(
                    text = "Tap anywhere on the Bermuda map to place a 3D Waypoint Pin (visible as a golden sky beam in 3D!).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardSlate,
                    border = BorderStroke(1.dp, BorderGlow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("• Cyan Ring = Active Safe Zone", style = MaterialTheme.typography.labelSmall, color = DiamondCyan)
                        Text("• Cyan Squares = Drivable Vehicles", style = MaterialTheme.typography.labelSmall, color = DiamondCyan)
                        Text("• Dashed White Ring = Next Safe Zone", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        Text("• Gold Arrow = Your 3D Position & Facing", style = MaterialTheme.typography.labelSmall, color = GoldCoin)
                        Text("• Gold Pin = Custom 3D Waypoint Beam", style = MaterialTheme.typography.labelSmall, color = FlameOrange)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onClearWaypoint,
                        colors = ButtonDefaults.buttonColors(containerColor = CardSlate, contentColor = TextPrimary),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Text("CLEAR PIN", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = onClose,
                        colors = ButtonDefaults.buttonColors(containerColor = FlameOrange, contentColor = NightNavy),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Text("RESUME 3D", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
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
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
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
        color = TacticalSlate.copy(alpha = 0.86f),
        border = BorderStroke(1.5.dp, tint.copy(alpha = 0.8f)),
        modifier = Modifier
            .size(46.dp)
            .testTag(testTag)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextPrimary)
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
