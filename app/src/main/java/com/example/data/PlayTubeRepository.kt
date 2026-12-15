package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PlayTubeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)
        return cleaned.ifBlank { "item_${System.currentTimeMillis()}" }
    }

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // ---------------- Profile & Channel ----------------

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .logFirestoreErrors(userId, OperationType.GET, path)
        )
    }

    suspend fun ensureUserProfileExists(displayName: String, avatarUrl: String): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "PlayTube User" }.take(80)
                val safeAvatar = avatarUrl.take(500)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "channelName" to "",
                    "channelHandle" to "",
                    "channelDescription" to "",
                    "avatarUrl" to safeAvatar,
                    "channelCreated" to false,
                    "subscriberCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createOrUpdateChannel(
        channelName: String,
        channelHandle: String,
        channelDescription: String
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val cleanName = channelName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Channel name cannot be empty" }
            val rawHandle = channelHandle.trim().ifBlank { "@${cleanName.lowercase().replace(Regex("[^a-z0-9]"), "")}" }
            val cleanHandle = (if (rawHandle.startsWith("@")) rawHandle else "@$rawHandle").take(40)
            val cleanDesc = channelDescription.trim().take(500)

            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val displayName = (auth.currentUser?.displayName ?: cleanName).take(80)
                val avatar = (auth.currentUser?.photoUrl?.toString() ?: "").take(500)
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName,
                        "channelName" to cleanName,
                        "channelHandle" to cleanHandle,
                        "channelDescription" to cleanDesc,
                        "avatarUrl" to avatar,
                        "channelCreated" to true,
                        "subscriberCount" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "channelName" to cleanName,
                        "channelHandle" to cleanHandle,
                        "channelDescription" to cleanDesc,
                        "channelCreated" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // ---------------- Subscriptions ----------------

    fun observeSubscriptions(userId: String): Flow<List<SubscriptionRecord>> = flow {
        val path = "users/$userId/subscriptions"
        emitAll(
            db.collection("users").document(userId).collection("subscriptions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SubscriptionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun toggleSubscription(channel: ChannelInfo, currentlySubscribed: Boolean): Result<Boolean> {
        var docPath = "users/unauthenticated/subscriptions/${channel.id}"
        return try {
            val uid = requireUserId()
            val safeChannelId = sanitizeId(channel.id)
            docPath = "users/$uid/subscriptions/$safeChannelId"
            val docRef = db.collection("users").document(uid)
                .collection("subscriptions").document(safeChannelId)
            if (currentlySubscribed) {
                docRef.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf(
                    "channelId" to safeChannelId,
                    "channelName" to channel.name.trim().ifBlank { "Channel" }.take(100),
                    "handle" to channel.handle.take(60),
                    "avatarUrl" to channel.avatarUrl.take(500),
                    "subscriberText" to channel.subscriberText.take(40),
                    "notificationLevel" to "ALL",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSubscriptionBell(channelId: String, level: String): Result<Unit> {
        var docPath = "users/unauthenticated/subscriptions/$channelId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeId(channelId)
            val validLevel = if (level in listOf("ALL", "PERSONALIZED", "NONE")) level else "PERSONALIZED"
            docPath = "users/$uid/subscriptions/$safeId"
            db.collection("users").document(uid)
                .collection("subscriptions").document(safeId)
                .update(
                    mapOf(
                        "notificationLevel" to validLevel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // ---------------- Watch History ----------------

    fun observeHistory(userId: String): Flow<List<HistoryRecord>> = flow {
        val path = "users/$userId/history"
        emitAll(
            db.collection("users").document(userId).collection("history")
                .snapshots()
                .map { snap ->
                    snap.toObjects(HistoryRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { (it.updatedAt ?: it.createdAt)?.seconds ?: 0L }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun recordWatchHistory(video: VideoItem, positionMs: Long, durationMs: Long): Result<Unit> {
        var docPath = "users/unauthenticated/history/${video.id}"
        return try {
            val uid = requireUserId()
            val safeVideoId = sanitizeId(video.id)
            val safeChannelId = sanitizeId(video.channelId)
            docPath = "users/$uid/history/$safeVideoId"
            val docRef = db.collection("users").document(uid)
                .collection("history").document(safeVideoId)
            val existingSnap = docRef.get().await()
            val safePos = positionMs.coerceAtLeast(0L)
            val safeDur = durationMs.coerceAtLeast(0L)
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "title" to video.title.take(200),
                        "channelName" to video.channelName.take(100),
                        "channelId" to safeChannelId,
                        "thumbnailUrl" to video.thumbnailUrl.take(500),
                        "durationText" to video.durationText.take(20),
                        "positionMs" to safePos,
                        "durationMs" to safeDur,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "videoId" to safeVideoId,
                        "title" to video.title.take(200),
                        "channelName" to video.channelName.take(100),
                        "channelId" to safeChannelId,
                        "thumbnailUrl" to video.thumbnailUrl.take(500),
                        "durationText" to video.durationText.take(20),
                        "positionMs" to safePos,
                        "durationMs" to safeDur,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeHistoryItem(videoId: String): Result<Unit> {
        var docPath = "users/unauthenticated/history/$videoId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeId(videoId)
            docPath = "users/$uid/history/$safeId"
            db.collection("users").document(uid).collection("history").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAllHistory(): Result<Unit> {
        var path = "users/unauthenticated/history"
        return try {
            val uid = requireUserId()
            path = "users/$uid/history"
            val col = db.collection("users").document(uid).collection("history")
            val docs = col.get().await()
            for (doc in docs.documents) {
                doc.reference.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---------------- Playlists ----------------

    fun observePlaylists(userId: String): Flow<List<PlaylistRecord>> = flow {
        val path = "users/$userId/playlists"
        emitAll(
            db.collection("users").document(userId).collection("playlists")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlaylistRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { (it.updatedAt ?: it.createdAt)?.seconds ?: 0L }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun createPlaylist(
        name: String,
        description: String = "",
        visibility: String = "PRIVATE",
        initialVideo: VideoItem? = null,
        fixedId: String? = null
    ): Result<String> {
        var docPath = "users/unauthenticated/playlists"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            require(cleanName.isNotEmpty()) { "Playlist name cannot be empty" }
            val validVis = if (visibility in listOf("PRIVATE", "PUBLIC", "UNLISTED")) visibility else "PRIVATE"
            val col = db.collection("users").document(uid).collection("playlists")
            val docRef = if (fixedId != null) col.document(sanitizeId(fixedId)) else col.document()
            docPath = docRef.path
            val payload = mapOf(
                "name" to cleanName,
                "description" to description.trim().take(400),
                "visibility" to validVis,
                "videoIds" to if (initialVideo != null) listOf(initialVideo.id) else emptyList<String>(),
                "thumbnailUrl" to (initialVideo?.thumbnailUrl ?: "").take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addVideoToPlaylist(playlist: PlaylistRecord, video: VideoItem): Result<Unit> {
        var docPath = "users/unauthenticated/playlists/${playlist.id}"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeId(playlist.id)
            docPath = "users/$uid/playlists/$safeId"
            val updatedIds = (playlist.videoIds + video.id).distinct().take(200)
            val thumb = playlist.thumbnailUrl.ifBlank { video.thumbnailUrl }.take(500)
            db.collection("users").document(uid).collection("playlists").document(safeId)
                .update(
                    mapOf(
                        "videoIds" to updatedIds,
                        "thumbnailUrl" to thumb,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeVideoFromPlaylist(playlist: PlaylistRecord, videoId: String): Result<Unit> {
        var docPath = "users/unauthenticated/playlists/${playlist.id}"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeId(playlist.id)
            docPath = "users/$uid/playlists/$safeId"
            val updatedIds = playlist.videoIds.filterNot { it == videoId }
            db.collection("users").document(uid).collection("playlists").document(safeId)
                .update(
                    mapOf(
                        "videoIds" to updatedIds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun renamePlaylist(playlistId: String, newName: String, visibility: String): Result<Unit> {
        var docPath = "users/unauthenticated/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeId(playlistId)
            val cleanName = newName.trim().take(100)
            require(cleanName.isNotEmpty()) { "Playlist name cannot be empty" }
            val validVis = if (visibility in listOf("PRIVATE", "PUBLIC", "UNLISTED")) visibility else "PRIVATE"
            docPath = "users/$uid/playlists/$safeId"
            db.collection("users").document(uid).collection("playlists").document(safeId)
                .update(
                    mapOf(
                        "name" to cleanName,
                        "visibility" to validVis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        var docPath = "users/unauthenticated/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeId(playlistId)
            docPath = "users/$uid/playlists/$safeId"
            db.collection("users").document(uid).collection("playlists").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveToWatchLater(video: VideoItem): Result<Unit> {
        var docPath = "users/unauthenticated/playlists/watch_later"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/playlists/watch_later"
            val docRef = db.collection("users").document(uid).collection("playlists").document("watch_later")
            val snap = docRef.get().await()
            if (!snap.exists()) {
                createPlaylist(
                    name = "Watch Later",
                    description = "Videos saved to watch later",
                    visibility = "PRIVATE",
                    initialVideo = video,
                    fixedId = "watch_later"
                )
            } else {
                val existing = snap.toObject(PlaylistRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) {
                    addVideoToPlaylist(existing, video)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // ---------------- Liked Videos ----------------

    fun observeLikedVideos(userId: String): Flow<List<LikedVideoRecord>> = flow {
        val path = "users/$userId/likedVideos"
        emitAll(
            db.collection("users").document(userId).collection("likedVideos")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LikedVideoRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun toggleLikeVideo(video: VideoItem, currentlyLiked: Boolean): Result<Boolean> {
        var docPath = "users/unauthenticated/likedVideos/${video.id}"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeId(video.id)
            docPath = "users/$uid/likedVideos/$safeId"
            val docRef = db.collection("users").document(uid).collection("likedVideos").document(safeId)
            if (currentlyLiked) {
                docRef.delete().await()
                Result.success(false)
            } else {
                docRef.set(
                    mapOf(
                        "videoId" to safeId,
                        "title" to video.title.take(200),
                        "channelName" to video.channelName.take(100),
                        "thumbnailUrl" to video.thumbnailUrl.take(500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // ---------------- User Channel Uploads ----------------

    fun observeUploads(userId: String): Flow<List<UploadedVideoRecord>> = flow {
        val path = "users/$userId/uploads"
        emitAll(
            db.collection("users").document(userId).collection("uploads")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UploadedVideoRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun publishUpload(
        title: String,
        description: String,
        category: String,
        videoUri: String,
        thumbnailUrl: String,
        shortVideo: Boolean,
        visibility: String
    ): Result<Unit> {
        var docPath = "users/unauthenticated/uploads"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(150)
            require(cleanTitle.isNotEmpty()) { "Video title is required" }
            val cleanUri = videoUri.trim().ifBlank { VideoCatalog.videos.first().streamUrl }.take(1000)
            val validVis = if (visibility in listOf("PUBLIC", "UNLISTED", "PRIVATE")) visibility else "PUBLIC"
            val docRef = db.collection("users").document(uid).collection("uploads").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "description" to description.trim().take(1000),
                    "category" to category.trim().ifBlank { "Entertainment" }.take(50),
                    "videoUri" to cleanUri,
                    "thumbnailUrl" to thumbnailUrl.take(1000),
                    "shortVideo" to shortVideo,
                    "visibility" to validVis,
                    "views" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteUpload(uploadId: String): Result<Unit> {
        var docPath = "users/unauthenticated/uploads/$uploadId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeId(uploadId)
            docPath = "users/$uid/uploads/$safeId"
            db.collection("users").document(uid).collection("uploads").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---------------- User Comments ----------------

    fun observeComments(userId: String): Flow<List<CommentRecord>> = flow {
        val path = "users/$userId/comments"
        emitAll(
            db.collection("users").document(userId).collection("comments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun addComment(videoId: String, authorName: String, authorAvatar: String, text: String): Result<Unit> {
        var docPath = "users/unauthenticated/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty" }
            val docRef = db.collection("users").document(uid).collection("comments").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "videoId" to sanitizeId(videoId),
                    "authorName" to authorName.trim().ifBlank { "You" }.take(80),
                    "authorAvatar" to authorAvatar.take(500),
                    "text" to cleanText,
                    "likes" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
