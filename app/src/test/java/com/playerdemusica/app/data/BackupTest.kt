package com.playerdemusica.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupTest {
    private val song = BackupSong("Music/a.mp3", "Canção", "Alguém", 180_000)

    @Test
    fun escreveELeDeVolta() {
        val data = BackupData(listOf(song), listOf("Noite" to listOf(song)))
        assertEquals(data, Backup.read(Backup.write(data)))
    }

    @Test(expected = Exception::class)
    fun recusaArquivoDeOutroApp() {
        Backup.read("""{"favorites":[]}""")
    }
}
