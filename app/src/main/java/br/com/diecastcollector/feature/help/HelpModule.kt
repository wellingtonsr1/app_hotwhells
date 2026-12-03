package br.com.diecastcollector.feature.help

import android.content.Context
import android.content.res.AssetManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Liga a leitura do pacote de ajuda ao asset embarcado (T1019). */
@Module
@InstallIn(SingletonComponent::class)
public abstract class HelpModule {

    @Binds
    @Singleton
    public abstract fun bindManualContentRepository(
        repository: AssetManualContentRepository,
    ): ManualContentRepository
}

/** Fornece o [AssetManager] sem espalhar `Context` pelos consumidores. */
@Module
@InstallIn(SingletonComponent::class)
public object HelpAssetsModule {

    @Provides
    @Singleton
    public fun provideAssets(@ApplicationContext context: Context): AssetManager = context.assets
}
