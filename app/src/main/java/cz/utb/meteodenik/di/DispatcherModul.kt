package cz.utb.meteodenik.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Named

/**
 * Dispatcher pro blokující práci se injektuje, místo aby byl natvrdo v kódu.
 * Test si pak podstrčí vlastní dispatcher a poběží ve virtuálním čase.
 */
@Module
@InstallIn(SingletonComponent::class)
object DispatcherModul {

    @Provides
    @Named("io")
    fun poskytniIoDispatcher(): CoroutineDispatcher = Dispatchers.IO
}
