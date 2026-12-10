package br.com.crsoftware.frases

import java.net.HttpURLConnection
import java.net.URL

/**
 * Busca de frases novas na internet (ZenQuotes, gratuita e sem chave).
 *
 * ATENÇÃO: a ZenQuotes só tem frases em INGLÊS. As frases baixadas aparecem
 * em inglês, com o autor. Nada aqui é traduzido automaticamente — traduzir
 * por conta própria poderia trocar o sentido da frase.
 */
object OnlineQuotes {
    /** 50 frases de uma vez (ideal para baixar e guardar). */
    const val URL_BATCH = "https://zenquotes.io/api/quotes"

    /** 1 frase (reserva, se a lista falhar). */
    const val URL_RANDOM = "https://zenquotes.io/api/random"

    /** Baixa frases da internet. Lança exceção se não houver rede ou o servidor falhar. */
    fun fetch(url: String = URL_BATCH): List<Phrase> {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "FrasesCR/1.1")
        }
        try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("HTTP ${conn.responseCode}")
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return parseQuotesJson(body)
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Extrai as frases do JSON da ZenQuotes:
     * [{"q":"texto da frase","a":"autor","c":71,"h":"<blockquote>..."}, ...]
     * Parser mínimo (sem biblioteca externa): lê só os campos "q" e "a".
     */
    fun parseQuotesJson(json: String): List<Phrase> {
        val out = mutableListOf<Phrase>()
        var i = 0
        while (i < json.length) {
            val qKey = json.indexOf("\"q\"", i)
            if (qKey < 0) break
            val qOpen = json.indexOf('"', qKey + 3)
            if (qOpen < 0) break
            val (text, qEnd) = parseJsonString(json, qOpen)
            val aKey = json.indexOf("\"a\"", qEnd)
            if (aKey < 0) break
            val aOpen = json.indexOf('"', aKey + 3)
            if (aOpen < 0) break
            val (author, aEnd) = parseJsonString(json, aOpen)
            if (text.isNotBlank()) {
                out.add(Phrase(text.trim(), author.trim().ifBlank { "Autor desconhecido" }))
            }
            i = aEnd + 1
        }
        return out
    }

    /** Lê uma string JSON a partir da aspa de abertura, tratando os escapes. */
    private fun parseJsonString(s: String, open: Int): Pair<String, Int> {
        val out = StringBuilder()
        var i = open + 1
        while (i < s.length) {
            val c = s[i]
            when (c) {
                '"' -> return out.toString() to i
                '\\' -> {
                    if (i + 1 >= s.length) break
                    when (s[i + 1]) {
                        '"' -> out.append('"')
                        '\\' -> out.append('\\')
                        '/' -> out.append('/')
                        'b' -> out.append('\b')
                        'f' -> out.append('\u000C')
                        'n' -> out.append('\n')
                        'r' -> out.append('\r')
                        't' -> out.append('\t')
                        'u' -> {
                            val hex = s.substring(i + 2, minOf(i + 6, s.length))
                            out.append(hex.toIntOrNull(16)?.toChar() ?: '?')
                            i += 4
                        }
                        else -> out.append(s[i + 1])
                    }
                    i += 2
                }
                else -> {
                    out.append(c)
                    i++
                }
            }
        }
        return out.toString() to i
    }

    // ---------- cache no aparelho (SharedPreferences) ----------

    private fun sanitize(s: String): String =
        s.replace('\u0001', ' ').replace('\n', ' ').replace('\r', ' ')

    /** Guarda as frases baixadas numa só string: "texto\u0001autor" por linha. */
    fun encode(phrases: List<Phrase>): String =
        phrases.joinToString("\n") { sanitize(it.text) + "\u0001" + sanitize(it.author) }

    fun decode(s: String?): List<Phrase> =
        if (s.isNullOrBlank()) emptyList()
        else s.lines().mapNotNull { line ->
            val sep = line.indexOf('\u0001')
            if (sep < 0) null else Phrase(line.substring(0, sep), line.substring(sep + 1))
        }.filter { it.text.isNotBlank() }

    /** Junta as frases embutidas com as baixadas, sem repetir (compara o texto). */
    fun merge(builtin: List<Phrase>, online: List<Phrase>): List<Phrase> {
        val seen = builtin.map { it.text.trim().lowercase() }.toHashSet()
        return builtin + online.filter { seen.add(it.text.trim().lowercase()) }
    }
}
