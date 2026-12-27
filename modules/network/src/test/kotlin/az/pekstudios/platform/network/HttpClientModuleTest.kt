package az.pekstudios.platform.network

import android.content.Context
import com.google.common.truth.Truth.assertThat
import okhttp3.Interceptor
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HttpClientModuleTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    @Test
    fun `the client uses the developer tools of the build, and none without them`() {
        val tool = Interceptor { it.proceed(it.request()) }

        assertThat(HttpClientModule.provideOkHttpClient(context, setOf(tool)).interceptors).contains(tool)
        assertThat(HttpClientModule.provideOkHttpClient(context, emptySet()).interceptors.map { it.javaClass })
            .containsExactly(RetryInterceptor::class.java)
    }
}
