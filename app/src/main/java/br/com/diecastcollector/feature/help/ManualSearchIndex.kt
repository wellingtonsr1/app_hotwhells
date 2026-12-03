package br.com.diecastcollector.feature.help

import java.text.Normalizer
import org.json.JSONObject

/** Uma ocorrência de termo no pacote: tópico, bloco e se o termo está no título da seção. */
public data class SearchPosting(
    public val topicId: String,
    public val blockId: String,
    public val inTitle: Boolean,
)

/**
 * Índice invertido da pesquisa do manual (T1018, FR-1021–FR-1028).
 *
 * O arquivo já vem normalizado da geração: minúsculas, sem acento e tokens separados por
 * hífen/pontuação. Aqui só se normaliza o termo digitado e se faz varredura de prefixo nas
 * chaves — o manual tem poucos milhares de termos, então isso responde bem abaixo da meta
 * sem índice persistente e sem tocar no banco da coleção (FR-1027, FR-1035).
 */
public class ManualSearchIndex internal constructor(
    private val terms: Map<String, List<SearchPosting>>,
) {

    /** Termos indexados, em ordem: a consulta por prefixo percorre esta lista. */
    private val sortedTerms: List<String> = terms.keys.sorted()

    /**
     * Resultados para o termo digitado, títulos primeiro. Cada palavra do termo precisa
     * casar por prefixo no mesmo bloco; o resultado nunca repete o mesmo bloco.
     */
    public fun search(query: String, limit: Int = DEFAULT_LIMIT): List<SearchPosting> {
        val tokens = tokens(query)
        if (tokens.isEmpty()) return emptyList()

        val byToken: List<List<SearchPosting>> = tokens.map { token ->
            sortedTerms.asSequence()
                .filter { it.startsWith(token) }
                .flatMap { terms[it].orEmpty().asSequence() }
                .toList()
        }

        val common = byToken.first()
            .groupBy { it.topicId to it.blockId }
            .filter { (key, _) ->
                byToken.all { postings ->
                    postings.any { posting -> (posting.topicId to posting.blockId) == key }
                }
            }

        return common.values
            .map { postings -> postings.first() }
            .sortedWith(compareByDescending<SearchPosting> { it.inTitle }.thenBy { it.topicId }
                .thenBy { it.blockId })
            .take(limit)
    }

    public companion object {

        public const val DEFAULT_LIMIT: Int = 20

        /**
         * Normalização idêntica à da geração: minúsculas e sem diacríticos. O limite de
         * 40 caracteres vale para os dois lados; o piso é 1 porque FR-1021 exige resultado
         * já no primeiro caractere — o índice não tem termos de 1 letra, mas a varredura de
         * prefixo resolve `"f"` para `frete`, `foto`, `falha`…
         */
        public fun tokens(text: String): List<String> =
            Normalizer.normalize(text, Normalizer.Form.NFD)
                .replace(Regex("\\p{Mn}+"), "")
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), " ")
                .trim()
                .split(' ')
                .filter { it.length in 1..40 }

        internal fun decode(json: JSONObject): ManualSearchIndex {
            val schema = json.optInt("schema", -1)
            if (schema != 1) {
                throw HelpPackageException.of("Índice de busca com esquema $schema; esperado 1.")
            }
            val termsJson = json.getJSONObject("terms")
            val terms = buildMap {
                termsJson.keys().forEach { term ->
                    val postings = mutableListOf<SearchPosting>()
                    val entries = termsJson.getJSONArray(term)
                    for (index in 0 until entries.length()) {
                        val entry = entries.getJSONArray(index)
                        postings += SearchPosting(
                            topicId = entry.getString(0),
                            blockId = entry.getString(1),
                            inTitle = entry.optInt(2) == 1,
                        )
                    }
                    put(term, postings)
                }
            }
            return ManualSearchIndex(terms)
        }
    }
}
