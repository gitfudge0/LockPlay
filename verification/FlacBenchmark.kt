import com.lockplay.lyrics.EmbeddedTags
import com.lockplay.lyrics.embeddedTags
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream

/** Run on the JVM with the app classes, using the same JVM and heap for both revisions. */
fun main() {
    // Last metadata block, type 6 (picture), declared length 0x200000.
    val file = "fLaC".toByteArray() + byteArrayOf(0x86.toByte(), 32, 0, 0) + ByteArray(2 shl 20)
    fun batch(open: () -> InputStream): Long {
        val start = System.nanoTime()
        repeat(256) {
            open().use { stream ->
                check(embeddedTags(stream, "a.flac") == EmbeddedTags.EMPTY && stream.available() == 0)
            }
        }
        return (System.nanoTime() - start) / 256
    }
    fun measure(open: () -> InputStream): Long {
        repeat(4) { batch(open) }
        return List(7) { batch(open) }.sorted()[3]
    }
    val fixture = File.createTempFile("picture-block", ".flac")
    try {
        fixture.writeBytes(file)
        println("Memory ns/scan: " + measure { ByteArrayInputStream(file) })
        println("File ns/scan: " + measure { fixture.inputStream() })
    } finally {
        fixture.delete()
    }
}
