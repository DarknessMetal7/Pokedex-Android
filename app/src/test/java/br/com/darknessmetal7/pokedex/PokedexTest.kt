package br.com.darknessmetal7.pokedex

import br.com.darknessmetal7.pokedex.data.JsonParser
import br.com.darknessmetal7.pokedex.data.PokedexRepository
import br.com.darknessmetal7.pokedex.model.Especie
import br.com.darknessmetal7.pokedex.model.PokeSet
import br.com.darknessmetal7.pokedex.model.filtrarEspecies
import br.com.darknessmetal7.pokedex.model.formatarAltura
import br.com.darknessmetal7.pokedex.model.formatarPeso
import br.com.darknessmetal7.pokedex.model.geracaoDeDex
import br.com.darknessmetal7.pokedex.model.multiplicadorEfetividade
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PokedexTest {

    // ---------- Geração / vitrine ----------

    @Test
    fun geracaoPelosLimitesDaDex() {
        assertEquals(1, geracaoDeDex(1))
        assertEquals(1, geracaoDeDex(151))
        assertEquals(2, geracaoDeDex(152))
        assertEquals(6, geracaoDeDex(721))
        assertEquals(7, geracaoDeDex(809))
        assertEquals(8, geracaoDeDex(810))
        assertEquals(8, geracaoDeDex(898))
        assertEquals(9, geracaoDeDex(899))
        assertEquals(9, geracaoDeDex(1025))
    }

    @Test
    fun vitrineSoGen8e9() {
        assertFalse(especieExemplo(dex = 809).ehVitrine)
        assertTrue(especieExemplo(dex = 810).ehVitrine)
        assertTrue(especieExemplo(dex = 1025).ehVitrine)
    }

    // ---------- Efetividade ----------

    @Test
    fun efetividadeBasica() {
        // Tabela mínima: [ataque][defesa] com 0/5/10/20.
        val tabela = listOf(
            listOf(10, 5, 0),   // ataque 0
            listOf(20, 10, 10), // ataque 1
            listOf(10, 20, 10)  // ataque 2
        )
        assertEquals(1.0, multiplicadorEfetividade(tabela, 0, listOf(0)), 0.0)
        assertEquals(0.5, multiplicadorEfetividade(tabela, 0, listOf(1)), 0.0)
        assertEquals(0.0, multiplicadorEfetividade(tabela, 0, listOf(2)), 0.0)
        // Dois tipos fracos ao mesmo ataque: 2x * 2x = 4x
        assertEquals(4.0, multiplicadorEfetividade(tabela, 1, listOf(0, 0)), 0.0)
        // Imunidade em um dos tipos zera tudo
        assertEquals(0.0, multiplicadorEfetividade(tabela, 0, listOf(0, 2)), 0.0)
    }

    // ---------- Filtros / busca ----------

    @Test
    fun filtroPorNomeNumeroGeracaoETipo() {
        val lista = listOf(
            especieExemplo(dex = 25, nome = "Pikachu", tipos = listOf(12)),
            especieExemplo(dex = 197, nome = "Umbreon", tipos = listOf(16)),
            especieExemplo(dex = 810, nome = "Grookey", tipos = listOf(11))
        )
        assertEquals(3, filtrarEspecies(lista, "", 0, -1).size)
        assertEquals(
            listOf(25),
            filtrarEspecies(lista, "pika", 0, -1).map { it.dex }
        )
        assertEquals(
            listOf(197),
            filtrarEspecies(lista, "197", 0, -1).map { it.dex }
        )
        assertEquals(
            listOf(810),
            filtrarEspecies(lista, "", 8, -1).map { it.dex }
        )
        assertEquals(
            listOf(197),
            filtrarEspecies(lista, "", 0, 16).map { it.dex }
        )
        assertTrue(filtrarEspecies(lista, "missingno", 0, -1).isEmpty())
    }

    @Test
    fun formatacaoAlturaPeso() {
        assertEquals("0,7 m", formatarAltura(7))
        assertEquals("1,7 m", formatarAltura(17))
        assertEquals("6,9 kg", formatarPeso(69))
        assertEquals("90,5 kg", formatarPeso(905))
    }

    // ---------- Parser JSON ----------

    @Test
    fun parserJsonBasico() {
        val valor = JsonParser.parse(
            """{"nome":"Pokédex","n":1025,"ok":true,"nada":null,"""
                + """"lista":[1,2.5,"três"],"obj":{"a":"b\nc"}}"""
        ) as Map<*, *>
        assertEquals("Pokédex", valor["nome"])
        assertEquals(1025L, valor["n"])
        assertEquals(true, valor["ok"])
        assertNull(valor["nada"])
        val lista = valor["lista"] as List<*>
        assertEquals(1L, lista[0])
        assertEquals(2.5, lista[1])
        assertEquals("três", lista[2])
        assertEquals("b\nc", (valor["obj"] as Map<*, *>)["a"])
    }

    @Test(expected = IllegalArgumentException::class)
    fun parserJsonRejeitaLixo() {
        JsonParser.parse("{isto nao e json}")
    }

    // ---------- Integridade dos dados embutidos ----------

    @Test
    fun dadosEmbutidosCompletos() {
        val arquivo = localizarPokedexJson()
        assertNotNull(
            "pokedex.json não encontrado a partir de ${File(".").absolutePath}",
            arquivo
        )
        val dados = PokedexRepository.interpretar(
            arquivo!!.readText(Charsets.UTF_8)
        )

        assertEquals(18, dados.tipos.size)
        assertEquals(18, dados.efetividade.size)
        assertTrue(dados.efetividade.all { it.size == 18 })

        assertEquals(1025, dados.especies.size)
        assertEquals((1..1025).toList(), dados.especies.map { it.dex })
        assertEquals(297, dados.formas.size)

        // Amostras conhecidas
        val charizard = dados.especiePorDex(6)!!
        assertEquals("Charizard", charizard.nome)
        assertEquals(listOf(78, 84, 78, 109, 85, 100), charizard.stats)
        assertEquals(534, charizard.totalStats)
        assertFalse(charizard.ehVitrine)
        assertFalse(charizard.setSingles.sugestao) // set consagrado

        val grookey = dados.especiePorDex(810)!!
        assertTrue(grookey.ehVitrine)

        // Toda espécie tem learnset e os ids têm nome
        assertTrue(dados.especies.all { it.learnset.isNotEmpty() })
        assertTrue(
            dados.especies.all { especie ->
                especie.learnset.all { dados.nomeGolpe(it) != null }
            }
        )

        // Formas apontam para espécies existentes
        assertTrue(dados.formas.all { dados.especiePorDex(it.dex) != null })
        assertTrue(dados.formasDaEspecie(6).isNotEmpty())
    }

    private fun localizarPokedexJson(): File? {
        val candidatos = listOf(
            "src/main/assets/pokedex.json",
            "app/src/main/assets/pokedex.json",
            "../app/src/main/assets/pokedex.json"
        )
        return candidatos.map { File(it) }.firstOrNull { it.exists() }
    }

    private fun especieExemplo(
        dex: Int,
        nome: String = "Exemplo",
        tipos: List<Int> = listOf(0)
    ): Especie {
        val set = PokeSet("Item", "Habilidade", "Nature", listOf("Golpe"), true)
        return Especie(
            dex = dex,
            nome = nome,
            tipos = tipos,
            habilidades = listOf("Habilidade"),
            habilidadeOculta = null,
            stats = listOf(50, 50, 50, 50, 50, 50),
            golpesPrincipais = listOf("Golpe"),
            alturaDm = 10,
            pesoHg = 100,
            evolucao = "Não evolui",
            setSingles = set,
            setDuplas = set,
            learnset = listOf(1)
        )
    }
}
