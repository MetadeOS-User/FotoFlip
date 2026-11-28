package com.fotoflip.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fotoflip.app.R

/** Tela de início: apresentação do FotoFlip e botão para começar. */
@Composable
fun HomeScreen(
    hasAccess: Boolean,
    loading: Boolean,
    remaining: Int,
    reviewed: Int,
    onStart: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.logo_fotoflip),
            contentDescription = "Logo do FotoFlip",
            modifier = Modifier
                .size(168.dp)
                .clip(RoundedCornerShape(38.dp)),
        )
        Spacer(Modifier.height(28.dp))
        Text(
            text = "FotoFlip",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Organize sua galeria deslizando.",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Deslize para a direita para manter a foto e para a esquerda para descartar. " +
                "Nada é apagado de verdade: as fotos descartadas vão para a lixeira do Android " +
                "e você pode recuperá-las.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Text(
                text = if (reviewed > 0) "Continuar" else "Começar",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        if (hasAccess && !loading) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = when {
                    remaining == 0 -> "Nenhuma foto esperando análise."
                    remaining == 1 -> "1 foto esperando análise."
                    else -> "$remaining fotos esperando análise."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(28.dp))
        Text(
            text = "Tudo acontece no seu aparelho. Nenhuma foto é enviada para a internet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
