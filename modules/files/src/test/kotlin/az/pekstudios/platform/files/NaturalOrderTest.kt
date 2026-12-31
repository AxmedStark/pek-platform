package az.pekstudios.platform.files

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NaturalOrderTest {

    @Test
    fun `page 10 comes after page 9`() {
        assertSorted("page9.jpg", "page10.jpg", "page100.jpg")
    }

    @Test
    fun `zeros in front do not change the order`() {
        assertSorted("8.jpg", "09.jpg", "010.jpg", "11.jpg")
    }

    @Test
    fun `capital letters do not change the order`() {
        assertSorted("Page1.jpg", "page2.jpg", "Page3.jpg")
    }

    @Test
    fun `chapter 10 comes after chapter 2`() {
        assertSorted("Chapter 2/20.jpg", "Chapter 10/1.jpg")
    }

    @Test
    fun `a folder comes before a folder with a longer name`() {
        assertSorted("Vol 1/2.jpg", "Vol 1 extra/1.jpg")
    }

    @Test
    fun `folders of old Windows programs count as folders`() {
        assertSorted("Vol 1\\2.jpg", "Vol 1 extra\\1.jpg")
    }

    @Test
    fun `a page comes before its additions`() {
        assertSorted("01.jpg", "01-02.jpg", "01a.png")
    }

    @Test
    fun `numbers longer than any number type are sorted too`() {
        assertSorted("page99999999999999999998.jpg", "page99999999999999999999.jpg", "page100000000000000000000.jpg")
    }

    private fun assertSorted(vararg names: String) {
        assertThat(names.reversed().sortedWith(NaturalOrder)).containsExactlyElementsIn(names).inOrder()
    }
}
