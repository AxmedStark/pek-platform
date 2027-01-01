package az.pekstudios.platform.pdf

import android.app.Application
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry

/** Such as ":pdf", as in the manifest. */
internal fun processId(name: String): String {
    val app = ApplicationProvider.getApplicationContext<Application>()
    return shell("ps -A -o PID,NAME").lines()
        .single { app.packageName + name in it }
        .trim().substringBefore(' ')
}

internal fun userOf(processId: String): String = shell("ps -o USER -p $processId").lines()[1].trim()

/** Comes back when the process is gone. */
internal fun crash(processId: String) {
    shell("am crash $processId")
    while (processId in shell("ps -A -o PID")) Thread.sleep(50)
}

private fun shell(command: String): String =
    InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        .let { ParcelFileDescriptor.AutoCloseInputStream(it) }
        .use { it.readBytes().decodeToString() }
