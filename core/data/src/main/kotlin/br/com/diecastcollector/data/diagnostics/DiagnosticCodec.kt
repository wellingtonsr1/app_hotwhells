package br.com.diecastcollector.data.diagnostics

import org.json.JSONObject

/**
 * Codifica e decodifica o schema JSONL v1 (Spec 015, data-model §5).
 *
 * A decodificação revalida a allowlist: um arquivo adulterado não consegue introduzir
 * campo proibido na exportação.
 */
public object DiagnosticCodec {

    public fun encode(entry: DiagnosticEntry): String {
        val root = JSONObject()
        root.put("schemaVersion", entry.schemaVersion)
        root.put("eventId", entry.eventId)
        root.put("timestamp", entry.timestamp)
        root.put("level", entry.level.name)
        root.put("category", entry.category.name)
        root.put("origin", entry.origin.name)
        root.put("event", entry.event.code)
        root.put("correlationId", entry.correlationId)
        entry.occurrenceId?.let { root.put("occurrenceId", it) }

        if (entry.fields.isNotEmpty()) {
            val fields = JSONObject()
            entry.fields.forEach { (field, value) -> fields.put(field.key, value) }
            root.put("fields", fields)
        }
        entry.exceptionType?.let { root.put("exceptionType", it) }
        entry.message?.let { root.put("message", it) }
        entry.stack?.let { root.put("stack", it) }
        return root.toString()
    }

    public fun decode(line: String): DiagnosticEntry? = runCatching {
        val root = JSONObject(line)
        if (root.optInt("schemaVersion", -1) != DiagnosticEntry.SCHEMA_VERSION) return null

        val event = DiagnosticEvent.entries.firstOrNull { it.code == root.optString("event") }
            ?: return null
        val level = DiagnosticLevel.entries.firstOrNull { it.name == root.optString("level") }
            ?: return null
        val category = DiagnosticCategory.entries.firstOrNull { it.name == root.optString("category") }
            ?: return null
        val origin = DiagnosticOrigin.entries.firstOrNull { it.name == root.optString("origin") }
            ?: return null
        val eventId = root.optString("eventId").takeIf { it.isNotBlank() } ?: return null
        val timestamp = root.optString("timestamp").takeIf { it.isNotBlank() } ?: return null
        val correlationId = root.optString("correlationId").takeIf { it.isNotBlank() } ?: return null

        val fields = mutableMapOf<DiagnosticField, String>()
        root.optJSONObject("fields")?.let { objectFields ->
            objectFields.keys().forEach { key ->
                val field = DiagnosticField.entries.firstOrNull { it.key == key } ?: return@forEach
                DiagnosticSanitizer.sanitizeField(field, objectFields.optString(key))
                    ?.let { fields[field] = it }
            }
        }

        DiagnosticEntry(
            eventId = eventId,
            timestamp = timestamp,
            level = level,
            category = category,
            origin = origin,
            event = event,
            correlationId = correlationId,
            occurrenceId = root.optString("occurrenceId").takeIf { it.isNotBlank() },
            fields = fields,
            exceptionType = DiagnosticSanitizer.sanitizeExceptionType(
                root.optString("exceptionType").takeIf { it.isNotBlank() },
            ),
            message = DiagnosticSanitizer.sanitizeMessage(
                root.optString("message").takeIf { it.isNotBlank() },
            ),
            stack = root.optString("stack").takeIf { it.isNotBlank() }
                ?.let(DiagnosticSanitizer::sanitizeStackText),
            schemaVersion = DiagnosticEntry.SCHEMA_VERSION,
        )
    }.getOrNull()

    public fun encodeMetadata(metadata: ExportMetadata): String = JSONObject().apply {
        put("schemaVersion", DiagnosticEntry.SCHEMA_VERSION)
        put("type", "export")
        put("exportedAt", metadata.exportedAt)
        put("appVersion", metadata.appVersion)
        put("apiLevel", metadata.apiLevel)
        put("device", metadata.device)
        metadata.from?.let { put("from", it) }
        metadata.to?.let { put("to", it) }
    }.toString()
}
