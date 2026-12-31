package br.com.diecastcollector.data.storage

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Limpeza de temporários de comprovante (`cacheDir/receipts/`) na abertura do app,
 * em falha e em cancelamento (SPEC 040, CT-726). Nenhum registro é criado ou apagado.
 */
@Singleton
public class ReceiptTempCleaner @Inject constructor(
    private val fileStore: ReceiptFileStore,
) {
    public fun cleanOnStartup() {
        fileStore.cleanCache()
    }

    public fun cleanTemp(file: java.io.File?) {
        runCatching { file?.delete() }
    }
}
