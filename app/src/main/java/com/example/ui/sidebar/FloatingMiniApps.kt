package com.example.ui.sidebar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ColorTone
import com.example.model.DeviceTelemetry
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.HyperCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.TurboCrimson

@Composable
fun FloatingCalculatorWindow(
    onDrag: (dx: Float, dy: Float) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var display by remember { mutableStateOf("0") }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var storedVal by remember { mutableStateOf<Double?>(null) }
    var resetNext by remember { mutableStateOf(false) }

    fun formatNum(value: Double): String {
        return if (value % 1.0 == 0.0 && kotlin.math.abs(value) < 1e12) {
            value.toLong().toString()
        } else {
            String.format("%.6f", value).trimEnd('0').trimEnd('.')
        }
    }

    fun evaluate(a: Double, b: Double, op: String): Double {
        return when (op) {
            "+" -> a + b
            "-" -> a - b
            "×" -> a * b
            "÷" -> if (b == 0.0) Double.NaN else a / b
            else -> b
        }
    }

    fun onKey(key: String) {
        when (key) {
            "C" -> {
                display = "0"
                pendingOp = null
                storedVal = null
                resetNext = false
            }
            "⌫" -> {
                if (!resetNext && display.length > 1) {
                    display = display.dropLast(1)
                } else {
                    display = "0"
                }
            }
            "%" -> {
                val v = display.toDoubleOrNull() ?: 0.0
                display = formatNum(v / 100.0)
            }
            "+", "-", "×", "÷" -> {
                val cur = display.toDoubleOrNull() ?: 0.0
                if (storedVal != null && pendingOp != null && !resetNext) {
                    val res = evaluate(storedVal!!, cur, pendingOp!!)
                    storedVal = res
                    display = if (res.isNaN()) "Error" else formatNum(res)
                } else {
                    storedVal = cur
                }
                pendingOp = key
                resetNext = true
            }
            "=" -> {
                val cur = display.toDoubleOrNull() ?: 0.0
                if (storedVal != null && pendingOp != null) {
                    val res = evaluate(storedVal!!, cur, pendingOp!!)
                    display = if (res.isNaN()) "Error" else formatNum(res)
                    storedVal = null
                    pendingOp = null
                    resetNext = true
                }
            }
            "." -> {
                if (resetNext) {
                    display = "0."
                    resetNext = false
                } else if (!display.contains(".")) {
                    display += "."
                }
            }
            else -> {
                if (resetNext || display == "0" || display == "Error") {
                    display = key
                    resetNext = false
                } else if (display.length < 12) {
                    display += key
                }
            }
        }
    }

    Surface(
        modifier = modifier.width(236.dp),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xF50B111E),
        shadowElevation = 20.dp,
        border = BorderStroke(1.dp, Color(0xFF2B3952))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Draggable Window Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount.x, dragAmount.y)
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.DragIndicator,
                        contentDescription = "Drag calculator",
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Mini Calc",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFE2E8F0)
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close calculator",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Readout
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF141D2E))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    if (pendingOp != null && storedVal != null) {
                        Text(
                            text = "${formatNum(storedVal!!)} $pendingOp",
                            style = MaterialTheme.typography.labelSmall,
                            color = HyperCyan
                        )
                    }
                    Text(
                        text = display,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = Color.White
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val rows = listOf(
                listOf("C", "⌫", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "+"),
                listOf("0", ".", "=")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        row.forEach { key ->
                            val isOp = key in listOf("÷", "×", "-", "+")
                            val isEq = key == "="
                            val isTop = key in listOf("C", "⌫", "%")
                            val bg = when {
                                isEq -> HyperCyan
                                isOp -> Color(0xFF1E324D)
                                isTop -> Color(0xFF232C3F)
                                else -> Color(0xFF161F31)
                            }
                            val fg = when {
                                isEq -> Color(0xFF061320)
                                isOp -> HyperCyan
                                isTop -> TurboCrimson
                                else -> Color.White
                            }
                            Box(
                                modifier = Modifier
                                    .weight(if (key == "0") 2f else 1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bg)
                                    .clickable { onKey(key) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = key,
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = fg
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingQuickNotesWindow(
    initialText: String,
    onTextChange: (String) -> Unit,
    onDrag: (dx: Float, dy: Float) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var text by remember(initialText) { mutableStateOf(initialText) }

    Surface(
        modifier = modifier.width(248.dp),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xF50B111E),
        shadowElevation = 20.dp,
        border = BorderStroke(1.dp, Color(0xFF2B3952))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount.x, dragAmount.y)
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.DragIndicator,
                        contentDescription = "Drag quick notes",
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Quick Notes",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MintEmerald
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { clipboard.setText(AnnotatedString(text)) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy note",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            text = ""
                            onTextChange("")
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear note",
                            tint = TurboCrimson,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close quick notes",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF141D2E))
                    .padding(10.dp)
            ) {
                if (text.isEmpty()) {
                    Text(
                        text = "Jot down links, OTPs, or reminders while using any app...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF64748B)
                    )
                }
                BasicTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        onTextChange(it)
                    },
                    textStyle = TextStyle(
                        color = Color(0xFFF1F5F9),
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    ),
                    cursorBrush = SolidColor(MintEmerald),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun FloatingTelemetryHudPill(
    telemetry: DeviceTelemetry,
    onDrag: (dx: Float, dy: Float) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                onDrag(dragAmount.x, dragAmount.y)
            }
        },
        shape = CircleShape,
        color = Color(0xE8090D16),
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(MintEmerald)
            )
            Text(
                text = "${telemetry.currentFps} FPS",
                style = MaterialTheme.typography.labelSmall,
                color = MintEmerald
            )
            Text(
                text = "RAM ${(telemetry.ramUsageFraction * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = HyperCyan
            )
            Text(
                text = String.format("%.1f°C", telemetry.batteryTempC),
                style = MaterialTheme.typography.labelSmall,
                color = AmberPulse
            )
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Hide Telemetry HUD",
                tint = Color(0xFF94A3B8),
                modifier = Modifier
                    .size(14.dp)
                    .clickable(onClick = onClose)
            )
        }
    }
}

@Composable
fun ColorToneOverlayFilter(
    colorTone: ColorTone,
    modifier: Modifier = Modifier
) {
    val overlayColor = when (colorTone) {
        ColorTone.NORMAL -> Color.Transparent
        ColorTone.WARM -> Color(0x2EFF8C24)
        ColorTone.VIBRANT -> Color(0x1EE61E7A)
    }
    if (overlayColor != Color.Transparent) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(overlayColor)
        )
    }
}
