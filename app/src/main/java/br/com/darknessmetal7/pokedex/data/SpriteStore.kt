package br.com.darknessmetal7.pokedex.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.io.File
import java.util.zip.ZipFile

/**
 * Sprites embutidos em assets/sprites.zip (1.025 PNGs de 96x96,
 * "sprites/0001.png" ... "sprites/1025.png"), reaproveitados do
 * projeto Pokédex 3DS Edition. Nada é baixado.
 *
 * Na primeira abertura o zip é copiado para o cache interno para
 * permitir acesso aleatório com [ZipFile]; os bitmaps decodificados
 * ficam num cache LRU em memória.
 */
class SpriteStore(context: Context) {

    private val contexto = context.applicationContext
    private var zip: ZipFile? = null
    private val cache = LruCache<Int, Bitmap>(256)

    /** Sprite da espécie [dex] (1–1025), ou null se não achar/decodificar. */
    @Synchronized
    fun carregar(dex: Int): Bitmap? {
        cache.get(dex)?.let { return it }
        val arquivo = abrirZip() ?: return null
        val entrada = arquivo.getEntry("sprites/%04d.png".format(dex)) ?: return null
        val bitmap = try {
            arquivo.getInputStream(entrada).use { BitmapFactory.decodeStream(it) }
        } catch (e: Exception) {
            null
        }
        if (bitmap != null) cache.put(dex, bitmap)
        return bitmap
    }

    @Synchronized
    private fun abrirZip(): ZipFile? {
        zip?.let { return it }
        return try {
            val destino = File(contexto.cacheDir, "sprites.zip")
            if (!destino.exists() || destino.length() == 0L) {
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
