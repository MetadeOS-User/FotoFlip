package com.fotoflip.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fotoflip.app.R
import com.fotoflip.app.data.GalleryAccess
import com.fotoflip.app.data.Photo
import com.fotoflip.app.ui.UiState
import com.fotoflip.app.ui.components.SwipeController
import com.fotoflip.app.ui.components.SwipeDeck
import com.fotoflip.app.ui.components.SwipeDirection
import com.fotoflip.app.ui.theme.DiscardRed
import com.fotoflip.app.ui.theme.KeepGreen

/** Tela principal: uma foto por vez, com gestos e botões. */
@Composable
fun OrganizeScreen(
    ui: UiState,
    access: GalleryAccess,
    haptics: Boolean,
    onSwiped: (Photo, SwipeDirection) -> Unit,
    onUndo: () -> Unit,
    onSendToTrash: () -> Unit,
    onManageAccess: () -> Unit,
    onGoToTrash: () -> Unit,
) {
    val controller = remember { SwipeController() }

    Column(modifier = Modifier.fillMaxSize()) {
        // Cabeçalho: contador e indicador de progresso.
        Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Organizar",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = when (ui.remaining) {
                        1 -> "1 foto restante"
                        else -> "${ui.remaining} fotos restantes"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { ui.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }

        if (access == GalleryAccess.PARTIAL) {
            PartialAccessBanner(onManageAccess = onManageAccess)
        }

        if (ui.pending.isNotEmpty()) {
            PendingBar(count = ui.pending.size, onSend = onSendToTrash)
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when {
                ui.loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                ui.deck.isEmpty() -> AllDone(
                    ui = ui,
                    onSendToTrash = onSendToTrash,
                    onGoToTrash = onGoToTrash,
                )
                else -> SwipeDeck(
                    photos = ui.deck,
                    controller = controller,
                    haptics = haptics,
                    onSwiped = onSwiped,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Botões: descartar, desfazer, manter.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            val hasDeck = ui.deck.isNotEmpty() && !ui.loading
            BigActionButton(
                icon = Icons.Default.Close,
                description = "Descartar foto",
                container = DiscardRed,
                content = Color.White,
                enabled = hasDeck,
                onClick = { controller.swipe(SwipeDirection.LEFT) },
            )
            FilledTonalIconButton(
                onClick = onUndo,
                enabled = ui.canUndo,
                modifier = Modifier.size(52.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_undo),
                    contentDescription = "Desfazer última decisão",
                )
            }
            BigActionButton(
                icon = Icons.Default.Check,
                description = "Manter foto",
                container = KeepGreen,
                content = Color(0xFF06231A),
                enabled = hasDeck,
                onClick = { controller.swipe(SwipeDirection.RIGHT) },
            )
        }
    }
}

@Composable
private fun BigActionButton(
    icon: ImageVector,
    description: String,
    container: Color,
    content: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    size: Dp = 76.dp,
) {
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(size),
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Icon(imageVector = icon, contentDescription = description, modifier = Modifier.size(36.dp))
    }
}

@Composable
private fun PendingBar(count: Int, onSend: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (count == 1) "1 foto na fila de descarte" else "$count fotos na fila de descarte",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onSend) {
                Text("Enviar à lixeira", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PartialAccessBanner(onManageAccess: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Acesso parcial: o app só vê as fotos que você liberou.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onManageAccess) {
                Text("Liberar mais", color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}

@Composable
private fun AllDone(ui: UiState, onSendToTrash: () -> Unit, onGoToTrash: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (ui.totalVisible == 0) {
            Text(
                text = "Nenhuma foto encontrada",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Não há fotos disponíveis para o app na galeria.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        } else {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = KeepGreen,
                modifier = Modifier.size(64.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Tudo organizado!",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Você analisou todas as fotos disponíveis: ${ui.kept} mantidas e ${ui.discarded} descartadas.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(24.dp))
        if (ui.pending.isNotEmpty()) {
            Button(
                onClick = onSendToTrash,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(18.dp),
            ) {
                Text(
                    text = if (ui.pending.size == 1) "Enviar 1 foto para a lixeira"
                    else "Enviar ${ui.pending.size} fotos para a lixeira",
                )
            }
            Spacer(Modifier.height(10.dp))
        }
        OutlinedButton(
            onClick = onGoToTrash,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(18.dp),
        ) {
            Text("Ver lixeira")
        }
    }
}
