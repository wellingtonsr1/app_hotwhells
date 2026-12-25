package br.com.diecastcollector.feature.catalog

/**
 * Marcas de teste da ficha do exemplar (spec 037, ui-contract.md).
 *
 * Ficam aqui para que os testes de UI e o código da folha compartilhem a mesma string.
 */
public object FichaTags {
    public const val SHARE_ACTION: String = "exemplar_share"
    public const val SHEET: String = "ficha-sheet"
    public const val ALWAYS: String = "ficha-always"
    public const val OPTIONAL_PREFIX: String = "ficha-option-"
    public const val FORMAT_PREFIX: String = "ficha-format-"
    public const val NO_PHOTOS: String = "ficha-no-photos"
    public const val GENERATE: String = "ficha-generate"
    public const val CANCEL: String = "ficha-cancel"
    public const val RETRY: String = "ficha-retry"
    public const val PROGRESS: String = "ficha-progress"
}
