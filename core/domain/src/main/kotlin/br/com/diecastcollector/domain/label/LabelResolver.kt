package br.com.diecastcollector.domain.label

/** Situação da localização na hora da leitura. */
public data class LabelLocationState(
    public val id: String,
    public val archived: Boolean,
)

/** Consultas que a leitura pode fazer. Nenhuma delas escreve no acervo. */
public interface LabelLookup {
    public suspend fun exemplarByCode(code: String): String?
    public suspend fun exemplarExists(id: String): Boolean
    public suspend fun locationById(id: String): LabelLocationState?
    public suspend fun locationByCode(code: String): LabelLocationState?
}

/** Destino ou erro da leitura (contracts/label-format.md §3, data-model.md §4.2). */
public sealed interface LabelResolution {
    public data class Exemplar(public val id: String) : LabelResolution
    public data class Location(public val id: String) : LabelResolution
    public data class LocationArchived(public val id: String) : LabelResolution
    public data object UnknownLabel : LabelResolution
    public data object UnsupportedVersion : LabelResolution
    public data object MalformedPayload : LabelResolution
    public data object NotFound : LabelResolution
    public data object InvalidCode : LabelResolution
}

/**
 * Resolve o que foi lido: QR (`DCC1:…`), código de exemplar (`HW-…`) ou código de
 * localização (`L-…`) (T035, FR-4006–FR-4007, D-06).
 *
 * A ordem é fixa: normalizar, validar, consultar, devolver. Um texto inválido nunca chega ao
 * banco, e a leitura nunca escreve nada.
 */
public class LabelResolver(private val lookup: LabelLookup) {

    public suspend fun resolve(raw: String): LabelResolution {
        val texto = raw.trim()
        if (texto.isEmpty()) return LabelResolution.UnknownLabel

        if (texto.startsWith(VERSION_PREFIX) || texto.contains(':')) return resolvePayload(texto)
        return resolveCode(texto)
    }

    private suspend fun resolvePayload(texto: String): LabelResolution {
        when (val parse = LabelPayloadCodec.parse(texto)) {
            is LabelParseResult.Failure -> return when (parse.error) {
                LabelPayloadError.UnknownLabel -> LabelResolution.UnknownLabel
                LabelPayloadError.UnsupportedVersion -> LabelResolution.UnsupportedVersion
                LabelPayloadError.MalformedPayload -> LabelResolution.MalformedPayload
            }

            is LabelParseResult.Success -> Unit
        }

        val payload = (LabelPayloadCodec.parse(texto) as LabelParseResult.Success).payload
        return when (payload.type) {
            LabelType.EXEMPLAR ->
                if (lookup.exemplarExists(payload.entityId)) {
                    LabelResolution.Exemplar(payload.entityId)
                } else {
                    LabelResolution.NotFound
                }

            LabelType.LOCATION -> {
                val local = lookup.locationById(payload.entityId)
                when {
                    local == null -> LabelResolution.NotFound
                    local.archived -> LabelResolution.LocationArchived(local.id)
                    else -> LabelResolution.Location(local.id)
                }
            }
        }
    }

    private suspend fun resolveCode(texto: String): LabelResolution {
        LabelCode.normalize(texto)?.let { codigo ->
            val local = lookup.locationByCode(codigo)
            return when {
                local == null -> LabelResolution.NotFound
                local.archived -> LabelResolution.LocationArchived(local.id)
                else -> LabelResolution.Location(local.id)
            }
        }

        if (!CODE_PATTERN.matches(texto)) return LabelResolution.InvalidCode
        val encontrado = lookup.exemplarByCode(texto.uppercase())
        return if (encontrado != null) LabelResolution.Exemplar(encontrado) else LabelResolution.NotFound
    }

    private companion object {
        const val VERSION_PREFIX = "DCC"
        val CODE_PATTERN = Regex("^[A-Za-z0-9]{2,}-[A-Za-z0-9-]{2,}$")
    }
}
