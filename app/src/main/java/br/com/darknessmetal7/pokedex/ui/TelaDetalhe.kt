package br.com.darknessmetal7.pokedex.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import br.com.darknessmetal7.pokedex.data.SpriteStore
import br.com.darknessmetal7.pokedex.model.Especie
import br.com.darknessmetal7.pokedex.model.Forma
import br.com.darknessmetal7.pokedex.model.PokedexDados
import br.com.darknessmetal7.pokedex.model.formatarAltura
import br.com.darknessmetal7.pokedex.model.formatarMultiplicador
import br.com.darknessmetal7.pokedex.model.formatarPeso
import br.com.darknessmetal7.pokedex.model.multiplicadorEfetividade
import br.com.darknessmetal7.pokedex.model.normalizarBusca

/** Detalhes completos de uma espécie. */
@Composable
fun TelaDetalheEspecie(
    dados: PokedexDados,
    spriteStore: SpriteStore,
    especie: Especie,
    aoVoltar: () -> Unit,
    aoAbrirForma: (Int) -> Unit
) {
    var learnsetAberto by rememberSaveable(especie.dex) { mutableStateOf(false) }
    var buscaGolpe by rememberSaveable(especie.dex) { mutableStateOf("") }

    val nomesLearnset = remember(dados, especie) {
        especie.learnset.mapNotNull { dados.nomeGolpe(it) }
    }
    val learnsetFiltrado = remember(nomesLearnset, buscaGolpe) {
        val termo = normalizarBusca(buscaGolpe)
        if (termo.isEmpty()) nomesLearnset
        else nomesLearnset.filter { normalizarBusca(it).contains(termo) }
    }
    // Índice em dados.formas: nomes de forma podem se repetir na mesma
    // espécie (ex.: Urshifu Gigantamax), então o nome não serve de chave.
    val formas = remember(dados, especie) {
        dados.formas.withIndex().filter { it.value.dex == especie.dex }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            CabecalhoDetalhe(
                spriteStore = spriteStore,
                dexSprite = especie.dex,
                titulo = especie.nome,
                subtitulo = "#%04d • Geração %d".format(especie.dex, especie.geracao),
                tipos = especie.tipos,
                nomesTipos = dados.tipos,
                aoVoltar = aoVoltar
            )
            if (especie.ehVitrine) {
                Spacer(Modifier.height(8.dp))
                AvisoSemJogo3DS()
            }
        }

        item {
            TituloSecao("Dados gerais")
            LinhaInfo("Altura", formatarAltura(especie.alturaDm))
            LinhaInfo("Peso", formatarPeso(especie.pesoHg))
            LinhaInfo("Geração", especie.geracao.toString())
        }

        item {
            TituloSecao("Habilidades")
            SecaoHabilidades(
                dados, especie.habilidades, especie.habilidadeOculta
            )
        }

        item {
            TituloSecao("Stats base")
            StatsBase(especie.stats, especie.totalStats)
        }

        item {
            TituloSecao("Fraquezas e resistências")
            SecaoEfetividade(dados, especie.tipos)
        }

        item {
            TituloSecao("Evolução")
            Text(especie.evolucao, style = MaterialTheme.typography.bodyLarge)
        }

        if (formas.isNotEmpty()) {
            item { TituloSecao("Formas (${formas.size})") }
            items(formas, key = { it.index }) { (indice, forma) ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { aoAbrirForma(indice) }
                        .semantics {
                            role = Role.Button
                            contentDescription = "Abrir detalhes da forma ${forma.nome}"
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SpritePokemon(
                            spriteStore, forma.dex, forma.nome, 56.dp,
                            indiceForma = forma.indice
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = forma.nome,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Geração ${forma.geracao} • " +
                                    forma.descricao,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            ChipsTipos(forma.tipos, dados.tipos)
                        }
                    }
                }
            }
        }

        item {
            TituloSecao("Golpes principais")
            if (especie.golpesPrincipais.isEmpty()) {
                Text("—", style = MaterialTheme.typography.bodyMedium)
            } else {
                especie.golpesPrincipais.forEach { golpe ->
                    Text("• $golpe", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        item {
            TituloSecao("Learnset completo (${nomesLearnset.size} golpes)")
            Text(
                text = "Todos os golpes que ${especie.nome} pode aprender " +
                    "(união dos jogos). Toque para expandir e pesquisar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = { learnsetAberto = !learnsetAberto }) {
                Text(
                    if (learnsetAberto) "Ocultar learnset"
                    else "Mostrar learnset completo"
                )
            }
            if (learnsetAberto) {
                OutlinedTextField(
                    value = buscaGolpe,
                    onValueChange = { buscaGolpe = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Pesquisar golpe no learnset") },
                    placeholder = { Text("Ex.: Thunderbolt") },
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                if (learnsetFiltrado.isEmpty()) {
                    Text(
                        text = "Nenhum golpe encontrado para essa busca.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "${learnsetFiltrado.size} golpe(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (learnsetAberto) {
            items(learnsetFiltrado, key = { it }) { golpe ->
                Text(
                    text = "• $golpe",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }

        item {
            TituloSecao("Melhores combinações")
            CartaoSet("Singles", especie.setSingles)
            Spacer(Modifier.height(12.dp))
            CartaoSet("Duplas / VGC", especie.setDuplas)
        }
    }
}

/** Detalhes de uma forma regional/alternativa. */
@Composable
fun TelaDetalheForma(
    dados: PokedexDados,
    spriteStore: SpriteStore,
    forma: Forma,
    aoVoltar: () -> Unit
) {
    val especieBase = remember(dados, forma) { dados.especiePorDex(forma.dex) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            CabecalhoDetalhe(
                spriteStore = spriteStore,
                dexSprite = forma.dex,
                titulo = forma.nome,
                subtitulo = "Forma de ${especieBase?.nome ?: "#${forma.dex}"} • " +
                    "Geração ${forma.geracao}",
                tipos = forma.tipos,
                nomesTipos = dados.tipos,
                indiceForma = forma.indice,
                aoVoltar = aoVoltar
            )
            if (forma.indice in 284..291) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Sem sprite próprio desta forma na fonte: " +
                        "mostrando o da espécie base " +
                        "(${especieBase?.nome ?: forma.dex}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (forma.ehVitrine) {
                Spacer(Modifier.height(8.dp))
                AvisoSemJogo3DS()
            }
        }

        item {
            TituloSecao("Sobre esta forma")
            Text(forma.descricao, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            LinhaInfo("Espécie base", especieBase?.nome ?: "#${forma.dex}")
            LinhaInfo("Geração da forma", forma.geracao.toString())
        }

        item {
            TituloSecao("Habilidades")
            SecaoHabilidades(dados, forma.habilidades, forma.habilidadeOculta)
        }

        item {
            TituloSecao("Stats base")
            StatsBase(forma.stats, forma.totalStats)
        }

        item {
            TituloSecao("Fraquezas e resistências")
            SecaoEfetividade(dados, forma.tipos)
        }

        item {
            TituloSecao("Golpes principais")
            if (forma.golpesPrincipais.isEmpty()) {
                Text("—", style = MaterialTheme.typography.bodyMedium)
            } else {
                forma.golpesPrincipais.forEach { golpe ->
                    Text("• $golpe", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        item {
            TituloSecao("Melhores combinações")
            CartaoSet("Singles", forma.setSingles)
            Spacer(Modifier.height(12.dp))
            CartaoSet("Duplas / VGC", forma.setDuplas)
        }
    }
}

@Composable
private fun CabecalhoDetalhe(
    spriteStore: SpriteStore,
    dexSprite: Int,
    titulo: String,
    subtitulo: String,
    tipos: List<Int>,
    nomesTipos: List<String>,
    aoVoltar: () -> Unit,
    indiceForma: Int = -1
) {
    Column {
        TextButton(onClick = aoVoltar) { Text("‹ Voltar") }
        Row(verticalAlignment = Alignment.CenterVertically) {
            SpritePokemon(spriteStore, dexSprite, titulo, 128.dp, indiceForma = indiceForma)
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                ChipsTipos(tipos, nomesTipos)
            }
        }
    }
}

@Composable
private fun AvisoSemJogo3DS() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Text(
            text = "Este Pokémon/forma é de geração posterior ao " +
                "Nintendo 3DS e não existe nos jogos de 3DS. " +
                "Ele aparece aqui só para consulta — este app não edita " +
                "saves nem injeta nada.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun LinhaInfo(rotulo: String, valor: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = rotulo,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SecaoHabilidades(
    dados: PokedexDados,
    habilidades: List<String>,
    habilidadeOculta: String?
) {
    if (habilidades.isEmpty() && habilidadeOculta == null) {
        Text(
            text = "Sem habilidade registrada nos dados oficiais " +
                "(algumas Mega de evento ainda não têm habilidade).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        habilidades.forEach { nome ->
            BlocoHabilidade(dados, nome, oculta = false)
        }
        if (habilidadeOculta != null) {
            BlocoHabilidade(dados, habilidadeOculta, oculta = true)
        }
    }
}

@Composable
private fun BlocoHabilidade(dados: PokedexDados, nome: String, oculta: Boolean) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = nome,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (oculta) {
                Text(
                    text = "(oculta)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        val descricao = dados.descricaoHabilidade(nome)
        Text(
            text = descricao
                ?: "Descrição ainda não incluída nos dados embutidos.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SecaoEfetividade(dados: PokedexDados, tiposDefesa: List<Int>) {
    val porMultiplicador = remember(dados, tiposDefesa) {
        dados.tipos.indices
            .map { atk ->
                atk to multiplicadorEfetividade(dados.efetividade, atk, tiposDefesa)
            }
            .groupBy { it.second }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LinhaEfetividade(dados, "Fraquezas", porMultiplicador, listOf(4.0, 2.0))
        LinhaEfetividade(dados, "Resistências", porMultiplicador, listOf(0.5, 0.25))
        LinhaEfetividade(dados, "Imunidades", porMultiplicador, listOf(0.0))
    }
}

@Composable
private fun LinhaEfetividade(
    dados: PokedexDados,
    rotulo: String,
    porMultiplicador: Map<Double, List<Pair<Int, Double>>>,
    multiplicadores: List<Double>
) {
    val entradas = multiplicadores.flatMap { mult ->
        porMultiplicador[mult].orEmpty().map { (tipo, m) -> tipo to m }
    }
    Column {
        Text(
            text = rotulo,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (entradas.isEmpty()) {
            Text("—", style = MaterialTheme.typography.bodyMedium)
        } else {
            entradas.forEach { (tipo, mult) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 2.dp)
                ) {
                    ChipTipo(dados.tipos.getOrElse(tipo) { "?" }, tipo)
                    Text(
                        text = formatarMultiplicador(mult),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
