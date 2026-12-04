package br.com.diecastcollector.feature.help

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Lista tipada do capítulo e cálculo da seção visível (T009). */
class HelpChapterItemsTest {

    private val intro = HelpBlock.Paragraph("intro-1", "Introdução")
    private val first = HelpBlock.Paragraph("s1-1", "Primeiro")
    private val second = HelpBlock.Paragraph("s2-1", "Segundo")

    private val topic = HelpTopic(
        id = "a",
        number = 1,
        title = "Capítulo",
        anchor = "a",
        groupId = "g",
        intro = listOf(intro),
        sections = listOf(
            HelpSection("s1", "Seção 1", "s1", listOf(first)),
            HelpSection("s2", "Seção 2", "s2", listOf(second)),
        ),
        figures = emptyList(),
        faq = emptyList(),
        elements = emptyList(),
    )

    @Test
    fun `lista mantem titulo intro secoes e blocos`() {
        val items = chapterItems(topic)

        assertThat(items).hasSize(6)
        assertThat(items[0]).isInstanceOf(ChapterItem.Title::class.java)
        assertThat(items[1]).isInstanceOf(ChapterItem.IntroBlock::class.java)
        assertThat(items[2]).isInstanceOf(ChapterItem.SectionHeader::class.java)
        assertThat(items.last()).isInstanceOf(ChapterItem.Block::class.java)
    }

    @Test
    fun `indice da secao aponta para o cabecalho e sectionAt segue o item`() {
        assertThat(sectionItemIndex(topic, "s1")).isEqualTo(2)
        assertThat(sectionItemIndex(topic, "s2")).isEqualTo(4)
        assertThat(sectionItemIndex(topic, "sumiu")).isNull()

        val items = chapterItems(topic)
        assertThat(sectionAt(0, items)).isNull()
        assertThat(sectionAt(1, items)).isNull()
        assertThat(sectionAt(2, items)).isEqualTo("s1")
        assertThat(sectionAt(3, items)).isEqualTo("s1")
        assertThat(sectionAt(4, items)).isEqualTo("s2")
        assertThat(sectionAt(99, items)).isNull()
    }

    @Test
    fun `capitulo sem secoes nao inventa cabecalho`() {
        val empty = topic.copy(sections = emptyList())

        assertThat(chapterItems(empty)).hasSize(2)
        assertThat(sectionItemIndex(empty, "s1")).isNull()
    }
}
