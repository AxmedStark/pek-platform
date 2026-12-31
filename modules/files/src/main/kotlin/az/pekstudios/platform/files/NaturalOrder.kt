package az.pekstudios.platform.files

/** Sorts the names of files as a person does: page 10 comes after page 9. */
object NaturalOrder : Comparator<String> {

    override fun compare(a: String, b: String): Int {
        val first = parts(a)
        val second = parts(b)
        val difference = first.zip(second).firstNotNullOfOrNull { (x, y) -> compareParts(x, y).takeIf { it != 0 } }
        return difference
            ?: (first.size - second.size).takeIf { it != 0 }
            // Such as 1.jpg and 01.jpg. Any order is fine, but it has to stay the same.
            ?: a.compareTo(b)
    }

    /**
     * Folders one by one, so that a folder is never mixed with one that has a longer name.
     * Without the ending, so that 01.jpg comes before 01-02.jpg.
     */
    private fun parts(path: String): List<String> {
        val parts = path.split('/', '\\')
        return parts.dropLast(1) + parts.last().substringBeforeLast('.')
    }

    private fun compareParts(a: String, b: String): Int {
        var i = 0
        var j = 0
        var result = 0
        while (result == 0 && i < a.length && j < b.length) {
            val x = a.numberAt(i)
            val y = b.numberAt(j)
            if (x.isNotEmpty() && y.isNotEmpty()) {
                result = compareNumbers(x, y)
                i += x.length
                j += y.length
            } else {
                result = a[i++].lowercaseChar().compareTo(b[j++].lowercaseChar())
            }
        }
        return if (result != 0) result else (a.length - i) - (b.length - j)
    }

    private fun String.numberAt(start: Int): String {
        var end = start
        while (end < length && this[end] in '0'..'9') end++
        return substring(start, end)
    }

    /** As text, because a name can hold a number that fits into no number type. */
    private fun compareNumbers(a: String, b: String): Int {
        val first = a.trimStart('0')
        val second = b.trimStart('0')
        return if (first.length != second.length) first.length - second.length else first.compareTo(second)
    }
}
