package com.example.microbedaily.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.microbedaily.data.ScanReportHolder
import com.example.microbedaily.ui.components.BioAmbientBackground
import com.example.microbedaily.ui.theme.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AnalysisReportScreen(
    onBack: () -> Unit,
    onNavigateToHome: () -> Unit,
    onRescan: () -> Unit
) {
    val report = ScanReportHolder.currentReport

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Microbial Analysis Report",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = NeonCyan
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToHome) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "Home",
                            tint = NeonCyan
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF061022))
            )
        },
        containerColor = DeepSpaceBg
    ) { paddingValues ->
        BioAmbientBackground(
            modifier = Modifier.padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
            if (report == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .widthIn(max = 420.dp)
                            .padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "No Report",
                            tint = BioAmber,
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No Scan Report Available",
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Capture or import a photo in the camera scanner to generate an environmental microbial report.",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = onRescan,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Open Scanner", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                val checkedSteps = remember(report) { mutableStateMapOf<Int, Boolean>() }
                val riskColor = when (report.riskLevel) {
                    "Harmful" -> BioCoralRed
                    "Moderate" -> BioAmber
                    else -> BioEmerald
                }
                val cleanScore = report.breakdown.firstOrNull {
                    it.label.contains("Clean", ignoreCase = true) ||
                        it.label.contains("Sanitized", ignoreCase = true) ||
                        it.label.contains("Sterile", ignoreCase = true)
                }?.percentage?.roundToInt() ?: when (report.riskLevel) {
                    "Safe" -> 82
                    "Moderate" -> 52
                    else -> 22
                }

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // High-Contrast Summary Hero Card
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CyberNavySurface.copy(alpha = 0.96f)),
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(1.2.dp, riskColor.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text(
                                            text = report.title,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 19.sp,
                                            lineHeight = 24.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Source: ${report.analysisSource}",
                                            color = SoftIceBlue,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Surface(
                                        color = riskColor,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = report.riskLevel.uppercase(),
                                            color = if (report.riskLevel == "Moderate") Color.Black else Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = CyberCardBorder.copy(alpha = 0.55f))
                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ReportMetricBadge(
                                        label = "Area / Object",
                                        value = report.zone,
                                        accent = NeonCyan,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ReportMetricBadge(
                                        label = "Cleanliness",
                                        value = "$cleanScore%",
                                        accent = riskColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ReportMetricBadge(
                                        label = "Confidence",
                                        value = "${report.confidence}%",
                                        accent = BioBlue,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Detected Environment Nature, Unhealthy Materials & Harmful Organisms Card
                    if (report.environmentNature.isNotBlank() ||
                        report.unhealthyMaterials.isNotEmpty() ||
                        report.harmfulOrganisms.isNotEmpty()
                    ) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CyberNavySurface.copy(alpha = 0.95f)),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, BioBlue.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Biotech, contentDescription = null, tint = BioBlue, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Detected Environment & Bio-Profile",
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                    }

                                    if (report.environmentNature.isNotBlank()) {
                                        Surface(
                                            color = CyberSlateSurface,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = "NATURE & MATERIAL",
                                                    color = NeonCyan,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.8.sp
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = report.environmentNature,
                                                    color = TextPrimary,
                                                    fontSize = 13.sp,
                                                    lineHeight = 18.sp
                                                )
                                            }
                                        }
                                    }

                                    if (report.unhealthyMaterials.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "UNHEALTHY MATERIALS DETECTED",
                                                color = BioAmber,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.6.sp
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                report.unhealthyMaterials.forEach { material ->
                                                    Surface(
                                                        color = BioAmber.copy(alpha = 0.16f),
                                                        shape = RoundedCornerShape(10.dp),
                                                        border = BorderStroke(1.dp, BioAmber.copy(alpha = 0.45f))
                                                    ) {
                                                        Text(
                                                            text = material,
                                                            color = TextPrimary,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (report.harmfulOrganisms.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "HARMFUL ORGANISMS & MICROORGANISMS",
                                                color = BioCoralRed,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.6.sp
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                report.harmfulOrganisms.forEach { organism ->
                                                    Surface(
                                                        color = BioCoralRed.copy(alpha = 0.16f),
                                                        shape = RoundedCornerShape(10.dp),
                                                        border = BorderStroke(1.dp, BioCoralRed.copy(alpha = 0.45f))
                                                    ) {
                                                        Text(
                                                            text = organism,
                                                            color = TextPrimary,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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

                    // Immediate Real-Time Suggestions Card
                    if (report.realTimeSuggestions.isNotEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CyberNavySurface.copy(alpha = 0.95f)),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.TipsAndUpdates, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Real-Time Suggestions",
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    report.realTimeSuggestions.forEach { tip ->
                                        Surface(
                                            color = CyberSlateSurface.copy(alpha = 0.7f),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 3.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Bolt,
                                                    contentDescription = null,
                                                    tint = NeonCyan,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = tip,
                                                    color = TextPrimary,
                                                    fontSize = 13.sp,
                                                    lineHeight = 18.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Microbial Breakdown Card with per-row meter & crisp percentage pills
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CyberNavySurface.copy(alpha = 0.95f)),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, CyberCardBorder.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Microbial & Particulate Breakdown",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                if (report.breakdown.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(18.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                    ) {
                                        report.breakdown.forEach { item ->
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .weight(item.percentage.coerceAtLeast(1f))
                                                    .background(item.color)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                }

                                report.breakdown.forEach { item ->
                                    val pct = item.percentage.roundToInt().coerceIn(0, 100)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 5.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .background(item.color, CircleShape)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = item.label,
                                                    color = TextPrimary,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Surface(
                                                color = item.color.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "$pct%",
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(CyberSlateSurface)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .fillMaxWidth((pct / 100f).coerceIn(0.03f, 1f))
                                                    .background(item.color)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Weekly Trend Graph with background tracks and bold value labels
                    if (report.weeklyTrend.isNotEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CyberNavySurface.copy(alpha = 0.95f)),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, CyberCardBorder.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Weekly Microbial Load Trend",
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Estimated contamination load over the past 7 days",
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        report.weeklyTrend.forEach { trend ->
                                            val barColor = when {
                                                trend.loadPercentage >= 65 -> BioCoralRed
                                                trend.loadPercentage >= 35 -> BioAmber
                                                else -> NeonCyan
                                            }
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Bottom,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = "${trend.loadPercentage}%",
                                                    color = TextPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    maxLines = 1
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .width(20.dp)
                                                        .height(92.dp)
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(CyberSlateSurface),
                                                    contentAlignment = Alignment.BottomCenter
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height((trend.loadPercentage.coerceIn(10, 100) * 0.92f).dp)
                                                            .clip(RoundedCornerShape(7.dp))
                                                            .background(
                                                                Brush.verticalGradient(
                                                                    listOf(barColor, barColor.copy(alpha = 0.45f))
                                                                )
                                                            )
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = trend.day,
                                                    color = SoftIceBlue,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 11.sp,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Possible Root Causes
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CyberNavySurface.copy(alpha = 0.95f)),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, CyberCardBorder.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.Warning, contentDescription = "Reasons", tint = BioAmber, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "Possible Root Causes", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                report.possibleReasons.forEach { reason ->
                                    Row(modifier = Modifier.padding(vertical = 4.dp)) {
                                        Text(text = "• ", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(text = reason, color = TextPrimary, fontSize = 14.sp, lineHeight = 20.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Interactive Cleaning Checklist & Maintenance Plan
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CyberNavySurface.copy(alpha = 0.95f)),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, CyberCardBorder.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.CleaningServices, contentDescription = "Clean", tint = BioEmerald, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "Actionable Cleaning Checklist", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                report.cleaningSuggestions.forEachIndexed { idx, suggestion ->
                                    val done = checkedSteps[idx] == true
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { checkedSteps[idx] = !done }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = done,
                                            onCheckedChange = { checkedSteps[idx] = it },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = BioEmerald,
                                                uncheckedColor = SoftIceBlue,
                                                checkmarkColor = Color.Black
                                            )
                                        )
                                        Text(
                                            text = suggestion,
                                            color = if (done) Color(0xFF64748B) else TextPrimary,
                                            fontSize = 14.sp,
                                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                                            lineHeight = 20.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = CyberCardBorder.copy(alpha = 0.55f))
                                Spacer(modifier = Modifier.height(12.dp))

                                Text(text = "Long-Term Maintenance Plan", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = report.maintenancePlan, color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                            }
                        }
                    }

                    // Navigation Actions
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRescan,
                                border = BorderStroke(1.dp, NeonCyan),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Rescan", color = NeonCyan, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onNavigateToHome,
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                            ) {
                                Text("Go to Home", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportMetricBadge(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CyberSlateSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, color = TextSecondary, fontSize = 11.sp, maxLines = 1)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                color = accent,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
