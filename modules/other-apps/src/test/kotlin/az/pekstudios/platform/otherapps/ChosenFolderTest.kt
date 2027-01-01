package az.pekstudios.platform.otherapps

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.getOrNull
import az.pekstudios.platform.otherapps.TestFolderApp.Companion.addressOf
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ChosenFolderTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val fileApp = TestFolderApp.start()
    private val folder = ChosenFolder(context)

    @Test
    fun `at first no folder is chosen`() {
        assertThat(files()).isEqualTo(PekResult.Success(null))
    }

    @Test
    fun `it finds only the wanted files`() {
        fileApp.addFile("books", "duck.epub")
        fileApp.addFile("books", "holiday.jpg")
        fileApp.addFile("books", name = null, id = "nameless")

        folder.choose(addressOf("books"))

        assertThat(names()).containsExactly("duck.epub")
    }

    @Test
    fun `it looks into the folders inside too`() {
        fileApp.addFolder("books", "Duck")
        fileApp.addFolder("books/Duck", "Old")
        fileApp.addFile("books/Duck/Old", "duck.epub")

        folder.choose(addressOf("books"))

        assertThat(names()).containsExactly("duck.epub")
    }

    /** The address has the permission for the whole folder in it. */
    @Test
    fun `a file has the address that opens it`() {
        fileApp.addFile("books", "a.epub", id = "id of a")

        folder.choose(addressOf("books"))

        assertThat(files().getOrNull()!!.single().address.toString())
            .isEqualTo("${addressOf("books")}/document/id%20of%20a")
    }

    @Test
    fun `a folder that contains itself does not go on forever`() {
        fileApp.addFolder("books", "again", id = "books")
        fileApp.addFile("books", "a.epub")

        folder.choose(addressOf("books"))

        assertThat(names()).containsExactly("a.epub")
    }

    @Test
    fun `one broken folder does not hide the others`() {
        fileApp.addFolder("books", "bad")
        fileApp.addFile("books", "a.epub")
        fileApp.broken += "books/bad"

        folder.choose(addressOf("books"))

        assertThat(names()).containsExactly("a.epub")
    }

    /** Google Drive can do that. A list on the screen crashes with two of the same. */
    @Test
    fun `a file that is in two folders is found once`() {
        fileApp.addFolder("books", "Duck")
        fileApp.addFile("books", "a.epub", id = "id of a")
        fileApp.addFile("books/Duck", "a.epub", id = "id of a")

        folder.choose(addressOf("books"))

        assertThat(names()).containsExactly("a.epub")
    }

    /** For example on a memory card that was taken out. */
    @Test
    fun `a folder that is gone says so`() {
        folder.choose(addressOf("gone"))

        assertThat(files()).isEqualTo(PekResult.Failure(DataError.File.Unavailable))
    }

    @Test
    fun `a new folder takes the place of the old one`() {
        fileApp.addFile("old", "a.epub")
        fileApp.addFile("new", "b.epub")

        folder.choose(addressOf("old"))
        folder.choose(addressOf("new"))

        assertThat(names()).containsExactly("b.epub")
        assertThat(permissions()).containsExactly(addressOf("new"))
    }

    @Test
    fun `a removed folder is forgotten together with the permission`() {
        fileApp.addFile("books", "a.epub")
        folder.choose(addressOf("books"))

        folder.remove()

        assertThat(files()).isEqualTo(PekResult.Success(null))
        assertThat(permissions()).isEmpty()
    }

    @Test
    fun `choosing the same folder again keeps it`() {
        fileApp.addFile("books", "a.epub")

        repeat(2) { folder.choose(addressOf("books")) }

        assertThat(names()).containsExactly("a.epub")
    }

    /** Someone with an endless number of files must not fill the memory. */
    @Test
    fun `the number of files is limited`() {
        repeat(5_001) { fileApp.addFile("books", "$it.epub") }

        folder.choose(addressOf("books"))

        assertThat(names()).hasSize(5_000)
    }

    private fun files() = folder.files { it.endsWith(".epub") }

    private fun names(): List<String>? = files().getOrNull()?.map { it.name }

    private fun permissions() = context.contentResolver.persistedUriPermissions.map { it.uri }
}
