package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CommunityEntity
import com.example.data.MessageEntity
import com.example.data.PostEntity
import com.example.data.UserEntity
import com.example.ui.theme.*
import kotlinx.coroutines.launch

// ==========================================
// Primary Theme & Background Glass Frame
// ==========================================

@Composable
fun MoodSpaceAppFrame(
    viewModel: MoodSpaceViewModel = viewModel(),
    content: @Composable (PaddingValues) -> Unit
) {
    val activeTheme by viewModel.activeProfileTheme.collectAsState()
    
    // Gradient backdrops representing active profile themes
    val themeBrush = when (activeTheme) {
        "deep_cosmic" -> Brush.linearGradient(
            colors = listOf(Color(0xFF020210), Color(0xFF0F0522), Color(0xFF1D031D)),
            start = Offset(0f, 0f),
            end = Offset(1000f, 1500f)
        )
        "sunset_pulse" -> Brush.linearGradient(
            colors = listOf(Color(0xFF08020D), Color(0xFF220813), Color(0xFF3F0B1B)),
            start = Offset(0f, 0f),
            end = Offset(1000f, 1500f)
        )
        "forest_zen" -> Brush.linearGradient(
            colors = listOf(Color(0xFF010609), Color(0xFF051710), Color(0xFF0C2411)),
            start = Offset(0f, 0f),
            end = Offset(1000f, 1500f)
        )
        else -> Brush.linearGradient( // space_neon
            colors = listOf(Color(0xFF030712), Color(0xFF0D0E25), Color(0xFF1E1B4B)),
            start = Offset(0f, 0f),
            end = Offset(1000f, 1500f)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A12)) // Immersive UI central canvas base background color
    ) {
        // Draw the subtle top-left and bottom-right radial glow backdrops + cyber grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top-left purple-600/10 gradient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x269333EA), Color.Transparent),
                    center = Offset(0f, 0f),
                    radius = size.width * 0.9f
                ),
                radius = size.width * 0.9f,
                center = Offset(0f, 0f)
            )

            // Bottom-right blue-600/10 gradient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x262563EB), Color.Transparent),
                    center = Offset(size.width, size.height),
                    radius = size.width * 0.9f
                ),
                radius = size.width * 0.9f,
                center = Offset(size.width, size.height)
            )

            // Aesthetic Grid Patterns drawing subtle cyber ticks
            val columns = 10
            val rows = 15
            val colSpacing = size.width / columns
            val rowSpacing = size.height / rows
            for (i in 1..columns) {
                for (j in 1..rows) {
                    drawCircle(
                        color = Color(0x068B5CF6),
                        radius = 2.dp.toPx(),
                        center = Offset(i * colSpacing, j * rowSpacing)
                    )
                }
            }
        }
        
        Scaffold(
            containerColor = Color.Transparent,
            modifier = Modifier.fillMaxSize(),
            content = content
        )
    }
}

// ==========================================
// Root Layout Router & Main App Body
// ==========================================

@Composable
fun MoodSpaceAppContent(viewModel: MoodSpaceViewModel = viewModel()) {
    val screenId by viewModel.activeScreenId.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val notificationList by viewModel.notifications.collectAsState()
    
    var showNotificationDrawer by remember { mutableStateOf(false) }

    MoodSpaceAppFrame(viewModel) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (screenId != "onboarding" && screenId != "auth") 80.dp else 0.dp)
        ) {
            
            // Screen switching logic
            Crossfade(targetState = screenId, label = "ScreenTransition") { targetScreen ->
                when (targetScreen) {
                    "onboarding" -> OnboardingScreen(viewModel)
                    "auth" -> CustomAuthScreen(viewModel)
                    "feed" -> FeedScreen(innerPadding, viewModel)
                    "explore" -> ExploreScreen(innerPadding, viewModel)
                    "chat" -> ChatDirectoryScreen(innerPadding, viewModel)
                    "active_chat" -> ActiveChatScreen(innerPadding, viewModel)
                    "profile" -> ProfileScreen(innerPadding, viewModel)
                    "admin" -> AdminPanelScreen(innerPadding, viewModel)
                }
            }

            // Notifications Overlay Panel / Toast Banner
            if (showNotificationDrawer) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x73000000))
                        .clickable { showNotificationDrawer = false }
                        .padding(horizontal = 20.dp, vertical = 76.dp),
                    contentAlignment = Alignment.TopEnd
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .wrapContentHeight()
                            .clickable(enabled = false) {},
                        colors = CardDefaults.cardColors(containerColor = CyberSlate.copy(alpha = 0.95f)),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Mood Signals", style = Typography.titleMedium, color = TextPrimary)
                                IconButton(onClick = { viewModel.clearNotifications() }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(20.dp))
                                }
                            }
                            HorizontalDivider(color = GridBorder, modifier = Modifier.padding(vertical = 8.dp))
                            
                            if (notificationList.isEmpty()) {
                                Text("No new signals. Deep space is silent.", style = Typography.bodyMedium, color = TextMuted, modifier = Modifier.padding(vertical = 12.dp))
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 300.dp)) {
                                    items(notificationList) { signal ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.Top,
                                            modifier = Modifier.fillMaxWidth().background(Color(0x1F8B5CF6), RoundedCornerShape(8.dp)).padding(8.dp)
                                        ) {
                                            Text("💫", fontSize = 14.sp)
                                            Text(signal, style = Typography.bodyMedium, color = TextPrimary, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Standard Header TopBar Overlay
            if (screenId != "onboarding" && screenId != "auth") {
                GlassHeader(
                    onNotificationClick = { showNotificationDrawer = !showNotificationDrawer },
                    onAdminClick = { viewModel.setNavigation("admin") },
                    isAdminActive = screenId == "admin",
                    viewModel = viewModel
                )
            }

            // Bottom Floating Glass Dock
            if (screenId != "onboarding" && screenId != "auth") {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp)
                ) {
                    BottomFloatingDock(
                        currentScreenId = if (screenId == "active_chat") "chat" else screenId,
                        onNavigate = { viewModel.setNavigation(it) }
                    )
                }
            }
        }
    }
}

// ==========================================
// Header Component (Glassmorphism + Logo)
// ==========================================

@Composable
fun GlassHeader(
    onNotificationClick: () -> Unit,
    onAdminClick: () -> Unit,
    isAdminActive: Boolean,
    viewModel: MoodSpaceViewModel
) {
    val activeCommunityOptional by viewModel.activeCommunityId.collectAsState()
    val communities by viewModel.communities.collectAsState()
    
    val title = if (activeCommunityOptional != null && activeCommunityOptional != 0) {
        communities.find { it.id == activeCommunityOptional }?.name ?: "MoodSpace"
    } else {
        "MoodSpace"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .background(GlassyHeader, RoundedCornerShape(24.dp))
            .border(BorderStroke(0.5.dp, GridBorder), RoundedCornerShape(24.dp))
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (activeCommunityOptional != null) {
                    IconButton(onClick = { viewModel.selectCommunity(null) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back home", tint = NeonPurple)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                
                val labelGradient = Brush.linearGradient(
                    colors = listOf(Color(0xFFC084FC), Color(0xFF60A5FA)) // purple-400 to blue-400
                )
                Column {
                    Text(
                        text = title,
                        style = Typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            brush = if (title == "MoodSpace") labelGradient else null,
                            letterSpacing = (-0.5).sp
                        ),
                        color = if (title == "MoodSpace") Color.Unspecified else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    if (title == "MoodSpace") {
                        Text(
                            text = "LATE NIGHT THOUGHTS ACTIVE",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp,
                            color = Color(0xCCB882FC) // purple-400/80
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                // Admin peek
                IconButton(
                    onClick = onAdminClick,
                    modifier = Modifier
                        .size(38.dp)
                        .background(if (isAdminActive) NeonPurple.copy(alpha = 0.3f) else Color.Transparent, CircleShape)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = "Admin Area", tint = if (isAdminActive) NeonPurple else TextSecondary)
                }

                // Alert notification
                IconButton(onClick = onNotificationClick, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Default.Notifications, contentDescription = "Alert Signals", tint = TextPrimary)
                }
            }
        }
    }
}

// ==========================================
// Custom Floating Navigation Bar
// ==========================================

@Composable
fun BottomFloatingDock(
    currentScreenId: String,
    onNavigate: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .navigationBarsPadding() // Notch safety layout rules
            .width(310.dp)
            .height(64.dp)
            .background(Color(0x0DFFFFFF), RoundedCornerShape(32.dp))
            .border(BorderStroke(1.dp, Color(0x1AFFFFFF)), RoundedCornerShape(32.dp))
            .padding(horizontal = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val items = listOf(
                Triple("feed", Icons.Default.Home, "Feed"),
                Triple("explore", Icons.Default.Search, "Explore"),
                Triple("chat", Icons.Default.Email, "Chats"),
                Triple("profile", Icons.Default.Person, "Profile")
            )

            items.forEach { (screenId, icon, label) ->
                val isActive = currentScreenId == screenId
                val iconTint by animateColorAsState(if (isActive) Color(0xFFA78BFA) else Color(0xFF94A3B8), label = "tint")
                val indicatorAlpha by animateFloatAsState(if (isActive) 0.15f else 0f, label = "indicator")

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF8B5CF6).copy(alpha = indicatorAlpha))
                        .clickable { onNavigate(screenId) }
                        .testTag("nav_${screenId}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

// ==========================================
// ONBOARDING SCREEN
// ==========================================

@Composable
fun OnboardingScreen(viewModel: MoodSpaceViewModel) {
    val isLoggingIn by viewModel.isAuthenticating.collectAsState()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceAround
    ) {
        
        // Futuristic Starfield/Nebula Header
        Box(
            modifier = Modifier
                .size(240.dp)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(NeonPurple.copy(alpha = 0.4f), Color.Transparent),
                            center = center,
                            radius = size.width / 2
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(CyberBlue.copy(alpha = 0.3f), Color.Transparent),
                            center = Offset(center.x - 30.dp.toPx(), center.y + 20.dp.toPx()),
                            radius = size.width / 2.2f
                        )
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "🌀",
                    fontSize = 72.sp,
                    modifier = Modifier.graphicsLayer {
                        // Soft slow rotation simulation is beautiful
                        rotationZ = 12f
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "MoodSpace",
                    style = Typography.displayMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Vibe safely inside the mist.",
                style = Typography.titleMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "A safe, decentralized-feel lounge for Gen Z. Share unedited confessions, audio thoughts, connect in late-night comunidades, and analyze your headspace.",
                style = Typography.bodyMedium,
                color = TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isLoggingIn) {
                CircularProgressIndicator(color = NeonPurple)
                Text("Syncing secure Keys...", style = Typography.labelSmall, color = TextSecondary)
            } else {
                Button(
                    onClick = { viewModel.handleOneClickGoogleAuth() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("google_auth_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("👾", fontSize = 18.sp)
                        Text("One-Click Google Sync", style = Typography.titleMedium, color = Color.White)
                    }
                }

                OutlinedButton(
                    onClick = { viewModel.setNavigation("auth") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Construct Custom Identity", style = Typography.titleMedium)
                }
            }
        }
    }
}

// ==========================================
// REGISTER/CUSTOM LOGIN SCREEN
// ==========================================

@Composable
fun CustomAuthScreen(viewModel: MoodSpaceViewModel) {
    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("Tuned to rainy cyber chords.") }
    var avatarIdx by remember { mutableStateOf(1) }
    
    val isLoggingIn by viewModel.isAuthenticating.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.setNavigation("onboarding") }) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Text("Digitize Profile", style = Typography.displayMedium, color = TextPrimary)
        }

        // Avatar selector
        Text("SELECT CYBER AVATAR ELEMENT", style = Typography.labelSmall, color = TextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val avatars = listOf(
                Pair(1, "🛸"),
                Pair(2, "🧸"),
                Pair(3, "🥀"),
                Pair(4, "🪐"),
                Pair(5, "⚡")
            )
            avatars.forEach { (idx, emo) ->
                val isSelected = avatarIdx == idx
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) NeonPurple else GlassyCard)
                        .border(BorderStroke(1.dp, if (isSelected) NeonPurple else GridBorder), CircleShape)
                        .clickable { avatarIdx = idx },
                    contentAlignment = Alignment.Center
                ) {
                    Text(emo, fontSize = 24.sp)
                }
            }
        }

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Secure Email Sync", color = TextSecondary) },
            textStyle = TextStyle(color = Color.White),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonPurple,
                unfocusedBorderColor = GridBorder
            )
        )

        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Cosmic Nickname", color = TextSecondary) },
            textStyle = TextStyle(color = Color.White),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonPurple,
                unfocusedBorderColor = GridBorder
            )
        )

        OutlinedTextField(
            value = bio,
            onValueChange = { bio = it },
            label = { Text("Biographical Wave", color = TextSecondary) },
            textStyle = TextStyle(color = Color.White),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonPurple,
                unfocusedBorderColor = GridBorder
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (isLoggingIn) {
            CircularProgressIndicator(color = NeonPurple)
        } else {
            Button(
                onClick = {
                    viewModel.handleCustomAuth(
                        email = email,
                        username = username,
                        avatar = "avatar_$avatarIdx",
                        bio = bio
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Compile Profile Sync", style = Typography.titleMedium, color = Color.White)
            }
        }
    }
}

// ==========================================
// FEED SCREEN (Moods, Post, Items)
// ==========================================

@Composable
fun FeedScreen(innerPadding: PaddingValues, viewModel: MoodSpaceViewModel) {
    val posts by viewModel.allPosts.collectAsState()
    val feedFilter by viewModel.selectedFeedMood.collectAsState()
    val activeCommunityOptional by viewModel.activeCommunityId.collectAsState()
    val joinedCommunityIds by viewModel.joinedCommunityIds.collectAsState()
    
    var showDraftModal by remember { mutableStateOf(false) }

    // Header Offset Safe Padding
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 70.dp)
    ) {
        
        // Horizontal Scroll Filter Chips
        MoodScrollFilters(
            selectedMood = feedFilter,
            onMoodSelect = { viewModel.setFeedMoodFilter(it) }
        )

        // Sub-community banner if focused in Lounge
        if (activeCommunityOptional != null && activeCommunityOptional != 0) {
            val isMember = joinedCommunityIds.contains(activeCommunityOptional!!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .background(GlassyCard, RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Active Lounge Room", style = Typography.labelSmall, color = TextSecondary)
                        Text(
                            "Share thoughts contextually inside this channel.",
                            style = Typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                    Button(
                        onClick = { viewModel.toggleCommunitySubscription(activeCommunityOptional!!) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isMember) CyberSlate else NeonPurple
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(if (isMember) "Sync Joined" else "Join Room", fontSize = 11.sp)
                    }
                }
            }
        }

        // Custom list item drawer
        val filteredPosts = posts.filter { post ->
            val matchMood = feedFilter == "ALL" || post.moodTag.lowercase() == feedFilter.lowercase()
            val matchCommunity = activeCommunityOptional == null || post.communityId == activeCommunityOptional
            matchMood && matchCommunity
        }

        Box(modifier = Modifier.fillMaxSize()) {
            if (filteredPosts.isEmpty()) {
                EmptyFeedState()
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 90.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    items(filteredPosts) { post ->
                        PostCard(post = post, viewModel = viewModel)
                    }
                }
            }

            // Quick Floating Action Button for Entry Creation
            FloatingActionButton(
                onClick = { showDraftModal = true },
                containerColor = NeonPurple,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 24.dp, end = 24.dp)
                    .testTag("create_post_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Write a feeling", modifier = Modifier.size(28.dp))
            }
        }
    }

    if (showDraftModal) {
        CreatePostGlassModal(
            viewModel = viewModel,
            onDismiss = { showDraftModal = false }
        )
    }
}

// ==========================================
// Filter Chips Scroll Area
// ==========================================

@Composable
fun MoodScrollFilters(
    selectedMood: String,
    onMoodSelect: (String) -> Unit
) {
    val moods = listOf(
        Pair("ALL", "🪐"),
        Pair("Happy", "☀️"),
        Pair("Lonely", "🥀"),
        Pair("Motivated", "⚡"),
        Pair("Sad", "🌧️"),
        Pair("Excited", "🔥"),
        Pair("Stressed", "😵"),
        Pair("Confused", "🌀"),
        Pair("Calm", "🍃")
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        moods.forEach { (mood, icon) ->
            val isSelected = selectedMood.lowercase() == mood.lowercase()
            val bgCol by animateColorAsState(if (isSelected) Color(0xFF9333EA) else Color(0x0DFFFFFF), label = "chip_bg")
            val borderCol = if (isSelected) Color(0xFFA78BFA) else Color(0x1AFFFFFF)
            val textColor = if (isSelected) Color.White else Color(0xFF94A3B8)

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(bgCol)
                    .border(BorderStroke(1.dp, borderCol), CircleShape)
                    .clickable { onMoodSelect(mood) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("mood_chip_$mood")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(icon, fontSize = 14.sp)
                    Text(
                        text = mood,
                        style = Typography.labelLarge,
                        color = textColor
                    )
                }
            }
        }
    }
}

// ==========================================
// EMPTY FEED COMPANION
// ==========================================

@Composable
fun EmptyFeedState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("🌌", fontSize = 54.sp)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            "Headspace is quiet.",
            style = Typography.titleMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Be the first star to ignite the sky. Select another mood, change lounges or click the write key to post.",
            style = Typography.bodyMedium,
            color = TextMuted,
            textAlign = TextAlign.Center
        )
    }
}

// ==========================================
// PRECISE HIGH-FIDELITY POST VIEW
// ==========================================

@Composable
fun PostCard(post: PostEntity, viewModel: MoodSpaceViewModel) {
    val playingPostId by viewModel.playingPostId.collectAsState()
    val playingProgress by viewModel.playerProgress.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val isPlaying = playingPostId == post.id
    
    var showActionSheet by remember { mutableStateOf(false) }

    // Generative abstract avatar colors
    val avatarBg = when (post.userAvatarSeed) {
        "avatar_1" -> NeonPurple
        "avatar_2" -> CyberBlue
        "avatar_3" -> ElectricIndigo
        "avatar_4" -> NeonTeal
        "avatar_5" -> SweetPink
        else -> TextMuted // Ghost anonymous
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("post_card_${post.id}"),
        colors = CardDefaults.cardColors(containerColor = Color(0x0DFFFFFF)), // bg-white/5
        shape = RoundedCornerShape(32.dp), // rounded-[2rem]
        border = BorderStroke(1.dp, Color(0x1AFFFFFF)) // border-white/10
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            
            // Post Head
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(avatarBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (post.isAnonymous) "👤" else post.username.take(1).uppercase(),
                            color = Color.White,
                            style = Typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (post.isAnonymous) "Ghost Confession" else post.username,
                            color = TextPrimary,
                            style = Typography.titleMedium
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Mood: ${post.moodTag} ${post.emoji}",
                                color = NeonPurple,
                                style = Typography.labelSmall
                            )
                            Text("•", color = TextMuted, fontSize = 10.sp)
                            Text(
                                text = "Just now", // Demo simplified time
                                color = TextMuted,
                                style = Typography.labelSmall
                            )
                        }
                    }
                }

                // Drop down contextual reports or safety triggers
                IconButton(onClick = { showActionSheet = !showActionSheet }) {
                    Icon(Icons.Default.Close, contentDescription = "Moderate", tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Post content
            Text(
                text = post.content,
                color = TextPrimary,
                style = Typography.bodyLarge
            )

            // Voice Feelings audio player widget if configured [audioDurationSec > 0]
            if (post.audioDurationSec > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x33000000), RoundedCornerShape(16.dp)) // bg-black/20
                        .border(BorderStroke(0.5.dp, Color(0x0DFFFFFF)), RoundedCornerShape(16.dp)) // border-white/5
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(
                        onClick = { viewModel.toggleVoicePlayback(post.id) },
                        modifier = Modifier
                            .size(38.dp)
                            .background(Color.White, CircleShape) // bg-white contrast trigger
                    ) {
                        // High contrast black symbols for gorgeous interface control
                        Text(if (isPlaying) "⏸" else "▶", fontSize = 13.sp, color = Color(0xFF0A0A12), fontWeight = FontWeight.Bold)
                    }

                    // Simulated live Canvas audio wave lines that fluctuate beautifully!
                    val samples = 18
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                    ) {
                        val space = size.width / samples
                        for (i in 0 until samples) {
                            // Fluctuates higher if actively playing, else returns passive lofi wave
                            val multiplier = if (isPlaying) {
                                // Dynamic math fluctuation for playback visualizer
                                kotlin.math.abs(kotlin.math.sin(playingProgress * 15f + i)).coerceIn(0.1f, 1f)
                            } else {
                                kotlin.math.abs(kotlin.math.sin(i.toDouble())).toFloat() * 0.4f + 0.1f
                            }
                            val waveHeight = 24.dp.toPx() * multiplier
                            val center = size.height / 2
                            drawLine(
                                color = if (isPlaying && i / samples.toFloat() <= playingProgress) Color(0xFFA78BFA) else Color(0x33FFFFFF),
                                start = Offset(i * space + space/2, center - waveHeight/2),
                                end = Offset(i * space + space/2, center + waveHeight/2),
                                strokeWidth = 3.dp.toPx()
                            )
                        }
                    }

                    Text(
                        text = if (isPlaying) "Playing (${(post.audioDurationSec * (1f - playingProgress)).toInt()}s)" else "0:${post.audioDurationSec}",
                        style = Typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            // Post background gradient art for abstract visual stimulation (Extra design depth)
            if (post.imageSeed.isNotEmpty() && post.audioDurationSec == 0 && post.id % 4 == 0) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(NeonPurple.copy(alpha = 0.3f), CyberBlue.copy(alpha = 0.3f)),
                                start = Offset(0f, 0f),
                                end = Offset(1000f, 0f)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "An abstract slice of your cosmic energy grid.",
                        style = Typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Actions & Relatable reactions columns
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeReacts = listOf(
                    Triple("RELATE", post.relateCount, "🤝 Relate"),
                    Triple("SUPPORT", post.supportCount, "💖 Support"),
                    Triple("FEELYOU", post.feelYouCount, "💭 Feel You"),
                    Triple("SAMEHERE", post.sameHereCount, "⚡ Same")
                )

                activeReacts.forEach { (reactName, count, label) ->
                    val hasReacted = count > 0
                    val bgCol = if (hasReacted) Color(0x268B5CF6) else Color(0x0DFFFFFF) // bg-purple-500/15 vs bg-white/5
                    val borderCol = if (hasReacted) Color(0x668B5CF6) else Color(0x1AFFFFFF) // purple-500/40 vs border-white/10
                    val textCol = if (hasReacted) Color(0xFFC084FC) else Color(0xFF94A3B8)

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(bgCol)
                            .border(BorderStroke(1.dp, borderCol), CircleShape)
                            .clickable { viewModel.reactToPost(post.id, reactName) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("post_${post.id}_react_${reactName}")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = textCol)
                            if (count > 0) {
                                Text(
                                    text = count.toString(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textCol.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showActionSheet) {
        AlertDialog(
            onDismissRequest = { showActionSheet = false },
            containerColor = CyberSlate,
            title = { Text("Safety Shield", style = Typography.titleLarge, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "MoodSpace preserves complete safety. Block this author or submit an alert to our AI moderation desk.",
                        style = Typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.reportPost(post.id, "USER REPORT: TOXIC HARASSMENT", post.username, post.content.take(40))
                        showActionSheet = false
                    }
                ) {
                    Text("Report Post", color = SoftCoral)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.blockSenderAndHide(post.id)
                        showActionSheet = false
                    }
                ) {
                    Text("Block Author", color = TextSecondary)
                }
            }
        )
    }
}

// ==========================================
// EXPANDED DRAFT MODAL WITH AI SCAN
// ==========================================

@Composable
fun CreatePostGlassModal(
    viewModel: MoodSpaceViewModel,
    onDismiss: () -> Unit
) {
    var textDraft by remember { mutableStateOf("") }
    var moodTag by remember { mutableStateOf("Calm") }
    var emojiTag by remember { mutableStateOf("🍃") }
    var anonymousMode by remember { mutableStateOf(false) }
    var isVoicePost by remember { mutableStateOf(false) } // Simulation of voice tags

    val isAnalyzing by viewModel.isAiAnalyzing.collectAsState()
    val aiResult by viewModel.aiResult.collectAsState()

    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99030712))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .fillMaxHeight(0.85f)
                .clickable(enabled = false) {}, // Sink tap
            colors = CardDefaults.cardColors(containerColor = CyberSlate),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Digital Draft deck", style = Typography.titleLarge, color = TextPrimary)
                    IconButton(onClick = onDismiss) {
                        Text("❌", fontSize = 14.sp)
                    }
                }

                HorizontalDivider(color = GridBorder)

                // Anonymous slide toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GlassyCard, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("👤", fontSize = 16.sp)
                        Column {
                            Text("Anonymous Mode", style = Typography.bodyMedium, color = TextPrimary)
                            Text("Automatic Ghost code is compiled.", style = Typography.labelSmall, color = TextMuted)
                        }
                    }
                    Switch(
                        checked = anonymousMode,
                        onCheckedChange = { anonymousMode = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = NeonPurple)
                    )
                }

                // Voice feelings Simulation toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GlassyCard, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("🎙️", fontSize = 16.sp)
                        Column {
                            Text("Record Audio Wave note", style = Typography.bodyMedium, color = TextPrimary)
                            Text("Transmits vocals behind the canvas.", style = Typography.labelSmall, color = TextMuted)
                        }
                    }
                    Switch(
                        checked = isVoicePost,
                        onCheckedChange = { isVoicePost = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = NeonPurple)
                    )
                }

                // Text field Area
                OutlinedTextField(
                    value = textDraft,
                    onValueChange = { textDraft = it },
                    placeholder = { Text("What triggers your waves tonight...", color = TextMuted) },
                    textStyle = TextStyle(color = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .testTag("post_draft_input"),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonPurple,
                        unfocusedBorderColor = GridBorder
                    )
                )

                // AI Scan Trigger
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { viewModel.performDraftAnalysis(textDraft) },
                        modifier = Modifier.testTag("ai_scan_btn")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("🌀")
                            Text("AI Emotional Scan", style = Typography.bodyMedium, color = CyberBlue)
                        }
                    }

                    if (isAnalyzing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = CyberBlue)
                    }
                }

                // Embed AI Result panel nicely
                if (aiResult != null) {
                    val result = aiResult!!
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (result.isToxicityFound) SoftCoral.copy(alpha = 0.15f) else NeonPurple.copy(alpha = 0.11f)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (result.isToxicityFound) SoftCoral else NeonPurple.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("AI SENTIMENT FEEDBACK", style = Typography.labelSmall, color = if (result.isToxicityFound) SoftCoral else NeonTeal)
                                Text("${result.intensityPercentage}% Intensity", style = Typography.labelSmall, color = TextPrimary)
                            }
                            
                            if (result.isToxicityFound) {
                                Text("⚠️ AI toxicity block active!", style = Typography.titleMedium, color = SoftCoral)
                                Text(result.toxicityReason, style = Typography.bodyMedium, color = TextPrimary)
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(result.suggestedEmoji, fontSize = 24.sp)
                                    Column {
                                        Text("Emotional Tone: ${result.detectedEmotion}", style = Typography.bodyMedium, color = TextPrimary)
                                        Text("Suggested tag: ${result.detectedEmotion} $result.suggestedEmoji", style = Typography.labelSmall, color = TextSecondary)
                                    }
                                }

                                Text(
                                    text = "AI Quote of the Day:\n\"${result.quoteOfTheDay}\"",
                                    style = Typography.bodyMedium,
                                    color = TextSecondary
                                )
                                
                                // Auto Apply suggestion
                                Button(
                                    onClick = {
                                        moodTag = result.detectedEmotion
                                        emojiTag = result.suggestedEmoji
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GlassyCard),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("Apply Mood: $moodTag", fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }

                // Static Manual Tag Selection Grid
                Text("MANUAL EMOTION CODE", style = Typography.labelSmall, color = TextSecondary)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                ) {
                    val manualMoods = listOf(
                        Triple("Calm", "🍃", Color(0xFF10B981)),
                        Triple("Happy", "☀️", Color(0xFFFBBF24)),
                        Triple("Lonely", "🥀", Color(0xFF3B82F6)),
                        Triple("Motivated", "⚡", Color(0xFFEC4899)),
                        Triple("Sad", "🌧️", Color(0xFFD1D5DB)),
                        Triple("Excited", "🔥", Color(0xFFEF4444)),
                        Triple("Stressed", "😵", Color(0xFF9333EA)),
                        Triple("Confused", "🌀", Color(0xFF14B8A6))
                    )
                    
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        manualMoods.forEach { (m, emo, col) ->
                            val isChosen = moodTag == m
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isChosen) col.copy(alpha = 0.2f) else GlassyCard)
                                    .border(BorderStroke(1.dp, if (isChosen) col else GridBorder), RoundedCornerShape(12.dp))
                                    .clickable {
                                        moodTag = m
                                        emojiTag = emo
                                    }
                                    .padding(10.dp)
                            ) {
                                Text("$emo $m", style = Typography.bodyMedium, color = TextPrimary)
                            }
                        }
                    }
                }

                // Post Transmission Action
                Button(
                    onClick = {
                        val isToxicMatched = aiResult?.isToxicityFound ?: false
                        if (isToxicMatched) {
                            // User warned
                        } else {
                            viewModel.createMoodPost(
                                content = textDraft,
                                moodTag = moodTag,
                                emoji = emojiTag,
                                isAnonymous = anonymousMode,
                                isVoice = isVoicePost,
                                audioDuration = if (isVoicePost) (6..22).random() else 0
                            )
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("submit_post_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (aiResult?.isToxicityFound == true) SoftCoral else NeonPurple
                    ),
                    enabled = textDraft.trim().isNotEmpty()
                ) {
                    Text(
                        text = if (aiResult?.isToxicityFound == true) "AI Toxicity block is flag active" else "Transmit into Space",
                        style = Typography.titleMedium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

// ==========================================
// EXPLORE SCREEN (Trends, Wheel, Search)
// ==========================================

@Composable
fun ExploreScreen(innerPadding: PaddingValues, viewModel: MoodSpaceViewModel) {
    val query by viewModel.searchQuery.collectAsState()
    val communities by viewModel.communities.collectAsState()
    val joinedIds by viewModel.joinedCommunityIds.collectAsState()
    val posts by viewModel.allPosts.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 70.dp)
            .verticalScroll(rememberScrollState())
    ) {
        
        // Search bar
        OutlinedTextField(
            value = query,
            onValueChange = { viewModel.updateSearchQuery(it) },
            placeholder = { Text("Search moods, hashtags, or anime configurations...", color = TextMuted) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search icon", tint = TextMuted) },
            textStyle = TextStyle(color = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonPurple,
                unfocusedBorderColor = GridBorder
            )
        )

        // Mood Analytics Visual Graph (Aesthetic donut graph drawing)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            colors = CardDefaults.cardColors(containerColor = GlassyCard),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, GridBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("MOOD OF THE DAY METRICS", style = Typography.labelSmall, color = TextSecondary)
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Custom circular graph painted elegantly with canvas!
                    Canvas(modifier = Modifier.size(80.dp)) {
                        drawArc(
                            color = NeonPurple,
                            startAngle = 0f,
                            sweepAngle = 240f,
                            useCenter = false,
                            style = Stroke(width = 10.dp.toPx())
                        )
                        drawArc(
                            color = CyberBlue,
                            startAngle = 240f,
                            sweepAngle = 70f,
                            useCenter = false,
                            style = Stroke(width = 10.dp.toPx())
                        )
                        drawArc(
                            color = SweetPink,
                            startAngle = 310f,
                            sweepAngle = 50f,
                            useCenter = false,
                            style = Stroke(width = 10.dp.toPx())
                        )
                    }

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(10.dp).background(NeonPurple, RoundedCornerShape(2.dp)))
                            Text("Calm / Healing (45%)", style = Typography.bodyMedium, color = TextPrimary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(10.dp).background(CyberBlue, RoundedCornerShape(2.dp)))
                            Text("Lonely / Misty (30%)", style = Typography.bodyMedium, color = TextPrimary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(10.dp).background(SweetPink, RoundedCornerShape(2.dp)))
                            Text("Motivated Pulse (25%)", style = Typography.bodyMedium, color = TextPrimary)
                        }
                    }
                }
            }
        }

        // Hashtag trends
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("VIRAL SPACE CODES", style = Typography.labelSmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val tags = listOf("#NocturnalScribbles", "#MentalFrameworks", "#LofiMidnight", "#AnimeReminiscence")
                tags.forEach { tag ->
                    Box(
                        modifier = Modifier
                            .background(GlassyCard, RoundedCornerShape(12.dp))
                            .border(BorderStroke(0.5.dp, GridBorder), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(tag, style = Typography.bodyMedium, color = NeonPurple)
                    }
                }
            }
        }

        // Lounges Sub-Communities Grid list
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            Text("JOIN CORRESPONDING LOUNGES", style = Typography.labelSmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(10.dp))
            
            // Filters based on query
            val filteredCommunities = communities.filter {
                it.name.lowercase().contains(query.lowercase()) || it.description.lowercase().contains(query.lowercase())
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 90.dp)) {
                filteredCommunities.forEach { comm ->
                    val isSubbed = joinedIds.contains(comm.id)
                    CommunityRow(
                        community = comm,
                        isJoined = isSubbed,
                        onJoinToggle = { viewModel.toggleCommunitySubscription(comm.id) },
                        onClick = {
                            viewModel.selectCommunity(comm.id)
                            viewModel.setNavigation("feed")
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CommunityRow(
    community: CommunityEntity,
    isJoined: Boolean,
    onJoinToggle: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = GlassyCard),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.5.dp, GridBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(CyberSlate, RoundedCornerShape(12.dp))
                        .border(BorderStroke(0.5.dp, NeonPurple.copy(alpha = 0.5f)), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(community.iconSymbol, fontSize = 20.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(community.name, style = Typography.titleMedium, color = TextPrimary)
                    Text(
                        text = community.description,
                        style = Typography.bodyMedium,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Button(
                onClick = onJoinToggle,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isJoined) CyberSlate else NeonPurple
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
                modifier = Modifier.defaultMinSize(minHeight = 1.dp)
            ) {
                Text(if (isJoined) "Synced" else "Join", fontSize = 11.sp, color = Color.White)
            }
        }
    }
}

// ==========================================
// CHAT DIRECTORY SCREEN
// ==========================================

@Composable
fun ChatDirectoryScreen(innerPadding: PaddingValues, viewModel: MoodSpaceViewModel) {
    val surfers by viewModel.otherUsers.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 70.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text("ACTIVE ONLINE SURFERS", style = Typography.labelSmall, color = TextSecondary)
            Text(
                "Click any cyber signature to synchronize secure messaging.",
                style = Typography.bodyMedium,
                color = TextMuted
            )
        }

        if (surfers.isEmpty()) {
            EmptyChatState()
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 90.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                items(surfers) { surfer ->
                    SurferChatRow(user = surfer, onClick = { viewModel.selectConversationUser(surfer) })
                }
            }
        }
    }
}

@Composable
fun SurferChatRow(user: UserEntity, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("surfer_chat_row_${user.username}"),
        colors = CardDefaults.cardColors(containerColor = GlassyCard),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.5.dp, GridBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(NeonPurple),
                    contentAlignment = Alignment.Center
                ) {
                    Text(user.username.take(1).uppercase(), color = Color.White, style = Typography.titleMedium)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(user.username, style = Typography.titleMedium, color = TextPrimary)
                    Text(user.bio, style = Typography.bodyMedium, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // Green online indicator
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(NeonTeal)
            )
        }
    }
}

@Composable
fun EmptyChatState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("📬", fontSize = 54.sp)
        Text("No active surfers visible.", style = Typography.titleMedium, color = TextSecondary)
    }
}

// ==========================================
// ACTIVE CHAT DIALOG SCREEN (Typing & Bots)
// ==========================================

@Composable
fun ActiveChatScreen(innerPadding: PaddingValues, viewModel: MoodSpaceViewModel) {
    val partner by viewModel.activeChatUser.collectAsState()
    val messages by viewModel.chatMessages.collectAsState()
    val isTyping by viewModel.isChatPartnerTyping.collectAsState()

    var inputMessage by remember { mutableStateOf("") }

    if (partner == null) return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 70.dp)
    ) {
        // Partner subhead
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CyberSlate)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.closeActiveChat() }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Close chat", tint = TextPrimary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(NeonPurple),
                contentAlignment = Alignment.Center
            ) {
                Text(partner!!.username.take(1).uppercase(), color = Color.White)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(partner!!.username, style = Typography.titleMedium, color = TextPrimary)
                Text(
                    text = if (isTyping) "Partner is typing a wave... 🌀" else "Encrypted connection established",
                    style = Typography.labelSmall,
                    color = if (isTyping) NeonTeal else TextSecondary
                )
            }
        }

        // Messages list
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp)
        ) {
            items(messages) { msg ->
                val isSelf = msg.senderId != partner!!.id
                
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (isSelf) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelf) NeonPurple.copy(alpha = 0.8f) else GlassyCard
                        ),
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isSelf) 16.dp else 4.dp,
                            bottomEnd = if (isSelf) 4.dp else 16.dp
                        ),
                        modifier = Modifier.widthIn(max = 260.dp),
                        border = BorderStroke(0.5.dp, GridBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(msg.text, style = Typography.bodyLarge, color = TextPrimary)
                        }
                    }
                }
            }
        }

        // Text Keyboard entry box
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputMessage,
                onValueChange = { inputMessage = it },
                placeholder = { Text("Draft standard signal...", color = TextMuted) },
                textStyle = TextStyle(color = Color.White),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input"),
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonPurple,
                    unfocusedBorderColor = GridBorder
                )
            )

            // Submit signal action button
            IconButton(
                onClick = {
                    if (inputMessage.trim().isNotEmpty()) {
                        viewModel.submitTextMessage(inputMessage)
                        inputMessage = ""
                    }
                },
                modifier = Modifier
                    .size(46.dp)
                    .background(NeonPurple, CircleShape)
                    .testTag("chat_send_button")
            ) {
                Icon(Icons.Default.Send, contentDescription = "Send Message", tint = Color.White)
            }
        }
    }
}

// ==========================================
// USER PROFILE SCREEN (Streaks, Badges, themes)
// ==========================================

@Composable
fun ProfileScreen(innerPadding: PaddingValues, viewModel: MoodSpaceViewModel) {
    val currentUser by viewModel.currentUser.collectAsState()
    
    var tempBio by remember { mutableStateOf("") }
    var isEditingBio by remember { mutableStateOf(false) }

    if (currentUser == null) return

    LaunchedEffect(currentUser) {
        tempBio = currentUser!!.bio
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 70.dp, bottom = 90.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        
        // Premium Profile Avatar
        Box(
            modifier = Modifier
                .size(110.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(NeonPurple, CyberBlue),
                        radius = 200f
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(currentUser!!.username.take(1).uppercase(), fontSize = 42.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }

        Text(currentUser!!.username, style = Typography.displayMedium, color = TextPrimary)

        // Streak Count Counter Badge (Genz styling)
        Row(
            modifier = Modifier
                .background(ElectricIndigo.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                .border(BorderStroke(1.dp, ElectricIndigo), RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("🔥", fontSize = 16.sp)
            Text("${currentUser!!.moodStreak} DAY MOOD STREAK", style = Typography.labelLarge, color = Color.White)
        }

        // Bio section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isEditingBio) {
                OutlinedTextField(
                    value = tempBio,
                    onValueChange = { tempBio = it },
                    textStyle = TextStyle(color = Color.White),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = { isEditingBio = false }) { Text("Cancel", color = TextSecondary) }
                    TextButton(
                        onClick = {
                            viewModel.updateBio(tempBio)
                            isEditingBio = false
                        }
                    ) { Text("Save", color = NeonTeal) }
                }
            } else {
                Text(
                    text = currentUser!!.bio,
                    style = Typography.bodyLarge,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                TextButton(onClick = { isEditingBio = true }) {
                    Text("Refine Digital Biography", color = NeonPurple, style = Typography.labelSmall)
                }
            }
        }

        // Personality Badges Row Shelf (Requested)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("UNLOCKED PERSONALITY BADGES", style = Typography.labelSmall, color = TextSecondary)
            
            val shelfList = currentUser!!.personalityBadges.split(",")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                shelfList.forEach { badge ->
                    val logo = when (badge) {
                        "Overthinker" -> "🌀"
                        "Lofi Guru" -> "🎧"
                        "Stargazer" -> "🌌"
                        "Late Night Thinker" -> "🌃"
                        else -> "💫"
                    }
                    Box(
                        modifier = Modifier
                            .background(GlassyCard, RoundedCornerShape(16.dp))
                            .border(BorderStroke(0.5.dp, GridBorder), RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(logo, fontSize = 16.sp)
                            Text(badge, style = Typography.bodyMedium, color = TextPrimary)
                        }
                    }
                }
            }
        }

        // Dynamic theme customization (Sunset aura, space neon, etc.)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("MORPH SYSTEM THEME ACCENTS", style = Typography.labelSmall, color = TextSecondary)
            
            val themes = listOf(
                Pair("space_neon", "Space Neon 🪐"),
                Pair("deep_cosmic", "Deep Cosmic 🌌"),
                Pair("sunset_pulse", "Sunset Pulse 🌅"),
                Pair("forest_zen", "Forest Zen 🍃")
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                themes.forEach { (tId, name) ->
                    val selected = currentUser!!.customThemeId == tId
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) NeonPurple else GlassyCard)
                            .border(BorderStroke(1.dp, if (selected) NeonPurple else GridBorder), RoundedCornerShape(12.dp))
                            .clickable { viewModel.changeThemeId(tId) }
                            .padding(14.dp)
                    ) {
                        Text(name, style = Typography.bodyMedium, color = TextPrimary)
                    }
                }
            }
        }

        // Mood History canvas layout grid line graph drawing
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("HISTORIC WEEKLY FREQUENCY GRAPH", style = Typography.labelSmall, color = TextSecondary)
            
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
                colors = CardDefaults.cardColors(containerColor = GlassyCard),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(0.5.dp, GridBorder)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        val points = listOf(0.2f, 0.5f, 0.35f, 0.8f, 0.6f, 0.9f, 0.45f)
                        val space = size.width / (points.size - 1)
                        val pointsPath = Path()

                        for (i in points.indices) {
                            val x = i * space
                            val y = size.height - (points[i] * size.height)
                            if (i == 0) {
                                pointsPath.moveTo(x, y)
                            } else {
                                pointsPath.lineTo(x, y)
                            }
                            drawCircle(color = NeonPurple, radius = 4.dp.toPx(), center = Offset(x, y))
                        }

                        drawPath(
                            path = pointsPath,
                            color = NeonPurple,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Log out custom cell
        Button(
            onClick = { viewModel.handleLogout() },
            colors = ButtonDefaults.buttonColors(containerColor = SoftCoral),
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .height(48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Sever Digital Session (Logout)", style = Typography.titleMedium, color = Color.White)
        }
    }
}

// ==========================================
// ADMIN DASHBOARD & TELEMETRY
// ==========================================

@Composable
fun AdminPanelScreen(innerPadding: PaddingValues, viewModel: MoodSpaceViewModel) {
    val reports by viewModel.activeReports.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 70.dp, bottom = 90.dp)
            .verticalScroll(rememberScrollState())
    ) {
        
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("AI Telemetry & Safeguard", style = Typography.displayMedium, color = TextPrimary)
                Text("MoodSpace live moderation queue.", style = Typography.bodyMedium, color = TextMuted)
            }
            IconButton(onClick = { viewModel.setNavigation("feed") }) {
                Text("❌", fontSize = 14.sp)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Grid of system metrics
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("SYSTEM METRICS OVERVIEW", style = Typography.labelSmall, color = TextSecondary)
            
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = GlassyCard),
                    border = BorderStroke(0.5.dp, GridBorder)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("API GATEWAY LATENCY", style = Typography.labelSmall, color = TextMuted)
                        Text("12.4ms", style = Typography.titleLarge, color = NeonPurple)
                    }
                }
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = GlassyCard),
                    border = BorderStroke(0.5.dp, GridBorder)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("DISTRESS COEFFICIENT", style = Typography.labelSmall, color = TextMuted)
                        Text("High (72%)", style = Typography.titleLarge, color = WarningOrange)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = GlassyCard),
                    border = BorderStroke(0.5.dp, GridBorder)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("ACTIVE SURFERS ONLINE", style = Typography.labelSmall, color = TextMuted)
                        Text("14 active", style = Typography.titleLarge, color = NeonTeal)
                    }
                }
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = GlassyCard),
                    border = BorderStroke(0.5.dp, GridBorder)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("MUTED FRAGMENTS", style = Typography.labelSmall, color = TextMuted)
                        Text("4 wiped", style = Typography.titleLarge, color = SoftCoral)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Reports list
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text("INCOMING SECURITY ALERTS QUEUE", style = Typography.labelSmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(10.dp))

            if (reports.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = GlassyCard),
                    border = BorderStroke(0.5.dp, GridBorder)
                ) {
                    Text(
                        text = "Zero warning vectors recorded. AI filter is holding standard safety lines.",
                        style = Typography.bodyMedium,
                        color = TextMuted,
                        modifier = Modifier.padding(16.dp),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                reports.forEach { r ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        colors = CardDefaults.cardColors(containerColor = CyberSlate),
                        border = BorderStroke(1.dp, SoftCoral.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Vector Flag CODE #${r.id}", style = Typography.labelSmall, color = SoftCoral)
                                Text(r.status, style = Typography.labelSmall, color = WarningOrange)
                            }
                            
                            Text("Author Code: ${r.authorUsername}", style = Typography.bodyMedium, color = TextPrimary)
                            Text("Draft Snippet: \"${r.contentSnippet}\"", style = Typography.bodyMedium, color = TextSecondary)
                            Text("Reporter Reason: ${r.reason}", style = Typography.bodyMedium, color = WarningOrange)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { viewModel.handleAdminAction(r.id, "DISMISS", r.postId) }) {
                                    Text("Dismiss", color = TextSecondary)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { viewModel.handleAdminAction(r.id, "DELETE", r.postId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SoftCoral),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Erase Element", fontSize = 11.sp, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Utility companion to make padding calls neat
private fun Modifier.onPadding(size: Int) = this.padding(size.dp)
