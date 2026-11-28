package com.fotoflip.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.fotoflip.app.data.Photo
import com.fotoflip.app.ui.UiState

private data class GridItem(val photo: Photo, val caption: String?)

/**
 * Lixeira, em duas abas:
 *  - "Na fila": fotos deslizadas para a esquerda que ainda estão na galeria (nada saiu do lugar).
 *  - "Na lixeira": fotos que já estão na lixeira do Android e podem ser restauradas.
 */
@Composable
fun TrashScreen(
    ui: UiState,
    onSendQueue: () -> Unit,
    onReturnToDeck: (Collection<Long>) -> Unit,
    onRestore: (Collection<Long>) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(0) }
    var selected by remember { mutableStateOf(setOf<Long>()) }

    val gridItems: List<GridItem> = remember(tab, ui.pending, ui.trashed) {
        if (tab == 0) {
            ui.pending.map { GridItem(it, null) }
        } else {
            val now = System.currentTimeMillis()
            ui.trashed.map { trashed ->
                val caption = if (trashed.expiresAtMillis > 0) {
                    val days = ((trashed.expiresAtMillis - now) / DAY_MILLIS).coerceAtLeast(0)
                    if (days == 1L) "1 dia" else "$days dias"
                } else {
                    null
                }
                GridItem(trashed.photo, caption)
            }
        }
    }

    // Ao trocar de aba, limpa a seleção; ao mudar a lista, descarta seleções que sumiram.
    LaunchedEffect(tab) { selected = emptySet() }
    LaunchedEffect(gridItems) {
        val present = gridItems.map { it.photo.id }.toSet()
        selected = selected.filter { it in present }.toSet()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Lixeira",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
        )
        TabRow(
            selectedTabIndex = tab,
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            Tab(
                selected = tab == 0,
                onClick = { tab = 0 },
                text = { Text("Na fila (${ui.pending.size})") },
            )
            Tab(
                selected = tab == 1,
                onClick = { tab = 1 },
                text = { Text("Na lixeira (${ui.trashed.size})") },
            )
        }

        Text(
            text = if (tab == 0) {
                "Fotos que você deslizou para a esquerda. Ainda estão na galeria: envie todas de " +
                    "uma vez para a lixeira do Android (o sistema pede uma única autorização)."
            } else {
                "O Android guarda estas fotos na lixeira por um período limitado (em geral 30 dias; " +
                    "pode variar conforme o aparelho) e depois as apaga de vez. O FotoFlip nunca " +
                    "esvazia a lixeira."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        )

        if (gridItems.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = {
                        selected = if (selected.size == gridItems.size) emptySet()
                        else gridItems.map { it.photo.id }.toSet()
                    },
                ) {
                    Text(if (selected.size == gridItems.size) "Limpar seleção" else "Selecionar todas")
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            if (gridItems.isEmpty()) {
                Text(
                    text = if (tab == 0) "A fila de descarte está vazia." else "A lixeira está vazia.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 104.dp),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(gridItems, key = { it.photo.id }) { item ->
                        ThumbCell(
                            item = item,
                            isSelected = item.photo.id in selected,
                            onToggle = {
                                val id = item.photo.id
                                selected = if (id in selected) selected - id else selected + id
                            },
                        )
                    }
                }
            }
        }

        // Ações da aba atual.
        if (tab == 0 && ui.pending.isNotEmpty()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Button(
                    onClick = onSendQueue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        text = if (ui.pending.size == 1) "Enviar 1 foto para a lixeira"
                        else "Enviar ${ui.pending.size} fotos para a lixeira",
                    )
                }
                if (selected.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onReturnToDeck(selected) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text("Desfazer descarte (${selected.size})")
                    }
                }
            }
        } else if (tab == 1 && selected.isNotEmpty()) {
            Button(
                onClick = { onRestore(selected) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text("Restaurar (${selected.size})")
            }
        }
    }
}

@Composable
private fun ThumbCell(item: GridItem, isSelected: Boolean, onToggle: () -> Unit) {
    val context = LocalContext.current
    val request = remember(item.photo.uri) {
        ImageRequest.Builder(context).data(item.photo.uri).build()
    }
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onToggle),
    ) {
        AsyncImage(
            model = request,
            contentDescription = "Foto ${item.photo.displayName}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (item.caption != null) {
            Text(
                text = item.caption,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            )
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Selecionada",
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(36.dp),
            )
        }
    }
}

private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
