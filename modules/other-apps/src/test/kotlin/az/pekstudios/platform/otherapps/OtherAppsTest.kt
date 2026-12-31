package az.pekstudios.platform.otherapps

import android.app.Application
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OtherAppsTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val resolver = ApplicationProvider.getApplicationContext<Application>().contentResolver
    private val fileApp = Robolectric.buildContentProvider(TestFileApp::class.java).create(AUTHORITY).get()
    private val copy by lazy { folder.newFile() }

    @Test
    fun `a file is copied as it is, and its hash comes back`() {
        fileApp.content = "abc".toByteArray()

        assertThat(copy(FILE)).isEqualTo(PekResult.Success(SHA_256_OF_ABC))
        assertThat(copy.readText()).isEqualTo("abc")
    }

    @Test
    fun `a file may be as large as the limit, but not larger`() {
        fileApp.content = ByteArray(200_000)

        assertThat(copy(FILE, limit = 200_000)).isInstanceOf(PekResult.Success::class.java)
        assertThat(copy(FILE, limit = 199_999)).isEqualTo(PekResult.Failure(DataError.File.TooLarge))
    }

    @Test
    fun `a copy that nobody wants any more stops`() {
        assertThat(copy(FILE, isWanted = { false })).isEqualTo(UNAVAILABLE)
    }

    @Test
    fun `a file that is gone and an app that crashes are not available`() {
        fileApp.content = null
        assertThat(copy(FILE)).isEqualTo(UNAVAILABLE)

        fileApp.crash = IllegalStateException("broken file app")
        assertThat(copy(FILE)).isEqualTo(UNAVAILABLE)
    }

    /** Otherwise another app could make this one read its own files. */
    @Test
    fun `a path is not copied`() {
        val own = folder.newFile().apply { writeText("secret") }

        assertThat(copy(Uri.fromFile(own))).isEqualTo(UNAVAILABLE)
        assertThat(copy(Uri.parse(own.path))).isEqualTo(UNAVAILABLE)
        assertThat(copy.length()).isEqualTo(0)
    }

    @Test
    fun `the name comes from the other app, or from the address`() {
        fileApp.name = "Kitab 1.epub"
        assertThat(resolver.nameOf(FILE)).isEqualTo("Kitab 1.epub")

        fileApp.name = null
        assertThat(resolver.nameOf(FILE)).isEqualTo("7")

        fileApp.crash = SecurityException("no permission")
        assertThat(resolver.nameOf(FILE)).isEqualTo("7")
    }

    private fun copy(address: Uri, limit: Long = 1_000, isWanted: () -> Boolean = { true }) =
        resolver.copyFile(address, copy, limit, isWanted)

    private companion object {
        const val AUTHORITY = "az.pekstudios.test.files"
        const val SHA_256_OF_ABC = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        val FILE: Uri = Uri.parse("content://$AUTHORITY/7")
        val UNAVAILABLE = PekResult.Failure(DataError.File.Unavailable)
    }
}
