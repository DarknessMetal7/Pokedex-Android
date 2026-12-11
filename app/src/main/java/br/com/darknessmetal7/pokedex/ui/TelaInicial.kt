package br.com.darknessmetal7.pokedex.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.darknessmetal7.pokedex.data.SpriteStore
import br.com.darknessmetal7.pokedex.model.Especie
import br.com.darknessmetal7.pokedex.model.PokedexDados
import br.com.darknessmetal7.pokedex.model.filtrarEspecies

/**
 * Tela inicial: busca por nome/número, filtro por geração e tipo,
 * alternância lista/grade. A rolagem usa LazyColumn/LazyVerticalGrid,
 * então só os cartões visíveis são compostos (1.025 espécies).
 */
@Composable
fun TelaInicial(
    dados: PokedexDados,
    spriteStore: SpriteStore,
    aoAbrirEspecie: (Int) -> Unit,
    aoAbrirSobre: () -> Unit
) {
    var busca by rememberSaveable { mutableStateOf("") }
    var geracao by rememberSaveable { mutableIntStateOf(0) } // 0 = todas
    var tipo by rememberSaveable { mutableIntStateOf(-1) }   // -1 = todos
    var emGrade by rememberSaveable { mutableStateOf(false) }

    val filtradas by remember(dados, busca, geracao, tipo) {
        derivedStateOf { filtrarEspecies(dados.especies, busca, geracao, tipo) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Cabeçalho
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pokédex Android",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "1.025 espécies • só consulta, sem internet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = aoAbrirSobre) { Text("Sobre") }
        }

        OutlinedTextField(
            value = busca,
            onValueChange = { busca = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            label = { Text("Buscar por nome ou número") },
            placeholder = { Text("Ex.: Pikachu, umbreon, 25") },
            singleLine = true
        )

        Spacer(Modifier.height(8.dp))

        // Filtro por geração
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChipFiltro("Todas as gerações", geracao == 0) { geracao = 0 }
            for (gen in 1..9) {
                ChipFiltro("Gen $gen", geracao == gen) { geracao = gen }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Filtro por tipo
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChipFiltro("Todos os tipos", tipo == -1) { tipo = -1 }
            dados.tipos.forEachIndexed { indice, nome ->
                ChipFiltro(nome, tipo == indice) { tipo = indice }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${filtradas.size} Pokémon",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            ChipFiltro("Lista", !emGrade) { emGrade = false }
            Box(modifier = Modifier.padding(start = 8.dp)) {
                ChipFiltro("Grade", emGrade) { emGrade = true }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (filtradas.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Nenhum Pokémon encontrado",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Confira a busca ou limpe os filtros de " +
                            "geração e tipo para ver a lista completa.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = {
                        busca = ""
                        geracao = 0
                        tipo = -1
                    }) { Text("Limpar busca e filtros") }
                }
            }
        } else if (emGrade) {
            GradeEspecies(filtradas, dados, spriteStore, aoAbrirEspecie)
        } else {
            ListaEspecies(filtradas, dados, spriteStore, aoAbrirEspecie)
        }
    }
}

@Composable
private fun ChipFiltro(texto: String, selecionado: Boolean, aoClicar: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selecionado) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        contentColor = if (selecionado) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clickable { aoClicar() }
            .semantics {
                role = Role.Button
                contentDescription =
                    if (selecionado) "$texto (selecionado)" else texto
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = texto,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selecionado) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun ListaEspecies(
    especies: List<Especie>,
    dados: PokedexDados,
    spriteStore: SpriteStore,
    aoAbrirEspecie: (Int) -> Unit
) {
    val estado = rememberLazyListState()
    LazyColumn(
        state = estado,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(especies, key = { it.dex }) { especie ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { aoAbrirEspecie(especie.dex) }
                    .semantics {
                        role = Role.Button
                        contentDescription =
                            "Abrir detalhes de ${especie.nome}, número ${especie.dex}"
                    },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SpritePokemon(spriteStore, especie.dex, especie.nome, 64.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "#%04d".format(especie.dex),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = especie.nome,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        ChipsTipos(especie.tipos, dados.tipos)
                    }
                    if (especie.ehVitrine) {
                        SeloVitrine()
                    }
                }
            }
        }
    }
}

@Composable
private fun GradeEspecies(
    especies: List<Especie>,
    dados: PokedexDados,
    spriteStore: SpriteStore,
    aoAbrirEspecie: (Int) -> Unit
) {
    val estado = rememberLazyGridState()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 108.dp),
        state = estado,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(especies, key = { it.dex }) { especie ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { aoAbrirEspecie(especie.dex) }
                    .semantics {
                        role = Role.Button
                        contentDescription =
                            "Abrir detalhes de ${especie.nome}, número ${especie.dex}"
                    },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SpritePokemon(spriteStore, especie.dex, especie.nome, 72.dp)
                    Text(
                        text = "#%04d".format(especie.dex),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = especie.nome,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    ChipsTipos(especie.tipos, dados.tipos)
                    if (especie.ehVitrine) {
                        Spacer(Modifier.height(4.dp))
                        SeloVitrine()
                    }
                }
            }
        }
    }
}
