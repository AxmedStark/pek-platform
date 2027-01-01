package az.pekstudios.platform.pdf

import android.os.ParcelFileDescriptor
import java.io.File

/** As Android gives out a file of the user. */
internal fun File.forReading(): ParcelFileDescriptor =
    ParcelFileDescriptor.open(this, ParcelFileDescriptor.MODE_READ_ONLY)
