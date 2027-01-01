package az.pekstudios.platform.pdf

import android.os.ParcelFileDescriptor
import az.pekstudios.platform.pdf.process.IPageService
import java.io.DataOutputStream

/** Stands for a process that a harmful file has crashed or taken over. */
internal class TestService(
    /** By default there is one page. */
    private val find: DataOutputStream.() -> Unit = {
        writeInt(1)
        writeInt(0)
    },
    private val read: DataOutputStream.() -> Unit = { },
) : IPageService.Stub() {

    override fun findPages(file: ParcelFileDescriptor, answer: ParcelFileDescriptor) = answer.write(find)

    override fun readPage(file: ParcelFileDescriptor, position: Int, width: Int, answer: ParcelFileDescriptor) =
        answer.write(read)

    private fun ParcelFileDescriptor.write(block: DataOutputStream.() -> Unit) =
        DataOutputStream(ParcelFileDescriptor.AutoCloseOutputStream(this)).use(block)
}
