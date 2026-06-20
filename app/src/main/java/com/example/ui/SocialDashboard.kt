package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GujaratiPostGeneration
import com.example.data.SocialMediaOutput

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialDashboard(
    viewModel: SocialViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val systemTopic by viewModel.currentInputTopic.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val historyList by viewModel.history.collectAsState()

    var showHistoryDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        containerColor = Color(0xFFF8F9FA),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Sleek Interface Styled Logo Container
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(Color(0xFF6750A4), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "✨",
                                fontSize = 18.sp
                            )
                        }
                        Column {
                            Text(
                                "ગુજરાતી AI",
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleMedium,
                                letterSpacing = (-0.5).sp,
                                color = Color(0xFF1C1B1F)
                            )
                            Text(
                                "CONTENT GENERATOR",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                color = Color(0xFF49454F)
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showHistoryDialog = true },
                        modifier = Modifier.testTag("history_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (historyList.isNotEmpty()) {
                                    Badge { Text(historyList.size.toString()) }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "View History"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White.copy(alpha = 0.8f),
                    titleContentColor = Color(0xFF1C1B1F)
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Main Content Area
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Topic/News Input Section
                item {
                    GeneratorInputCard(
                        inputText = systemTopic,
                        onValueChange = { viewModel.setInputTopic(it) },
                        isGenerating = uiState is UiState.Generating,
                        onGenerate = { viewModel.generateContent(systemTopic) },
                        onReset = { viewModel.resetState() }
                    )
                }

                // Sleek Theme: Render the active input topic if successful
                if (uiState is UiState.Success && systemTopic.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFFE8DEF8)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "INPUT TOPIC",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF6750A4),
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = systemTopic,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF1C1B1F)
                                )
                            }
                        }
                    }
                }

                // AI Response Section
                item {
                    when (val state = uiState) {
                        is UiState.Idle -> {
                            WelcomeHintView()
                        }
                        is UiState.Generating -> {
                            LoadingStateView()
                        }
                        is UiState.Success -> {
                            AnimatedVisibility(
                                visible = true,
                                enter = expandVertically() + fadeIn()
                            ) {
                                GeneratedOutputTabs(
                                    output = state.output,
                                    context = context
                                )
                            }
                        }
                        is UiState.Error -> {
                            ErrorStateView(
                                message = state.message,
                                onRetry = { viewModel.generateContent(systemTopic) }
                            )
                        }
                    }
                }
            }

            // Quick Info Banner / APK Security Warning
            SecurityDisclaimerView()
        }
    }

    // History Sheet
    if (showHistoryDialog) {
        HistoryBottomSheet(
            historyList = historyList,
            onDismiss = { showHistoryDialog = false },
            onSelect = { item ->
                viewModel.selectHistoryItem(item)
                showHistoryDialog = false
            },
            onDelete = { item ->
                viewModel.deleteHistoryItem(item.id)
            },
            onClearAll = {
                viewModel.clearAllHistory()
            }
        )
    }
}

@Composable
fun GeneratorInputCard(
    inputText: String,
    onValueChange: (String) -> Unit,
    isGenerating: Boolean,
    onGenerate: () -> Unit,
    onReset: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("generator_input_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "વિષય અથવા સમાચાર દાખલ કરો",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .testTag("topic_input"),
                placeholder = {
                    Text(
                        "દા.ત. સોશિયલ મીડિયા પર સેલ્ફીનો ટ્રેન્ડ અથવા કોઈ પણ લેટેસ્ટ ન્યૂઝ આર્ટિકલ...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                maxLines = 6
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (inputText.isNotEmpty() || isGenerating) {
                    OutlinedButton(
                        onClick = {
                            onValueChange("")
                            onReset()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("clear_button"),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isGenerating
                    ) {
                        Text("સાફ કરો")
                    }
                }

                Button(
                    onClick = onGenerate,
                    modifier = Modifier
                        .weight(2f)
                        .height(48.dp)
                        .testTag("submit_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    enabled = !isGenerating
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = if (isGenerating) "બનાવી રહ્યું છે..." else "ગુજરાતી પોસ્ટ બનાવો",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun WelcomeHintView() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(20.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(36.dp)
            )
        }

        Text(
            text = "નવું કન્ટેન્ટ જનરેટ કરો!",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = "કોઈપણ ટોપિક, પ્રશ્ન અથવા ન્યૂઝ અહીં લખો અને ઈન્સ્ટાગ્રામ માટે વાયરલ રીલ્સ, ગુજરાતી સુંદર પોસ્ટ્સ અને હેશટેગ્સ 1 સેકન્ડમાં મેળવો.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
            lineHeight = 20.sp
        )
    }
}

@Composable
fun LoadingStateView() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(48.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 4.dp
            )
            Text(
                text = "આર્ટિસ્ટિક લખાણ તૈયાર થઈ રહ્યું છે...",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Gemini AI ગુજરાતી સુપર આર્ટિસ્ટના વિચારોને વાયરલ ટ્રેન્ડ્સમાં કન્વર્ટ કરી રહ્યો છે, થોડીવાર રાહ જુઓ.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

@Composable
fun ErrorStateView(
    message: String,
    onRetry: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = "કોઈ સમસ્યા આવી છે!",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("ફરી પ્રયાસ કરો")
            }
        }
    }
}

@Composable
fun GeneratedOutputTabs(
    output: SocialMediaOutput,
    context: Context
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("રીલ (Reel) 🎥", "પોસ્ટ (Post) 📸", "ટોપિક SEO 🏷️")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("output_container"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clip(RoundedCornerShape(12.dp))
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    modifier = Modifier.testTag("tab_$index")
                ) {
                    Text(
                        text = title,
                        modifier = Modifier.padding(vertical = 12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> ReelViewCard(output.reel, context)
            1 -> PostViewCard(output.post, context)
            2 -> SeoViewCard(output.seo, context)
        }
    }
}

@Composable
fun ReelViewCard(
    reel: com.example.data.ReelOutput,
    context: Context
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Mock Phone Viewport of the Reel Draft
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFE1306C), // Instagram Pink/Magenta
                            Color(0xFF833AB4), // Instagram Purple
                            Color(0xFF405DE6)  // Instagram Blue
                        )
                    )
                )
                .padding(2.dp) // border effect
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF2D2A2E)) // Dark phone UI
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Reel Video Title / Overlay style
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(50.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = Color.LightGray,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            "Instagram Draft Pre-visualizer",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Badge(containerColor = Color(0xFFF3EDF7), contentColor = Color(0xFF6750A4)) {
                            Text("${reel.points.size} SLIDES", color = Color(0xFF6750A4), fontWeight = FontWeight.Bold, fontSize = 9.sp)
                        }
                        Badge(containerColor = Color.Red.copy(alpha = 0.8f)) {
                            Text("REEL", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                        }
                    }
                }

                // Visual Director Instruction
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF7F2FA))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "visual content idea for image",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6750A4),
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                        Text(
                            text = reel.image_direction,
                            color = Color(0xFF49454F),
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 16.sp
                        )
                    }
                }

                // Title
                Text(
                    text = reel.title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    lineHeight = 28.sp
                )

                // Reel Points
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    reel.points.forEachIndexed { index, point ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                                    .background(Color(0xFF6750A4), androidx.compose.foundation.shape.CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = point,
                                color = Color.White.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.bodyMedium,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                // Call to Action
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFE1306C))
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = reel.cta,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    val fullReelText = buildString {
                        append("🎥 REEL TITLE:\n${reel.title}\n\n")
                        append("💡 VISUAL IDEA:\n${reel.image_direction}\n\n")
                        append("📌 POINTS:\n")
                        reel.points.forEach { append("$it\n") }
                        append("\n📣 CTA: ${reel.cta}")
                    }
                    copyToClipboard(context, "Full Reel Draft", fullReelText)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("copy_reel_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("બધી ડિટેલ્સ કોપી કરો")
            }
        }
    }
}

@Composable
fun PostViewCard(
    post: com.example.data.PostOutput,
    context: Context
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Mock Instagram Post card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCAC4D0))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header of post
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(0xFFEADDFF), RoundedCornerShape(50.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "પો",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF6750A4)
                            )
                        }
                        Column {
                            Text(
                                "ગુજરાતી પોસ્ટ ડ્રાફ્ટ",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1C1B1F)
                            )
                            Text(
                                "Instagram Carousel Style",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF49454F)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = null,
                        tint = Color(0xFF49454F)
                    )
                }

                // Post Title
                Text(
                    text = post.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF6750A4),
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                // Divider
                HorizontalDivider(color = Color(0xFFF3EDF7))

                // Paragraph Text Box
                Text(
                    text = post.paragraph,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFF1C1B1F),
                    lineHeight = 24.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    val fullPostText = "📢 Title: ${post.title}\n\n✏️ Paragraph:\n${post.paragraph}"
                    copyToClipboard(context, "Post Draft", fullPostText)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("copy_post_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("પોસ્ટ વિગત કોપી કરો")
            }
        }
    }
}

@Composable
fun SeoViewCard(
    seo: com.example.data.SeoOutput,
    context: Context
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCAC4D0))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hashtags
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(20.dp)
                            .background(Color(0xFF6750A4), RoundedCornerShape(2.dp))
                    )
                    Text(
                        text = "હાશટેગ્સ (Hashtags) 🏷️",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1C1B1F)
                    )
                }

                // Tag layouts
                FlowRowLayout(
                    items = seo.hashtags,
                    itemColor = Color(0xFFF3EDF7),
                    itemTextColor = Color(0xFF49454F),
                    borderColor = Color(0xFFEADDFF)
                )

                HorizontalDivider(color = Color(0xFFF3EDF7))

                // Keywords
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(20.dp)
                            .background(Color(0xFFD0BCFF), RoundedCornerShape(2.dp))
                    )
                    Text(
                        text = "કીવર્ડ્સ (SEO Keywords) 🔑",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1C1B1F)
                    )
                }

                FlowRowLayout(
                    items = seo.keywords,
                    itemColor = Color(0xFFF3EDF7),
                    itemTextColor = Color(0xFF49454F),
                    borderColor = Color(0xFFEADDFF)
                )
            }
        }

        // Action buttons
        Button(
            onClick = {
                val fullSeoText = buildString {
                    append("🏷️ HASHTAGS:\n")
                    append(seo.hashtags.joinToString(" "))
                    append("\n\n🔑 KEYWORDS:\n")
                    append(seo.keywords.joinToString(", "))
                }
                copyToClipboard(context, "Seo Tags", fullSeoText)
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("copy_seo_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("ગ્રો ટૅગ્સ કોપી કરો")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlowRowLayout(
    items: List<String>,
    itemColor: Color,
    itemTextColor: Color,
    borderColor: Color? = null
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEach { item ->
            val boxModifier = if (borderColor != null) {
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(itemColor)
                    .border(1.dp, borderColor, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            } else {
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(itemColor)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            }
            Box(
                modifier = boxModifier
            ) {
                Text(
                    text = item,
                    color = itemTextColor,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun SecurityDisclaimerView() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "સુરક્ષા ચેતવણી: આ મોડેલ પ્રાયોગિક છે. API કીઓ આ એપ્લિકેશનમાં લોકલ સ્ટોરથી સુરક્ષિત ચાલે છે. તેને ક્યારેય જાહેરમાં શેર કરશો નહીં.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 14.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryBottomSheet(
    historyList: List<GujaratiPostGeneration>,
    onDismiss: () -> Unit,
    onSelect: (GujaratiPostGeneration) -> Unit,
    onDelete: (GujaratiPostGeneration) -> Unit,
    onClearAll: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp, start = 16.dp, end = 16.dp)
                .heightIn(max = 500.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "સાચવેલ કન્ટેન્ટ ઇતિહાસ",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (historyList.isNotEmpty()) {
                    TextButton(
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.Red),
                        onClick = onClearAll
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("બધું સાફ કરો")
                    }
                }
            }

            if (historyList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "હજી કોઈ ઇતિહાસ ઉપલબ્ધ નથી",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(historyList) { item ->
                        ListItem(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelect(item) }
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                            headlineContent = {
                                Text(
                                    text = item.topic,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            supportingContent = {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = item.reelTitle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            trailingContent = {
                                IconButton(onClick = { onDelete(item) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Item",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, text)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "ક્લિપબોર્ડ પર કોપી થઈ ગયું!", Toast.LENGTH_SHORT).show()
}
