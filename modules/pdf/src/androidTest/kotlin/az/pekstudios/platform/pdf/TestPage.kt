package az.pekstudios.platform.pdf

import java.io.ByteArrayOutputStream

/** Fills its lower half with a [color] as three numbers from 0 to 1. The upper half stays empty. */
internal class TestPage(
    val color: String,
    val width: Int = 200,
    val height: Int = 300,
    /** The file names this page but does not have it. */
    val isMissing: Boolean = false,
)

/** A PDF as simple as they come. A locked one asks for a password that nobody knows. */
internal fun pdfOf(vararg pages: TestPage, isLocked: Boolean = false): ByteArray {
    // Objects 1 and 2 are the start and the list of pages, 3 is the lock. Then each page has two.
    val kids = pages.indices.joinToString(" ") { "${pageNumber(it)} 0 R" }
    val secret = "00".repeat(32)
    val objects = mutableMapOf(
        1 to "<</Type/Catalog/Pages 2 0 R>>",
        2 to "<</Type/Pages/Kids[$kids]/Count ${pages.size}>>",
        3 to "<</Filter/Standard/V 1/R 2/P -4/O<$secret>/U<$secret>>>",
    )
    pages.forEachIndexed { index, page ->
        if (page.isMissing) return@forEachIndexed
        val number = pageNumber(index)
        val drawing = "${page.color} rg 0 0 ${page.width} ${page.height / 2} re f"
        objects[number] = "<</Type/Page/Parent 2 0 R/MediaBox[0 0 ${page.width} ${page.height}]" +
            "/Resources<<>>/Contents ${number + 1} 0 R>>"
        objects[number + 1] = "<</Length ${drawing.length}>>stream\n$drawing\nendstream"
    }
    return write(objects, lock = if (isLocked) "/Encrypt 3 0 R/ID[<00><00>]" else "")
}

private fun pageNumber(index: Int) = 4 + index * 2

private fun write(objects: Map<Int, String>, lock: String): ByteArray {
    val file = ByteArrayOutputStream()
    fun add(text: String) = file.write(text.toByteArray())

    add("%PDF-1.4\n")
    val places = objects.mapValues { (number, content) ->
        file.size().also { add("$number 0 obj$content\nendobj\n") }
    }
    val tablePlace = file.size()
    val count = objects.keys.max() + 1
    add("xref\n0 $count\n0000000000 65535 f \n")
    for (number in 1 until count) {
        add(places[number]?.let { "%010d 00000 n \n".format(it) } ?: "0000000000 65535 f \n")
    }
    add("trailer<</Root 1 0 R/Size $count$lock>>\nstartxref\n$tablePlace\n%%EOF\n")
    return file.toByteArray()
}
