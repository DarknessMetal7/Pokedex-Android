package br.com.darknessmetal7.pokedex.data

/**
 * Parser JSON mínimo em Kotlin puro (sem depender do org.json do
 * Android), para os dados embutidos poderem ser testados na JVM.
 *
 * Devolve: Map<String, Any?>, List<Any?>, String, Long, Double,
 * Boolean ou null.
 */
object JsonParser {

    fun parse(texto: String): Any? {
        val leitor = Leitor(texto)
        val valor = leitor.valor()
        leitor.pularEspacos()
        if (!leitor.fim()) {
            throw IllegalArgumentException(
                "JSON com conteúdo extra na posição ${leitor.pos}"
            )
        }
        return valor
    }

    private class Leitor(private val texto: String) {
        var pos = 0
            private set

        fun fim(): Boolean = pos >= texto.length

        fun pularEspacos() {
            while (pos < texto.length && texto[pos].isWhitespace()) pos++
        }

        fun valor(): Any? {
            pularEspacos()
            if (fim()) throw IllegalArgumentException("JSON terminou de repente")
            return when (val c = texto[pos]) {
                '{' -> objeto()
                '[' -> lista()
                '"' -> string()
                't' -> literal("true", true)
                'f' -> literal("false", false)
                'n' -> literal("null", null)
                else -> {
                    if (c == '-' || c.isDigit()) numero()
                    else throw IllegalArgumentException(
                        "Caractere inesperado '$c' na posição $pos"
                    )
                }
            }
        }

        private fun literal(esperado: String, valor: Any?): Any? {
            if (!texto.startsWith(esperado, pos)) {
                throw IllegalArgumentException("Literal inválido na posição $pos")
            }
            pos += esperado.length
            return valor
        }

        private fun objeto(): Map<String, Any?> {
            pos++ // '{'
            val mapa = LinkedHashMap<String, Any?>()
            pularEspacos()
            if (!fim() && texto[pos] == '}') {
                pos++
                return mapa
            }
            while (true) {
                pularEspacos()
                val chave = string()
                pularEspacos()
                esperar(':')
                mapa[chave] = valor()
                pularEspacos()
                if (fim()) throw IllegalArgumentException("Objeto sem fechamento")
                when (texto[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return mapa
                    }
                    else -> throw IllegalArgumentException(
                        "Esperava ',' ou '}' na posição $pos"
                    )
                }
            }
        }

        private fun lista(): List<Any?> {
            pos++ // '['
            val itens = ArrayList<Any?>()
            pularEspacos()
            if (!fim() && texto[pos] == ']') {
                pos++
                return itens
            }
            while (true) {
                itens.add(valor())
                pularEspacos()
                if (fim()) throw IllegalArgumentException("Lista sem fechamento")
                when (texto[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return itens
                    }
                    else -> throw IllegalArgumentException(
                        "Esperava ',' ou ']' na posição $pos"
                    )
                }
            }
        }

        private fun string(): String {
            esperar('"')
            val sb = StringBuilder()
            while (pos < texto.length) {
                val c = texto[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= texto.length) break
                        when (val esc = texto[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > texto.length) {
                                    throw IllegalArgumentException(
                                        "Escape \\u incompleto na posição $pos"
                                    )
                                }
                                val hex = texto.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException(
                                "Escape inválido '\\$esc' na posição ${pos - 1}"
                            )
                        }
                    }
                    else -> sb.append(c)
                }
            }
            throw IllegalArgumentException("String sem fechamento")
        }

        private fun numero(): Any {
            val inicio = pos
            if (texto[pos] == '-') pos++
            while (pos < texto.length &&
                (texto[pos].isDigit() || texto[pos] in ".eE+-")
            ) {
                pos++
            }
            val bruto = texto.substring(inicio, pos)
            return if (bruto.any { it in ".eE" }) {
                bruto.toDouble()
            } else {
                bruto.toLong()
            }
        }

        private fun esperar(c: Char) {
            if (fim() || texto[pos] != c) {
                throw IllegalArgumentException("Esperava '$c' na posição $pos")
            }
            pos++
        }
    }
}
