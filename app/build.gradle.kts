import groovy.json.JsonSlurper
import org.gradle.api.artifacts.Configuration
import java.io.File
import java.security.MessageDigest
import java.time.Instant
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.androidx.baselineprofile)
}

/**
 * Assinatura de release (T136, R.15).
 *
 * `keystore.properties` e o `.jks` ficam fora do versionamento (.gitignore). Sem o arquivo
 * — outro checkout, CI — o build de release continua funcionando, porém sem assinatura.
 * Atualizar o app no aparelho exige **esta** chave: sem ela, só reinstalando do zero.
 */
val keystoreProperties: Properties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

android {
    namespace = "br.com.diecastcollector"
    compileSdk = 36

    defaultConfig {
        applicationId = "br.com.diecastcollector"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        // Pula a apresentação de primeira abertura nos testes: eles medem a navegação.
        testInstrumentationRunner = "br.com.diecastcollector.DiecastTestRunner"
        // FR-171: a data de compilação é gravada no build, não inventada na tela.
        buildConfigField("String", "BUILD_TIME", "\"${Instant.now()}\"")
    }

    signingConfigs {
        if (keystoreProperties.isNotEmpty()) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )

            // v1 é distribuída por sideload em celular: as bibliotecas nativas do ML Kit
            // somam ~11 MB por ABI, e x86/x86_64 só existem em emulador. Filtro aqui, e
            // não em defaultConfig, para o APK de debug continuar rodando no emulador.
            ndk {
                abiFilters += listOf("arm64-v8a", "armeabi-v7a")
            }
        }

        /**
         * Variante do macrobenchmark de SC-003 (spec 003): não minificada, como a do perfil
         * de abertura, mas só x86_64 e assinada com a chave de debug para instalar no
         * emulador. `src/benchmark/AndroidManifest.xml` acrescenta o `<profileable>` que o
         * `MacrobenchmarkRule` exige — o release de entrega não leva essa marca.
         */
        create("benchmark") {
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            ndk.abiFilters += listOf("x86_64")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Pacote da central de ajuda gerado no build (spec 012, T1004): nunca versionado.
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/manual/assets"))

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.systemProperty(
                "user.home",
                rootProject.layout.projectDirectory.dir(".tools/user-home").asFile.absolutePath,
            )
        }
    }

    lint {
        warningsAsErrors = false
        abortOnError = true
        checkDependencies = true
        // ChromeOsAbiSupport: o release é arm-only de propósito (sideload em celular; ML Kit
        // nativo soma ~11 MB por ABI). O emulador usa o build debug, que mantém x86_64.
        disable += setOf("GradleDependency", "AndroidGradlePluginVersion", "ChromeOsAbiSupport")
    }
}

/**
 * O build `nonMinifiedRelease` existe só para gerar o Baseline Profile e roda no emulador
 * x86_64; o release de entrega continua arm-only (ver `ndk.abiFilters` acima).
 */
afterEvaluate {
    android.buildTypes.getByName("nonMinifiedRelease").ndk.abiFilters.add("x86_64")
}

/**
 * Central de ajuda embarcada (spec 012, T1004).
 *
 * `:tools:manualgen` é ferramenta de build: entra por uma configuração própria, não pelo
 * runtime do app. `generateManualHelp` escreve o pacote em `build/generated/manual/assets`,
 * que o asset source set acima empacota.
 */
val manualgenRuntime: Configuration by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
}

val manualSource = rootProject.layout.projectDirectory.file("docs/manual/MANUAL_USUARIO_COMPLETO.md")
val manualCaptures = rootProject.layout.projectDirectory.dir("docs/manual/capturas")
val manualAssetsDir = layout.buildDirectory.dir("generated/manual/assets")
// O pacote vive em `assets/manual/`: o app lê `manual/manifest.json` (contrato §1).
val manualPackageDir = layout.buildDirectory.dir("generated/manual/assets/manual")
// Provider simples (sem vir da task de geração): verifyManualHelp não pode regenerar (ADR-007 §5).
val manualManifest = layout.buildDirectory.file("generated/manual/assets/manual/manifest.json")

val gitShortCommit: Provider<String> = providers.exec {
    commandLine("git", "rev-parse", "--short", "HEAD")
    workingDir(rootProject.projectDir)
}.standardOutput.asText.map { it.trim() }

// T1016: a lista de destinos vem do próprio host de navegação — nunca de uma cópia
// paralela. O padrão é normalizado como o contrato manda: sem query, argumento como `{nome}`.
val manualNavSource = project.layout.projectDirectory.file(
    "src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt",
)
val manualRoutesFile = layout.buildDirectory.file("generated/manual/routes.txt")

val manualRoutes = tasks.register("manualRoutes") {
    group = "manual"
    description = "Extrai os padrões de rota de AppNavHost.kt para validar a cobertura do manual."
    inputs.file(manualNavSource)
    outputs.file(manualRoutesFile)
    val source = manualNavSource
    val target = manualRoutesFile
    doLast {
        val text = source.asFile.readText()
        val args = Regex("const val (\\w+): String = \"([^\"]+)\"")
            .findAll(text)
            .associate { it.groupValues[1] to it.groupValues[2] }
        val literal = Regex("Destination\\(\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
        val routes = literal.findAll(text)
            .map { match ->
                match.groupValues[1]
                    .replace(Regex("\\$\\{RouteArgs\\.(\\w+)}")) { found ->
                        args[found.groupValues[1]] ?: found.groupValues[1]
                    }
                    .substringBefore('?')
            }
            // A própria central de ajuda não é tela documentada pelo manual: ela é o
            // leitor, não conteúdo. Fica fora da cobertura, como o teste de cobertura.
            .filter { it.isNotEmpty() && !it.startsWith("help") }
            .distinct()
            .sorted()
            .toList()
        target.get().asFile.apply { parentFile.mkdirs() }.writeText(routes.joinToString("\n") + "\n")
        println("manualRoutes: ${routes.size} destinos em ${target.get().asFile.path}")
    }
}

val generateManualHelp = tasks.register<JavaExec>("generateManualHelp") {
    group = "manual"
    description = "Gera o pacote de ajuda (spec 012) a partir de docs/manual."
    classpath = manualgenRuntime
    mainClass.set("br.com.diecastcollector.manualgen.MainKt")
    dependsOn(manualRoutes)
    args(
        "--source", manualSource.asFile.absolutePath,
        "--output", manualPackageDir.get().asFile.absolutePath,
        "--app-version",
        "${android.defaultConfig.versionName} (versionCode ${android.defaultConfig.versionCode})",
        "--routes", manualRoutesFile.get().asFile.absolutePath,
    )
    // Relatório em pt-BR legível no log, mesmo com console em cp1252.
    jvmArgs("-Dfile.encoding=UTF-8")
    inputs.file(manualSource)
    inputs.dir(manualCaptures)
    inputs.file(manualRoutesFile)
    // O carimbo inclui o HEAD: sem esta entrada a task ficaria UP-TO-DATE após um commit,
    // deixando stamp.commit desatualizado até uma regeneração manual.
    inputs.property("commit", gitShortCommit)
    outputs.dir(manualAssetsDir)
}

/**
 * Confere o pacote **empacotado** contra a fonte atual e o `HEAD`, sem regenerar: se
 * regenerasse antes de comparar, passaria sempre (FR-1012, SC-1012).
 */
val verifyManualHelp = tasks.register("verifyManualHelp") {
    group = "manual"
    description = "Confere manual.sha256 e stamp.commit do pacote contra a fonte e o HEAD, sem regenerar."
    inputs.file(manualSource)
    val manifestFile = manualManifest
    val sourceFile = manualSource
    val head = gitShortCommit
    doLast {
        // SHA-256 calculado aqui dentro: uma função do script capturaria o script e o
        // configuration cache recusaria serializar a task.
        fun sha256Of(file: File): String = MessageDigest.getInstance("SHA-256")
            .digest(file.readBytes())
            .joinToString("") { "%02x".format(it) }

        val manifest = manifestFile.get().asFile
        if (!manifest.isFile) {
            throw GradleException(
                "Pacote de ajuda ausente em ${manifest.parentFile.path}. " +
                    "Rode :app:generateManualHelp antes de verificar.",
            )
        }
        val root = JsonSlurper().parse(manifest) as Map<*, *>
        val declaredSha = (root["manual"] as Map<*, *>)["sha256"] as? String
        val declaredCommit = (root["stamp"] as Map<*, *>)["commit"] as? String
        val actualSha = sha256Of(sourceFile.asFile)
        val actualCommit = head.get()
        if (declaredSha != actualSha) {
            throw GradleException(
                "O pacote de ajuda não corresponde à fonte: manual.sha256=$declaredSha, " +
                    "fonte atual=$actualSha. Regenere com :app:generateManualHelp.",
            )
        }
        if (declaredCommit != actualCommit) {
            throw GradleException(
                "O pacote de ajuda é de outro commit: stamp.commit=$declaredCommit, HEAD=$actualCommit. " +
                    "Regenere com :app:generateManualHelp.",
            )
        }
        println("Pacote de ajuda confere com a fonte ($actualSha) e o commit $actualCommit.")
    }
}

// T1014: o pacote entra no APK pelo merge de assets e a verificação faz parte do `check`.
// `check` roda `verifyManualHelp`, que não regenera — se a fonte mudar sem regenerar, o
// build falha nomeando hash ou commit (ADR-007 §5).
listOf("mergeDebugAssets", "mergeReleaseAssets", "mergeBenchmarkAssets").forEach { name ->
    tasks.matching { it.name == name }.configureEach { dependsOn(generateManualHelp) }
}
// O lint também lê o diretório gerado (assets de `main`) e precisa da mesma dependência
// explícita; sem ela o `assembleRelease` falha na validação de tarefas do Gradle.
tasks.matching { it.name.contains("Lint", ignoreCase = true) }
    .configureEach { dependsOn(generateManualHelp) }
// Ordem quando as duas rodam juntas: verificar nunca regenera, só espera a geração.
verifyManualHelp.configure { mustRunAfter(generateManualHelp) }
tasks.named("check") { dependsOn(generateManualHelp, verifyManualHelp) }

dependencies {
    manualgenRuntime(project(":tools:manualgen"))
    baselineProfile(project(":benchmark"))

    implementation(project(":core:domain"))
    implementation(project(":core:data"))
    implementation(project(":core:ui"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.coil.compose)
    implementation(libs.datastore.preferences)
    implementation(libs.work.runtime.ktx)
    implementation(libs.hilt.work)
    implementation(libs.androidx.profileinstaller)
    ksp(libs.hilt.compiler)
    ksp(libs.hilt.work.compiler)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material3.window.size)
    implementation(libs.compose.material.icons.extended)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.robolectric)
    // T045: o teste do ImportViewModel monta um banco em memória para o CsvImportService.
    testImplementation(libs.room.runtime)
    testImplementation(libs.turbine)
    testImplementation(libs.coroutines.test)
    testImplementation(platform(libs.compose.bom))

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.truth)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.espresso.intents)
    // Os testes instrumentados limpam as tabelas do banco real entre um teste e outro.
    androidTestImplementation(libs.room.runtime)
    debugImplementation(libs.compose.ui.test.manifest)
}
