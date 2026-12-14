package br.com.diecastcollector.data.di

import br.com.diecastcollector.data.label.LabelRepositoryImpl
import br.com.diecastcollector.data.label.ZxingQrEncoder
import br.com.diecastcollector.domain.label.QrEncoder
import br.com.diecastcollector.domain.repository.LabelRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Ligação do codificador de QR (spec 023, T026).
 *
 * O domínio só conhece a interface; a implementação com zxing fica em `:core:data`.
 */
@Module
@InstallIn(SingletonComponent::class)
public abstract class LabelModule {

    @Binds
    @Singleton
    public abstract fun bindQrEncoder(encoder: ZxingQrEncoder): QrEncoder

    @Binds
    @Singleton
    public abstract fun bindLabelRepository(repository: LabelRepositoryImpl): LabelRepository
}
