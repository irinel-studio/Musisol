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

    @Test
    fun guardaAsListasInteligentes() {
        val rule = SmartList(name = "Antigas", idleDays = 90, genre = "Folk", maxSize = 25)
        val data = BackupData(emptyList(), emptyList(), listOf(rule, SmartList(name = "Tudo")))
        assertEquals(data, Backup.read(Backup.write(data)))
    }

    @Test
    fun leCopiaAntigaSemListasInteligentes() {
        assertEquals(emptyList<SmartList>(), Backup.read("""{"musisol":1,"favorites":[],"playlists":[]}""").smartLists)
    }

    @Test(expected = Exception::class)
    fun recusaArquivoDeOutroApp() {
        Backup.read("""{"favorites":[]}""")
    }
}
