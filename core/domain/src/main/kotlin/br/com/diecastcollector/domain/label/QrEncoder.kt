package br.com.diecastcollector.domain.label

/**
 * Matriz de módulos de um QR já gerado, em coordenadas de módulo.
 *
 * O domínio e a interface trabalham com esta matriz: nenhum tipo da biblioteca de codificação
 * atravessa a fronteira de `:core:domain` (NFR-4011, D-07).
 */
public class QrMatrix(
    public val size: Int,
    private val modules: BooleanArray,
) {
    init {
        require(size > 0) { "A matriz precisa de um lado positivo." }
        require(modules.size == size * size) { "A matriz precisa de size × size módulos." }
    }

    public fun isDark(column: Int, row: Int): Boolean {
        require(column in 0 until size && row in 0 until size) { "Módulo fora da matriz." }
        return modules[row * size + column]
    }
}

/** Codificador de QR do aparelho. A implementação concreta vive em `:core:data`. */
public fun interface QrEncoder {
    public fun encode(payload: String, sizePx: Int): QrMatrix
}
