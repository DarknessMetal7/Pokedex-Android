package br.com.darknessmetal7.pokedex.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.io.File
import java.util.zip.ZipFile

/**
 * Sprites embutidos em assets/sprites.zip (1.025 PNGs de 96x96 +
 * 289 sprites de formas em "sprites/formas/%03d.png"), reaproveitados do
 * projeto Pokédex 3DS Edition. Nada é baixado.
 *
 * Na primeira abertura o zip é copiado para o cache interno para
 * permitir acesso aleatório com [ZipFile]; os bitmaps decodificados
 * ficam num cache LRU em memória.
 */
class SpriteStore(context: Context) {

    private val contexto = context.applicationContext
    private var zip: ZipFile? = null
    // Chave: dex (1-1025) ou 10000+indice da forma.
    private val cache = LruCache<Int, Bitmap>(256)

    /** Sprite da espécie [dex] (1–1025), ou null se não achar/decodificar. */
    @Synchronized
    fun carregar(dex: Int): Bitmap? = carregarEntrada(dex, "sprites/%04d.png".format(dex))

    /**
     * Sprite próprio da forma [indice] (0–296); as 8 montarias de
     * Koraidon/Miraidon (284–291) não têm sprite na fonte e caem
     * para o sprite da espécie base [dex].
     */
    @Synchronized
    fun carregarForma(indice: Int, dex: Int): Bitmap? {
        if (indice < 0) return carregar(dex)
        return carregarEntrada(10000 + indice, "sprites/formas/%03d.png".format(indice))
            ?: carregar(dex)
    }

    private fun carregarEntrada(chave: Int, caminho: String): Bitmap? {
        cache.get(chave)?.let { return it }
        val arquivo = abrirZip() ?: return null
        val entrada = arquivo.getEntry(caminho) ?: return null
        val bitmap = try {
            arquivo.getInputStream(entrada).use { BitmapFactory.decodeStream(it) }
        } catch (e: Exception) {
            null
        }
        if (bitmap != null) cache.put(chave, bitmap)
        return bitmap
    }

    @Synchronized
    private fun abrirZip(): ZipFile? {
        zip?.let { return it }
        return try {
            val destino = File(contexto.cacheDir, "sprites.zip")
            // Recopia se o zip embutido mudou de tamanho (atualização
            // do APK): antes o cache velho ficava para sempre e os
            // sprites novos nunca apareciam.
            val tamanhoEmbutido = try {
                contexto.assets.openFd("sprites.zip").use { it.length }
            } catch (e: Exception) {
                -1L
            }
            if (!destino.exists() || destino.length() == 0L ||
                (tamanhoEmbutido > 0 && destino.length() != tamanhoEmbutido)
            ) {
                val temporario = File(contexto.cacheDir, "sprites.zip.tmp")
                contexto.assets.open("sprites.zip").use { entrada ->
                    temporario.outputStream().use { saida -> entrada.copyTo(saida) }
                }
                if (!temporario.renameTo(destino)) {
                    temporario.copyTo(destino, overwrite = true)
                    temporario.delete()
                }
            }
            ZipFile(destino).also { zip = it }
        } catch (e: Exception) {
            null
        }
    }
}
