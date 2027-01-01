package az.pekstudios.platform.pdf

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.Process

/**
 * Draws PDF files in a process of its own. Android's code for them is written in C++, where a harmful file can
 * crash the process or even take it over. This process has no permissions, no internet and no access to the data
 * of the app, so there is nothing to take. It only gets the open file. Android asks apps to do it like this for
 * files from anywhere.
 *
 * The Application of the app starts in this process as well. What it does there must not need any of that.
 */
internal class PdfService : Service() {

    override fun onBind(intent: Intent): IBinder =
        PdfBinder(PdfLimits(), giveUp = { Process.killProcess(Process.myPid()) }, open = ::AndroidPdf)
}
