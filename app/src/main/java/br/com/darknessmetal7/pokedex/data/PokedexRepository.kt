package br.com.darknessmetal7.pokedex.data

import android.content.Context
import br.com.darknessmetal7.pokedex.model.Especie
import br.com.darknessmetal7.pokedex.model.Forma
import br.com.darknessmetal7.pokedex.model.PokeSet
import br.com.darknessmetal7.pokedex.model.PokedexDados

/**
 * Lê os dados embutidos em assets/pokedex.json (gerado por
 * tools/converter_dados.py a partir dos projetos Pokédex 3DS Edition
 * e Pokémon Comparator). Sem rede: tudo vem dentro do APK.
 */
object PokedexRepository {

    const val ARQUIVO_DADOS = "pokedex.json"

    fun carregar(context: Context): PokedexDados {
        val texto = context.assets.open(ARQUIVO_DADOS)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        return interpretar(texto)
    }

    /** Interpreta o JSON (função pura, testável na JVM). */
    fun interpretar(textoJson: String): PokedexDados {
        val raiz = JsonParser.parse(textoJson).comoMapa("raiz")

        val tipos = raiz["tipos"].comoLista("tipos").map { it.comoTexto("tipo") }
        val efetividade = raiz["efetividade"].comoLista("efetividade").map { linha ->
            linha.comoLista("linha de efetividade").map { it.comoInt("efetividade") }
        }
        val golpes = raiz["golpes"].comoLista("golpes").map {
            if (it == null) null else it.comoTexto("golpe")
        }
        val habilidadesDesc = raiz["habilidadesDesc"]
            .comoMapa("habilidadesDesc")
            .mapValues { (_, v) -> v.comoTexto("descrição de habilidade") }

        val especies = raiz["especies"].comoLista("especies").map { item ->
            val e = item.comoMapa("espécie")
            val sets = e["sets"].comoMapa("sets")
            Especie(
                dex = e["dex"].comoInt("dex"),
                nome = e["nome"].comoTexto("nome"),
                tipos = e["tipos"].comoLista("tipos").map { it.comoInt("tipo") },
                habilidades = e["habilidades"].comoLista("habilidades")
                    .map { it.comoTexto("habilidade") },
                habilidadeOculta = e["habilidadeOculta"]?.comoTexto("habilidadeOculta"),
                stats = e["stats"].comoLista("stats").map { it.comoInt("stat") },
                golpesPrincipais = e["golpesPrincipais"]
                    .comoLista("golpesPrincipais")
                    .map { it.comoTexto("golpe principal") },
                alturaDm = e["alturaDm"].comoInt("alturaDm"),
                pesoHg = e["pesoHg"].comoInt("pesoHg"),
                evolucao = e["evolucao"].comoTexto("evolucao"),
                setSingles = interpretarSet(sets["singles"]),
                setDuplas = interpretarSet(sets["duplas"]),
                learnset = e["learnset"].comoLista("learnset")
                    .map { it.comoInt("learnset") }
            )
        }

        val formas = raiz["formas"].comoLista("formas").mapIndexed { indice, item ->
            val f = item.comoMapa("forma")
            val sets = f["sets"].comoMapa("sets")
            Forma(
                dex = f["dex"].comoInt("dex"),
                nome = f["nome"].comoTexto("nome"),
                tipos = f["tipos"].comoLista("tipos").map { it.comoInt("tipo") },
                habilidades = f["habilidades"].comoLista("habilidades")
                    .map { it.comoTexto("habilidade") },
                habilidadeOculta = f["habilidadeOculta"]?.comoTexto("habilidadeOculta"),
                stats = f["stats"].comoLista("stats").map { it.comoInt("stat") },
                golpesPrincipais = f["golpesPrincipais"]
                    .comoLista("golpesPrincipais")
                    .map { it.comoTexto("golpe principal") },
                geracao = f["geracao"].comoInt("geracao"),
                descricao = f["descricao"].comoTexto("descricao"),
                setSingles = interpretarSet(sets["singles"]),
                setDuplas = interpretarSet(sets["duplas"]),
                indice = indice
            )
        }

        return PokedexDados(
            tipos = tipos,
            efetividade = efetividade,
            golpes = golpes,
            habilidadesDesc = habilidadesDesc,
            especies = especies,
            formas = formas
        )
    }

    private fun interpretarSet(valor: Any?): PokeSet {
        val s = valor.comoMapa("set")
        return PokeSet(
            item = s["item"].comoTexto("item"),
            habilidade = s["habilidade"].comoTexto("habilidade do set"),
            nature = s["nature"].comoTexto("nature"),
            golpes = s["golpes"].comoLista("golpes do set")
                .map { it.comoTexto("golpe do set") },
            sugestao = s["sugestao"] as? Boolean
                ?: throw IllegalArgumentException("Campo 'sugestao' deveria ser booleano")
        )
    }

    // --- Conversões com erro claro em pt-BR se o JSON estiver quebrado ---

    private fun Any?.comoMapa(campo: String): Map<String, Any?> {
        @Suppress("UNCHECKED_CAST")
        return this as? Map<String, Any?>
            ?: throw IllegalArgumentException("Campo '$campo' deveria ser um objeto")
    }

    private fun Any?.comoLista(campo: String): List<Any?> =
        this as? List<*>
            ?: throw IllegalArgumentException("Campo '$campo' deveria ser uma lista")

    private fun Any?.comoTexto(campo: String): String =
        this as? String
            ?: throw IllegalArgumentException("Campo '$campo' deveria ser texto")

    private fun Any?.comoInt(campo: String): Int =
        (this as? Number)?.toInt()
            ?: throw IllegalArgumentException("Campo '$campo' deveria ser número")
}
