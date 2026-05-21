package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.database.Affirmation
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.LuckyViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainContentScreen()
            }
        }
    }
}

enum class ActiveTab {
    TODAY, FAVORITES, SETTINGS
}

@Composable
fun MainContentScreen(viewModel: LuckyViewModel = viewModel()) {
    var selectedTab by remember { mutableStateOf(ActiveTab.TODAY) }
    val context = LocalContext.current

    // Observe state from ViewModel
    val todayAffirmation by viewModel.todayAffirmation.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()

    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val notifHour by viewModel.notifHour.collectAsStateWithLifecycle()
    val notifMinute by viewModel.notifMinute.collectAsStateWithLifecycle()

    // Dynamic Permission check for notifications (Android 13+)
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
        if (isGranted) {
            Toast.makeText(context, "Morning notifications enabled!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Permission denied. Daily forecasts will stay in-app.", Toast.LENGTH_LONG).show()
        }
    }

    // Immersive Dark Theme colors
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("main_scaffold"),
        bottomBar = {
            NavigationBar(
                modifier = Modifier
                    .border(BorderStroke(1.dp, Color(0x15FFFFFF)), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .navigationBarsPadding(),
                containerColor = Color(0xFF13151D),
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == ActiveTab.TODAY,
                    onClick = { selectedTab = ActiveTab.TODAY },
                    icon = { Icon(Icons.Default.Star, contentDescription = "Today") },
                    label = { Text("Today") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF818CF8),
                        selectedTextColor = Color(0xFF818CF8),
                        unselectedIconColor = Color(0xFF64748B),
                        unselectedTextColor = Color(0xFF64748B),
                        indicatorColor = Color(0x22818CF8)
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == ActiveTab.FAVORITES,
                    onClick = { selectedTab = ActiveTab.FAVORITES },
                    icon = { Icon(Icons.Default.Favorite, contentDescription = "Saved Blessings") },
                    label = { Text("Saved") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFFF43F5E),
                        selectedTextColor = Color(0xFFF43F5E),
                        unselectedIconColor = Color(0xFF64748B),
                        unselectedTextColor = Color(0xFF64748B),
                        indicatorColor = Color(0x22F43F5E)
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == ActiveTab.SETTINGS,
                    onClick = { selectedTab = ActiveTab.SETTINGS },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Alarm Settings") },
                    label = { Text("Scheduler") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFFFBBF24),
                        selectedTextColor = Color(0xFFFBBF24),
                        unselectedIconColor = Color(0xFF64748B),
                        unselectedTextColor = Color(0xFF64748B),
                        indicatorColor = Color(0x22FBBF24)
                    )
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F1117))
                .drawBehind {
                    // Top-Left Indigo Glow (bg-indigo-600/20 blur-[120px])
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x3D4F46E5), Color.Transparent),
                            center = Offset(size.width * -0.05f, size.height * -0.05f),
                            radius = size.maxDimension * 0.5f
                        ),
                        radius = size.maxDimension * 0.5f,
                        center = Offset(size.width * -0.05f, size.height * -0.05f)
                    )
                    // Top-Right Rose Glow (bg-rose-500/10 blur-[100px])
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x22F43F5E), Color.Transparent),
                            center = Offset(size.width * 1.05f, size.height * 0.25f),
                            radius = size.maxDimension * 0.55f
                        ),
                        radius = size.maxDimension * 0.55f,
                        center = Offset(size.width * 1.05f, size.height * 0.25f)
                    )
                    // Bottom-Left Amber Glow (bg-amber-400/10 blur-[80px])
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x1DFBBF24), Color.Transparent),
                            center = Offset(size.width * 0.25f, size.height * 1.02f),
                            radius = size.maxDimension * 0.45f
                        ),
                        radius = size.maxDimension * 0.45f,
                        center = Offset(size.width * 0.25f, size.height * 1.02f)
                    )
                }
                .padding(paddingValues)
        ) {
            when (selectedTab) {
                ActiveTab.TODAY -> {
                    TodayTabContent(
                        affirmation = todayAffirmation,
                        isGenerating = isGenerating,
                        errorMessage = errorMessage,
                        onFavoriteToggle = { viewModel.toggleFavorite(it) },
                        onRegenerate = { viewModel.forceGenerateNewTodayAffirmation() }
                    )
                }
                ActiveTab.FAVORITES -> {
                    FavoritesTabContent(
                        favorites = favorites,
                        onUnfavorite = { viewModel.toggleFavorite(it) }
                    )
                }
                ActiveTab.SETTINGS -> {
                    SchedulerTabContent(
                        notificationsEnabled = notificationsEnabled,
                        notifHour = notifHour,
                        notifMinute = notifMinute,
                        hasNotificationPermission = hasNotificationPermission,
                        onRequestPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onScheduleUpdate = { enabled, h, m ->
                            viewModel.updateNotificationSchedule(enabled, h, m)
                            if (enabled) {
                                Toast.makeText(context, String.format("Scheduled daily wish for %02d:%02d", h, m), Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Alarm notifications turned off", Toast.LENGTH_SHORT).show()
                            }
                        },
                        todayAffirmation = todayAffirmation
                    )
                }
            }
        }
    }
}

// --- Main Presentation Composable ---

@Composable
fun TodayTabContent(
    affirmation: Affirmation?,
    isGenerating: Boolean,
    errorMessage: String?,
    onFavoriteToggle: (Affirmation) -> Unit,
    onRegenerate: () -> Unit
) {
    val context = LocalContext.current
    var animatedProgress by remember { mutableStateOf(0f) }

    // Track dynamic circular meter animate expansion
    val currentLuckTarget = affirmation?.luckPercent?.toFloat() ?: 0f
    val animatedLuckPercent by animateFloatAsState(
        targetValue = currentLuckTarget,
        animationSpec = tween(durationMillis = 1500, easing = LinearEasing),
        label = "luck_meter"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("today_tab_column"),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(16.dp)
    ) {
        // Sunrise header layout
        item {
            SunriseHeaderVisual()
        }

        // Ambient System Notification warning (API Key missing)
        if (!errorMessage.isNullOrEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0x22818CF8)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0x44818CF8))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "System Note",
                            tint = Color(0xFF818CF8)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = errorMessage,
                            fontSize = 12.sp,
                            color = Color(0xFFC7D2FE),
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        // Circular Luck Progress Component
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .testTag("circular_meter_box"),
                contentAlignment = Alignment.Center
            ) {
                // Background Glow with Indigo Tint
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color(0x1F818CF8),
                        radius = size.minDimension / 2.2f,
                        center = center
                    )
                }

                // Smooth Vector Ring
                Canvas(modifier = Modifier.size(160.dp)) {
                    // Static gray overlay
                    drawArc(
                        color = Color(0x1AFFFFFF),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Magic glowing active sweep
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(Color(0xFF818CF8), Color(0xFFF43F5E), Color(0xFFFBBF24), Color(0xFF818CF8))
                        ),
                        startAngle = 135f,
                        sweepAngle = (animatedLuckPercent / 100f) * 270f,
                        useCenter = false,
                        style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${animatedLuckPercent.toInt()}%",
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Luck Index",
                        fontSize = 14.sp,
                        color = Color(0xFF94A3B8),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (affirmation != null) {
            // Lucky Attributes (Color, Numbers, hours)
            item {
                Text(
                    text = "Aura's Morning Alignment Guidance",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFE2E8F0),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AttributeItemCard(
                        modifier = Modifier.weight(1f),
                        title = "Lucky Hour",
                        value = affirmation.luckyHour,
                        icon = Icons.Default.DateRange,
                        accentColor = Color(0xFF818CF8)
                    )
                    AttributeItemCard(
                        modifier = Modifier.weight(1f),
                        title = "Lucky Number",
                        value = affirmation.luckyNumber.toString(),
                        icon = Icons.Default.Star,
                        accentColor = Color(0xFFF43F5E)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val contextColor = rememberMappedColor(affirmation.luckyColor)
                    
                    AttributeItemCard(
                        modifier = Modifier.weight(1f),
                        title = "Lucky Color",
                        value = affirmation.luckyColor,
                        colorCircleOverride = contextColor,
                        accentColor = contextColor
                    )
                    AttributeItemCard(
                        modifier = Modifier.weight(1f),
                        title = "Blessing Date",
                        value = affirmation.dateString,
                        icon = Icons.Default.Home,
                        accentColor = Color(0xFF10B981)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Morning Blessings Text Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                        .testTag("today_message_card"),
                    border = BorderStroke(1.dp, Color(0x1CFFFFFF)),
                    colors = CardDefaults.cardColors(containerColor = Color(0x0EFFFFFF)),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Today's Golden Affirmation",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFBBF24),
                                letterSpacing = 1.sp
                            )
                            IconButton(onClick = { onFavoriteToggle(affirmation) }) {
                                Icon(
                                    imageVector = if (affirmation.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Save Affirmation",
                                    tint = if (affirmation.isFavorite) Color(0xFFF43F5E) else Color(0xFF94A3B8)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "“${affirmation.text}”",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontStyle = FontStyle.Italic,
                            textAlign = TextAlign.Center,
                            color = Color.White,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = Color(0x1CFFFFFF), thickness = 1.dp)
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0x14FFFFFF), RoundedCornerShape(12.dp))
                                .border(BorderStroke(1.dp, Color(0x10FFFFFF)), RoundedCornerShape(12.dp))
                                .padding(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = "Daily wish",
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = affirmation.luckyWish,
                                fontSize = 13.sp,
                                color = Color(0xFFE2E8F0),
                                lineHeight = 18.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val sendIntent: Intent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "My affirmation today: \"${affirmation.text}\"\nLucky wish: ${affirmation.luckyWish}\nMay you have a lucky day as well!"
                                    )
                                    type = "text/plain"
                                }
                                val shareIntent = Intent.createChooser(sendIntent, "Share Morning Vibe")
                                context.startActivity(shareIntent)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                        ) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = "Share",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Share Warm Affirmation", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Awaken New Luck CTA
        item {
            Spacer(modifier = Modifier.height(12.dp))
            if (isGenerating) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(16.dp)
                ) {
                    CircularProgressIndicator(color = Color(0xFF818CF8))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Aligning morning sunwaves...",
                        fontSize = 13.sp,
                        color = Color(0xFF94A3B8),
                        fontStyle = FontStyle.Italic
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onRegenerate,
                    modifier = Modifier
                        .fillMaxWidth(0.8f)
                        .padding(bottom = 16.dp)
                        .testTag("regenerate_button"),
                    border = BorderStroke(1.2.dp, Color(0xFF818CF8)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC7D2FE)),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Regenerate")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Awaken New Daily Vibe", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SunriseHeaderVisual() {
    val todayStringFormatted = remember { 
        SimpleDateFormat("EEEE, MMM dd", Locale.getDefault()).format(Date()) 
    }
    
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(vertical = 12.dp)
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
        val glowScale by infiniteTransition.animateFloat(
            initialValue = 0.95f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )

        // Upper Tracking uppercase date tag
        Text(
            text = todayStringFormatted.uppercase(Locale.getDefault()),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF818CF8),
            letterSpacing = 2.sp,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        Box(
            modifier = Modifier
                .size(72.dp)
                .rotate(30f)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x3DFBBF24), Color(0x00FBBF24))
                        ),
                        radius = size.maxDimension * glowScale
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            // Visual Sun shape using canvas
            Canvas(modifier = Modifier.size(48.dp)) {
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFF97316), Color(0xFFFBBF24))
                    ),
                    radius = size.minDimension / 2.2f
                )
            }
            Icon(
                imageVector = Icons.Default.Add, // representation of sunrise spark
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Daily Luck & Affirmations",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Rise above, step in luck, affirm your potential.",
            fontSize = 12.sp,
            color = Color(0xFF94A3B8),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun AttributeItemCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    colorCircleOverride: Color? = null,
    accentColor: Color
) {
    Card(
        modifier = modifier
            .border(BorderStroke(1.dp, Color(0x15FFFFFF)), RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0x0CFFFFFF)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                if (colorCircleOverride != null) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(colorCircleOverride)
                    )
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8),
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = value,
                    fontSize = 13.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun rememberMappedColor(colorName: String): Color {
    val cleaned = colorName.lowercase(Locale.getDefault())
    return remember(colorName) {
        when {
            cleaned.contains("gold") -> Color(0xFFD4AC0D)
            cleaned.contains("yellow") -> Color(0xFFF1C40F)
            cleaned.contains("peach") -> Color(0xFFF5B041)
            cleaned.contains("orange") -> Color(0xFFE59866)
            cleaned.contains("azure") || cleaned.contains("sky") || cleaned.contains("blue") -> Color(0xFF3498DB)
            cleaned.contains("emerald") || cleaned.contains("green") -> Color(0xFF2ECC71)
            cleaned.contains("lavender") || cleaned.contains("purple") -> Color(0xFFBB8FCE)
            cleaned.contains("pink") -> Color(0xFFF1948A)
            cleaned.contains("teal") -> Color(0xFF1ABC9C)
            else -> Color(0xFFE59866) // Amber warm fallback
        }
    }
}

// --- Favorites Presentation Composable ---

@Composable
fun FavoritesTabContent(
    favorites: List<Affirmation>,
    onUnfavorite: (Affirmation) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("favorites_column")
    ) {
        Text(
            text = "Your Saved Blessings",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        if (favorites.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.FavoriteBorder,
                        contentDescription = "Empty Favorites",
                        tint = Color(0xFF475569),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No saved affirmations yet.",
                        fontSize = 15.sp,
                        color = Color(0xFF94A3B8),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Tap the heart on today's blessing to preserve it here!",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(favorites, key = { it.id }) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth(),
                        border = BorderStroke(1.dp, Color(0x15FFFFFF)),
                        colors = CardDefaults.cardColors(containerColor = Color(0x0CFFFFFF)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.dateString,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFDA4AF)
                                )
                                IconButton(
                                    onClick = { onUnfavorite(item) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = "Unsave",
                                        tint = Color(0xFFF43F5E),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "“${item.text}”",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontStyle = FontStyle.Italic,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0x14FFFFFF), RoundedCornerShape(8.dp))
                                    .border(BorderStroke(1.dp, Color(0x10FFFFFF)), RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "Luck info",
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Luck forecast index was ${item.luckPercent}%. ${item.luckyWish}",
                                    fontSize = 11.sp,
                                    color = Color(0xFFCBD5E1),
                                    lineHeight = 15.sp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- Alarm Scheduler Composable ---

@Composable
fun SchedulerTabContent(
    notificationsEnabled: Boolean,
    notifHour: Int,
    notifMinute: Int,
    hasNotificationPermission: Boolean,
    onRequestPermission: () -> Unit,
    onScheduleUpdate: (Boolean, Int, Int) -> Unit,
    todayAffirmation: Affirmation?
) {
    val context = LocalContext.current
    var selectedHour by remember { mutableStateOf(notifHour) }
    var selectedMinute by remember { mutableStateOf(notifMinute) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("scheduler_settings_column")
    ) {
        Text(
            text = "Morning Blessing Scheduler",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = "Wish yourself a lucky day every morning on autopilot without opening the app.",
            fontSize = 12.sp,
            color = Color(0xFF94A3B8),
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Permission Card block for API 33+
        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0x22F43F5E)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0x44F43F5E))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Notification Permissions Required",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFDA4AF),
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Android needs your permission to push affirmations and notifications when the morning alarm triggers.",
                        fontSize = 12.sp,
                        color = Color(0xFFFECDD3),
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onRequestPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF43F5E)),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Grant Permission", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            border = BorderStroke(1.dp, Color(0x15FFFFFF)),
            colors = CardDefaults.cardColors(containerColor = Color(0x0CFFFFFF)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Daily Blessing Alarm",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (notificationsEnabled) "Wake up with luck" else "Alarms are off",
                            fontSize = 12.sp,
                            color = if (notificationsEnabled) Color(0xFF10B981) else Color(0xFF64748B)
                        )
                    }
                    Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = { isChecked ->
                            if (isChecked && !hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                onRequestPermission()
                            } else {
                                onScheduleUpdate(isChecked, selectedHour, selectedMinute)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF818CF8),
                            uncheckedThumbColor = Color(0xFF94A3B8),
                            uncheckedTrackColor = Color(0x33FFFFFF)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color(0x10FFFFFF))
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Pick Your Morning Hour",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF94A3B8),
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                // High visual scroll wheel representation using modern chips row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hour", fontSize = 11.sp, color = Color(0xFF64748B))
                        Spacer(modifier = Modifier.height(4.dp))
                        ScrollSelectorRow(
                            range = 5..11, // Standard dynamic morning hours
                            selected = selectedHour,
                            onSelected = {
                                selectedHour = it
                                if (notificationsEnabled) {
                                    onScheduleUpdate(true, selectedHour, selectedMinute)
                                }
                            },
                            suffix = " AM"
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text("Minute", fontSize = 11.sp, color = Color(0xFF64748B))
                        Spacer(modifier = Modifier.height(4.dp))
                        ScrollSelectorRow(
                            range = listOf(0, 15, 30, 45), // incremental clean intervals
                            selected = selectedMinute,
                            onSelected = {
                                selectedMinute = it
                                if (notificationsEnabled) {
                                    onScheduleUpdate(true, selectedHour, selectedMinute)
                                }
                            },
                            suffix = "m"
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Diagnostic quick test notifier module
        Card(
            modifier = Modifier
                .fillMaxWidth(),
            border = BorderStroke(1.dp, Color(0x15FFFFFF)),
            colors = CardDefaults.cardColors(containerColor = Color(0x0CFFFFFF)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Verify System & Send Now 🔔",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color.White
                )
                Text(
                    text = "Trigger an instant local notification right now containing today's positive blessing to mock morning testing.",
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8),
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                Button(
                    onClick = {
                        val receiverIntent = Intent(context, com.example.receiver.DailyReceiver::class.java)
                        context.sendBroadcast(receiverIntent)
                        Toast.makeText(context, "Mock Sunrise Blessing Sent! Check your notification shelf 🌅", Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text("Deliver Instant Blessing 🌅", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun ScrollSelectorRow(
    range: List<Int>,
    selected: Int,
    onSelected: (Int) -> Unit,
    suffix: String = ""
) {
    ScrollSelectorRowGeneric(
        itemsSet = range,
        selected = selected,
        onSelected = onSelected,
        labelFormat = { "$it$suffix" }
    )
}

@Composable
fun ScrollSelectorRow(
    range: IntRange,
    selected: Int,
    onSelected: (Int) -> Unit,
    suffix: String = ""
) {
    ScrollSelectorRowGeneric(
        itemsSet = range.toList(),
        selected = selected,
        onSelected = onSelected,
        labelFormat = { String.format("%02d$suffix", it) }
    )
}

@Composable
fun <T> ScrollSelectorRowGeneric(
    itemsSet: List<T>,
    selected: T,
    onSelected: (T) -> Unit,
    labelFormat: (T) -> String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0x15FFFFFF), RoundedCornerShape(8.dp))
            .background(Color(0x0CFFFFFF), RoundedCornerShape(8.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        itemsSet.forEach { item ->
            val isSelected = selected == item
            val chipBg by animateColorAsState(if (isSelected) Color(0xFF818CF8) else Color.Transparent)
            val chipText by animateColorAsState(if (isSelected) Color.White else Color(0xFF94A3B8))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(chipBg)
                    .clickable { onSelected(item) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelFormat(item),
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = chipText
                )
            }
        }
    }
}
