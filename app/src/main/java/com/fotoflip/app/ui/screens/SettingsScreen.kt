package com.fotoflip.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fotoflip.app.BuildConfig
import com.fotoflip.app.data.AppSettings
import com.fotoflip.app.data.GalleryAccess
import com.fotoflip.app.data.ThemeMode

@Composable
fun SettingsScreen(
    settings: AppSettings,
    access: GalleryAccess,
    onNewestFirst: (Boolean) -> Unit,
    onHaptics: (Boolean) -> Unit,
    onTheme: (ThemeMode) -> Unit,
    onManageAccess: () -> Unit,
    onResetProgress: () -> Unit,
) {
    val context = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text(
            text = "Configurações",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )

        SectionTitle("Ordem das fotos")
        RadioRow(
            label = "Mais recentes primeiro",
            selected = settings.newestFirst,
            onClick = { onNewestFirst(true) },
        )
        RadioRow(
            label = "Mais antigas primeiro",
            selected = !settings.newestFirst,
            onClick = { onNewestFirst(false) },
        )

        SectionTitle("Aparência")
        RadioRow("Escuro", settings.theme == ThemeMode.DARK) { onTheme(ThemeMode.DARK) }
        RadioRow("Claro", settings.theme == ThemeMode.LIGHT) { onTheme(ThemeMode.LIGHT) }
        RadioRow("Seguir o sistema", settings.theme == ThemeMode.SYSTEM) { onTheme(ThemeMode.SYSTEM) }

        SectionTitle("Gestos")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = settings.haptics,
                    onValueChange = onHaptics,
                    role = Role.Switch,
                )
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Vibrar ao deslizar",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Switch(checked = settings.haptics, onCheckedChange = null)
        }

        SectionTitle("Acesso às fotos")
        Text(
            text = when (access) {
                GalleryAccess.FULL -> "Acesso a todas as fotos."
                GalleryAccess.PARTIAL -> "Acesso parcial: só as fotos que você liberou."
                GalleryAccess.NONE -> "Sem acesso às fotos."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onManageAccess,
            shape = RoundedCornerShape(14.dp),
        ) {
            Text("Gerenciar acesso")
        }
        TextButton(onClick = { openAppSettings(context) }) {
            Text("Abrir configurações do app no Android")
        }

        SectionTitle("Progresso")
        Text(
            text = "Reiniciar apaga apenas o histórico de decisões do FotoFlip, para você analisar " +
                "as fotos de novo. Nenhuma foto é alterada ou apagada.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { confirmReset = true },
            shape = RoundedCornerShape(14.dp),
        ) {
            Text("Reiniciar progresso", color = MaterialTheme.colorScheme.error)
        }

        SectionTitle("Privacidade")
        Text(
            text = "O FotoFlip não tem permissão de internet. As fotos são lidas e organizadas só no " +
                "seu aparelho, e nada é enviado para servidores. Fotos descartadas vão para a " +
                "lixeira do Android e o app nunca a esvazia.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(24.dp))
        Text(
            text = "FotoFlip ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reiniciar progresso?") },
            text = {
                Text(
                    "As fotos que você já analisou voltarão para a pilha. " +
                        "Nenhuma foto será apagada ou movida.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmReset = false
                        onResetProgress()
                    },
                ) {
                    Text("Reiniciar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text("Cancelar")
                }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Spacer(Modifier.height(24.dp))
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
    )
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}
