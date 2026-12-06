package br.com.diecastcollector.data.diagnostics

/** Categoria funcional do evento (Spec 015, D-04). Lista fechada. */
public enum class DiagnosticCategory {
    APP,
    DATA,
    IMPORT,
    BACKUP,
    RECOGNITION,
    UI,
    SECURITY,
    DIAGNOSTICS,
}

/**
 * Módulo/componente que originou o evento.
 *
 * É um enum, e não texto livre, para que a exportação possa ser filtrada por origem sem
 * aceitar valor arbitrário de um chamador.
 */
public enum class DiagnosticOrigin {
    APP,
    CORE_DATA,
    SETTINGS,
    IMPORT,
    BACKUP,
    RECOGNITION,
    CATALOG,
    UI,
}
