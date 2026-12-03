package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FirmwareStatus
import com.example.data.local.GameEntity
import com.example.data.local.GpuDriverEntity
import com.example.data.local.ProdKeysStatus
import com.example.data.local.RomInspectionResult
import com.example.data.local.TouchLayoutEntity
import com.example.data.model.ControlButtonId
import com.example.data.model.EmulatorVideoConfig
import com.example.data.model.ResolutionScaleOption
import com.example.data.model.TouchControlsSerializer
import com.example.hardware.ConnectedGamepadInfo
import com.example.hardware.ControllerLiveState
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletShader
import com.example.ui.touch.ResponsiveTouchOverlay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun EmulatorSessionScreen(
    game: GameEntity,
    activeDriver: GpuDriverEntity?,
    touchLayout: TouchLayoutEntity?,
    videoConfig: EmulatorVideoConfig,
    prodKeysStatus: ProdKeysStatus,
    firmwareStatus: FirmwareStatus,
    romInspection: RomInspectionResult?,
    connectedGamepads: List<ConnectedGamepadInfo>,
    autoHideTouchWithGamepad: Boolean,
    liveState: ControllerLiveState,
    onVirtualStickMove: (Boolean, Float, Float) -> Unit,
    onVirtualButtonChange: (ControlButtonId, Boolean) -> Unit,
    onChangeScale: (ResolutionScaleOption) -> Unit,
    onToggleDocked: (Boolean) -> Unit,
    onExitSession: () -> Unit
) {
    BackHandler(onBack = onExitSession)

    var showQuickMenu by remember { mutableStateOf(false) }
    var forceShowTouch by remember { mutableStateOf(true) }
    val showTouchOverlay = forceShowTouch && !(autoHideTouchWithGamepad && connectedGamepads.isNotEmpty())

    val controls = remember(touchLayout?.controlsJson) {
        touchLayout?.let { TouchControlsSerializer.fromJson(it.controlsJson) }
            ?: TouchControlsSerializer.defaultHandheldLayout()
    }

    // Real 60 FPS frame ticker & reactive homebrew viewport state
    var framePhase by remember { mutableFloatStateOf(0f) }
    var fpsEstimate by remember { mutableIntStateOf(60) }
    var posX by remember { mutableFloatStateOf(0f) }
    var posY by remember { mutableFloatStateOf(0f) }
    var orbitAngle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(videoConfig.frameLimitPercent, videoConfig.resolutionScale) {
        var lastTime = 0L
        var frames = 0
        var accum = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastTime != 0L) {
                    val dt = (now - lastTime) / 1_000_000_000f
                    framePhase += dt * (videoConfig.frameLimitPercent / 100f)
                    posX = (posX + liveState.leftStickX * dt * 0.85f).coerceIn(-0.45f, 0.45f)
                    posY = (posY + liveState.leftStickY * dt * 0.85f).coerceIn(-0.45f, 0.45f)
                    orbitAngle += (0.7f + liveState.rightStickX * 2.5f) * dt
                    frames++
                    accum += (now - lastTime)
                    if (accum >= 500_000_000L) {
                        fpsEstimate = ((frames * 1_000_000_000L) / accum).toInt().coerceIn(15, 120)
                        frames = 0
                        accum = 0L
                    }
                }
                lastTime = now
            }
        }
    }

    val isActionBoost = ControlButtonId.BTN_A in liveState.pressedButtons ||
        ControlButtonId.BTN_ZR in liveState.pressedButtons
    val isColorShift = ControlButtonId.BTN_X in liveState.pressedButtons ||
        ControlButtonId.BTN_B in liveState.pressedButtons

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Real-time Interactive Shader/Homebrew Viewport
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bgTop = if (isColorShift) Color(0xFF1A0D2E) else Color(0xFF070C16)
            val bgBottom = if (isActionBoost) Color(0xFF092338) else Color(0xFF0B111C)
            drawRect(
                brush = Brush.verticalGradient(listOf(bgTop, bgBottom))
            )

            // Perspective Horizon Grid reacting to Left Stick & Resolution Density
            val gridLines = when (videoConfig.resolutionScale) {
                ResolutionScaleOption.SCALE_0_5 -> 8
                ResolutionScaleOption.SCALE_0_75 -> 12
                ResolutionScaleOption.SCALE_1_0 -> 16
                ResolutionScaleOption.SCALE_1_5 -> 22
                ResolutionScaleOption.SCALE_2_0 -> 28
            }
            val horizonY = size.height * (0.48f - liveState.rightStickY * 0.14f)
            val vanishX = size.width * (0.5f + posX * 0.35f)

            for (i in -gridLines..gridLines) {
                val bottomX = vanishX + i * (size.width / gridLines) * 1.6f
                drawLine(
                    color = NeonCyan.copy(alpha = 0.22f),
                    start = Offset(vanishX, horizonY),
                    end = Offset(bottomX, size.height),
                    strokeWidth = 1.5f
                )
            }
            for (r in 1..8) {
                val t = (r / 8f)
                val y = horizonY + (size.height - horizonY) * (t * t)
                drawLine(
                    color = VioletShader.copy(alpha = 0.24f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.4f
                )
            }

            // 3D Wireframe Prism / Switch Crystal controlled by Analog Sticks + Action Buttons
            val cx = size.width * (0.5f + posX * 0.65f)
            val cy = size.height * (0.46f + posY * 0.55f)
            val radius = size.minDimension * (if (isActionBoost) 0.22f else 0.16f)

            val pts = (0 until 6).map { idx ->
                val ang = orbitAngle + idx * (Math.PI.toFloat() * 2f / 6f)
                Offset(
                    x = cx + cos(ang) * radius,
                    y = cy + sin(ang) * radius * 0.55f
                )
            }
            val topPeak = Offset(cx, cy - radius * 0.95f)
            val botPeak = Offset(cx, cy + radius * 0.95f)
            val edgeColor = if (isColorShift) NeonCrimson else NeonCyan

            val ringPath = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                close()
            }
            drawPath(ringPath, color = edgeColor.copy(alpha = 0.2f))
            drawPath(ringPath, color = edgeColor, style = Stroke(width = 3.2f))

            pts.forEach { pt ->
                drawLine(edgeColor.copy(alpha = 0.85f), topPeak, pt, strokeWidth = 2.4f)
                drawLine(NeonCrimson.copy(alpha = 0.65f), botPeak, pt, strokeWidth = 2.0f)
            }
        }

        // Top Telemetry HUD Bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (videoConfig.showFpsHud) {
                Surface(
                    color = ObsidianBg.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$fpsEstimate FPS",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldLive,
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = "${videoConfig.resolutionScale.resolutionText(videoConfig.dockedMode)} • ${videoConfig.scalingFilter.label}",
                            fontFamily = JetBrainsMonoFontFamily,
                            color = NeonCyan,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = activeDriver?.version ?: "Vulkan",
                            fontFamily = JetBrainsMonoFontFamily,
                            color = TextSecondary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            } else {
                Spacer(Modifier.width(1.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (connectedGamepads.isNotEmpty()) {
                    Surface(
                        color = EmeraldLive.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = EmeraldLive, modifier = Modifier.height(14.dp))
                            Text(connectedGamepads.first().name.take(14), style = MaterialTheme.typography.labelSmall, color = EmeraldLive)
                        }
                    }
                }
                IconButton(
                    onClick = { forceShowTouch = !forceShowTouch },
                    modifier = Modifier.testTag("session_toggle_touch")
                ) {
                    Icon(
                        imageVector = if (forceShowTouch) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = "Tampilkan/Sembunyikan Kontrol Sentuh",
                        tint = NeonCyan
                    )
                }
                IconButton(
                    onClick = { showQuickMenu = !showQuickMenu },
                    modifier = Modifier.testTag("session_quick_settings")
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = "Pengaturan Cepat", tint = Color.White)
                }
            }
        }

        // Honest Runtime Core Status Notice (non-blocking)
        Surface(
            color = ObsidianBg.copy(alpha = 0.78f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = "${game.title} • ${romInspection?.detailMessage ?: game.format} • Mode Uji Input/Resolusi (Core natif C++ libyuzu belum tertanam)",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        // Responsive Multi-Touch Switch Overlay
        if (showTouchOverlay) {
            ResponsiveTouchOverlay(
                controls = controls,
                globalOpacity = touchLayout?.globalOpacity ?: 0.85f,
                globalScale = touchLayout?.globalScale ?: 1.0f,
                hapticEnabled = touchLayout?.hapticEnabled ?: true,
                liveState = liveState,
                onStickMove = { isLeft, x, y -> onVirtualStickMove(isLeft, x, y) },
                onButtonStateChange = onVirtualButtonChange,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Slide-Out Quick Settings Drawer
        AnimatedVisibility(
            visible = showQuickMenu,
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                color = SlateSurface.copy(alpha = 0.96f),
                shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier
                    .width(290.dp)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(game.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { showQuickMenu = false }) {
                            Icon(Icons.Filled.Close, contentDescription = "Tutup")
                        }
                    }

                    Text("Driver: ${activeDriver?.name ?: "System Vulkan"}", style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                    Text(
                        text = "Keys: ${if (prodKeysStatus.isInstalled) "${prodKeysStatus.totalKeysCount} kunci" else "Tidak ada"} • FW: ${if (firmwareStatus.isInstalled) firmwareStatus.versionLabel else "Tidak ada"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    if (romInspection != null) {
                        Text(
                            text = romInspection.detailMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (romInspection.isContainerValid) EmeraldLive else NeonCrimson
                        )
                    }

                    Text("Skala Resolusi Cepat", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            ResolutionScaleOption.SCALE_0_5,
                            ResolutionScaleOption.SCALE_0_75,
                            ResolutionScaleOption.SCALE_1_0,
                            ResolutionScaleOption.SCALE_1_5
                        ).forEach { opt ->
                            FilterChip(
                                selected = videoConfig.resolutionScale == opt,
                                onClick = { onChangeScale(opt) },
                                label = { Text(opt.label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Mode Docked (1080p)", style = MaterialTheme.typography.titleSmall)
                        Switch(checked = videoConfig.dockedMode, onCheckedChange = onToggleDocked)
                    }

                    Spacer(Modifier.weight(1f))

                    Button(
                        onClick = onExitSession,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCrimson, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("session_exit_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Keluar dari Sesi", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
