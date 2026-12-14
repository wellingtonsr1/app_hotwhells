package br.com.diecastcollector.domain.label

import java.util.UUID

/**
 * Código legível da localização, derivado do UUID (spec 023, D-03, FR-4003, P-02-A).
 *
 * Base32 Crockford: o alfabeto exclui `I`, `L`, `O` e `U` para a digitação de uma etiqueta
 * danificada não trocar caracteres. O código é determinístico — não há contador, coluna nem
 * risco de reutilizar um código depois de arquivar a localização (RN-11).
 *
 * São usados os 8 primeiros caracteres da codificação dos 16 bytes do UUID (40 bits), em dois
 * grupos de quatro: `L-7K3M-9QX2`.
 */
public object LabelCode {

    private const val PREFIX: String = "L-"
    private const val SHORT_LENGTH: Int = 8

    /** Base32 Crockford: sem `I`, `L`, `O` e `U`. */
    private const val ALPHABET: String = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"

    /** Devolve `L-XXXX-XXXX` para o UUID informado. */
    public fun encode(entityId: String): String {
        val uuid = UUID.fromString(entityId)
        val codigo = crockford(uuid)
        return PREFIX + codigo.substring(0, 4) + "-" + codigo.substring(4, SHORT_LENGTH)
    }

    /**
     * Normaliza o que o usuário digitou: sem hífenes nem espaços, maiúsculas e com as trocas
     * clássicas `O→0`, `I→1` e `L→1`. Devolve `null` quando o tamanho ou algum caractere não
     * pertence ao alfabeto.
     */
    public fun normalize(input: String): String? {
        val compacto = input.uppercase().replace(" ", "").replace("-", "")
        // O código impresso sempre começa com `L`; sem ele o texto não é um código de localização.
        if (!compacto.startsWith("L")) return null
        val limpo = compacto.substring(1)
        if (limpo.length != SHORT_LENGTH) return null

        val corrigido = buildString(SHORT_LENGTH) {
            limpo.forEach { caractere ->
                when (caractere) {
                    'O' -> append('0')
                    'I', 'L' -> append('1')
                    else -> append(caractere)
                }
            }
        }
        if (corrigido.any { it !in ALPHABET }) return null
        return PREFIX + corrigido.substring(0, 4) + "-" + corrigido.substring(4)
    }

    /** Confirma que o código lido ou digitado corresponde a este UUID. */
    public fun matchesCode(code: String, entityId: String): Boolean {
        val normalizado = normalize(code) ?: return false
        return normalizado == encode(entityId)
    }

    private fun crockford(uuid: UUID): String {
        val bytes = ByteArray(16).also { buffer ->
            var valor = uuid.mostSignificantBits
            var baixo = uuid.leastSignificantBits
            for (indice in 7 downTo 0) {
                buffer[indice] = valor.toByte()
                valor = valor ushr 8
            }
            for (indice in 15 downTo 8) {
                buffer[indice] = baixo.toByte()
                baixo = baixo ushr 8
            }
        }

        val saida = StringBuilder(26)
        var acumulado = 0L
        var bits = 0
        bytes.forEach { byte ->
            acumulado = (acumulado shl 8) or (byte.toLong() and 0xFF)
            bits += 8
            while (bits >= 5) {
                bits -= 5
                saida.append(ALPHABET[((acumulado ushr bits) and 0x1F).toInt()])
            }
        }
        if (bits > 0) {
            saida.append(ALPHABET[((acumulado shl (5 - bits)) and 0x1F).toInt()])
        }
        return saida.toString()
    }
}
