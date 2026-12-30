package com.chjulian.journal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveSectionCard
import com.chjulian.journal.designsystem.theme.JournalTheme
import com.chjulian.journal.designsystem.theme.LocalJournalFonts

/**
 * Required by Health Connect to explain how health data is used locally on device.
 */
class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JournalTheme {
                HealthRationaleScreen(onClose = ::finish)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HealthRationaleScreen(onClose: () -> Unit) {
    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                text = "Tu salud, solo en tu diario",
                style = LocalJournalFonts.current.topBarBrand,
                color = MaterialTheme.colorScheme.onBackground,
            )
            ExpressiveSectionCard(
                title = "Datos de lectura opcional",
                subtitle = "Pasos, sueño y minutos activos",
                icon = Icons.Rounded.Favorite,
            ) {
                Text(
                    text = "Journal lee únicamente el resumen diario de pasos, sesiones de sueño y entrenamientos cuando decides adjuntarlo a una entrada o revisar tus promedios en Progreso.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ExpressiveSectionCard(
                title = "Privacidad local",
                subtitle = "Sin servidores ni anuncios",
                icon = Icons.Rounded.Lock,
            ) {
                Text(
                    text = "Los datos se guardan cifrados dentro de tu teléfono junto con tu entrada. Nunca salen del dispositivo, no se venden ni se comparten con terceros.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = onClose,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Entendido")
            }
        }
    }
}
