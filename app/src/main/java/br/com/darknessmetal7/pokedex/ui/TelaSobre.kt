package br.com.darknessmetal7.pokedex.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.darknessmetal7.pokedex.R

/** Tela Sobre: banner, autor, fontes dos dados e avisos. */
@Composable
fun TelaSobre(aoVoltar: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TextButton(onClick = aoVoltar) { Text("‹ Voltar") }
            Image(
                painter = painterResource(R.drawable.banner),
                contentDescription = "Banner da Pokédex — By DarknessMetal7",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Pokédex Android",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "By DarknessMetal7",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Versão 1.1 • consulta offline da Pokédex Nacional",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            TituloSecao("O que este app faz")
            TextoSobre(
                "Consulta completa das 1.025 espécies (Gens 1–9) e de " +
                    "297 formas: tipos, habilidades com descrição, stats " +
                    "base, altura/peso, evolução, learnset completo e " +
                    "melhores combinações para Singles e Duplas/VGC."
            )
            TextoSobre(
                "É só consulta: o app não edita saves, não injeta nada " +
                    "e não usa internet. Dados e sprites (1.025 espécies + 289 formas) " +
                    "vão embutidos no APK."
            )
            TextoSobre(
                "Espécies da Gen 8/9 e formas posteriores aparecem " +
                    "só para consulta, porque não existem nos jogos " +
                    "de Nintendo 3DS."
            )
        }

        item {
            TituloSecao("Fontes dos dados")
            TextoSobre(
                "Dados reaproveitados dos projetos Pokédex 3DS Edition " +
                    "e Pokémon Comparator, do mesmo autor: tipos, stats, " +
                    "habilidades e golpes dos dados oficiais dos jogos " +
                    "(via PokéAPI, conferidos contra a Pokédex oficial, " +
                    "Serebii e Pokémon Database); altura, peso e " +
                    "learnsets da base da PokéAPI; evoluções, descrições " +
                    "e sets em pt-BR escritos para esses projetos."
            )
            TextoSobre(
                "Sets marcados como “Consagrado” são combinações " +
                    "reconhecidas do competitivo; sets marcados como " +
                    "“Sugestão” foram gerados a partir dos dados " +
                    "oficiais e devem ser lidos como sugestão."
            )
            TextoSobre(
                "Nomes de Pokémon, golpes, habilidades, itens e " +
                    "natures ficam em inglês, como nos jogos; a " +
                    "interface e as descrições são em português brasileiro."
            )
        }

        item {
            TituloSecao("Avisos")
            TextoSobre(
                "Projeto de fã, sem afiliação com Nintendo, Game Freak " +
                    "ou The Pokémon Company. Pokémon e os nomes " +
                    "relacionados pertencem aos seus respectivos donos."
            )
            TextoSobre(
                "Esta versão ainda não foi testada no Redmi 13C do " +
                    "autor. Se algo travar, fechar ou ficar estranho, " +
                    "anote o que aconteceu para corrigirmos na próxima " +
                    "versão."
            )
        }
    }
}

@Composable
private fun TextoSobre(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}
