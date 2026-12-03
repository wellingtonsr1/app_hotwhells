package br.com.diecastcollector.feature.help

import android.content.res.AssetManager
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

/**
 * Lê o pacote de ajuda embarcado em `assets/manual/` (T1017).
 *
 * O pacote é saída de build (`:app:generateManualHelp`), nunca escrito à mão: se faltar ou
 * estiver em esquema diferente, a falha é tipada e aparece como mensagem pt-BR na central,
 * com um código curto para correlacionar com o log (V.6).
 */
@Singleton
public class AssetManualContentRepository @Inject constructor(
    private val assets: AssetManager,
) : ManualContentRepository {

    private val manifestMutex = Mutex()
    private val searchMutex = Mutex()
    private val elementsMutex = Mutex()
    private val faqMutex = Mutex()

    @Volatile
    private var cachedManifest: ManualManifest? = null

    @Volatile
    private var cachedSearch: ManualSearchIndex? = null

    private var cachedElements: Map<String, HelpElementRef>? = null

    private var cachedFaq: List<HelpFaqItem>? = null

    //
    // A busca por tecla carrega o tópico de cada resultado para montar o trecho. Um cache
    // pequeno evita reler o mesmo arquivo a cada caractere, sem reter o manual inteiro.
    private val topicCache = object : LinkedHashMap<String, HelpTopic>(TOPIC_CACHE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, HelpTopic>?): Boolean =
            size > TOPIC_CACHE
    }

    override suspend fun manifest(): ManualManifest {
        cachedManifest?.let { return it }
        return manifestMutex.withLock {
            cachedManifest ?: withContext(Dispatchers.Default) {
                HelpJson.manifest(readJson("$ROOT/manifest.json"))
            }.also { cachedManifest = it }
        }
    }

    override suspend fun topic(topicId: String): HelpTopic {
        synchronized(topicCache) { topicCache[topicId] }?.let { return it }
        val topic = withContext(Dispatchers.Default) {
            HelpJson.topic(readJson("$ROOT/topics/$topicId.json"))
        }
        synchronized(topicCache) { topicCache[topicId] = topic }
        return topic
    }

    override suspend fun searchIndex(): ManualSearchIndex {
        cachedSearch?.let { return it }
        return searchMutex.withLock {
            cachedSearch ?: withContext(Dispatchers.Default) {
                ManualSearchIndex.decode(readJson("$ROOT/search.json"))
            }.also { cachedSearch = it }
        }
    }

    override suspend fun elements(): Map<String, HelpElementRef> {
        elementsMutex.withLock { cachedElements }?.let { return it }
        return elementsMutex.withLock {
            cachedElements ?: withContext(Dispatchers.Default) {
                buildMap {
                    manifest().topics.filter { it.hasQuickHelp }.forEach { summary ->
                        topic(summary.id).elements.forEach { element ->
                            put(
                                element.id,
                                HelpElementRef(
                                    topicId = summary.id,
                                    topicTitle = "${summary.number}. ${summary.title}",
                                    element = element,
                                ),
                            )
                        }
                    }
                }
            }.also { cachedElements = it }
        }
    }

    override suspend fun faq(): List<HelpFaqItem> {
        faqMutex.withLock { cachedFaq }?.let { return it }
        return faqMutex.withLock {
            cachedFaq ?: withContext(Dispatchers.Default) {
                manifest().topics.flatMap { summary -> topic(summary.id).faq }
            }.also { cachedFaq = it }
        }
    }

    private suspend fun readJson(path: String): JSONObject = withContext(Dispatchers.IO) {
        val text = try {
            assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (error: IOException) {
            throw HelpPackageException.of(
                "Pacote de ajuda incompleto: não foi possível ler «$path». " +
                    "Rode :app:generateManualHelp e reinstale o aplicativo.",
                error,
            )
        }
        try {
            JSONObject(text)
        } catch (error: JSONException) {
            throw HelpPackageException.of("Pacote de ajuda ilegível em «$path»: JSON inválido.", error)
        }
    }

    private companion object {
        const val ROOT: String = "manual"
        const val TOPIC_CACHE: Int = 6
    }
}
