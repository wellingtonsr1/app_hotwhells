package br.com.diecastcollector.data.ficha

import br.com.diecastcollector.domain.label.QrEncoder
import br.com.diecastcollector.domain.model.FichaContent
import br.com.diecastcollector.domain.model.FichaFormat
import java.time.ZoneId
import javax.inject.Inject

/**
 * Renderiza a ficha no formato escolhido (spec 037, T016/T017).
 *
 * Interface separada para o ViewModel não depender de `Bitmap`/`Canvas` nos testes: o
 * teste do ViewModel injeta um renderer falso e os escritores são testados diretamente.
 */
public fun interface FichaRenderer {
    public fun render(
        content: FichaContent,
        format: FichaFormat,
        photoLoader: (String) -> ByteArray?,
    ): ByteArray
}

/** Implementação de produção: PDF puro ou PNG com Bitmap/Canvas. */
public class DefaultFichaRenderer @Inject constructor(
    private val qrEncoder: QrEncoder,
) : FichaRenderer {

    override fun render(
        content: FichaContent,
        format: FichaFormat,
        photoLoader: (String) -> ByteArray?,
    ): ByteArray = when (format) {
        FichaFormat.PDF -> PdfFichaWriter(qrEncoder, ZoneId.systemDefault()).write(content, photoLoader)
        FichaFormat.IMAGE -> FichaImageWriter(zone = ZoneId.systemDefault()).write(content, photoLoader)
    }
}
