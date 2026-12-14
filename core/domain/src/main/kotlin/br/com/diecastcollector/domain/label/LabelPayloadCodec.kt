package br.com.diecastcollector.domain.label

import java.util.UUID

/**
 * Formato do conteúdo do QR: `DCC1:<EX|LC>:<uuid>` (spec 023, D-04, D-10, FR-4006, FR-4008).
 *
 * A versão `DCC1` permite evoluir o formato sem invalidar etiquetas impressas: um leitor novo
 * aceita versões futuras, e um leitor antigo recusa com mensagem própria em vez de abrir o
 * registro errado (RN-11).
 */
public object LabelPayloadCodec {

    public const val VERSION: String = "DCC1"

    private const val SEPARATOR: Char = ':'

    private val CANONICAL_UUID = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")
    private val ANY_VERSION = Regex("^DCC[0-9]+$")

    /** Monta o texto que vai para o QR. */
    public fun format(type: LabelType, entityId: String): String {
        val normalizado = entityId.lowercase()
        require(CANONICAL_UUID.matches(normalizado)) { "UUID inválido para etiqueta: $entityId" }
        return "$VERSION${SEPARATOR}${type.wireValue}${SEPARATOR}$normalizado"
    }

    /** Valida o texto lido ou digitado antes de qualquer consulta ao banco. */
    public fun parse(raw: String): LabelParseResult {
        val texto = raw.trim()
        if (texto.isEmpty()) return LabelParseResult.Failure(LabelPayloadError.UnknownLabel)

        val partes = texto.split(SEPARATOR)
        when {
            partes.first() == VERSION -> Unit
            ANY_VERSION.matches(partes.first()) ->
                return LabelParseResult.Failure(LabelPayloadError.UnsupportedVersion)
            else -> return LabelParseResult.Failure(LabelPayloadError.UnknownLabel)
        }

        if (partes.size != 3) return LabelParseResult.Failure(LabelPayloadError.MalformedPayload)

        val tipo = LabelType.fromWire(partes[1])
            ?: return LabelParseResult.Failure(LabelPayloadError.MalformedPayload)

        val uuid = partes[2].lowercase()
        if (!CANONICAL_UUID.matches(uuid)) {
            return LabelParseResult.Failure(LabelPayloadError.MalformedPayload)
        }
        runCatching { UUID.fromString(uuid) }
            .getOrElse { return LabelParseResult.Failure(LabelPayloadError.MalformedPayload) }

        return LabelParseResult.Success(LabelPayload(tipo, uuid))
    }
}
