package br.com.darknessmetal7.pokedex.model

import java.text.Normalizer

/** Um set competitivo (singles ou duplas/VGC). */
data class PokeSet(
    val item: String,
    val habilidade: String,
    val nature: String,
    val golpes: List<String>,
    /** true = sugestão gerada a partir dos dados; false = set consagrado. */
    val sugestao: Boolean
)

/** Espécie da Pokédex Nacional (1–1025). */
data class Especie(
    val dex: Int,
    val nome: String,
    /** Índices em [PokedexDados.tipos] (1 ou 2 tipos). */
    val tipos: List<Int>,
    val habilidades: List<String>,
    val habilidadeOculta: String?,
    /** HP, Ataque, Defesa, Atq. Esp., Def. Esp., Velocidade. */
    val stats: List<Int>,
    val golpesPrincipais: List<String>,
    /** Altura em decímetros (7 = 0,7 m). */
    val alturaDm: Int,
    /** Peso em hectogramas (69 = 6,9 kg). */
    val pesoHg: Int,
    val evolucao: String,
    val setSingles: PokeSet,
    val setDuplas: PokeSet,
    /** Ids dos golpes do learnset completo (ver [PokedexDados.golpes]). */
    val learnset: List<Int>
) {
    val geracao: Int get() = geracaoDeDex(dex)
    /** Gen 8/9 não existe nos jogos de 3DS: só de vitrine. */
    val ehVitrine: Boolean get() = geracao >= 8
    val totalStats: Int get() = stats.sum()
}

/** Forma regional/alternativa de uma espécie. */
data class Forma(
    val dex: Int,
    val nome: String,
    val tipos: List<Int>,
    val habilidades: List<String>,
    val habilidadeOculta: String?,
    val stats: List<Int>,
    val golpesPrincipais: List<String>,
    /** Geração em que a forma estreou (Mega = 6, Gigantamax = 8...). */
    val geracao: Int,
    val descricao: String,
    val setSingles: PokeSet,
    val setDuplas: PokeSet,
    /** Índice global da forma (0–296): nome do sprite em formas/%03d.png. */
    val indice: Int = -1
) {
    val ehVitrine: Boolean get() = geracao >= 8
    val totalStats: Int get() = stats.sum()
}

/** Todos os dados embutidos (assets/pokedex.json). */
data class PokedexDados(
    /** Nomes dos 18 tipos em pt-BR, na ordem da tabela de efetividade. */
    val tipos: List<String>,
    /** [ataque][defesa]: 0, 5 (0,5x), 10 (1x) ou 20 (2x). */
    val efetividade: List<List<Int>>,
    /** Nome do golpe pelo id (null = id não usado). */
    val golpes: List<String?>,
    /** Descrição pt-BR por nome de habilidade. */
    val habilidadesDesc: Map<String, String>,
    val especies: List<Especie>,
    val formas: List<Forma>
) {
    fun especiePorDex(dex: Int): Especie? = especies.firstOrNull { it.dex == dex }

    fun formasDaEspecie(dex: Int): List<Forma> = formas.filter { it.dex == dex }

    fun nomeGolpe(id: Int): String? = golpes.getOrNull(id)

    fun descricaoHabilidade(nome: String): String? = habilidadesDesc[nome]
}

/** Geração de estreia pelo número da Dex Nacional. */
fun geracaoDeDex(dex: Int): Int = when {
    dex <= 151 -> 1
    dex <= 251 -> 2
    dex <= 386 -> 3
    dex <= 493 -> 4
    dex <= 649 -> 5
    dex <= 721 -> 6
    dex <= 809 -> 7
    dex <= 898 -> 8
    else -> 9
}

/**
 * Multiplicador de um golpe do tipo [tipoAtaque] contra um Pokémon com
 * [tiposDefesa] (ex.: 0.0, 0.25, 0.5, 1.0, 2.0, 4.0).
 */
fun multiplicadorEfetividade(
    efetividade: List<List<Int>>,
    tipoAtaque: Int,
    tiposDefesa: List<Int>
): Double {
    if (tipoAtaque !in efetividade.indices) return 1.0
    var mult = 1.0
    for (defesa in tiposDefesa) {
        if (defesa !in efetividade[tipoAtaque].indices) continue
        mult *= efetividade[tipoAtaque][defesa] / 10.0
    }
    return mult
}

/** Remove acentos e baixa a caixa, para busca tolerante ("pikachu", "25"). */
fun normalizarBusca(texto: String): String {
    val semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
    return semAcento.lowercase().trim()
}

/**
 * Filtra espécies por busca (nome ou número), geração (0 = todas) e
 * tipo (-1 = todos). Mantém a ordem da Dex.
 */
fun filtrarEspecies(
    especies: List<Especie>,
    busca: String,
    geracao: Int,
    tipo: Int
): List<Especie> {
    val termo = normalizarBusca(busca)
    return especies.filter { especie ->
        (geracao == 0 || especie.geracao == geracao) &&
            (tipo < 0 || tipo in especie.tipos) &&
            (termo.isEmpty() ||
                normalizarBusca(especie.nome).contains(termo) ||
                especie.dex.toString() == termo ||
                especie.dex.toString().padStart(4, '0') == termo)
    }
}

/** Formata altura em metros com vírgula: 7 dm -> "0,7 m". */
fun formatarAltura(alturaDm: Int): String =
    "${alturaDm / 10},${alturaDm % 10} m"

/** Formata peso em quilos com vírgula: 69 hg -> "6,9 kg". */
fun formatarPeso(pesoHg: Int): String =
    "${pesoHg / 10},${pesoHg % 10} kg"

/** Rótulo do multiplicador: 4.0 -> "4x", 0.25 -> "0,25x". */
fun formatarMultiplicador(mult: Double): String = when (mult) {
    0.0 -> "0x"
    0.25 -> "0,25x"
    0.5 -> "0,5x"
    1.0 -> "1x"
    2.0 -> "2x"
    4.0 -> "4x"
    else -> "${mult.toString().replace('.', ',')}x"
}
