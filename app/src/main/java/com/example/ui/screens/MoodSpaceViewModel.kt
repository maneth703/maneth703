package com.example.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAnalysisResult
import com.example.ai.GeminiManager
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

class MoodSpaceViewModel(application: Application) : AndroidViewModel(application) {

    private val db = MoodSpaceDatabase.getDatabase(application)
    val repository = MoodSpaceRepository(db)

    // Auth & Personal State
    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    private val _isAuthenticating = MutableStateFlow(false)
    val isAuthenticating: StateFlow<Boolean> = _isAuthenticating.asStateFlow()

    private val _otherUsers = MutableStateFlow<List<UserEntity>>(emptyList())
    val otherUsers: StateFlow<List<UserEntity>> = _otherUsers.asStateFlow()

    // Screen Navigation Root
    private val _activeScreenId = MutableStateFlow("onboarding") // onboarding, auth, feed, explore, chat, active_chat, profile, admin
    val activeScreenId: StateFlow<String> = _activeScreenId.asStateFlow()

    // Feed & Post Creation State
    val allPosts: StateFlow<List<PostEntity>> = repository.getAllPosts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedFeedMood = MutableStateFlow("ALL") // ALL, Happy, Lonely, Motivated, Sad, Excited, Stressed, Confused, Calm
    val selectedFeedMood: StateFlow<String> = _selectedFeedMood.asStateFlow()

    private val _activeCommunityId = MutableStateFlow<Int?>(null) // null = Main Space
    val activeCommunityId: StateFlow<Int?> = _activeCommunityId.asStateFlow()

    val communities: StateFlow<List<CommunityEntity>> = repository.getCommunities()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _joinedCommunityIds = MutableStateFlow<List<Int>>(emptyList())
    val joinedCommunityIds: StateFlow<List<Int>> = _joinedCommunityIds.asStateFlow()

    // Search Query (Targeting Posts, Moods, and Communities)
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Active Chat Sessions
    private val _activeChatUser = MutableStateFlow<UserEntity?>(null)
    val activeChatUser: StateFlow<UserEntity?> = _activeChatUser.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<MessageEntity>>(emptyList())
    val chatMessages: StateFlow<List<MessageEntity>> = _chatMessages.asStateFlow()

    private val _isChatPartnerTyping = MutableStateFlow(false)
    val isChatPartnerTyping: StateFlow<Boolean> = _isChatPartnerTyping.asStateFlow()

    // Screen Custom Theme Customizer
    private val _activeProfileTheme = MutableStateFlow("space_neon") // space_neon, deep_cosmic, sunset_pulse, forest_zen
    val activeProfileTheme: StateFlow<String> = _activeProfileTheme.asStateFlow()

    // Reports list for Administrative Panel
    val activeReports: StateFlow<List<ReportEntity>> = repository.getReports()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // AI Analysis States
    private val _isAiAnalyzing = MutableStateFlow(false)
    val isAiAnalyzing: StateFlow<Boolean> = _isAiAnalyzing.asStateFlow()

    private val _aiResult = MutableStateFlow<AiAnalysisResult?>(null)
    val aiResult: StateFlow<AiAnalysisResult?> = _aiResult.asStateFlow()

    // Voice Post Player State
    private val _playingPostId = MutableStateFlow<Int?>(null)
    val playingPostId: StateFlow<Int?> = _playingPostId.asStateFlow()

    private val _playerProgress = MutableStateFlow(0f)
    val playerProgress: StateFlow<Float> = _playerProgress.asStateFlow()

    // Notifications Feed
    private val _notifications = MutableStateFlow<List<String>>(
        listOf(
            "Welcome to MoodSpace! Feel safe to speak your authentic truth. ✨",
            "Someone related to your thoughts in the Mental Wellness lounge! 🙏",
            "New Support groups opened in Relationships lounge. ❤️"
        )
    )
    val notifications: StateFlow<List<String>> = _notifications.asStateFlow()

    init {
        // Enforce DB initial seeding of aesthetic channels and virtual accounts
        viewModelScope.launch {
            repository.ensurePrepopulated()
            // Observe custom communities ids
            _currentUser.collectLatest { user ->
                if (user != null) {
                    repository.getOtherUsers(user.id).collectLatest {
                        _otherUsers.value = it
                    }
                }
            }
        }
    }

    // Auth Actions
    fun handleOneClickGoogleAuth() {
        viewModelScope.launch {
            _isAuthenticating.value = true
            delay(1200) // Simulated OAuth timing
            val randomEmail = "stargazer_${(100..999).random()}@gmail.com"
            val defaultUser = repository.registerOrLogin(
                email = randomEmail,
                username = "CosmicStorm",
                avatarSeed = "avatar_3",
                bio = "Surfing through stellar dimensions and rainy lofi beats."
            )
            _currentUser.value = defaultUser
            _activeProfileTheme.value = defaultUser.customThemeId
            refreshJoinedCommunities(defaultUser.id)
            _isAuthenticating.value = false
            _activeScreenId.value = "feed"
            addNotification("Google Login Success: Synced under ${defaultUser.username}")
        }
    }

    fun handleCustomAuth(email: String, username: String, avatar: String, bio: String) {
        viewModelScope.launch {
            if (email.isEmpty() || username.isEmpty()) return@launch
            _isAuthenticating.value = true
            delay(800)
            val user = repository.registerOrLogin(email, username, avatar, bio)
            _currentUser.value = user
            _activeProfileTheme.value = user.customThemeId
            refreshJoinedCommunities(user.id)
            _isAuthenticating.value = false
            _activeScreenId.value = "feed"
            addNotification("Account Created! Secure mood keys backed to local database.")
        }
    }

    fun handleLogout() {
        viewModelScope.launch {
            val user = _currentUser.value
            if (user != null) {
                repository.updateProfile(user.copy(isOnline = false))
            }
            _currentUser.value = null
            _activeScreenId.value = "onboarding"
        }
    }

    fun setNavigation(screenId: String) {
        _activeScreenId.value = screenId
    }

    // Community Management
    fun selectCommunity(communityId: Int?) {
        _activeCommunityId.value = communityId
    }

    fun toggleCommunitySubscription(communityId: Int) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val list = _joinedCommunityIds.value
            if (list.contains(communityId)) {
                repository.leaveCommunity(user.id, communityId)
            } else {
                repository.joinCommunity(user.id, communityId)
            }
            refreshJoinedCommunities(user.id)
        }
    }

    private suspend fun refreshJoinedCommunities(userId: Int) {
        val ids = repository.getJoinedCommunityIds(userId).first()
        _joinedCommunityIds.value = ids
    }

    // Filter Feed Mood Chip
    fun setFeedMoodFilter(mood: String) {
        _selectedFeedMood.value = mood
    }

    // Search Query Actions
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // Reaction Click Layout Accent
    fun reactToPost(postId: Int, reactionType: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.addReaction(user.id, postId, reactionType)
            // Push small dynamic notification for UX feedback
            val rand = (1..5).random()
            if (rand == 3) {
                addNotification("You shared a genuine connection react with a fellow traveler.")
            }
        }
    }

    // Post Write Actions with AI toxicity screen and sentiment pre-parser
    fun performDraftAnalysis(text: String) {
        if (text.trim().isEmpty()) {
            _aiResult.value = null
            return
        }
        viewModelScope.launch {
            _isAiAnalyzing.value = true
            val res = GeminiManager.analyzeText(text)
            _aiResult.value = res
            _isAiAnalyzing.value = false
        }
    }

    fun clearAiAnalysis() {
        _aiResult.value = null
    }

    fun createMoodPost(content: String, moodTag: String, emoji: String, isAnonymous: Boolean, isVoice: Boolean = false, audioDuration: Int = 0) {
        val user = _currentUser.value ?: return
        val community = _activeCommunityId.value ?: 0
        viewModelScope.launch {
            val result = repository.insertPost(
                userId = user.id,
                username = user.username,
                userAvatarSeed = user.avatarSeed,
                content = content,
                moodTag = moodTag,
                emoji = emoji,
                isAnonymous = isAnonymous,
                audioDurationSec = audioDuration,
                communityId = community,
                imageSeed = "gradient_${(1..4).random()}"
            )
            // Add a daily post streak trigger
            val curTime = System.currentTimeMillis()
            val hourDiff = (curTime - user.lastStreakUpdate) / (1000 * 60 * 60)
            if (hourDiff >= 12 && hourDiff <= 36) {
                val updatedStreak = user.copy(moodStreak = user.moodStreak + 1, lastStreakUpdate = curTime)
                _currentUser.value = updatedStreak
                repository.updateProfile(updatedStreak)
                addNotification("Mood Streak Maintained! Level Up: Day ${updatedStreak.moodStreak} 🔥")
            } else if (hourDiff > 36) {
                // Streak broke
                val updatedStreak = user.copy(moodStreak = 1, lastStreakUpdate = curTime)
                _currentUser.value = updatedStreak
                repository.updateProfile(updatedStreak)
            }
            
            clearAiAnalysis()
            addNotification("Post transmitted into ${if (isAnonymous) "the cosmic mist" else "MoodSpace shadowlands"}")
        }
    }

    // Voice Post Playback simulation
    fun toggleVoicePlayback(postId: Int) {
        if (_playingPostId.value == postId) {
            // Pause
            _playingPostId.value = null
        } else {
            // Play
            _playingPostId.value = postId
            viewModelScope.launch {
                _playerProgress.value = 0f
                while (_playingPostId.value == postId && _playerProgress.value < 1.0f) {
                    delay(100)
                    _playerProgress.value += 0.08f
                }
                _playingPostId.value = null
                _playerProgress.value = 0f
            }
        }
    }

    // Messaging Direct Messages and Automatic Cozy Bot Response
    fun selectConversationUser(user: UserEntity) {
        _activeChatUser.value = user
        _activeScreenId.value = "active_chat"
        viewModelScope.launch {
            repository.markChatAsRead(user.id, _currentUser.value?.id ?: 0)
            repository.getChatMessages(user.id, _currentUser.value?.id ?: 0).collect {
                _chatMessages.value = it
            }
        }
    }

    fun closeActiveChat() {
        _activeChatUser.value = null
        _activeScreenId.value = "chat"
    }

    fun submitTextMessage(text: String, isVoice: Boolean = false, durationSec: Int = 0) {
        val user = _currentUser.value ?: return
        val partner = _activeChatUser.value ?: return
        viewModelScope.launch {
            repository.sendMessage(user.id, partner.id, text, isVoice, durationSec)
            
            // Trigger beautiful typing indicators and dynamic reply simulation
            _isChatPartnerTyping.value = true
            delay(1500)
            
            val automaticAnswers = listOf(
                "I relate with this fully. Thanks for trusting me with this.",
                "Let's catch a breath. You are doing fantastic, honestly.",
                "I've been in that headspace last week too. The lofi room helps me calm down.",
                "Exactly! That's actually a wonderful thought.",
                "No worries at all. Feel safe to share whatever you feel here.",
                "Want to jump into Anime Lounge later? It's pretty chill tonight."
            )
            val answer = automaticAnswers.random()
            repository.sendMessage(partner.id, user.id, answer, isVoice = false)
            _isChatPartnerTyping.value = false
        }
    }

    // Safety and Moderation Action Wires
    fun blockSenderAndHide(postId: Int) {
        viewModelScope.launch {
            repository.deletePost(postId)
            addNotification("User blocked. Feed has been filtered accordingly.")
        }
    }

    fun reportPost(postId: Int, reason: String, authorUsername: String, contentSnippet: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.fileReport(postId, user.id, reason, authorUsername, contentSnippet)
            addNotification("Administrative alert submitted. AI Moderation queue synced.")
        }
    }

    fun handleAdminAction(reportId: Int, action: String, postId: Int) {
        viewModelScope.launch {
            if (action == "DELETE") {
                repository.deletePost(postId)
                repository.updateReportStatus(reportId, "ACTIONED: POST DELETED")
                addNotification("Admin override: Toxic post discharged successfully.")
            } else {
                repository.updateReportStatus(reportId, "DISMISSED")
                addNotification("Report dismissed under fair-opinion guidelines.")
            }
        }
    }

    // Profile Settings UI Tweaks
    fun changeThemeId(themeId: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val updated = user.copy(customThemeId = themeId)
            _currentUser.value = updated
            _activeProfileTheme.value = themeId
            repository.updateProfile(updated)
            addNotification("Interface theme morphed to ${themeId.replace("_", " ").uppercase()}")
        }
    }

    fun updateBio(newBio: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val updated = user.copy(bio = newBio)
            _currentUser.value = updated
            repository.updateProfile(updated)
            addNotification("Stellar biography digitized successfully.")
        }
    }

    // Utilities
    private fun addNotification(msg: String) {
        val current = _notifications.value.toMutableList()
        current.add(0, msg)
        _notifications.value = current.take(15) // Maintain a stack of 15 max
    }

    fun clearNotifications() {
        _notifications.value = emptyList()
    }
}
