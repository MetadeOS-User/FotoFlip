package com.fotoflip.app.data

import android.net.Uri

/** Uma fotografia da galeria do usuário (lida do MediaStore). */
data class Photo(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    /** Data em que a foto foi tirada (ou adicionada, se a primeira não existir). */
    val dateMillis: Long,
    val sizeBytes: Long,
)

/** Uma fotografia que está na lixeira do Android. */
data class TrashedPhoto(
    val photo: Photo,
    /** Momento em que o Android apaga a foto de vez; -1 quando o sistema não informa. */
    val expiresAtMillis: Long,
)

/**
 * Estado da decisão do usuário sobre uma foto.
 *
 * - KEPT: deslizou para a direita (manter).
 * - PENDING: deslizou para a esquerda; está na "fila de descarte" do app e AINDA está na galeria.
 * - TRASHED: o usuário autorizou e a foto foi enviada para a lixeira do Android.
 */
enum class Decision { KEPT, PENDING, TRASHED }

data class DecisionEntry(val state: Decision, val decidedAt: Long)
