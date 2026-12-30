package br.com.diecastcollector.feature.catalog

import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.AdAvailableExemplar
import br.com.diecastcollector.domain.model.AdDraft
import br.com.diecastcollector.domain.model.AdPreferences
import br.com.diecastcollector.domain.model.Advertisement
import br.com.diecastcollector.domain.model.AdvertisementContent
import br.com.diecastcollector.domain.model.AdvertisementStatus
import br.com.diecastcollector.domain.repository.AdvertisementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Dublê mínimo de anúncios para os testes do detalhe do exemplar (FR-043). */
internal class FakeAdvertisements(
    var hasAd: Boolean = false,
) : AdvertisementRepository {
    private val ads = MutableStateFlow<List<Advertisement>>(emptyList())

    override fun observeAll(): Flow<List<Advertisement>> = ads
    override fun observeById(id: String): Flow<Advertisement?> =
        ads.map { list -> list.firstOrNull { it.id == id } }
    override suspend fun getById(id: String): Advertisement? = null
    override fun observeAvailableExemplars(): Flow<List<AdAvailableExemplar>> =
        MutableStateFlow(emptyList())
    override suspend fun getAvailableExemplars(ids: List<String>): List<AdAvailableExemplar> =
        emptyList()
    override suspend fun getExemplar(exemplarId: String): AdAvailableExemplar? = null
    override suspend fun save(draft: AdDraft, existing: Advertisement?): DomainResult<Advertisement> =
        Result.failure(IllegalStateException("não usado"))
    override suspend fun updateStatus(
        id: String,
        status: AdvertisementStatus,
        expectedRowVersion: Long,
    ): DomainResult<Advertisement> = Result.failure(IllegalStateException("não usado"))
    override suspend fun closeAd(
        adId: String,
        reason: br.com.diecastcollector.domain.model.AdClosureReason,
        description: String?,
        expectedRowVersion: Long,
    ): DomainResult<Advertisement> = Result.failure(IllegalStateException("não usado"))

    override suspend fun closuresFor(
        adId: String,
    ): List<br.com.diecastcollector.domain.model.AdvertisementClosure> = emptyList()

    override suspend fun validateShare(adId: String): DomainResult<Unit> = Result.success(Unit)

    override suspend fun closureTargets(
        adId: String,
    ): DomainResult<List<br.com.diecastcollector.domain.model.AdClosureTarget>> =
        Result.success(emptyList())

    override suspend fun loadPreferences(): AdPreferences = AdPreferences()
    override suspend fun savePreferences(preferences: AdPreferences) = Unit
    override suspend fun clearPreferences() = Unit
    override suspend fun hasAdForExemplar(exemplarId: String): Boolean = hasAd
    override suspend fun buildContent(ad: Advertisement): AdvertisementContent =
        throw IllegalStateException("não usado")
}
