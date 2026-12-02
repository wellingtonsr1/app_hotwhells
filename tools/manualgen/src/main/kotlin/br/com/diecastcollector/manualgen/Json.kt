package br.com.diecastcollector.manualgen

/**
 * Escritor JSON mínimo (sem dependência): chaves na ordem em que são declaradas e
 * indentação fixa, para a saída ser determinística (contrato §4).
 */
internal sealed interface J {
    fun render(indent: Int = 0): String

    /** Mesma estrutura sem espaços: usada no índice de busca, que tem limite de bytes. */
    fun compact(): String = when (this) {
        is J.Str -> render()
        is J.Num -> render()
        is J.Bool -> render()
        J.Null -> "null"
        is J.Arr -> items.joinToString(",", "[", "]") { it.compact() }
        is J.Obj -> fields.joinToString(",", "{", "}") { (key, value) -> "${quote(key)}:${value.compact()}" }
    }

    data class Str(val value: String) : J {
        override fun render(indent: Int) = quote(value)
    }

    data class Num(val value: Long) : J {
        override fun render(indent: Int) = value.toString()
    }

    data class Bool(val value: Boolean) : J {
        override fun render(indent: Int) = if (value) "true" else "false"
    }

    data object Null : J {
        override fun render(indent: Int) = "null"
    }

    data class Arr(val items: List<J>) : J {
        override fun render(indent: Int): String {
            if (items.isEmpty()) return "[]"
            val inner = "  ".repeat(indent + 1)
            val close = "  ".repeat(indent)
            return items.joinToString(",\n$inner", "[\n$inner", "\n$close]") { it.render(indent + 1) }
        }
    }

    data class Obj(val fields: List<Pair<String, J>>) : J {
        override fun render(indent: Int): String {
            if (fields.isEmpty()) return "{}"
            val inner = "  ".repeat(indent + 1)
            val close = "  ".repeat(indent)
            return fields.joinToString(",\n$inner", "{\n$inner", "\n$close}") { (key, value) ->
                "${quote(key)}: ${value.render(indent + 1)}"
            }
        }
    }
}

internal fun obj(vararg fields: Pair<String, J>): J.Obj = J.Obj(fields.toList())
internal fun arr(items: List<J>): J.Arr = J.Arr(items)
internal fun arr(vararg items: J): J.Arr = J.Arr(items.toList())
internal fun str(value: String): J.Str = J.Str(value)
internal fun num(value: Int): J.Num = J.Num(value.toLong())
internal fun num(value: Long): J.Num = J.Num(value.toLong())
internal fun bool(value: Boolean): J.Bool = J.Bool(value)
internal fun strOrNull(value: String?): J = value?.let { J.Str(it) } ?: J.Null

private fun quote(value: String): String {
    val sb = StringBuilder(value.length + 2)
    sb.append('"')
    value.forEach { ch ->
        when (ch) {
            '"' -> sb.append("\\\"")
            '\\' -> sb.append("\\\\")
            '\n' -> sb.append("\\n")
            '\r' -> sb.append("\\r")
            '\t' -> sb.append("\\t")
            else -> if (ch.code < 0x20) sb.append("\\u%04x".format(ch.code)) else sb.append(ch)
        }
    }
    sb.append('"')
    return sb.toString()
}
