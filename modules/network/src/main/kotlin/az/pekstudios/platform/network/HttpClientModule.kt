package az.pekstudios.platform.network

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface HttpClientModule {

    /** Empty in a build without `:platform:devtools`. */
    @Multibinds
    @DevTools
    fun devTools(): Set<Interceptor>

    companion object {

        @Provides
        @Singleton
        fun provideOkHttpClient(
            @ApplicationContext context: Context,
            @DevTools devTools: Set<@JvmSuppressWildcards Interceptor>,
        ): OkHttpClient = httpClientBuilder(context.cacheDir)
            .apply { devTools.forEach(::addInterceptor) }
            .build()
    }
}
