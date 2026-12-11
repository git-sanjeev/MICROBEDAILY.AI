package com.example.microbedaily.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.microbedaily.data.*
import com.example.microbedaily.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(
    selectedZone: String = ScanReportHolder.selectedZone,
    onZoneChange: (String) -> Unit = { ScanReportHolder.selectedZone = it },
    onBackToHome: () -> Unit,
    onNavigateToReport: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var isScanning by remember { mutableStateOf(false) }
    var scanningMessage by remember { mutableStateOf("Capturing high-clarity frame...") }
    var useFrontCamera by remember { mutableStateOf(false) }
    var hasBackCamera by remember { mutableStateOf(true) }
    var hasFrontCamera by remember { mutableStateOf(false) }
    var cameraAvailable by remember { mutableStateOf(true) }
    var torchEnabled by remember { mutableStateOf(false) }
    var hasFlash by remember { mutableStateOf(false) }
    var showLiveHud by remember { mutableStateOf(true) }

    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    var liveResult by remember { mutableStateOf<LiveSuggestionResult?>(null) }
    var isRefreshingSuggestions by remember { mutableStateOf(false) }
    var errorBanner by remember { mutableStateOf<String?>(null) }

    fun runFullAnalysis(bitmap: Bitmap) {
        isScanning = true
        errorBanner = null
        scanningMessage = "1/2 Detecting area, object & material nature..."
        coroutineScope.launch {
            val phaseJob = launch {
                delay(1100)
                if (isScanning) {
                    scanningMessage = "2/2 Scanning unhealthy materials, organisms & cleaning plan..."
                }
            }
            try {
                val report = GeminiAiService.analyzeEnvironment(bitmap, selectedZone)
                ScanHistoryRepository.addReport(report)
                ScanReportHolder.currentReport = report
                ScanReportHolder.sourceScreen = "Camera"
                onNavigateToReport()
            } catch (e: Exception) {
                val fallback = GeminiAiService.buildOfflineScanReport(bitmap, selectedZone)
                ScanHistoryRepository.addReport(fallback)
                ScanReportHolder.currentReport = fallback
                ScanReportHolder.sourceScreen = "Camera"
                onNavigateToReport()
            } finally {
                phaseJob.cancel()
                isScanning = false
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val bitmap = loadBitmapFromUri(context, uri)
                if (bitmap != null) {
                    runFullAnalysis(bitmap)
                } else {
                    errorBanner = "Could not decode selected image."
                }
            }
        }
    }

    // Periodic real-time live suggestions loop from live camera preview
    LaunchedEffect(hasCameraPermission, cameraAvailable, selectedZone, GeminiAiService.apiKey, GeminiAiService.liveAssistEnabled) {
        if (!hasCameraPermission || !cameraAvailable) return@LaunchedEffect
        delay(600)
        while (isActive) {
            val frame = if (!isScanning) previewViewRef?.bitmap else null
            if (frame == null) {
                delay(700)
                continue
            }
            isRefreshingSuggestions = true
            liveResult = GeminiAiService.fetchLiveSuggestions(frame, selectedZone)
            isRefreshingSuggestions = false
            val intervalMs = if (GeminiAiService.apiKey.isNotBlank() && GeminiAiService.liveAssistEnabled) 12000L else 3000L
            delay(intervalMs)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Live Microbial Scanner",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Point camera at any surface for live insights",
                            color = SoftIceBlue,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackToHome) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = NeonCyan
                        )
                    }
                },
                actions = {
                    if (hasFlash && cameraAvailable && hasCameraPermission) {
                        IconButton(
                            onClick = {
                                val next = !torchEnabled
                                torchEnabled = next
                                boundCamera?.cameraControl?.enableTorch(next)
                            }
                        ) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = "Toggle Flash",
                                tint = if (torchEnabled) BioAmber else SoftIceBlue
                            )
                        }
                    }
                    if (hasBackCamera && hasFrontCamera && cameraAvailable && hasCameraPermission) {
                        IconButton(onClick = {
                            torchEnabled = false
                            useFrontCamera = !useFrontCamera
                        }) {
                            Icon(
                                imageVector = Icons.Default.Cameraswitch,
                                contentDescription = "Switch Camera",
                                tint = NeonCyan
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CyberNavySurface)
            )
        },
        containerColor = Color.Black
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (hasCameraPermission && cameraAvailable) {
                LiveCameraViewfinder(
                    useFrontCamera = useFrontCamera,
                    lifecycleOwner = lifecycleOwner,
                    onPreviewReady = { previewViewRef = it },
                    onImageCaptureReady = { imageCaptureRef = it },
                    onCameraBound = { cam, backAvail, frontAvail ->
                        boundCamera = cam
                        hasBackCamera = backAvail
                        hasFrontCamera = frontAvail
                        hasFlash = cam?.cameraInfo?.hasFlashUnit() == true
                        if (cam == null) {
                            cameraAvailable = false
                        }
                    }
                )
            } else if (!hasCameraPermission) {
                CameraPermissionPlaceholder(
                    onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    onPickFromGallery = {
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
            } else {
                NoCameraHardwareFallback(
                    onPickFromGallery = {
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onRetryCamera = { cameraAvailable = true }
                )
            }

            // Target Reticle Overlay
            if (hasCameraPermission && cameraAvailable && !isScanning) {
                ScannerReticleOverlay()
            }

            // Top Zone Selector + API Status Strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Auto-Detect", "Kitchen", "Bedroom", "Bathroom", "Living Room", "Objects").forEach { zone ->
                        val selected = selectedZone == zone
                        FilterChip(
                            selected = selected,
                            onClick = { onZoneChange(zone) },
                            label = {
                                Text(
                                    text = zone,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan,
                                selectedLabelColor = Color.Black,
                                containerColor = CyberNavySurface.copy(alpha = 0.85f),
                                labelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = CyberCardBorder
                            ),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }

                if (errorBanner != null) {
                    Surface(
                        color = BioCoralRed.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorBanner!!,
                            color = Color.White,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Bottom Controls & Real-Time Suggestions HUD
            if (!isScanning) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    DeepSpaceBg.copy(alpha = 0.82f),
                                    DeepSpaceBg.copy(alpha = 0.96f)
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Live Real-Time Suggestions Card
                    if (hasCameraPermission && cameraAvailable) {
                        LiveSuggestionsHudCard(
                            liveResult = liveResult,
                            expanded = showLiveHud,
                            isRefreshing = isRefreshingSuggestions,
                            onToggleExpand = { showLiveHud = !showLiveHud },
                            onRefreshNow = {
                                val frame = previewViewRef?.bitmap
                                if (frame != null) {
                                    coroutineScope.launch {
                                        isRefreshingSuggestions = true
                                        liveResult = GeminiAiService.fetchLiveSuggestions(frame, selectedZone)
                                        isRefreshingSuggestions = false
                                    }
                                }
                            }
                        )
                    }

                    // Primary Capture + Gallery Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = CyberSlateSurface,
                                contentColor = NeonCyan
                            ),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = "Import Photo from Gallery")
                        }

                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    val captured = captureBestFrame(context, imageCaptureRef, previewViewRef)
                                    if (captured != null) {
                                        runFullAnalysis(captured)
                                    } else {
                                        errorBanner = "Unable to capture frame yet. Wait a second or pick a photo from Gallery."
                                    }
                                }
                            },
                            enabled = hasCameraPermission && cameraAvailable && boundCamera != null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCyan,
                                contentColor = Color.Black,
                                disabledContainerColor = CyberSlateSurface,
                                disabledContentColor = Color.Gray
                            ),
                            shape = RoundedCornerShape(26.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Camera, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (boundCamera != null) "Capture & Analyze" else "Initializing Camera...",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Animated Scanning Overlay
            if (isScanning) {
                ScanningLaserOverlay(message = scanningMessage)
            }
        }
    }
}

@Composable
private fun LiveSuggestionsHudCard(
    liveResult: LiveSuggestionResult?,
    expanded: Boolean,
    isRefreshing: Boolean,
    onToggleExpand: () -> Unit,
    onRefreshNow: () -> Unit
) {
    val isGemini = liveResult?.isFromGemini == true
    val badgeColor = when (liveResult?.riskHint) {
        "Harmful" -> BioCoralRed
        "Safe" -> BioEmerald
        else -> BioAmber
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = CyberNavySurface.copy(alpha = 0.9f)),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, (if (isGemini) NeonCyan else BioBlue).copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(if (isGemini) BioEmerald else NeonCyan, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGemini) "Real-Time Gemini Suggestions" else "Real-Time Optical Suggestions",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = NeonCyan
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    if (liveResult != null) {
                        Surface(
                            color = badgeColor.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = liveResult.riskHint,
                                color = badgeColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    IconButton(onClick = onRefreshNow, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh live suggestions", tint = NeonCyan, modifier = Modifier.size(16.dp))
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                        contentDescription = "Toggle HUD",
                        tint = SoftIceBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (liveResult == null) {
                        Text(
                            text = "Point camera at any room, furniture, or item (kitchen, sofa, spoon, tub) for live detection...",
                            color = SoftIceBlue,
                            fontSize = 12.sp
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isGemini) "Detected: ${liveResult.detectedZone}" else "Real-Time Optical Telemetry",
                                color = NeonCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Text(
                                text = liveResult.telemetry.lightingLabel,
                                color = SoftIceBlue,
                                fontSize = 11.sp
                            )
                        }
                        if (liveResult.environmentNature.isNotBlank()) {
                            Text(
                                text = "Nature: ${liveResult.environmentNature}",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                        if (liveResult.detectedOrganisms.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                liveResult.detectedOrganisms.forEach { org ->
                                    Surface(
                                        color = badgeColor.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = org,
                                            color = TextPrimary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                        liveResult.suggestions.forEach { tip ->
                            Row(verticalAlignment = Alignment.Top) {
                                Text("• ", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(tip, color = TextSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannerReticleOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 140.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(210.dp)
                .border(1.5.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
        )
    }
}

@Composable
private fun ScanningLaserOverlay(message: String) {
    val transition = rememberInfiniteTransition(label = "laser")
    val progress by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laserY"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .height(2.dp)
                .offset(y = (progress * 260).dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, NeonCyan, Color.Transparent)
                    )
                )
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            CircularProgressIndicator(color = NeonCyan, modifier = Modifier.size(62.dp), strokeWidth = 4.dp)
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = message,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Extracting microbial risk breakdown, causes & cleaning plan",
                color = SoftIceBlue,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CameraPermissionPlaceholder(
    onRequestPermission: () -> Unit,
    onPickFromGallery: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSpaceBg),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.CameraAlt,
                contentDescription = "Camera",
                tint = BioCoralRed,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Camera Permission Needed",
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Allow camera access for live environmental scanning, or analyze an image from your gallery.",
                color = SoftIceBlue,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Grant Camera Permission", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onPickFromGallery,
                border = BorderStroke(1.dp, NeonCyan),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Analyze Photo from Gallery", color = NeonCyan, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun NoCameraHardwareFallback(
    onPickFromGallery: () -> Unit,
    onRetryCamera: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSpaceBg),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = NeonCyan.copy(alpha = 0.16f),
                modifier = Modifier.size(80.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.NoPhotography,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Camera Unavailable on This Device",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "You can still run full Gemini Vision or optical analysis by picking any photo from your device.",
                color = SoftIceBlue,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onPickFromGallery,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pick Image to Scan", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            TextButton(onClick = onRetryCamera) {
                Text("Retry Camera Binding", color = SoftIceBlue)
            }
        }
    }
}

@Composable
private fun LiveCameraViewfinder(
    useFrontCamera: Boolean,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onPreviewReady: (PreviewView) -> Unit,
    onImageCaptureReady: (ImageCapture) -> Unit,
    onCameraBound: (camera: Camera?, hasBack: Boolean, hasFront: Boolean) -> Unit
) {
    val context = LocalContext.current
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    LaunchedEffect(previewView) {
        onPreviewReady(previewView)
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                cameraProvider?.unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(useFrontCamera, lifecycleOwner) {
        try {
            val provider = ProcessCameraProvider.getInstance(context).let { future ->
                suspendCancellableCoroutine<ProcessCameraProvider> { cont ->
                    future.addListener({
                        try {
                            cont.resume(future.get())
                        } catch (e: Exception) {
                            if (cont.isActive) cont.cancel(e)
                        }
                    }, ContextCompat.getMainExecutor(context))
                }
            }
            cameraProvider = provider

            val hasBack = provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
            val hasFront = provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
            val selector = when {
                useFrontCamera && hasFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                hasBack -> CameraSelector.DEFAULT_BACK_CAMERA
                hasFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                else -> null
            }

            if (selector == null) {
                onCameraBound(null, false, false)
                return@LaunchedEffect
            }

            val resolutionSelector = ResolutionSelector.Builder()
                .setResolutionStrategy(
                    ResolutionStrategy(
                        Size(1280, 960),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                    )
                )
                .build()
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }
            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .setResolutionSelector(resolutionSelector)
                .build()
            onImageCaptureReady(capture)

            provider.unbindAll()
            val cam = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
            onCameraBound(cam, hasBack, hasFront)
        } catch (e: Exception) {
            Log.e("CameraScreen", "Camera bind failed: ${e.message}", e)
            onCameraBound(null, false, false)
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(0.dp))
    )
}

private suspend fun captureBestFrame(
    context: Context,
    imageCapture: ImageCapture?,
    previewView: PreviewView?
): Bitmap? {
    if (imageCapture != null) {
        val captured = suspendCancellableCoroutine<Bitmap?> { cont ->
            imageCapture.takePicture(
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        try {
                            val raw = image.toBitmap()
                            val maxDim = maxOf(raw.width, raw.height)
                            val scaled = if (maxDim > 1024) {
                                val ratio = 1024f / maxDim.toFloat()
                                Bitmap.createScaledBitmap(
                                    raw,
                                    (raw.width * ratio).toInt().coerceAtLeast(1),
                                    (raw.height * ratio).toInt().coerceAtLeast(1),
                                    true
                                ).also { if (it !== raw) raw.recycle() }
                            } else {
                                raw
                            }
                            val degrees = image.imageInfo.rotationDegrees
                            val rotated = if (degrees != 0) {
                                val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
                                Bitmap.createBitmap(scaled, 0, 0, scaled.width, scaled.height, matrix, true).also {
                                    if (it !== scaled) scaled.recycle()
                                }
                            } else {
                                scaled
                            }
                            if (cont.isActive) cont.resume(rotated)
                        } catch (e: Exception) {
                            Log.w("CameraScreen", "ImageProxy decode failed: ${e.message}")
                            if (cont.isActive) cont.resume(null)
                        } finally {
                            image.close()
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        Log.w("CameraScreen", "ImageCapture error: ${exception.message}")
                        if (cont.isActive) cont.resume(null)
                    }
                }
            )
        }
        if (captured != null) return captured
    }
    return previewView?.bitmap
}

private suspend fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
    try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        }
    } catch (e: Exception) {
        Log.e("CameraScreen", "Failed to load gallery image: ${e.message}")
        null
    }
}
