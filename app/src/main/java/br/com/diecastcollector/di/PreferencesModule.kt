package br.com.diecastcollector.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import javax.inject.Qualifier
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Dono único do arquivo de preferências (ADR-006).
 *
 * O `delegate` é privado deste arquivo de propósito: abrir dois `DataStore` sobre o mesmo
 * arquivo lançaria `IllegalStateException` em runtime.
 */
private val Context.appearanceDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "appearance",
)

/**
 * Histórico de leitura da ajuda (spec 012, D-06): preferência local, fora do backup.
 *
 * Arquivo próprio — e dono único neste módulo — para não misturar navegação da ajuda com
 * a aparência do aplicativo; cada arquivo tem um só `delegate` (ADR-006).
 */
private val Context.manualHistoryDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "manual_history",
)

@Qualifier
@Retention(AnnotationRetention.BINARY)
public annotation class ManualHistoryDataStore

@Module
@InstallIn(SingletonComponent::class)
public object PreferencesModule {

    @Provides
    @Singleton
    public fun providePreferencesDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = context.appearanceDataStore

    @Provides
    @Singleton
    @ManualHistoryDataStore
    public fun provideManualHistoryDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = context.manualHistoryDataStore
}
