package com.t8rin.embeddedpicker.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.t8rin.embeddedpicker.domain.MediaRetriever
import com.t8rin.embeddedpicker.domain.model.Album
import com.t8rin.embeddedpicker.domain.model.AllowedMedia
import com.t8rin.embeddedpicker.domain.model.Media
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

class AndroidMediaRetriever(
    context: Context
) : MediaRetriever {

    private val appContext: Context = context.applicationContext
    private val resolver: ContentResolver = appContext.contentResolver

    @OptIn(FlowPreview::class)
    override fun observeMediaChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }

            override fun onChange(selfChange: Boolean, uri: Uri?) {
                trySend(Unit)
            }
        }
        resolver.registerContentObserver(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            true,
            observer
        )
        awaitClose {
            resolver.unregisterContentObserver(observer)
        }
    }
        .conflate()
        .debounce(OBSERVER_DEBOUNCE_MS)

    override fun getAlbums(): Flow<List<Album>> = flow {
        val albumsById = LinkedHashMap<Long, Album>()
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)

        val projection = arrayOf(
            MediaStore.Images.Media.BUCKET_ID,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.RELATIVE_PATH,
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DATE_MODIFIED
        )

        val bundle = Bundle().apply {
            putStringArray(
                ContentResolver.QUERY_ARG_SORT_COLUMNS,
                arrayOf(MediaStore.Images.Media.DATE_MODIFIED)
            )
            putInt(
                ContentResolver.QUERY_ARG_SORT_DIRECTION,
                ContentResolver.QUERY_SORT_DIRECTION_DESCENDING
            )
        }

        resolver.query(collection, projection, bundle, null)?.use { cursor ->
            val bucketIdCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_ID)
            val bucketNameCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            val relativePathCol = cursor.getColumnIndex(MediaStore.Images.Media.RELATIVE_PATH)
            val idCol = cursor.getColumnIndex(MediaStore.Images.Media._ID)
            val dateModifiedCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_MODIFIED)

            while (cursor.moveToNext()) {
                val id = cursor.getOptionalLong(idCol) ?: continue
                val bucketId = cursor.getOptionalLong(bucketIdCol) ?: continue
                val bucketName = cursor.getOptionalString(bucketNameCol)?.takeIf { it.isNotBlank() }
                    ?: cursor.getOptionalString(relativePathCol)
                        ?.trimEnd('/')
                        ?.substringAfterLast('/')
                        ?.takeIf { it.isNotBlank() }
                    ?: Build.MODEL
                val relativePath = cursor.getOptionalString(relativePathCol).orEmpty()
                val dateModified = cursor.getOptionalLong(dateModifiedCol) ?: 0L
                val uri = ContentUris.withAppendedId(collection, id).toString()

                val existing = albumsById[bucketId]
                if (existing == null) {
                    albumsById[bucketId] = Album(
                        id = bucketId,
                        label = bucketName,
                        uri = uri,
                        pathToThumbnail = "",
                        relativePath = relativePath,
                        timestamp = dateModified,
                        count = 1L
                    )
                } else {
                    val nextCount = existing.count + 1L
                    albumsById[bucketId] = if (dateModified > existing.timestamp) {
                        existing.copy(
                            uri = uri,
                            timestamp = dateModified,
                            count = nextCount
                        )
                    } else {
                        existing.copy(count = nextCount)
                    }
                }
            }
        }

        val sortedAlbums = albumsById.values.sortedByDescending { it.timestamp }
        emit(sortedAlbums)
    }
        .flowOn(Dispatchers.IO)
        .conflate()

    override fun getMedia(albumId: Long, allowedMedia: AllowedMedia): Flow<List<Media>> = flow {
        val mediaItems = mutableListOf<Media>()
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)

        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.DATE_MODIFIED,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.BUCKET_ID
        )

        val selectionParts = mutableListOf<String>()
        val selectionArgs = mutableListOf<String>()

        if (albumId != Album.ALL_ID) {
            selectionParts.add("${MediaStore.Images.Media.BUCKET_ID} = ?")
            selectionArgs.add(albumId.toString())
        }

        val bundle = Bundle().apply {
            if (selectionParts.isNotEmpty()) {
                putString(ContentResolver.QUERY_ARG_SQL_SELECTION, selectionParts.joinToString(" AND "))
                putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, selectionArgs.toTypedArray())
            }
            putStringArray(
                ContentResolver.QUERY_ARG_SORT_COLUMNS,
                arrayOf(MediaStore.Images.Media.DATE_MODIFIED)
            )
            putInt(
                ContentResolver.QUERY_ARG_SORT_DIRECTION,
                ContentResolver.QUERY_SORT_DIRECTION_DESCENDING
            )
        }

        val requiredExt = (allowedMedia as? AllowedMedia.Photos)?.ext?.lowercase()

        resolver.query(collection, projection, bundle, null)?.use { cursor ->
            val idCol = cursor.getColumnIndex(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)
            val sizeCol = cursor.getColumnIndex(MediaStore.Images.Media.SIZE)
            val mimeCol = cursor.getColumnIndex(MediaStore.Images.Media.MIME_TYPE)
            val dateAddedCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
            val dateModifiedCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_MODIFIED)
            val dateTakenCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_TAKEN)
            val widthCol = cursor.getColumnIndex(MediaStore.Images.Media.WIDTH)
            val heightCol = cursor.getColumnIndex(MediaStore.Images.Media.HEIGHT)
            val bucketIdCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_ID)

            while (cursor.moveToNext()) {
                val id = cursor.getOptionalLong(idCol) ?: continue
                val name = cursor.getOptionalString(nameCol).orEmpty()
                val size = cursor.getOptionalLong(sizeCol) ?: 0L
                val mimeType = cursor.getOptionalString(mimeCol).orEmpty()
                val dateAdded = cursor.getOptionalLong(dateAddedCol) ?: 0L
                val dateModified = cursor.getOptionalLong(dateModifiedCol) ?: dateAdded
                val dateTaken = cursor.getOptionalLong(dateTakenCol) ?: 0L
                val width = cursor.getOptionalInt(widthCol) ?: 0
                val height = cursor.getOptionalInt(heightCol) ?: 0
                val bucketId = cursor.getOptionalLong(bucketIdCol) ?: 0L
                val uri = ContentUris.withAppendedId(collection, id).toString()

                val item = Media(
                    id = id,
                    displayName = name,
                    size = size,
                    mimeType = mimeType,
                    dateAdded = dateAdded,
                    dateModified = dateModified,
                    uri = uri,
                    bucketId = bucketId,
                    dateTaken = dateTaken,
                    width = width,
                    height = height
                )

                if (requiredExt != null && !item.fileExtension.equals(requiredExt, ignoreCase = true)) {
                    continue
                }
                mediaItems.add(item)
            }
        }

        emit(mediaItems)
    }
        .flowOn(Dispatchers.IO)
        .conflate()

    private fun Cursor.getOptionalLong(index: Int): Long? {
        return if (index >= 0 && !isNull(index)) getLong(index) else null
    }

    private fun Cursor.getOptionalInt(index: Int): Int? {
        return if (index >= 0 && !isNull(index)) getInt(index) else null
    }

    private fun Cursor.getOptionalString(index: Int): String? {
        return if (index >= 0 && !isNull(index)) getString(index) else null
    }

    private companion object {
        const val OBSERVER_DEBOUNCE_MS = 800L
    }
}
