package az.pekstudios.platform.pdf.process

import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.os.RemoteException
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.files.FileProblem
import java.io.Closeable
import java.io.DataInputStream
import java.io.EOFException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/** Asks a service in a process of its own, and starts it when it is not there. One question after the other. */
internal class PageProcess(private val context: Context, private val service: Class<out Service>) : Closeable {

    /** Not the lock of [ask], because closing must not wait for an answer. */
    private val lock = Any()
    private var connection: PageConnection? = null
    private var isClosed = false

    /**
     * When the process is gone, the answer ends too early. Maybe a page before this one has crashed it, or
     * Android needed the memory. So there is a second try with a new process before this file is to blame.
     */
    @Synchronized
    fun <T> ask(question: IPageService.(ParcelFileDescriptor) -> Unit, readAnswer: DataInputStream.() -> T): T = try {
        askOnce(question, readAnswer)
    } catch (_: EOFException) {
        askOnce(question, readAnswer)
    }

    private fun <T> askOnce(
        question: IPageService.(ParcelFileDescriptor) -> Unit,
        readAnswer: DataInputStream.() -> T,
    ): T {
        val service = connect().service()
        val (answer, target) = ParcelFileDescriptor.createPipe()
        return DataInputStream(ParcelFileDescriptor.AutoCloseInputStream(answer).buffered()).use { stream ->
            try {
                // The other process has its own copy. Without closing this one the answer would never end.
                target.use { service.question(it) }
                stream.readAnswer()
            } catch (e: EOFException) {
                disconnect()
                throw e
            } catch (_: RemoteException) {
                disconnect()
                throw EOFException()
            }
        }
    }

    private fun connect(): PageConnection = synchronized(lock) {
        if (isClosed) throw FileProblem(DataError.File.Unavailable)
        connection ?: PageConnection(context, service).also { connection = it }
    }

    /** Android starts a crashed process again by itself, but waits longer each time. So the next question starts it. */
    private fun disconnect() = synchronized(lock) {
        connection?.close()
        connection = null
    }

    override fun close() = synchronized(lock) {
        isClosed = true
        disconnect()
    }
}

private class PageConnection(private val context: Context, service: Class<out Service>) :
    ServiceConnection,
    Closeable {

    private val binder = CompletableFuture<IPageService>()
    private val isAllowed = context.bindService(Intent(context, service), this, Context.BIND_AUTO_CREATE)

    /** Waits for the process to start. */
    fun service(): IPageService = try {
        if (isAllowed) binder.get(MAX_SECONDS, TimeUnit.SECONDS) else throw FileProblem(DataError.File.Unavailable)
    } catch (_: TimeoutException) {
        throw FileProblem(DataError.File.Unavailable)
    }

    override fun onServiceConnected(name: ComponentName, binder: IBinder) {
        this.binder.complete(IPageService.Stub.asInterface(binder))
    }

    /** The next question notices it. */
    override fun onServiceDisconnected(name: ComponentName) = Unit

    override fun close() = context.unbindService(this)

    private companion object {
        const val MAX_SECONDS = 10L
    }
}
