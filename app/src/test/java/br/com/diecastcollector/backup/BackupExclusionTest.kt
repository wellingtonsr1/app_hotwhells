package br.com.diecastcollector.backup

import androidx.annotation.XmlRes
import br.com.diecastcollector.R
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class BackupExclusionTest {

    @Test
    fun backupAntigoExcluiDiagnosticoEImagens() {
        val paths = exclusions(R.xml.backup_rules)

        assertThat(paths).containsAtLeast("diagnostics", "images")
        assertThat(paths.count { it == "diagnostics" }).isEqualTo(1)
    }

    @Test
    fun extracaoAtualExcluiDiagnosticoNaNuvemENaTransferencia() {
        val paths = exclusions(R.xml.data_extraction_rules)

        assertThat(paths.count { it == "diagnostics" }).isEqualTo(2)
        assertThat(paths.count { it == "images" }).isEqualTo(2)
    }

    private fun exclusions(@XmlRes resource: Int): List<String> {
        val parser = RuntimeEnvironment.getApplication().resources.getXml(resource)
        val result = mutableListOf<String>()
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == "exclude") {
                parser.getAttributeValue(null, "path")?.let(result::add)
            }
            parser.next()
        }
        return result
    }
}
