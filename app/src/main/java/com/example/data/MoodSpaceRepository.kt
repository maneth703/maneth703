package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.UUID

class MoodSpaceRepository(private val db: MoodSpaceDatabase) {

    private val userDao = db.userDao()
    private val postDao = db.postDao()
    private val communityDao = db.communityDao()
    private val messageDao = db.messageDao()
    private val reportDao = db.reportDao()
    private val reactionDao = db.reactionDao()
    private val memberDao = db.communityMemberDao()

    // Users
    suspend fun getUserById(id: Int): UserEntity? = withContext(Dispatchers.IO) {
        userDao.getUserById(id)
    }

    suspend fun getUserByEmail(email: String): UserEntity? = withContext(Dispatchers.IO) {
        userDao.getUserByEmail(email)
    }

    suspend fun registerOrLogin(email: String, username: String, avatarSeed: String, bio: String): UserEntity = withContext(Dispatchers.IO) {
        val existing = userDao.getUserByEmail(email)
        if (existing != null) {
            val updated = existing.copy(isOnline = true)
            userDao.updateUser(updated)
            return@withContext updated
        }

        val newUser = UserEntity(
            email = email,
            username = username,
            avatarSeed = avatarSeed,
            bio = bio,
            moodStatus = "Chill",
            personalityBadges = "Vibe Finder,Late Night Thinker"
        )
        val newId = userDao.insertUser(newUser).toInt()
        newUser.copy(id = newId)
    }

    suspend fun updateProfile(user: UserEntity) = withContext(Dispatchers.IO) {
        userDao.updateUser(user)
    }

    fun getOtherUsers(currentUserId: Int): Flow<List<UserEntity>> = userDao.getAllOtherUsers(currentUserId)

    // Posts
    fun getAllPosts(): Flow<List<PostEntity>> = postDao.getAllPostsFlow()

    fun getPostsByCommunity(communityId: Int): Flow<List<PostEntity>> = postDao.getPostsByCommunityFlow(communityId)

    fun getPostsByUser(userId: Int): Flow<List<PostEntity>> = postDao.getPostsByUserIdFlow(userId)

    suspend fun insertPost(
        userId: Int,
        username: String,
        userAvatarSeed: String,
        content: String,
        moodTag: String,
        emoji: String,
        isAnonymous: Boolean,
        audioDurationSec: Int = 0,
        communityId: Int = 0,
        imageSeed: String = ""
    ): PostEntity = withContext(Dispatchers.IO) {
        val post = PostEntity(
            userId = userId,
            username = if (isAnonymous) "Ghost_${(100..999).random()}" else username,
            userAvatarSeed = if (isAnonymous) "anon" else userAvatarSeed,
            content = content,
            moodTag = moodTag,
            emoji = emoji,
            isAnonymous = isAnonymous,
            audioDurationSec = audioDurationSec,
            communityId = communityId,
            imageSeed = imageSeed,
            timestamp = System.currentTimeMillis()
        )
        val id = postDao.insertPost(post).toInt()
        post.copy(id = id)
    }

    suspend fun deletePost(postId: Int) = withContext(Dispatchers.IO) {
        postDao.deletePostById(postId)
    }

    suspend fun addReaction(userId: Int, postId: Int, reactionType: String): PostEntity? = withContext(Dispatchers.IO) {
        val post = postDao.getPostById(postId) ?: return@withContext null
        val existingReactions = reactionDao.getReactionsForPostAndUser(userId, postId)
        val alreadyHasThis = existingReactions.any { it.reactionType == reactionType }

        // M3 tactile/logical reaction state
        val updatedPost = if (alreadyHasThis) {
            // Remove reaction
            reactionDao.deleteReaction(userId, postId, reactionType)
            when (reactionType) {
                "RELATE" -> post.copy(relateCount = (post.relateCount - 1).coerceAtLeast(0))
                "SUPPORT" -> post.copy(supportCount = (post.supportCount - 1).coerceAtLeast(0))
                "FEELYOU" -> post.copy(feelYouCount = (post.feelYouCount - 1).coerceAtLeast(0))
                "INTERESTING" -> post.copy(interestingCount = (post.interestingCount - 1).coerceAtLeast(0))
                "SAMEHERE" -> post.copy(sameHereCount = (post.sameHereCount - 1).coerceAtLeast(0))
                else -> post
            }
        } else {
            // Add reaction
            try {
                reactionDao.insertReaction(UserReactionEntity(userId, postId, reactionType))
                when (reactionType) {
                    "RELATE" -> post.copy(relateCount = post.relateCount + 1)
                    "SUPPORT" -> post.copy(supportCount = post.supportCount + 1)
                    "FEELYOU" -> post.copy(feelYouCount = post.feelYouCount + 1)
                    "INTERESTING" -> post.copy(interestingCount = post.interestingCount + 1)
                    "SAMEHERE" -> post.copy(sameHereCount = post.sameHereCount + 1)
                    else -> post
                }
            } catch (e: Exception) {
                // If it exists in DB otherway, safeguard
                post
            }
        }

        postDao.updatePost(updatedPost)
        updatedPost
    }

    // Communities
    fun getCommunities(): Flow<List<CommunityEntity>> = communityDao.getCommunitiesFlow()

    suspend fun joinCommunity(userId: Int, communityId: Int) = withContext(Dispatchers.IO) {
        val isMember = memberDao.isMember(userId, communityId)
        if (!isMember) {
            memberDao.joinCommunity(CommunityMemberEntity(userId, communityId))
            communityDao.updateMemberCount(communityId, 1)
        }
    }

    suspend fun leaveCommunity(userId: Int, communityId: Int) = withContext(Dispatchers.IO) {
        val isMember = memberDao.isMember(userId, communityId)
        if (isMember) {
            memberDao.leaveCommunity(userId, communityId)
            communityDao.updateMemberCount(communityId, -1)
        }
    }

    fun getJoinedCommunityIds(userId: Int): Flow<List<Int>> = memberDao.getJoinedCommunityIdsFlow(userId)

    // Chat
    fun getChatMessages(userId1: Int, userId2: Int): Flow<List<MessageEntity>> = messageDao.getChatMessagesFlow(userId1, userId2)

    suspend fun sendMessage(senderId: Int, receiverId: Int, text: String, isVoice: Boolean = false, durationSec: Int = 0): MessageEntity = withContext(Dispatchers.IO) {
        val message = MessageEntity(
            senderId = senderId,
            receiverId = receiverId,
            text = text,
            isVoice = isVoice,
            durationSec = durationSec,
            timestamp = System.currentTimeMillis()
        )
        val id = messageDao.insertMessage(message).toInt()
        message.copy(id = id)
    }

    suspend fun markChatAsRead(senderId: Int, currentUserId: Int) = withContext(Dispatchers.IO) {
        messageDao.markMessagesAsRead(senderId, currentUserId)
    }

    // Reports & Moderation
    fun getReports(): Flow<List<ReportEntity>> = reportDao.getAllReportsFlow()

    suspend fun fileReport(postId: Int, reportedByUserId: Int, reason: String, authorUsername: String, contentSnippet: String) = withContext(Dispatchers.IO) {
        val report = ReportEntity(
            postId = postId,
            reportedByUserId = reportedByUserId,
            reason = reason,
            authorUsername = authorUsername,
            contentSnippet = contentSnippet
        )
        reportDao.insertReport(report)
    }

    suspend fun updateReportStatus(reportId: Int, status: String) = withContext(Dispatchers.IO) {
        reportDao.updateReportStatus(reportId, status)
    }

    suspend fun deleteReport(reportId: Int) = withContext(Dispatchers.IO) {
        reportDao.deleteReport(reportId)
    }

    // Dynamic Seed Data Pre-population
    suspend fun ensurePrepopulated() = withContext(Dispatchers.IO) {
        val count = communityDao.getCommunitiesFlow().first().size
        if (count > 0) return@withContext

        // Initialize predefined communities of diverse interest fields
        val communities = listOf(
            CommunityEntity(name = "Mental Wellness", category = "Support", description = "A quiet harbor to vent, reflect, and share healing energy.", memberCount = 1240, iconSymbol = "🍃"),
            CommunityEntity(name = "Relationships", category = "Talks", description = "Unedited relationship dynamics, deep talks, boundaries, and advice.", memberCount = 850, iconSymbol = "💖"),
            CommunityEntity(name = "Anime Lounge", category = "Geek", description = "Late night discussions on anime lore, art styles, and emotional osts.", memberCount = 710, iconSymbol = "🌸"),
            CommunityEntity(name = "Late Night Creativity", category = "Art", description = "Showcasing midnight lines, poetry, beats, and rough designs.", memberCount = 590, iconSymbol = "🎨"),
            CommunityEntity(name = "Lofi & Music", category = "Sounds", description = "Share playlist links, emotional lyrics, and custom vocal tracks.", memberCount = 920, iconSymbol = "🎵"),
            CommunityEntity(name = "Motivation Lounge", category = "Energy", description = "Your daily mental kickstart. Real stories, struggles, and growth.", memberCount = 1045, iconSymbol = "🔥"),
            CommunityEntity(name = "Study Sync", category = "Focus", description = "Grind together. Share study methods, burnout tactics, and milestones.", memberCount = 480, iconSymbol = "📚"),
            CommunityEntity(name = "Gaming Confessions", category = "Gamer", description = "Midnight plays, high pings, wholesome squad stories, and frustration venting.", memberCount = 630, iconSymbol = "🎮")
        )

        for (c in communities) {
            communityDao.insertCommunity(c)
        }

        // Demo interactive users (sub-community bots/active virtual accounts)
        val users = listOf(
            UserEntity(email = "neon_spirit@moodspace.app", username = "NeonSpirit", bio = "Synthesizing reality in neon tints.", avatarSeed = "avatar_1", moodStatus = "Excited", personalityBadges = "Lofi Guru,Art Slinger"),
            UserEntity(email = "midnight_dreamer@moodspace.app", username = "MidnightDreamer", bio = "Listening to rainy lofi tracks 24/7.", avatarSeed = "avatar_2", moodStatus = "Lonely", personalityBadges = "Chronically Chill,Nocturnal"),
            UserEntity(email = "growth_spark@moodspace.app", username = "GrowthSpark", bio = "We must stay motivated. 1% better every day.", avatarSeed = "avatar_3", moodStatus = "Motivated", personalityBadges = "Grind Alchemist,Coach"),
            UserEntity(email = "cloudy_head@moodspace.app", username = "CloudColor", bio = "Wandering through fog, looking for focus.", avatarSeed = "avatar_4", moodStatus = "Confused", personalityBadges = "Overthinker"),
            UserEntity(email = "solace_seeker@moodspace.app", username = "SolaceSeeker", bio = "Here to support anyone needing a safe voice.", avatarSeed = "avatar_5", moodStatus = "Calm", personalityBadges = "Empath Level 99")
        )

        val insertedIds = mutableListOf<Int>()
        for (u in users) {
            val id = userDao.insertUser(u).toInt()
            insertedIds.add(id)
        }

        // Seed modern dynamic posts matching Mood tags
        val posts = listOf(
            PostEntity(
                userId = insertedIds[1],
                username = "MidnightDreamer",
                userAvatarSeed = "avatar_2",
                content = "Does anyone else get that sudden urge at 2 AM to completely restructure their entire life, only to sleep and wake up exhausted? 😴 Feeling lonely in this loop.",
                moodTag = "Lonely",
                emoji = "🥀",
                isAnonymous = false,
                relateCount = 14,
                supportCount = 8,
                feelYouCount = 22,
                interestingCount = 3,
                sameHereCount = 19,
                communityId = 1 // Mental Wellness
            ),
            PostEntity(
                userId = insertedIds[3],
                username = "CloudColor",
                userAvatarSeed = "avatar_4",
                content = "Trying to pick a major and completely failing. Every single choice feels like locking down a path in an RPG before checking the wiki guides. Stressed but hoping for alignment.",
                moodTag = "Stressed",
                emoji = "😵",
                isAnonymous = false,
                relateCount = 5,
                supportCount = 9,
                feelYouCount = 4,
                sameHereCount = 6,
                communityId = 7 // Study Sync
            ),
            PostEntity(
                userId = insertedIds[2],
                username = "GrowthSpark",
                userAvatarSeed = "avatar_3",
                content = "A simple reminder that you don't need to conquer the mountain in one massive leap. Just take that one small step today. Finish that one page. Open that one IDE. You got this! 🔥💪",
                moodTag = "Motivated",
                emoji = "⚡",
                isAnonymous = false,
                relateCount = 3,
                supportCount = 25,
                feelYouCount = 11,
                interestingCount = 7,
                communityId = 6 // Motivation Lounge
            ),
            // Seed a wholesome Voice Feeling post
            PostEntity(
                userId = insertedIds[4],
                username = "SolaceSeeker",
                userAvatarSeed = "avatar_5",
                content = "Recorded a quick breathing cue to quiet down racing minds. Just take a deep breath in through your nose... hold it... and sigh it back out. Click play and let's ground together.",
                moodTag = "Calm",
                emoji = "🍃",
                isAnonymous = false,
                audioDurationSec = 12,
                relateCount = 9,
                supportCount = 32,
                feelYouCount = 18,
                communityId = 1,
                imageSeed = "gradient_blue"
            ),
            // Seed an Anonymous post
            PostEntity(
                userId = insertedIds[0],
                username = "Ghost_817",
                userAvatarSeed = "anon",
                content = "Confession: I pretend to understand anime lore, but actually I just watch it because the lighting is pretty and it makes me feel reminiscent of things that never happened. 😂",
                moodTag = "Calm",
                emoji = "🧸",
                isAnonymous = true,
                relateCount = 12,
                feelYouCount = 15,
                sameHereCount = 13,
                communityId = 3 // Anime Lounge
            ),
            // Midnight community feed posts (special late night thoughts)
            PostEntity(
                userId = insertedIds[0],
                username = "Ghost_404",
                userAvatarSeed = "anon",
                content = "Space is just silent screaming, and lofi music acts as the planetary dampening filter. Good night, solar surfers. 🌌🌌",
                moodTag = "Excited",
                emoji = "🌠",
                isAnonymous = true,
                relateCount = 8,
                supportCount = 5,
                feelYouCount = 14,
                interestingCount = 12,
                communityId = 4 // Late Night Creativity
            )
        )

        for (p in posts) {
            postDao.insertPost(p)
        }

        // Auto-join first user to some core channels
        for (id in insertedIds) {
            memberDao.joinCommunity(CommunityMemberEntity(id, 1))
            memberDao.joinCommunity(CommunityMemberEntity(id, 5))
        }
    }
}
