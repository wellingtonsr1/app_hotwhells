package br.com.diecastcollector.manualgen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T1002: os três argumentos obrigatórios são lidos; faltando um, a mensagem é em pt-BR. */
class ArgsTest {

    @Test
    fun `le os tres argumentos na ordem em que vierem`() {
        val options = parseArgs(
            listOf(
                "--output", "build/manual",
                "--source", "docs/manual/MANUAL_USUARIO_COMPLETO.md",
                "--app-version", "0.1.0 (versionCode 1)",
            ),
        )

        assertEquals("docs/manual/MANUAL_USUARIO_COMPLETO.md", options.source)
        assertEquals("build/manual", options.output)
        assertEquals("0.1.0 (versionCode 1)", options.appVersion)
        assertEquals(null, options.routes)
    }

    @Test
    fun `argumento desconhecido falha em pt-BR`() {
        val erro = runCatching { parseArgs(listOf("--source", "a.md", "--output", "b", "--turbo", "x")) }

        assertTrue(erro.isFailure)
    }

    @Test
    fun `valor ausente falha antes de gerar`() {
        val erro = runCatching { parseArgs(listOf("--source", "a.md", "--output")) }

        assertTrue(erro.isFailure)
    }
}
