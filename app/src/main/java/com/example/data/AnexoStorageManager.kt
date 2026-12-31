package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.example.domain.AnexoEvento
import com.example.domain.TipoAnexo
import java.io.File
import java.util.UUID

object AnexoStorageManager {

    private const val DIR_NAME = "timeline_anexos"

    fun pastaAnexos(context: Context): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun copiarUriParaInterno(
        context: Context,
        uri: Uri,
        tipoForcado: TipoAnexo? = null,
    ): AnexoEvento? {
        val resolver = context.contentResolver
        val nomeOriginal = consultarNomeArquivo(context, uri)
        val mimeDetectado = resolver.getType(uri).orEmpty()
        val extensao = extrairExtensao(nomeOriginal, mimeDetectado, tipoForcado)
        val tipo = tipoForcado ?: inferirTipo(mimeDetectado, extensao)
        val mimeFinal = normalizarMime(tipo, mimeDetectado, extensao)

        val destinoId = UUID.randomUUID().toString()
        val nomeSeguro = "$destinoId.$extensao"
        val arquivoDestino = File(pastaAnexos(context), nomeSeguro)

        val bytesCopiados = runCatching {
            resolver.openInputStream(uri)?.use { input ->
                arquivoDestino.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                }
            } ?: -1L
        }.getOrDefault(-1L)

        if (bytesCopiados < 0L || !arquivoDestino.exists()) {
            runCatching { arquivoDestino.delete() }
            return null
        }

        val tituloBase = nomeOriginal
            .substringBeforeLast('.')
            .trim()
            .ifBlank { "${tipo.rotulo} anexado" }

        return AnexoEvento(
            id = destinoId,
            titulo = tituloBase,
            tipo = tipo,
            caminhoInterno = arquivoDestino.absolutePath,
            mimeType = mimeFinal,
            nomeOriginal = nomeOriginal.ifBlank { nomeSeguro },
            tamanhoBytes = arquivoDestino.length(),
        )
    }

    fun excluirArquivoInterno(caminhoInterno: String) {
        if (caminhoInterno.isBlank()) return
        runCatching {
            val file = File(caminhoInterno)
            if (file.exists()) file.delete()
        }
    }

    fun arquivoExiste(anexo: AnexoEvento): Boolean {
        if (anexo.caminhoInterno.isBlank()) return false
        return File(anexo.caminhoInterno).exists()
    }

    fun criarIntentAbrirAnexo(context: Context, anexo: AnexoEvento): Intent? {
        val file = File(anexo.caminhoInterno)
        if (!file.exists()) return null
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, anexo.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun consultarNomeArquivo(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val nome = cursor.getString(idx)
                        if (!nome.isNullOrBlank()) return nome
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "anexo" } ?: "anexo"
    }

    private fun extrairExtensao(nomeOriginal: String, mime: String, tipoForcado: TipoAnexo?): String {
        val extNome = nomeOriginal.substringAfterLast('.', "").lowercase().filter { it.isLetterOrDigit() }
        if (extNome.isNotBlank() && extNome.length <= 5) return extNome
        val extMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)?.lowercase()
        if (!extMime.isNullOrBlank()) return extMime
        return when (tipoForcado) {
            TipoAnexo.FOTO -> "jpg"
            TipoAnexo.PDF -> "pdf"
            TipoAnexo.DOCX -> "docx"
            null -> "bin"
        }
    }

    private fun inferirTipo(mime: String, ext: String): TipoAnexo {
        val m = mime.lowercase()
        val e = ext.lowercase()
        return when {
            m.startsWith("image/") || e in setOf("jpg", "jpeg", "png", "webp", "heic") -> TipoAnexo.FOTO
            m == "application/pdf" || e == "pdf" -> TipoAnexo.PDF
            else -> TipoAnexo.DOCX
        }
    }

    private fun normalizarMime(tipo: TipoAnexo, mime: String, ext: String): String {
        if (mime.isNotBlank() && mime != "application/octet-stream") return mime
        return when (tipo) {
            TipoAnexo.FOTO -> if (ext == "png") "image/png" else "image/jpeg"
            TipoAnexo.PDF -> "application/pdf"
            TipoAnexo.DOCX -> if (ext == "doc") "application/msword" else "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        }
    }
}
