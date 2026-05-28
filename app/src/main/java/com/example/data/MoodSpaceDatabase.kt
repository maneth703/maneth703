package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

// ==========================================
// 1. Entities
// ==========================================

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val email: String,
    val username: String,
    val bio: String,
    val avatarSeed: String, // SVG or styling index
    val moodStatus: String = "Calm",
    val moodStreak: Int = 1,
    val lastStreakUpdate: Long = System.currentTimeMillis(),
    val personalityBadges: String = "Stargazer,Overthinker", // comma-separated strings
    val customThemeId: String = "space_neon",
    val isOnline: Boolean = true
)

@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val username: String,
    val userAvatarSeed: String,
    val content: String,
    val moodTag: String, // Happy, Lonely, Motivated, Sad, Excited, Stressed, Confused, Calm
    val emoji: String,
    val isAnonymous: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
    val audioDurationSec: Int = 0, // 0 means standard text post
    val relateCount: Int = 0,
    val supportCount: Int = 0,
    val feelYouCount: Int = 0,
    val interestingCount: Int = 0,
    val sameHereCount: Int = 0,
    val communityId: Int = 0, // 0 is general mood space, >0 are sub-communities
    val imageSeed: String = "" // abstract graphic index/seed
)

@Entity(tableName = "communities")
data class CommunityEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val category: String,
    val description: String,
    val memberCount: Int = 100,
    val iconSymbol: String
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val senderId: Int,
    val receiverId: Int,
    val text: String,
    val isVoice: Boolean = false,
    val durationSec: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val postId: Int,
    val reportedByUserId: Int,
    val reason: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "PENDING", // PENDING, ACTIONED, DISMISSED
    val authorUsername: String = "Unknown",
    val contentSnippet: String = ""
)

@Entity(tableName = "user_reactions", primaryKeys = ["userId", "postId", "reactionType"])
data class UserReactionEntity(
    val userId: Int,
    val postId: Int,
    val reactionType: String // RELATE, SUPPORT, FEELYOU, INTERESTING, SAMEHERE
)

@Entity(tableName = "community_members", primaryKeys = ["userId", "communityId"])
data class CommunityMemberEntity(
    val userId: Int,
    val communityId: Int
)

// ==========================================
// 2. DAOs
// ==========================================

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Int): UserEntity?

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getUserByUsername(username: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("SELECT * FROM users WHERE id != :currentUserId ORDER BY isOnline DESC, username ASC")
    fun getAllOtherUsers(currentUserId: Int): Flow<List<UserEntity>>
}

@Dao
interface PostDao {
    @Query("SELECT * FROM posts ORDER BY timestamp DESC")
    fun getAllPostsFlow(): Flow<List<PostEntity>>

    @Query("SELECT * FROM posts WHERE communityId = :communityId ORDER BY timestamp DESC")
    fun getPostsByCommunityFlow(communityId: Int): Flow<List<PostEntity>>

    @Query("SELECT * FROM posts WHERE userId = :userId ORDER BY timestamp DESC")
    fun getPostsByUserIdFlow(userId: Int): Flow<List<PostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: PostEntity): Long

    @Query("DELETE FROM posts WHERE id = :postId")
    suspend fun deletePostById(postId: Int)

    @Query("SELECT * FROM posts WHERE id = :postId LIMIT 1")
    suspend fun getPostById(postId: Int): PostEntity?

    @Update
    suspend fun updatePost(post: PostEntity)
}

@Dao
interface CommunityDao {
    @Query("SELECT * FROM communities ORDER BY memberCount DESC")
    fun getCommunitiesFlow(): Flow<List<CommunityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommunity(community: CommunityEntity): Long

    @Query("SELECT * FROM communities WHERE id = :id LIMIT 1")
    suspend fun getCommunityById(id: Int): CommunityEntity?

    @Query("UPDATE communities SET memberCount = memberCount + :delta WHERE id = :communityId")
    suspend fun updateMemberCount(communityId: Int, delta: Int)
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE (senderId = :userId1 AND receiverId = :userId2) OR (senderId = :userId2 AND receiverId = :userId1) ORDER BY timestamp ASC")
    fun getChatMessagesFlow(userId1: Int, userId2: Int): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Query("SELECT * FROM messages WHERE receiverId = :currentUserId AND isRead = 0")
    fun getUnreadMessagesFlow(currentUserId: Int): Flow<List<MessageEntity>>

    @Query("UPDATE messages SET isRead = 1 WHERE senderId = :senderId AND receiverId = :currentUserId")
    suspend fun markMessagesAsRead(senderId: Int, currentUserId: Int)
}

@Dao
interface ReportDao {
    @Query("SELECT * FROM reports ORDER BY timestamp DESC")
    fun getAllReportsFlow(): Flow<List<ReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: ReportEntity): Long

    @Query("UPDATE reports SET status = :status WHERE id = :reportId")
    suspend fun updateReportStatus(reportId: Int, status: String)

    @Query("DELETE FROM reports WHERE id = :reportId")
    suspend fun deleteReport(reportId: Int)
}

@Dao
interface ReactionDao {
    @Query("SELECT * FROM user_reactions WHERE userId = :userId AND postId = :postId")
    suspend fun getReactionsForPostAndUser(userId: Int, postId: Int): List<UserReactionEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReaction(reaction: UserReactionEntity)

    @Query("DELETE FROM user_reactions WHERE userId = :userId AND postId = :postId AND reactionType = :reactionType")
    suspend fun deleteReaction(userId: Int, postId: Int, reactionType: String)
}

@Dao
interface CommunityMemberDao {
    @Query("SELECT communityId FROM community_members WHERE userId = :userId")
    fun getJoinedCommunityIdsFlow(userId: Int): Flow<List<Int>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun joinCommunity(membership: CommunityMemberEntity)

    @Query("DELETE FROM community_members WHERE userId = :userId AND communityId = :communityId")
    suspend fun leaveCommunity(userId: Int, communityId: Int)

    @Query("SELECT EXISTS(SELECT 1 FROM community_members WHERE userId = :userId AND communityId = :communityId)")
    suspend fun isMember(userId: Int, communityId: Int): Boolean
}

// ==========================================
// 3. Database
// ==========================================

@Database(
    entities = [
        UserEntity::class,
        PostEntity::class,
        CommunityEntity::class,
        MessageEntity::class,
        ReportEntity::class,
        UserReactionEntity::class,
        CommunityMemberEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MoodSpaceDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun postDao(): PostDao
    abstract fun communityDao(): CommunityDao
    abstract fun messageDao(): MessageDao
    abstract fun reportDao(): ReportDao
    abstract fun reactionDao(): ReactionDao
    abstract fun communityMemberDao(): CommunityMemberDao

    companion object {
        @Volatile
        private var INSTANCE: MoodSpaceDatabase? = null

        fun getDatabase(context: Context): MoodSpaceDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MoodSpaceDatabase::class.java,
                    "moodspace_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
