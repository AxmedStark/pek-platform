package az.pekstudios.platform.pdf.process;

import android.os.ParcelFileDescriptor;

/**
 * What the app asks a process that reads files. The answers go through a pipe, as plain numbers and bytes.
 * Each one starts with a number: how much follows, or below zero what is wrong with the file.
 */
oneway interface IPageService {

    /** The answer is where the pages are in the file, in reading order. */
    void findPages(in ParcelFileDescriptor file, in ParcelFileDescriptor answer);

    /** The answer is the page, in the way that this kind of file has it. */
    void readPage(in ParcelFileDescriptor file, int position, int width, in ParcelFileDescriptor answer);
}
