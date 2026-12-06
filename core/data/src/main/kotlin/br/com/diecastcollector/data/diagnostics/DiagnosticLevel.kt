package br.com.diecastcollector.data.diagnostics

/**
 * Nível de severidade de um evento de diagnóstico (Spec 015, FR-3002).
 *
 * `TRACE` não existe de propósito: o app não tem uso para ele e o volume extra não
 * ajudaria no suporte.
 */
public enum class DiagnosticLevel {
    DEBUG,
    INFO,
    WARN,
    ERROR,
    FATAL,
}
