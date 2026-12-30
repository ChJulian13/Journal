package com.chjulian.journal.feature.habits.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.ui.graphics.vector.ImageVector
import com.chjulian.journal.domain.model.HabitDirection

internal enum class ActionPlanField {
    IDENTITY,
    CUE,
    MOTIVATION,
    FRICTION,
    REWARD,
}

internal data class ActionPlanFieldTemplate(
    val field: ActionPlanField,
    val title: String,
    val subtitle: String,
    val placeholder: String,
    val icon: ImageVector,
    val suggestions: List<String>,
)

internal fun actionPlanTemplatesFor(direction: HabitDirection): List<ActionPlanFieldTemplate> =
    when (direction) {
        HabitDirection.BUILD -> listOf(
            ActionPlanFieldTemplate(
                field = ActionPlanField.IDENTITY,
                title = "Quién quiero ser",
                subtitle = "Define la identidad que refuerza este hábito",
                placeholder = "Ej. Soy una persona que cuida su mente cada día",
                icon = Icons.Rounded.Person,
                suggestions = listOf(
                    "Cuido mi energía cada día",
                    "Soy constante con lo que empiezo",
                    "Priorizo mi bienestar",
                ),
            ),
            ActionPlanFieldTemplate(
                field = ActionPlanField.CUE,
                title = "Cuándo y dónde",
                subtitle = "Qué rutina previa o señal visible lo activa",
                placeholder = "Ej. Después de desayunar, libro sobre la mesa",
                icon = Icons.Rounded.LocationOn,
                suggestions = listOf(
                    "Justo al despertar",
                    "Después de desayunar",
                    "Al terminar de trabajar",
                    "Antes de dormir",
                ),
            ),
            ActionPlanFieldTemplate(
                field = ActionPlanField.MOTIVATION,
                title = "Por qué importa",
                subtitle = "Qué lo hace disfrutable o valioso para ti",
                placeholder = "Ej. Me ayuda a despejar la mente y dormir mejor",
                icon = Icons.Rounded.Favorite,
                suggestions = listOf(
                    "Me da calma mental",
                    "Acompañarlo con música",
                    "Ver crecer mi constancia",
                ),
            ),
            ActionPlanFieldTemplate(
                field = ActionPlanField.FRICTION,
                title = "Versión mínima",
                subtitle = "Tu paso de 2 minutos para días con poca energía",
                placeholder = "Ej. Leer solo una página o estirar 2 minutos",
                icon = Icons.Rounded.Bolt,
                suggestions = listOf(
                    "Solo 2 minutos",
                    "Empezar con una página",
                    "Dejar todo listo la noche anterior",
                ),
            ),
            ActionPlanFieldTemplate(
                field = ActionPlanField.REWARD,
                title = "Recompensa inmediata",
                subtitle = "Cómo reconocer tu esfuerzo justo al terminar",
                placeholder = "Ej. Preparar mi té favorito y marcar el día",
                icon = Icons.Rounded.Celebration,
                suggestions = listOf(
                    "Marcar el día en la app",
                    "Un café o té tranquilo",
                    "5 minutos de descanso libre",
                ),
            ),
        )

        HabitDirection.QUIT -> listOf(
            ActionPlanFieldTemplate(
                field = ActionPlanField.IDENTITY,
                title = "Quién quiero ser",
                subtitle = "Define cómo te ves al soltar o reducir esto",
                placeholder = "Ej. Soy una persona que elige cómo usar su tiempo",
                icon = Icons.Rounded.Person,
                suggestions = listOf(
                    "Elijo con calma cómo actuar",
                    "Cuido mi atención y mi descanso",
                    "No dependo de este impulso",
                ),
            ),
            ActionPlanFieldTemplate(
                field = ActionPlanField.CUE,
                title = "Qué evitar",
                subtitle = "Qué detona el impulso y cómo quitarlo de tu vista",
                placeholder = "Ej. Dejar el teléfono fuera del cuarto al dormir",
                icon = Icons.Rounded.VisibilityOff,
                suggestions = listOf(
                    "Silenciar notificaciones",
                    "Dejarlo fuera de mi alcance",
                    "Evitarlo cuando estoy cansado",
                    "Cambiar de habitación al sentir ganas",
                ),
            ),
            ActionPlanFieldTemplate(
                field = ActionPlanField.MOTIVATION,
                title = "Por qué soltarlo",
                subtitle = "Qué te quita hoy y qué ganas al dejarlo",
                placeholder = "Ej. Duermo mejor y tengo más foco al despertar",
                icon = Icons.Rounded.AutoAwesome,
                suggestions = listOf(
                    "Dormir mejor",
                    "Más tiempo para lo importante",
                    "Menos ansiedad y culpa",
                ),
            ),
            ActionPlanFieldTemplate(
                field = ActionPlanField.FRICTION,
                title = "Barrera de freno",
                subtitle = "Qué obstáculo pondrás para hacerlo más difícil",
                placeholder = "Ej. Cerrar sesión siempre al terminar",
                icon = Icons.Rounded.Block,
                suggestions = listOf(
                    "Esperar 10 minutos antes",
                    "Cerrar sesión al terminar",
                    "Usar un temporizador límite",
                    "Sustituir por tomar agua",
                ),
            ),
            ActionPlanFieldTemplate(
                field = ActionPlanField.REWARD,
                title = "Compromiso",
                subtitle = "Qué recordarás o harás si aparece el impulso",
                placeholder = "Ej. Escribir cómo me sentí en mi diario",
                icon = Icons.Rounded.Handshake,
                suggestions = listOf(
                    "Anotar qué detonó el impulso",
                    "Contárselo a alguien de confianza",
                    "Volver mañana sin castigarme",
                ),
            ),
        )
    }
