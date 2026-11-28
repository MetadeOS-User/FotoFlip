package com.fotoflip.app.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Acesso às fotos pelo MediaStore.
 *
 * O app NUNCA apaga arquivos diretamente. Para descartar usa [createTrashRequest], que mostra uma
 * janela oficial do Android pedindo autorização e move as fotos para a lixeira do sistema
 * (API 30+). O prazo de retenção (em geral 30 dias) é controlado pelo Android.
 */
class MediaRepository(context: Context) {

    private val resolver: ContentResolver = context.applicationContext.contentResolver
    private val imagesUri: Uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

    data class Snapshot(val photos: List<Photo>, val trashed: List<TrashedPhoto>)

    /** Lê as fotos visíveis (sem as da lixeira) e as fotos que estão na lixeira. */
    suspend fun loadSnapshot(): Snapshot = withContext(Dispatchers.IO) {
        Snapshot(photos = queryPhotos(), trashed = queryTrashed())
    }

    /** Fotos fora da lixeira, da mais recente para a mais antiga. */
    private fun queryPhotos(): List<Photo> {
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.SIZE,
        )
        val sortOrder =
            "${MediaStore.Images.Media.DATE_ADDED} DESC, ${MediaStore.Images.Media._ID} DESC"

        val photos = ArrayList<Photo>()
        resolver.query(imagesUri, projection, null, null, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val takenCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val taken = cursor.getLong(takenCol)
                val added = cursor.getLong(addedCol)
                photos.add(
                    Photo(
                        id = id,
                        uri = ContentUris.withAppendedId(imagesUri, id),
                        displayName = cursor.getString(nameCol) ?: "",
                        dateMillis = if (taken > 0) taken else added * 1000L,
                        sizeBytes = cursor.getLong(sizeCol),
                    ),
                )
            }
        }
        return photos
    }

    /** Fotos que estão na lixeira do Android (as que o app consegue enxergar). */
    private fun queryTrashed(): List<TrashedPhoto> {
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.SIZE,
            MediaStore.MediaColumns.DATE_EXPIRES,
        )
        val args = Bundle().apply {
            putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_ONLY)
        }

        val trashed = ArrayList<TrashedPhoto>()
        try {
            resolver.query(imagesUri, projection, args, null)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val takenCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
                val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val expiresCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_EXPIRES)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val taken = cursor.getLong(takenCol)
                    val added = cursor.getLong(addedCol)
                    val expiresSeconds = cursor.getLong(expiresCol)
                    // Para exibir a miniatura de um item da lixeira, a URI precisa "incluir lixeira".
                    val uri = MediaStore.setIncludeTrashed(ContentUris.withAppendedId(imagesUri, id))
                    trashed.add(
                        TrashedPhoto(
                            photo = Photo(
                                id = id,
                                uri = uri,
                                displayName = cursor.getString(nameCol) ?: "",
                                dateMillis = if (taken > 0) taken else added * 1000L,
                                sizeBytes = cursor.getLong(sizeCol),
                            ),
                            expiresAtMillis = if (expiresSeconds > 0) expiresSeconds * 1000L else -1L,
                        ),
                    )
                }
            }
        } catch (e: SecurityException) {
            // Sem acesso à lixeira neste momento: a aba apenas fica vazia.
        }
        return trashed.sortedByDescending { it.expiresAtMillis }
    }

    /**
     * Cria o pedido de autorização do sistema para mover fotos para a lixeira ([trash] = true)
     * ou tirá-las dela ([trash] = false). A janela é mostrada ao executar o [IntentSender].
     * Um único pedido pode conter várias fotos (autorização em lote).
     */
    fun createTrashRequest(ids: List<Long>, trash: Boolean): IntentSender {
        val uris = ids.map { ContentUris.withAppendedId(imagesUri, it) }
        return MediaStore.createTrashRequest(resolver, uris, trash).intentSender
    }
}
