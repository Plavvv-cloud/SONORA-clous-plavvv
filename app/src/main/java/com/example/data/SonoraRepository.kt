package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.LikedTrackDocument
import com.example.model.LyricCodec
import com.example.model.PlaylistDocument
import com.example.model.PublicTrackDocument
import com.example.model.SonoraTrack
import com.example.model.TrackDocument
import com.example.model.TrackOrigin
import com.example.model.UserProfile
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

class SonoraRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to save your Sonora data.")
    }

    private fun handleStreamError(error: Throwable, operation: OperationType, path: String, uid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, operation, path)
        }
        throw error
    }

    // --- User Profile ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, userId) }
        )
    }

    suspend fun ensureProfile(userId: String, displayName: String, email: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account mismatch while creating profile." }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "Sonora Listener" }.take(60)
                val baseHandle = (email?.substringBefore("@") ?: safeName)
                    .lowercase()
                    .replace(Regex("[^a-z0-9_]"), "")
                    .take(30)
                    .ifBlank { "artist_${uid.take(6).lowercase()}" }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "artistHandle" to baseHandle,
                    "bio" to "Free music listener & creator on Sonora.",
                    "favoriteGenres" to listOf("Synthwave", "Lo-Fi", "Indie"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        artistHandle: String,
        bio: String,
        favoriteGenres: List<String>,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val cleanName = displayName.trim().take(60)
            val cleanHandle = artistHandle.trim().removePrefix("@")
                .replace(Regex("[^a-zA-Z0-9_.]"), "")
                .take(40)
            require(cleanName.isNotBlank()) { "Display name cannot be empty." }
            require(cleanHandle.isNotBlank()) { "Artist handle cannot be empty." }
            val docRef = db.collection("users").document(uid)
            val payload = mapOf(
                "displayName" to cleanName,
                "artistHandle" to cleanHandle,
                "bio" to bio.trim().take(240),
                "favoriteGenres" to favoriteGenres.map { it.take(32) }.take(10),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Private Tracks (Uploaded & AI Studio) ---

    fun observeUserTracks(userId: String): Flow<List<TrackDocument>> = flow {
        val path = "users/$userId/tracks"
        emitAll(
            db.collection("users").document(userId).collection("tracks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TrackDocument::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    // --- Public Community Tracks ---

    fun observePublicTracks(userId: String): Flow<List<PublicTrackDocument>> = flow {
        val path = "public_tracks"
        emitAll(
            db.collection("public_tracks")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PublicTrackDocument::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    suspend fun saveUserTrack(
        track: SonoraTrack,
        publishToCommunity: Boolean,
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tracks"
        return try {
            val uid = requireUserId()
            val privateRef = db.collection("users").document(uid).collection("tracks").document()
            path = privateRef.path

            val sourceType = if (track.origin == TrackOrigin.UPLOAD) "upload" else "ai_studio"
            val encodedLyrics = LyricCodec.encode(track.lyrics)
            val safeChords = track.chords.map { it.trim().take(16) }.filter { it.isNotEmpty() }.take(12)

            var publicTrackId: String? = null
            if (publishToCommunity) {
                val publicRef = db.collection("public_tracks").document()
                publicTrackId = publicRef.id
                val publicPayload = mapOf(
                    "userId" to uid,
                    "visibility" to "public",
                    "title" to track.title.trim().take(120).ifBlank { "Untitled Track" },
                    "artistName" to track.artistName.trim().take(80).ifBlank { "Sonora Artist" },
                    "albumTitle" to track.albumTitle.trim().take(100).ifBlank { "Single" },
                    "genre" to track.genre.trim().take(40).ifBlank { "Synthwave" },
                    "mood" to track.mood.trim().take(60).ifBlank { "Atmospheric" },
                    "durationSec" to track.durationSec.coerceIn(10, 900).toLong(),
                    "bpm" to track.bpm.coerceIn(50, 220).toLong(),
                    "musicalKey" to track.musicalKey.trim().take(16).ifBlank { "Am" },
                    "synthStyle" to track.synthStyle.trim().take(32).ifBlank { "synthwave" },
                    "chords" to safeChords,
                    "sourceType" to sourceType,
                    "artworkKey" to track.artworkKey.trim().take(40).ifBlank { "neon" },
                    "lyrics" to encodedLyrics,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                publicRef.set(publicPayload).await()
            }

            val privatePayload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "title" to track.title.trim().take(120).ifBlank { "Untitled Track" },
                "artistName" to track.artistName.trim().take(80).ifBlank { "Sonora Artist" },
                "albumTitle" to track.albumTitle.trim().take(100).ifBlank { "Single" },
                "genre" to track.genre.trim().take(40).ifBlank { "Synthwave" },
                "mood" to track.mood.trim().take(60).ifBlank { "Atmospheric" },
                "durationSec" to track.durationSec.coerceIn(10, 900).toLong(),
                "bpm" to track.bpm.coerceIn(50, 220).toLong(),
                "musicalKey" to track.musicalKey.trim().take(16).ifBlank { "Am" },
                "synthStyle" to track.synthStyle.trim().take(32).ifBlank { "synthwave" },
                "chords" to safeChords,
                "sourceType" to sourceType,
                "localUri" to track.localUri?.take(1000),
                "artworkKey" to track.artworkKey.trim().take(40).ifBlank { "neon" },
                "lyrics" to encodedLyrics,
                "favorite" to false,
                "published" to publishToCommunity,
                "publicTrackId" to publicTrackId,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            privateRef.set(privatePayload).await()
            Result.success(privateRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTrackLyrics(track: SonoraTrack, newLyrics: List<com.example.model.LyricLine>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tracks/${track.id}"
        return try {
            val uid = requireUserId()
            val encoded = LyricCodec.encode(newLyrics)
            val docRef = db.collection("users").document(uid).collection("tracks").document(track.id)
            path = docRef.path
            docRef.update(
                mapOf(
                    "lyrics" to encoded,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            val pubId = track.publicTrackId
            if (track.published && !pubId.isNullOrBlank()) {
                db.collection("public_tracks").document(pubId).update(
                    mapOf(
                        "lyrics" to encoded,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishExistingTrack(track: SonoraTrack): Result<String> {
        var path = "public_tracks"
        return try {
            val uid = requireUserId()
            val publicRef = db.collection("public_tracks").document()
            path = publicRef.path
            val sourceType = if (track.origin == TrackOrigin.UPLOAD) "upload" else "ai_studio"
            val publicPayload = mapOf(
                "userId" to uid,
                "visibility" to "public",
                "title" to track.title.trim().take(120),
                "artistName" to track.artistName.trim().take(80),
                "albumTitle" to track.albumTitle.trim().take(100),
                "genre" to track.genre.trim().take(40),
                "mood" to track.mood.trim().take(60),
                "durationSec" to track.durationSec.coerceIn(10, 900).toLong(),
                "bpm" to track.bpm.coerceIn(50, 220).toLong(),
                "musicalKey" to track.musicalKey.trim().take(16),
                "synthStyle" to track.synthStyle.trim().take(32),
                "chords" to track.chords.take(12),
                "sourceType" to sourceType,
                "artworkKey" to track.artworkKey.trim().take(40),
                "lyrics" to LyricCodec.encode(track.lyrics),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            publicRef.set(publicPayload).await()
            db.collection("users").document(uid).collection("tracks").document(track.id)
                .update(
                    mapOf(
                        "published" to true,
                        "publicTrackId" to publicRef.id,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(publicRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserTrack(track: SonoraTrack): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tracks/${track.id}"
        return try {
            val uid = requireUserId()
            val pubId = track.publicTrackId
            if (track.origin == TrackOrigin.COMMUNITY && !pubId.isNullOrBlank()) {
                path = "public_tracks/$pubId"
                db.collection("public_tracks").document(pubId).delete().await()
                return Result.success(Unit)
            }
            val docRef = db.collection("users").document(uid).collection("tracks").document(track.id)
            path = docRef.path
            docRef.delete().await()
            if (!pubId.isNullOrBlank()) {
                db.collection("public_tracks").document(pubId).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Playlists ---

    fun observePlaylists(userId: String): Flow<List<PlaylistDocument>> = flow {
        val path = "users/$userId/playlists"
        emitAll(
            db.collection("users").document(userId).collection("playlists")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PlaylistDocument::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    suspend fun createPlaylist(
        name: String,
        description: String,
        artworkKey: String,
        trackIds: List<String> = emptyList(),
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/playlists"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotBlank()) { "Playlist name cannot be empty." }
            val docRef = db.collection("users").document(uid).collection("playlists").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "description" to description.trim().take(240),
                "artworkKey" to artworkKey.trim().take(40).ifBlank { "solstice" },
                "trackIds" to trackIds.distinct().map { it.take(128) }.take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlaylistTracks(playlistId: String, trackIds: List<String>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("playlists").document(playlistId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "trackIds" to trackIds.distinct().map { it.take(128) }.take(100),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("playlists").document(playlistId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Likes ---

    fun observeLikedIds(userId: String): Flow<Set<String>> = flow {
        val path = "users/$userId/likes"
        emitAll(
            db.collection("users").document(userId).collection("likes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LikedTrackDocument::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.trackId.ifBlank { it.id } }.toSet()
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    suspend fun setTrackLiked(trackId: String, liked: Boolean): Result<Unit> {
        val safeDocId = trackId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/likes/$safeDocId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("likes").document(safeDocId)
            path = docRef.path
            if (liked) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "trackId" to safeDocId,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
