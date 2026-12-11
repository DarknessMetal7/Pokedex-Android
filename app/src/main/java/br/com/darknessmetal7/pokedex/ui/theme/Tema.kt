package br.com.darknessmetal7.pokedex.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Tema escuro preto + roxo, identidade do DarknessMetal7. */
private val EsquemaCores = darkColorScheme(
    primary = Color(0xFFB388FF),
    onPrimary = Color(0xFF1A0533),
    primaryContainer = Color(0xFF4A148C),
    onPrimaryContainer = Color(0xFFEDE7F6),
    secondary = Color(0xFFCE93D8),
    onSecondary = Color(0xFF2A0A2E),
    secondaryContainer = Color(0xFF38006B),
    onSecondaryContainer = Color(0xFFF3E5F5),
    background = Color(0xFF0A0612),
    onBackground = Color(0xFFF3EFFF),
    surface = Color(0xFF17102A),
    onSurface = Color(0xFFF3EFFF),
    surfaceVariant = Color(0xFF241845),
    onSurfaceVariant = Color(0xFFCFC4E8),
    outline = Color(0xFF6A5A9E),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF3E0000)
)

@Composable
fun PokedexTema(conteudo: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EsquemaCores,
        typography = Typography(),
        content = conteudo
    )
}

/**
 * Cores dos 18 tipos, na mesma ordem de PokedexDados.tipos:
 * Normal, Lutador, Voador, Veneno, Terra, Pedra, Inseto, Fantasma,
 * Aço, Fogo, Água, Grama, Elétrico, Psíquico, Gelo, Dragão, Sombrio, Fada.
 */
val CoresTipos: List<Color> = listOf(
    Color(0xFFA8A77A), // Normal
    Color(0xFFC22E28), // Lutador
    Color(0xFFA98FF3), // Voador
    Color(0xFFA33EA1), // Veneno
    Color(0xFFE2BF65), // Terra
    Color(0xFFB6A136), // Pedra
    Color(0xFFA6B91A), // Inseto
    Color(0xFF735797), // Fantasma
    Color(0xFFB7B7CE), // Aço
    Color(0xFFEE8130), // Fogo
    Color(0xFF6390F0), // Água
    Color(0xFF7AC74C), // Grama
    Color(0xFFF7D02C), // Elétrico
    Color(0xFFF95587), // Psíquico
    Color(0xFF96D9D6), // Gelo
    Color(0xFF6F35FC), // Dragão
    Color(0xFF705746), // Sombrio
    Color(0xFFD685AD)  // Fada
)

fun corDoTipo(indice: Int): Color =
    CoresTipos.getOrElse(indice) { Color(0xFF9E9E9E) }

/** Cor do texto sobre o chip do tipo (preto nos tipos claros). */
fun corTextoDoTipo(indice: Int): Color = when (indice) {
    // Terra, Pedra, Inseto, Aço, Elétrico, Gelo: fundo claro
    4, 5, 6, 8, 12, 14 -> Color(0xFF1A1A1A)
    else -> Color.White
}
