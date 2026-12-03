package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.TouchLayoutEntity
import com.example.data.model.ControlButtonId
import com.example.data.model.TouchControlSpec
import com.example.data.model.TouchControlsSerializer
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.touch.TouchLayoutEditorCanvas
import kotlin.math.roundToInt

@Composable
fun TouchEditorScreen(
    layout: TouchLayoutEntity,
    onSave: (List<TouchControlSpec>) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var controls by remember(layout.id) {
        mutableStateOf(TouchControlsSerializer.fromJson(layout.controlsJson))
    }
    var selectedId by remember { mutableStateOf<ControlButtonId?>(ControlButtonId.BTN_A) }
    var snapToGrid by remember { mutableStateOf(true) }

    val selectedSpec = controls.firstOrNull { it.id == selectedId }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        TouchLayoutEditorCanvas(
            controls = controls,
            selectedId = selectedId,
            snapToGrid = snapToGrid,
            onSelect = { selectedId = it },
            onMove = { id, newX, newY ->
                controls = controls.map { spec ->
                    if (spec.id == id) spec.copy(xRatio = newX, yRatio = newY) else spec
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Top Bar
        Surface(
            color = SlateSurface.copy(alpha = 0.92f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                    Column {
                        Text("Editor Sentuh: ${layout.name}", style = MaterialTheme.typography.titleSmall)
                        Text("Seret tombol untuk ubah posisi", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { snapToGrid = !snapToGrid },
                        modifier = Modifier.testTag("editor_snap_grid_toggle")
                    ) {
                        Icon(
                            Icons.Filled.GridOn,
                            contentDescription = "Snap ke Grid",
                            tint = if (snapToGrid) NeonCyan else TextSecondary
                        )
                    }
                    IconButton(
                        onClick = {
                            controls = TouchControlsSerializer.defaultHandheldLayout()
                        },
                        modifier = Modifier.testTag("editor_reset_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reset Standar")
                    }
                    Button(
                        onClick = { onSave(controls) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBg),
                        modifier = Modifier.testTag("editor_save_button")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Simpan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Bottom Selected Control Inspector
        if (selectedSpec != null) {
            Surface(
                color = SlateSurface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedSpec.id.displayLabel} (${selectedSpec.sizeDp.roundToInt()}dp)",
                            style = MaterialTheme.typography.titleSmall,
                            color = NeonCyan
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Tampilkan", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Switch(
                                checked = selectedSpec.visible,
                                onCheckedChange = { vis ->
                                    controls = controls.map { if (it.id == selectedSpec.id) it.copy(visible = vis) else it }
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Ukuran: ${selectedSpec.sizeDp.roundToInt()}dp",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall
                            )
                            Slider(
                                value = selectedSpec.sizeDp,
                                onValueChange = { sz ->
                                    controls = controls.map { if (it.id == selectedSpec.id) it.copy(sizeDp = sz) else it }
                                },
                                valueRange = 36f..150f,
                                colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Opasitas: ${(selectedSpec.opacity * 100).roundToInt()}%",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall
                            )
                            Slider(
                                value = selectedSpec.opacity,
                                onValueChange = { op ->
                                    controls = controls.map { if (it.id == selectedSpec.id) it.copy(opacity = op) else it }
                                },
                                valueRange = 0.25f..1.0f,
                                colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                            )
                        }
                    }
                }
            }
        }
    }
}
