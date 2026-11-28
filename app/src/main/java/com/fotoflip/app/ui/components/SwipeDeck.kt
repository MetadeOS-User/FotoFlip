package com.fotoflip.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.fotoflip.app.data.Photo
import com.fotoflip.app.ui.theme.DiscardRed
import com.fotoflip.app.ui.theme.KeepGreen
import com.fotoflip.app.ui.theme.PhotoCardBackground
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import kotlin.math.abs
import kotlin.math.roundToInt

enum class SwipeDirection { LEFT, RIGHT }

/**
 * Permite que os botões "Manter" e "Descartar" façam a carta do topo voar para o lado,
 * com a mesma animação do gesto de deslizar.
 */
class SwipeController {
    private val _events = MutableSharedFlow<SwipeDirection>(extraBufferCapacity = 1)
    val events: SharedFlow<SwipeDirection> = _events.asSharedFlow()

    fun swipe(direction: SwipeDirection) {
        _events.tryEmit(direction)
    }
}

/**
 * Pilha de fotos. [photos] vem da primeira (topo) para a última (fundo).
 * Direita = manter (verde), esquerda = descartar (vermelho).
 */
@Composable
fun SwipeDeck(
    photos: List<Photo>,
    controller: SwipeController,
    haptics: Boolean,
    onSwiped: (Photo, SwipeDirection) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
        // Desenha do fundo para o topo, para o topo ficar por cima.
        for (index in photos.indices.reversed()) {
            val photo = photos[index]
            key(photo.id) {
                DeckCard(
                    photo = photo,
                    depth = index,
                    widthPx = widthPx,
                    controller = controller,
                    haptics = haptics,
                    onSwiped = onSwiped,
                )
            }
        }
    }
}

/** Estado de uma carta: posição horizontal animável e trava para evitar swipes duplicados. */
private class CardState(private val widthPx: Float) {
    val offsetX = Animatable(0f)
    var flying by mutableStateOf(false)

    /** Distância mínima arrastada para a decisão valer. */
    val threshold: Float get() = widthPx * 0.28f

    suspend fun flyOut(direction: SwipeDirection, onDone: () -> Unit) {
        if (flying) return
        flying = true
        val target = if (direction == SwipeDirection.RIGHT) widthPx * 1.5f else -widthPx * 1.5f
        offsetX.animateTo(target, tween(durationMillis = 240))
        onDone()
    }
}

@Composable
private fun DeckCard(
    photo: Photo,
    depth: Int,
    widthPx: Float,
    controller: SwipeController,
    haptics: Boolean,
    onSwiped: (Photo, SwipeDirection) -> Unit,
) {
    val isTop = depth == 0
    val state = remember(widthPx) { CardState(widthPx) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val currentOnSwiped by rememberUpdatedState(onSwiped)
    val currentHaptics by rememberUpdatedState(haptics)

    val finish: (SwipeDirection) -> Unit = { direction ->
        if (currentHaptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        currentOnSwiped(photo, direction)
    }

    // Botões da tela disparam a mesma animação do gesto.
    LaunchedEffect(isTop, state) {
        if (isTop) {
            controller.events.collect { direction ->
                state.flyOut(direction) { finish(direction) }
            }
        }
    }

    // Cartas de trás ficam um pouco menores e mais baixas; ao subir de posição, animam suavemente.
    val liftPx = with(LocalDensity.current) { 14.dp.toPx() }
    val scale by animateFloatAsState(targetValue = 1f - 0.05f * depth, label = "deckScale")
    val lift by animateFloatAsState(targetValue = liftPx * depth, label = "deckLift")

    val dragModifier = if (isTop) {
        Modifier.pointerInput(photo.id, widthPx) {
            detectHorizontalDragGestures(
                onDragEnd = {
                    scope.launch {
                        val x = state.offsetX.value
                        when {
                            x > state.threshold ->
                                state.flyOut(SwipeDirection.RIGHT) { finish(SwipeDirection.RIGHT) }
                            x < -state.threshold ->
                                state.flyOut(SwipeDirection.LEFT) { finish(SwipeDirection.LEFT) }
                            else -> state.offsetX.animateTo(
                                0f,
                                spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            )
                        }
                    }
                },
                onDragCancel = {
                    scope.launch { state.offsetX.animateTo(0f) }
                },
                onHorizontalDrag = { change, dragAmount ->
                    change.consume()
                    if (!state.flying) {
                        scope.launch { state.offsetX.snapTo(state.offsetX.value + dragAmount) }
                    }
                },
            )
        }
    } else {
        Modifier
    }

    val progress = (abs(state.offsetX.value) / state.threshold).coerceIn(0f, 1f)
    val swipingRight = state.offsetX.value > 0f

    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .offset { IntOffset(state.offsetX.value.roundToInt(), 0) }
            .graphicsLayer {
                rotationZ = (state.offsetX.value / widthPx) * 16f
                scaleX = scale
                scaleY = scale
                translationY = lift
            }
            .then(dragModifier),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = PhotoCardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val context = LocalContext.current
            val request = remember(photo.uri) {
                ImageRequest.Builder(context).data(photo.uri).build()
            }
            AsyncImage(
                model = request,
                contentDescription = "Foto ${photo.displayName}",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )

            // Data da foto, sobre um degradê para manter a legibilidade.
            val dateText = remember(photo.id) {
                DateFormat.getDateInstance(DateFormat.LONG).format(Date(photo.dateMillis))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)),
                        ),
                    )
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Text(
                    text = dateText,
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            // Indicação visual da decisão: verde = manter, vermelho = descartar.
            if (isTop && progress > 0f) {
                val tint = if (swipingRight) KeepGreen else DiscardRed
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tint.copy(alpha = 0.32f * progress)),
                )
                if (swipingRight) {
                    Stamp(
                        text = "MANTER",
                        color = KeepGreen,
                        alignment = Alignment.TopStart,
                        rotation = -12f,
                        stampAlpha = progress,
                    )
                } else {
                    Stamp(
                        text = "DESCARTAR",
                        color = DiscardRed,
                        alignment = Alignment.TopEnd,
                        rotation = 12f,
                        stampAlpha = progress,
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxScope.Stamp(
    text: String,
    color: Color,
    alignment: Alignment,
    rotation: Float,
    stampAlpha: Float,
) {
    Text(
        text = text,
        color = color,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        modifier = Modifier
            .align(alignment)
            .padding(28.dp)
            .graphicsLayer { alpha = stampAlpha }
            .rotate(rotation)
            .border(4.dp, color, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}
