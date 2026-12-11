package com.example.microbedaily.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.microbedaily.data.ScanHistoryRepository
import com.example.microbedaily.data.ScanReport
import com.example.microbedaily.ui.components.BioAmbientBackground
import com.example.microbedaily.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviousDataScreen(
    onBackToHome: () -> Unit,
    onSelectReport: (ScanReport) -> Unit
) {
    val allReports = ScanHistoryRepository.getAllReports()
    val zones = remember(allReports) {
        listOf("All") + allReports.map { it.zone }.distinct()
    }
    var selectedZoneFilter by remember { mutableStateOf("All") }

    val filteredReports = remember(allReports, selectedZoneFilter) {
        if (selectedZoneFilter == "All") allReports else allReports.filter { it.zone == selectedZoneFilter }
    }
    val groupedReports = filteredReports.groupBy { it.zone }

    val safeCount = allReports.count { it.riskLevel == "Safe" }
    val moderateCount = allReports.count { it.riskLevel == "Moderate" }
    val harmfulCount = allReports.count { it.riskLevel == "Harmful" }

    val dateFormatter = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Previous Scanned Areas",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF061022))
            )
        },
        containerColor = DeepSpaceBg
    ) { paddingValues ->
        BioAmbientBackground(
            modifier = Modifier.padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // High-Visibility Risk Overview Strip
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HistorySummaryPill("Safe", safeCount, BioEmerald, Modifier.weight(1f))
                        HistorySummaryPill("Moderate", moderateCount, BioAmber, Modifier.weight(1f))
                        HistorySummaryPill("Harmful", harmfulCount, BioCoralRed, Modifier.weight(1f))
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Zone-Wise Historical Scan Analyses (${filteredReports.size})",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        zones.forEach { zone ->
                            val selected = selectedZoneFilter == zone
                            FilterChip(
                                selected = selected,
                                onClick = { selectedZoneFilter = zone },
                                label = { Text(zone, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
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

                if (groupedReports.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "No previous scan records found.", color = TextSecondary)
                        }
                    }
                } else {
                    groupedReports.forEach { (zone, reports) ->
                        item {
                            Text(
                                text = "Zone: $zone",
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                            )
                        }
                        items(reports, key = { "${it.zone}_${it.title}_${it.timestampMillis}" }) { report ->
                            val riskColor = when (report.riskLevel) {
                                "Harmful" -> BioCoralRed
                                "Moderate" -> BioAmber
                                else -> BioEmerald
                            }
                            val topFactor = report.breakdown.maxByOrNull { it.percentage }
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CyberNavySurface.copy(alpha = 0.95f)),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, riskColor.copy(alpha = 0.35f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectReport(report) }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = report.title,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 10.dp)
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                color = riskColor,
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Text(
                                                    text = report.riskLevel.uppercase(),
                                                    color = if (report.riskLevel == "Moderate") Color.Black else Color.White,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp
                                                )
                                            }
                                            IconButton(
                                                onClick = { ScanHistoryRepository.removeReport(report) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "Delete report",
                                                    tint = TextSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Confidence: ${report.confidence}% • ${report.analysisSource} • ${dateFormatter.format(Date(report.timestampMillis))}",
                                        color = SoftIceBlue,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    if (topFactor != null) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Primary reading: ${topFactor.label} (${topFactor.percentage.roundToInt()}%)",
                                            color = TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (report.breakdown.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                        ) {
                                            report.breakdown.forEach { b ->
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
        }
    }
}

@Composable
private fun HistorySummaryPill(
    label: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CyberNavySurface.copy(alpha = 0.95f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "$count", color = accent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(text = label, color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}
