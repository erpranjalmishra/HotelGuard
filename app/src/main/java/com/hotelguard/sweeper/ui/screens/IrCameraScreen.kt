package com.hotelguard.sweeper.ui.screens

import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hotelguard.sweeper.ui.components.EditorialCard
import com.hotelguard.sweeper.ui.components.EditorialPillChip
import com.hotelguard.sweeper.ui.theme.LocalEditorialTokens

private enum class SweeperFilterMode(val label: String) {
    STANDARD("Standard"),
    IR_BOOST("IR Night Boost"),
    GLINT_CONTRAST("Glint Contrast")
}

@Composable
fun IrCameraScreen(
    hasCameraPermission: Boolean,
    onRequestCameraPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tokens = LocalEditorialTokens.current

    var filterMode by remember { mutableStateOf(SweeperFilterMode.IR_BOOST) }
    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    if (!hasCameraPermission) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
                .background(tokens.canvas)
                .padding(24.dp)
        ) {
            EditorialCard {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(26.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = tokens.berryStart)
                    Text(
                        "Camera Permission Needed",
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Allow Camera access to inspect dim rooms for infrared night-vision LEDs and hidden pinhole lens reflections.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(tokens.pillInkBg)
                            .clickable(onClick = onRequestCameraPermission)
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "Allow Camera",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.pillInkFg
                        )
                    }
                }
            }
        }
        return
    }

    val previewView = remember { PreviewView(context) }

    DisposableEffect(lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        future.addListener(
            {
                runCatching {
                    val provider = future.get()
                    val preview = Preview.Builder().build().apply {
                        surfaceProvider = previewView.surfaceProvider
                    }
                    provider.unbindAll()
                    val cam = provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview
                    )
                    boundCamera = cam
                }
            },
            executor
        )
        onDispose {
            runCatching {
                boundCamera?.cameraControl?.enableTorch(false)
                future.get().unbindAll()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas)
            .padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(Color.Black)
                .border(1.dp, tokens.cardBorder, RoundedCornerShape(26.dp))
        ) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            when (filterMode) {
                SweeperFilterMode.IR_BOOST -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x36D946EF))
                    )
                }
                SweeperFilterMode.GLINT_CONTRAST -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x3806B6D4))
                    )
                }
                SweeperFilterMode.STANDARD -> Unit
            }

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(96.dp)
                    .height(96.dp)
                    .border(1.5.dp, Color.White.copy(alpha = 0.72f), CircleShape)
            )

            Text(
                text = when (filterMode) {
                    SweeperFilterMode.IR_BOOST -> "Dim lights · Watch for bright purple/white IR dots"
                    SweeperFilterMode.GLINT_CONTRAST -> "Enable Torch · Watch for sharp pinhole glass glints"
                    SweeperFilterMode.STANDARD -> "Standard live camera viewfinder"
                },
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.68f))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            SweeperFilterMode.entries.forEach { mode ->
                EditorialPillChip(
                    label = mode.label,
                    selected = filterMode == mode,
                    onClick = { filterMode = mode },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(if (torchEnabled) tokens.berryStart else tokens.pillInkBg)
                .clickable {
                    val next = !torchEnabled
                    torchEnabled = next
                    boundCamera?.cameraControl?.enableTorch(next)
                }
                .padding(vertical = 13.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                    contentDescription = null,
                    tint = if (torchEnabled) Color.White else tokens.pillInkFg
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (torchEnabled) "Turn Off Glint Torch" else "Turn On Glint Torch",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (torchEnabled) Color.White else tokens.pillInkFg
                )
            }
        }
    }
}
