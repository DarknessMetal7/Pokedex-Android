package br.com.darknessmetal7.pokedex.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.darknessmetal7.pokedex.data.SpriteStore
import br.com.darknessmetal7.pokedex.model.PokeSet
import br.com.darknessmetal7.pokedex.ui.theme.corDoTipo
import br.com.darknessmetal7.pokedex.ui.theme.corTextoDoTipo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Sprite embutido da espécie, carregado fora da thread principal. */
@Composable
fun SpritePokemon(
    spriteStore: SpriteStore,
    dex: Int,
    nome: String,
    tamanho: Dp,
    modifier: Modifier = Modifier
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, spriteStore, dex) {
        value = withContext(Dispatchers.IO) { spriteStore.carregar(dex) }
    }
    Box(
        modifier = modifier
            .size(tamanho)
            .semantics { contentDescription = "Sprite de $nome" },
        contentAlignment = Alignment.Center
    ) {
        val atual = bitmap
        if (atual != null) {
            Image(
                bitmap = atual.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.size(tamanho),
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.None
            )
        } else {
            Text(
                text = "?",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Chip colorido com o nome do tipo em pt-BR. */
@Composable
fun ChipTipo(nomeTipo: String, indiceTipo: Int) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(corDoTipo(indiceTipo))
            .padding(horizontal = 10.dp, vertical = 3.dp)
            .semantics { contentDescription = "Tipo $nomeTipo" }
    ) {
        Text(
            text = nomeTipo,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = corTextoDoTipo(indiceTipo)
        )
    }
}

@Composable
fun ChipsTipos(tipos: List<Int>, nomesTipos: List<String>) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        tipos.forEach { indice ->
            ChipTipo(nomesTipos.getOrElse(indice) { "?" }, indice)
        }
    }
}

/** Selo para Gen 8/9 e formas posteriores: não existem no 3DS. */
@Composable
fun SeloVitrine() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xFFB71C1C))
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .semantics {
                contentDescription =
                    "Só de vitrine: não existe nos jogos de Nintendo 3DS"
            }
    ) {
        Text(
            text = "Só de vitrine",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@Composable
fun TituloSecao(texto: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = texto,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        Spacer(Modifier.height(8.dp))
    }
}

private val NomesStats = listOf(
    "HP", "Ataque", "Defesa", "Atq. Esp.", "Def. Esp.", "Velocidade"
)

/** Stats base com barras (escala até 255) e total. */
@Composable
fun StatsBase(stats: List<Int>, total: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        stats.forEachIndexed { indice, valor ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = NomesStats.getOrElse(indice) { "Stat" },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.width(92.dp)
                )
                Text(
                    text = valor.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(40.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .semantics {
                            contentDescription =
                                "${NomesStats.getOrElse(indice) { "Stat" }}: $valor"
                        }
                ) {
                    val fracao = (valor / 255f).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fracao)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(corBarraStat(valor))
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Total",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(92.dp)
            )
            Text(
                text = total.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun corBarraStat(valor: Int): Color = when {
    valor < 50 -> Color(0xFFE53935)
    valor < 80 -> Color(0xFFFB8C00)
    valor < 110 -> Color(0xFFFDD835)
    valor < 140 -> Color(0xFF7CB342)
    else -> Color(0xFF00ACC1)
}

/** Cartão de set competitivo, marcado como Sugestão ou Consagrado. */
@Composable
fun CartaoSet(titulo: String, set: PokeSet) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (set.sugestao) Color(0xFF6A1B9A)
                            else Color(0xFF2E7D32)
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (set.sugestao) "Sugestão" else "Consagrado",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            LinhaSet("Item", set.item.ifBlank { "—" })
            LinhaSet("Habilidade", set.habilidade.ifBlank { "—" })
            LinhaSet("Nature", set.nature.ifBlank { "—" })
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Golpes",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (set.golpes.isEmpty()) {
                Text("—", style = MaterialTheme.typography.bodyMedium)
            } else {
                set.golpes.forEach { golpe ->
                    Text("• $golpe", style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (set.sugestao) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Set gerado a partir dos dados oficiais (tipos, " +
                        "stats, habilidades e learnset). Leia como sugestão, " +
                        "não como set consagrado de torneio.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LinhaSet(rotulo: String, valor: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = rotulo,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(92.dp)
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
