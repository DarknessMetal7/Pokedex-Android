package br.com.darknessmetal7.pokedex

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.darknessmetal7.pokedex.data.PokedexRepository
import br.com.darknessmetal7.pokedex.data.SpriteStore
import br.com.darknessmetal7.pokedex.model.PokedexDados
import br.com.darknessmetal7.pokedex.ui.ComIntroDesenvolvedora
import br.com.darknessmetal7.pokedex.ui.TelaDetalheEspecie
import br.com.darknessmetal7.pokedex.ui.TelaDetalheForma
import br.com.darknessmetal7.pokedex.ui.TelaInicial
import br.com.darknessmetal7.pokedex.ui.TelaSobre
import br.com.darknessmetal7.pokedex.ui.theme.PokedexTema
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pokédex Android — By DarknessMetal7.
 * Single-activity, só consulta, tudo embutido (sem internet).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PokedexTema {
              // Intro desenvolvedora Team Darkness Metal (não pulável)
              // por cima de tudo; o app carrega por baixo dela.
              ComIntroDesenvolvedora {
                Surface(
                    // targetSdk 35: edge-to-edge forcado no Android 15;
                    // sem insets o conteudo fica sob as barras.
                    modifier = Modifier.fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppPokedex()
                }
              }
            }
        }
    }
}

private sealed interface EstadoDados {
    data object Carregando : EstadoDados
    data class Pronto(val dados: PokedexDados) : EstadoDados
    data class Erro(val mensagem: String) : EstadoDados
}

@Composable
private fun AppPokedex() {
    val contexto = LocalContext.current
    val spriteStore = remember(contexto) { SpriteStore(contexto) }

    var tentativa by rememberSaveable { mutableIntStateOf(0) }
    val estado by produceState<EstadoDados>(
        initialValue = EstadoDados.Carregando, contexto, tentativa
    ) {
        value = EstadoDados.Carregando
        value = try {
            val dados = withContext(Dispatchers.IO) {
                PokedexRepository.carregar(contexto)
            }
            EstadoDados.Pronto(dados)
        } catch (e: Exception) {
            EstadoDados.Erro(e.message ?: "erro desconhecido")
        }
    }

    when (val atual = estado) {
        EstadoDados.Carregando -> TelaCarregando()
        is EstadoDados.Erro -> TelaErro(atual.mensagem) { tentativa++ }
        is EstadoDados.Pronto -> Navegacao(atual.dados, spriteStore)
    }
}

/**
 * Navegação simples e previsível:
 * inicial -> espécie -> forma; inicial -> sobre.
 * O botão voltar do Android segue o mesmo caminho.
 */
@Composable
private fun Navegacao(dados: PokedexDados, spriteStore: SpriteStore) {
    // "inicial", "especie", "forma" ou "sobre"
    var tela by rememberSaveable { mutableStateOf("inicial") }
    var dexSelecionado by rememberSaveable { mutableIntStateOf(0) }
    var indiceFormaSelecionada by rememberSaveable { mutableIntStateOf(-1) }

    val voltarParaInicial = { tela = "inicial" }
    val voltarParaEspecie = { tela = "especie" }

    when (tela) {
        "especie" -> {
            val especie = dados.especiePorDex(dexSelecionado)
            if (especie == null) {
                TelaNaoEncontrado(voltarParaInicial)
            } else {
                BackHandler { voltarParaInicial() }
                TelaDetalheEspecie(
                    dados = dados,
                    spriteStore = spriteStore,
                    especie = especie,
                    aoVoltar = voltarParaInicial,
                    aoAbrirForma = { indice ->
                        indiceFormaSelecionada = indice
                        tela = "forma"
                    }
                )
            }
        }
        "forma" -> {
            val forma = dados.formas.getOrNull(indiceFormaSelecionada)
                ?.takeIf { it.dex == dexSelecionado }
            if (forma == null) {
                TelaNaoEncontrado(voltarParaEspecie)
            } else {
                BackHandler { voltarParaEspecie() }
                TelaDetalheForma(
                    dados = dados,
                    spriteStore = spriteStore,
                    forma = forma,
                    aoVoltar = voltarParaEspecie
                )
            }
        }
        "sobre" -> {
            BackHandler { voltarParaInicial() }
            TelaSobre(aoVoltar = voltarParaInicial)
        }
        else -> {
            TelaInicial(
                dados = dados,
                spriteStore = spriteStore,
                aoAbrirEspecie = { dex ->
                    dexSelecionado = dex
                    tela = "especie"
                },
                aoAbrirSobre = { tela = "sobre" }
            )
        }
    }
}

@Composable
private fun TelaCarregando() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Carregando a Pokédex…",
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun TelaErro(mensagem: String, aoTentarDeNovo: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Não foi possível carregar os dados",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Os dados embutidos não puderam ser lidos ($mensagem). " +
                    "Tente de novo; se continuar, reinstale o app.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = aoTentarDeNovo) { Text("Tentar de novo") }
        }
    }
}

@Composable
private fun TelaNaoEncontrado(aoVoltar: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Pokémon não encontrado",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = aoVoltar) { Text("Voltar") }
        }
    }
}
