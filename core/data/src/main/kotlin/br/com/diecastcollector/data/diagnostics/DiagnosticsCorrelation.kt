package br.com.diecastcollector.data.diagnostics

import java.util.UUID
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

/** Identificador de uma operação; nunca é dado pessoal. */
@JvmInline
public value class CorrelationId(public val value: String) {
    init {
        require(value.isNotBlank()) { "correlationId não pode ser vazio" }
    }

    public companion object {
        public fun new(): CorrelationId = CorrelationId(UUID.randomUUID().toString())
    }
}

/** Elemento que propaga a correlação por `withContext`, `async` e `flow`. */
public class CorrelationElement(public val id: CorrelationId) :
    AbstractCoroutineContextElement(Key) {
    public companion object Key : CoroutineContext.Key<CorrelationElement>
}

/**
 * Escopo de uma operação. Sempre feche no `finally`; o id não pode ser reutilizado.
 */
public class CorrelationScope internal constructor(public val id: CorrelationId) : AutoCloseable {
    override fun close() {
        DiagnosticsCorrelation.release(id)
    }
}

/**
 * Correlação explícita (Spec 015, D-08).
 *
 * O `ThreadLocal` cobre chamadas síncronas; a referência ativa serve apenas ao handler de
 * crash, que roda na thread da falha e não tem acesso ao contexto da corrotina. Operações
 * concorrentes mantêm ids distintos.
 */
public object DiagnosticsCorrelation {

    private val threadLocal = ThreadLocal<CorrelationId?>()
    private val active = java.util.concurrent.atomic.AtomicReference<CorrelationId?>(null)

    public fun start(): CorrelationScope {
        val id = CorrelationId.new()
        threadLocal.set(id)
        active.set(id)
        return CorrelationScope(id)
    }

    public fun current(): CorrelationId? = threadLocal.get() ?: active.get()

    public fun current(context: CoroutineContext): CorrelationId? =
        context[CorrelationElement]?.id ?: current()

    internal fun release(id: CorrelationId) {
        if (threadLocal.get() == id) threadLocal.remove()
        if (active.get() == id) active.set(null)
    }

    /** Limpa resíduos entre testes; não é usado no fluxo de produção. */
    internal fun resetForTest() {
        threadLocal.remove()
        active.set(null)
    }
}

/** Coloca a correlação no contexto da corrotina sem alterar o escopo atual. */
public fun CorrelationScope.context(): CoroutineContext = CorrelationElement(id)
