/**
 * Módulo JVM de build da central de ajuda (spec 012, R-01).
 *
 * Não é dependência de runtime do app: converte `docs/manual/MANUAL_USUARIO_COMPLETO.md`
 * em um pacote JSON embarcado. Fica fora do APK e do grafo de runtime do `:app`.
 */
plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin {
    jvmToolchain(17)
}

application {
    mainClass.set("br.com.diecastcollector.manualgen.MainKt")
}

dependencies {
    testImplementation(libs.junit)
}

tasks.test {
    useJUnit()
}
