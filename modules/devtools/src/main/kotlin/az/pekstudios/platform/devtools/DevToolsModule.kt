package az.pekstudios.platform.devtools

import android.content.Context
import az.pekstudios.platform.network.DevTools
import com.chuckerteam.chucker.api.ChuckerInterceptor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import okhttp3.Interceptor
import okhttp3.logging.HttpLoggingInterceptor

/** Hilt finds this by itself in every build that contains the module. */
@Module
@InstallIn(SingletonComponent::class)
object DevToolsModule {

    @Provides
    @IntoSet
    @DevTools
    fun provideLogging(): Interceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    @Provides
    @IntoSet
    @DevTools
    fun provideChucker(@ApplicationContext context: Context): Interceptor = ChuckerInterceptor(context)
}
