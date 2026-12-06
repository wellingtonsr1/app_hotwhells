package br.com.diecastcollector.di

import br.com.diecastcollector.data.diagnostics.DefaultDiagnosticsRepository
import br.com.diecastcollector.data.diagnostics.DiagnosticsRepository
import br.com.diecastcollector.diagnostic.DefaultOperationTracker
import br.com.diecastcollector.diagnostic.OperationTracker
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
public abstract class DiagnosticsModule {

    @Binds
    @Singleton
    public abstract fun bindDiagnosticsRepository(
        impl: DefaultDiagnosticsRepository,
    ): DiagnosticsRepository

    @Binds
    @Singleton
    public abstract fun bindOperationTracker(
        impl: DefaultOperationTracker,
    ): OperationTracker
}
