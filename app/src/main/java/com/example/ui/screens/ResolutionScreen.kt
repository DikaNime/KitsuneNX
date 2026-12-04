package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AntiAliasingMode
import com.example.data.model.AspectRatioMode
import com.example.data.model.EmulatorVideoConfig
import com.example.data.model.ResolutionScaleOption
import com.example.data.model.ScalingFilter
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ElevatedAluminum
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextSecondary

@Composable
fun ResolutionScreen(
    videoConfig: EmulatorVideoConfig,
    onSelectScale: (ResolutionScaleOption) -> Unit,
    onToggleDocked: (Boolean) -> Unit,
    onSelectFilter: (ScalingFilter) -> Unit,
    onFsrSharpnessChange: (Int) -> Unit,
    onSelectAspectRatio: (AspectRatioMode) -> Unit,
    onSelectAntiAliasing: (AntiAliasingMode) -> Unit,
    onUpdateVsyncAndLimit: (Boolean?, Int?) -> Unit,
    onApplyPreset: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val outputRes = videoConfig.resolutionScale.resolutionText(videoConfig.dockedMode)
    val gpuLoadEstimate = when (videoConfig.resolutionScale) {
        ResolutionScaleOption.SCALE_0_5 -> if (videoConfig.dockedMode) 0.35f else 0.22f
        ResolutionScaleOption.SCALE_0_75 -> if (videoConfig.dockedMode) 0.52f else 0.38f
        ResolutionScaleOption.SCALE_1_0 -> if (videoConfig.dockedMode) 0.68f else 0.50f
        ResolutionScaleOption.SCALE_1_5 -> if (videoConfig.dockedMode) 0.88f else 0.72f
        ResolutionScaleOption.SCALE_2_0 -> if (videoConfig.dockedMode) 0.98f else 0.85f
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Visual & Resolution Preview Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                colors = CardDefaults.cardColors(containerColor = SlateSurface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("PRATINJAU PIPELINE VISUAL", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            Text(
                                text = "$outputRes • ${if (videoConfig.dockedMode) "Docked" else "Handheld"}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Surface(
                            color = NeonCyan.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = videoConfig.scalingFilter.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Live Canvas simulating Aspect Ratio + Resolution Grid + FSR Sharpness
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianBg)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val targetRatio = videoConfig.aspectRatio.ratioValue ?: (size.width / size.height)
                            val frameW: Float
                            val frameH: Float
                            if (size.width / size.height > targetRatio) {
                                frameH = size.height * 0.86f
                                frameW = frameH * targetRatio
                            } else {
                                frameW = size.width * 0.9f
                                frameH = frameW / targetRatio
                            }
                            val left = (size.width - frameW) / 2f
                            val top = (size.height - frameH) / 2f

                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(Color(0xFF0A0A0A), Color(0xFF1A1A1A)),
                                    start = Offset(left, top),
                                    end = Offset(left + frameW, top + frameH)
                                ),
                                topLeft = Offset(left, top),
                                size = Size(frameW, frameH)
                            )

                            val densityStep = when (videoConfig.resolutionScale) {
                                ResolutionScaleOption.SCALE_0_5 -> 26f
                                ResolutionScaleOption.SCALE_0_75 -> 20f
                                ResolutionScaleOption.SCALE_1_0 -> 15f
                                ResolutionScaleOption.SCALE_1_5 -> 11f
                                ResolutionScaleOption.SCALE_2_0 -> 8f
                            }
                            var gx = left + densityStep
                            while (gx < left + frameW) {
                                drawLine(
                                    color = NeonCyan.copy(alpha = 0.14f),
                                    start = Offset(gx, top),
                                    end = Offset(gx, top + frameH),
                                    strokeWidth = 1f
                                )
                                gx += densityStep
                            }

                            // Stylized geometric horizon diamond
                            val cx = left + frameW / 2f
                            val cy = top + frameH / 2f
                            val r = frameH * 0.28f
                            val sharpnessAlpha = if (videoConfig.scalingFilter == ScalingFilter.AMD_FSR) {
                                0.55f + (videoConfig.fsrSharpness / 220f)
                            } else 0.7f

                            drawCircle(
                                color = NeonCyan.copy(alpha = sharpnessAlpha),
                                radius = r,
                                center = Offset(cx, cy),
                                style = Stroke(width = if (videoConfig.antiAliasing == AntiAliasingMode.NONE) 4f else 2.2f)
                            )
                            drawCircle(
                                color = NeonCrimson.copy(alpha = sharpnessAlpha),
                                radius = r * 0.55f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 2.5f)
                            )
                            drawRect(
                                color = NeonCyan.copy(alpha = 0.75f),
                                topLeft = Offset(left, top),
                                size = Size(frameW, frameH),
                                style = Stroke(width = 2f)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Estimasi Beban GPU", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            val loadColor = when {
                                gpuLoadEstimate < 0.5f -> EmeraldLive
                                gpuLoadEstimate < 0.8f -> AmberWarn
                                else -> NeonCrimson
                            }
                            Text(
                                text = "${(gpuLoadEstimate * 100).toInt()}%",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = loadColor
                            )
                        }
                        LinearProgressIndicator(
                            progress = { gpuLoadEstimate },
                            color = when {
                                gpuLoadEstimate < 0.5f -> EmeraldLive
                                gpuLoadEstimate < 0.8f -> AmberWarn
                                else -> NeonCrimson
                            },
                            trackColor = ElevatedAluminum,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }

        // Quick Device Tier Presets
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Speed, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                    Text("Preset Spesifikasi Perangkat", style = MaterialTheme.typography.titleMedium)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        PresetChip("Hemat Daya (0.5x)", "RAM 4–6GB", onClick = { onApplyPreset("battery") })
                    }
                    item {
                        PresetChip("Seimbang (1.0x)", "Snapdragon 7/8", onClick = { onApplyPreset("balanced") })
                    }
                    item {
                        PresetChip("Tajam FSR (1080p)", "Flagship", onClick = { onApplyPreset("sharp") })
                    }
                    item {
                        PresetChip("Ultra QHD (1.5x+)", "Tablet / 8 Gen 3", onClick = { onApplyPreset("ultra") })
                    }
                }
            }
        }

        // Resolution Scale Selector
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                colors = CardDefaults.cardColors(containerColor = SlateSurface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.DisplaySettings, contentDescription = null, tint = NeonCyan)
                        Text("Skala Resolusi Render", style = MaterialTheme.typography.titleMedium)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ResolutionScaleOption.entries.forEach { option ->
                            val selected = videoConfig.resolutionScale == option
                            Surface(
                                color = if (selected) NeonCyan else ElevatedAluminum,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (selected) NeonCyan else HairlineBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectScale(option) }
                                    .testTag("res_scale_${option.name}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = option.label,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) ObsidianBg else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${option.outputHeight(videoConfig.dockedMode)}p",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) ObsidianBg.copy(alpha = 0.8f) else TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mode Docked (Basis 1080p)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Aktif = 1920×1080 basis. Mati = Handheld 1280×720 lebih hemat GPU.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = videoConfig.dockedMode,
                            onCheckedChange = onToggleDocked,
                            modifier = Modifier.testTag("docked_mode_switch")
                        )
                    }
                }
            }
        }

        // Scaling Filter & FSR Sharpness
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                colors = CardDefaults.cardColors(containerColor = SlateSurface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Filter Penskalaan Jendela", style = MaterialTheme.typography.titleMedium)

                    ScalingFilter.entries.forEach { filter ->
                        val selected = videoConfig.scalingFilter == filter
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) NeonCyan.copy(alpha = 0.14f) else ElevatedAluminum)
                                .clickable { onSelectFilter(filter) }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(filter.label, style = MaterialTheme.typography.titleSmall, color = if (selected) NeonCyan else MaterialTheme.colorScheme.onSurface)
                                Text(filter.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            if (selected) {
                                Text("AKTIF", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            }
                        }
                    }

                    if (videoConfig.scalingFilter == ScalingFilter.AMD_FSR) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Ketajaman AMD FSR 1.0", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${videoConfig.fsrSharpness}%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = NeonCyan
                                )
                            }
                            Slider(
                                value = videoConfig.fsrSharpness.toFloat(),
                                onValueChange = { onFsrSharpnessChange(it.toInt()) },
                                valueRange = 0f..100f,
                                colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                            )
                        }
                    }
                }
            }
        }

        // Aspect Ratio, Anti-Aliasing, VSync & Frame Limit
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                colors = CardDefaults.cardColors(containerColor = SlateSurface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.AspectRatio, contentDescription = null, tint = NeonCyan)
                        Text("Rasio Aspek & Haluskan Tepi", style = MaterialTheme.typography.titleMedium)
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AspectRatioMode.entries) { mode ->
                            FilterChip(
                                selected = videoConfig.aspectRatio == mode,
                                onClick = { onSelectAspectRatio(mode) },
                                label = { Text(mode.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                                    selectedLabelColor = NeonCyan
                                )
                            )
                        }
                    }

                    Text("Anti-Aliasing", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AntiAliasingMode.entries) { aa ->
                            FilterChip(
                                selected = videoConfig.antiAliasing == aa,
                                onClick = { onSelectAntiAliasing(aa) },
                                label = { Text(aa.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                                    selectedLabelColor = NeonCyan
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("VSync (Sinkronisasi Vertikal)", style = MaterialTheme.typography.titleSmall)
                            Text("Hilangkan screen tearing saat frame rate tinggi", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = videoConfig.vsyncEnabled,
                            onCheckedChange = { onUpdateVsyncAndLimit(it, null) }
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Batas Kecepatan Frame", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${videoConfig.frameLimitPercent}%",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = NeonCyan
                            )
                        }
                        Slider(
                            value = videoConfig.frameLimitPercent.toFloat(),
                            onValueChange = { onUpdateVsyncAndLimit(null, it.toInt()) },
                            valueRange = 50f..200f,
                            steps = 5,
                            colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetChip(title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = NeonCyan)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}
