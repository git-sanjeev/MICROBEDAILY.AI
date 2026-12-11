package com.example.microbedaily.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.microbedaily.data.ScanHistoryRepository
import com.example.microbedaily.data.ScanReport
import com.example.microbedaily.data.UserSession
import com.example.microbedaily.ui.components.BioAmbientBackground
import com.example.microbedaily.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    selectedAreaType: String,
    onAreaTypeChange: (String) -> Unit,
    onLogout: () -> Unit,
    onNavigateToCamera: () -> Unit,
    onNavigateToPreviousData: () -> Unit,
    onOpenReport: (ScanReport) -> Unit
) {
    val currentUser = UserSession.currentUser
    val reports = ScanHistoryRepository.getAllReports()
    val latestReport = reports.firstOrNull()
    val highRiskCount = reports.count { it.riskLevel == "Harmful" }
    val safeCount = reports.count { it.riskLevel == "Safe" }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NeonCyan.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Biotech,
                                    contentDescription = "Logo",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "MICROBEDAILY.AI",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color.White,
                                letterSpacing = 1.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(BioEmerald, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (currentUser?.isGuest == true) {
                                        "Guest Explorer Mode"
                                    } else {
                                        "Welcome, ${currentUser?.name?.ifBlank { "Explorer" } ?: "Explorer"}"
                                    },
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onLogout,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .background(BioCoralRed.copy(alpha = 0.16f), CircleShape)
                            .size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Logout",
                            tint = BioCoralRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF061022)
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF061022),
                contentColor = Color.White,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.CameraAlt, contentDescription = "AI Scanner", modifier = Modifier.size(22.dp)) },
                    label = { Text("AI Scanner", fontWeight = FontWeight.SemiBold) },
                    selected = true,
                    onClick = { /* Current tab */ },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = NeonCyan,
                        unselectedIconColor = Color(0xFF94A3B8),
                        selectedTextColor = NeonCyan,
                        unselectedTextColor = Color(0xFF94A3B8),
                        indicatorColor = CyberCardBorder.copy(alpha = 0.55f)
                    )
                )
                NavigationBarItem(
                    icon = { Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = "Previous Data", modifier = Modifier.size(22.dp)) },
                    label = { Text("Previous Data", fontWeight = FontWeight.SemiBold) },
                    selected = false,
                    onClick = onNavigateToPreviousData,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = NeonCyan,
                        unselectedIconColor = Color(0xFF94A3B8),
                        selectedTextColor = NeonCyan,
                        unselectedTextColor = Color(0xFF94A3B8),
                        indicatorColor = CyberCardBorder.copy(alpha = 0.55f)
                    )
                )
            }
        },
        containerColor = DeepSpaceBg
    ) { paddingValues ->
        BioAmbientBackground(
            modifier = Modifier.padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
            HouseholdScannerTab(
                areaType = selectedAreaType,
                onAreaTypeChange = onAreaTypeChange,
                totalScans = reports.size,
                highRiskCount = highRiskCount,
                safeCount = safeCount,
                latestReport = latestReport,
                onNavigateToCamera = onNavigateToCamera,
                onOpenReport = onOpenReport
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HouseholdScannerTab(
    areaType: String,
    onAreaTypeChange: (String) -> Unit,
    totalScans: Int,
    highRiskCount: Int,
    safeCount: Int,
    latestReport: ScanReport?,
    onNavigateToCamera: () -> Unit,
    onOpenReport: (ScanReport) -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "radar")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // AI Neural Scanner Status Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CyberNavySurface.copy(alpha = 0.94f)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(BioEmerald, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI Optical Neural Scanner Active",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Ready for real-time environment & pathogen detection",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Responsive Zone Selector
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CyberNavySurface.copy(alpha = 0.94f)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, CyberCardBorder.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Target Household Zone",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Surface(
                            color = NeonCyan.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = areaType,
                                color = NeonCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Auto-Detect", "Kitchen", "Bedroom", "Bathroom", "Living Room", "Objects").forEach { area ->
                            val selected = areaType == area
                            FilterChip(
                                selected = selected,
                                onClick = { onAreaTypeChange(area) },
                                label = {
                                    Text(area, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan,
                                    selectedLabelColor = Color.Black,
                                    containerColor = CyberSlateSurface,
                                    labelColor = TextPrimary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = CyberCardBorder
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Live Camera Hero Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CyberNavySurface.copy(alpha = 0.94f)),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToCamera() }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .scale(pulseScale)
                                .background(NeonCyan.copy(alpha = 0.12f), CircleShape)
                        )
                        Surface(
                            shape = CircleShape,
                            color = NeonCyan.copy(alpha = 0.22f),
                            modifier = Modifier.size(62.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = "Open Live Camera",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Launch Live AI Camera",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Real-time optical telemetry + Gemini Vision hygiene suggestions",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onNavigateToCamera,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .shadow(6.dp, RoundedCornerShape(16.dp))
                    ) {
                        Icon(imageVector = Icons.Default.Biotech, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Open Camera & Scan ($areaType)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Quick Stats Summary Row (High-contrast data cards)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatPillCard(
                    label = "Total Scans",
                    value = "$totalScans",
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                StatPillCard(
                    label = "High Risk",
                    value = "$highRiskCount",
                    accent = if (highRiskCount > 0) BioCoralRed else BioEmerald,
                    modifier = Modifier.weight(1f)
                )
                StatPillCard(
                    label = "Safe Zones",
                    value = "$safeCount",
                    accent = BioEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Latest Scan Visibility Card with risk pill & mini proportion bar
        if (latestReport != null) {
            item {
                val riskColor = when (latestReport.riskLevel) {
                    "Harmful" -> BioCoralRed
                    "Moderate" -> BioAmber
                    else -> BioEmerald
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = CyberNavySurface.copy(alpha = 0.94f)),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, CyberCardBorder.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenReport(latestReport) }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "LATEST SCAN INSIGHT",
                                color = NeonCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Surface(
                                color = riskColor.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${latestReport.riskLevel.uppercase()} • ${latestReport.confidence}%",
                                    color = riskColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = latestReport.title,
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${latestReport.zone} • ${latestReport.analysisSource}",
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "View Report",
                                tint = NeonCyan
                            )
                        }
                        if (latestReport.breakdown.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            ) {
                                latestReport.breakdown.forEach { b ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .weight(b.percentage.coerceAtLeast(1f))
                                            .background(b.color)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPillCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CyberNavySurface.copy(alpha = 0.94f)),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, color = accent, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
