package com.example.data

import com.example.domain.AnexoEvento
import com.example.domain.BlocoTextoEvento
import com.example.domain.DadosEspecificosPayload
import com.example.domain.DefinicaoCampo
import com.example.domain.PropriedadeCliente
import com.example.domain.TabelaEvento
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object JsonCodec {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val esquemaListType = Types.newParameterizedType(List::class.java, DefinicaoCampo::class.java)
    private val esquemaAdapter = moshi.adapter<List<DefinicaoCampo>>(esquemaListType)
    private val payloadAdapter = moshi.adapter(DadosEspecificosPayload::class.java)
    private val anexosListType = Types.newParameterizedType(List::class.java, AnexoEvento::class.java)
    private val anexosAdapter = moshi.adapter<List<AnexoEvento>>(anexosListType)
    private val blocosListType = Types.newParameterizedType(List::class.java, BlocoTextoEvento::class.java)
    private val blocosAdapter = moshi.adapter<List<BlocoTextoEvento>>(blocosListType)
    private val tabelasListType = Types.newParameterizedType(List::class.java, TabelaEvento::class.java)
    private val tabelasAdapter = moshi.adapter<List<TabelaEvento>>(tabelasListType)
    private val stringsListType = Types.newParameterizedType(List::class.java, String::class.java)
    private val stringsAdapter = moshi.adapter<List<String>>(stringsListType)
    private val matrizStringsListType = Types.newParameterizedType(List::class.java, stringsListType)
    private val matrizStringsAdapter = moshi.adapter<List<List<String>>>(matrizStringsListType)
    private val propriedadesListType = Types.newParameterizedType(List::class.java, PropriedadeCliente::class.java)
    private val propriedadesAdapter = moshi.adapter<List<PropriedadeCliente>>(propriedadesListType)

    fun encodeEsquema(esquema: List<DefinicaoCampo>): String =
        esquemaAdapter.toJson(esquema)

    fun decodeEsquema(json: String): List<DefinicaoCampo> {
        val trimmed = json.trim()
        if (trimmed.isEmpty() || trimmed == "[]") return emptyList()
        return runCatching { esquemaAdapter.fromJson(trimmed) }.getOrNull().orEmpty()
    }

    fun encodePayload(payload: DadosEspecificosPayload): String =
        payloadAdapter.toJson(payload)

    fun decodePayload(json: String): DadosEspecificosPayload {
        val trimmed = json.trim()
        if (trimmed.isEmpty() || trimmed == "{}") return DadosEspecificosPayload()
        return runCatching { payloadAdapter.fromJson(trimmed) }.getOrNull() ?: DadosEspecificosPayload()
    }

    fun encodeAnexos(anexos: List<AnexoEvento>): String =
        anexosAdapter.toJson(anexos)

    fun decodeAnexos(json: String): List<AnexoEvento> {
        val trimmed = json.trim()
        if (trimmed.isEmpty() || trimmed == "[]") return emptyList()
        return runCatching { anexosAdapter.fromJson(trimmed) }.getOrNull().orEmpty()
    }

    fun encodeBlocosTexto(blocos: List<BlocoTextoEvento>): String =
        blocosAdapter.toJson(blocos)

    fun decodeBlocosTexto(json: String): List<BlocoTextoEvento> {
        val trimmed = json.trim()
        if (trimmed.isEmpty() || trimmed == "[]") return emptyList()
        return runCatching { blocosAdapter.fromJson(trimmed) }.getOrNull().orEmpty()
    }

    fun encodeTabelas(tabelas: List<TabelaEvento>): String =
        tabelasAdapter.toJson(tabelas)

    fun decodeTabelas(json: String): List<TabelaEvento> {
        val trimmed = json.trim()
        if (trimmed.isEmpty() || trimmed == "[]") return emptyList()
        return runCatching { tabelasAdapter.fromJson(trimmed) }.getOrNull().orEmpty()
    }

    fun encodeStrings(itens: List<String>): String =
        stringsAdapter.toJson(itens)

    fun decodeStrings(json: String): List<String> {
        val trimmed = json.trim()
        if (trimmed.isEmpty() || trimmed == "[]") return emptyList()
        return runCatching { stringsAdapter.fromJson(trimmed) }.getOrNull().orEmpty()
    }

    fun encodeMatrizStrings(linhas: List<List<String>>): String =
        matrizStringsAdapter.toJson(linhas)

    fun decodeMatrizStrings(json: String): List<List<String>> {
        val trimmed = json.trim()
        if (trimmed.isEmpty() || trimmed == "[]") return emptyList()
        return runCatching { matrizStringsAdapter.fromJson(trimmed) }.getOrNull().orEmpty()
    }

    fun encodePropriedades(propriedades: List<PropriedadeCliente>): String =
        propriedadesAdapter.toJson(propriedades)

    fun decodePropriedades(json: String): List<PropriedadeCliente> {
        val trimmed = json.trim()
        if (trimmed.isEmpty() || trimmed == "[]") return emptyList()
        return runCatching { propriedadesAdapter.fromJson(trimmed) }.getOrNull().orEmpty()
    }
}
