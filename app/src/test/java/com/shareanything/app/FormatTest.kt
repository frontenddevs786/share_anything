package com.shareanything.app

import com.shareanything.app.data.parseFilesPayload
import com.shareanything.app.util.Format
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatTest {

    @Test fun fileSizeConverter_matchesWebsite() {
        assertEquals("0.00KB", Format.fileSizeConverter(0))
        assertEquals("1.00KB", Format.fileSizeConverter(1024))
        assertEquals("500.00KB", Format.fileSizeConverter(512_000))
        assertEquals("12.50MB", Format.fileSizeConverter((12.5 * 1024 * 1024).toLong()))
        assertEquals("1.20GB", Format.fileSizeConverter((1.2 * 1024 * 1024 * 1024).toLong()))
    }

    @Test fun parseSizeToBytes_roundTrips() {
        assertEquals(1024.0, Format.parseSizeToBytes("1.00KB"), 0.001)
        assertEquals(12.5 * 1024 * 1024, Format.parseSizeToBytes("12.50MB"), 1.0)
        assertEquals(0.0, Format.parseSizeToBytes("garbage"), 0.0)
        assertEquals(0.0, Format.parseSizeToBytes(null), 0.0)
    }

    @Test fun storageLimit() {
        assertFalse(Format.isStorageFull(listOf("1.00GB", "2.00GB")))
        assertTrue(Format.isStorageFull(listOf("9.00GB", "0.50GB")))
        assertTrue(Format.isStorageFull(listOf("9.60GB")))
    }

    @Test fun passwordStrength() {
        assertEquals(0, Format.passwordStrengthId("abc"))
        assertEquals(1, Format.passwordStrengthId("abcdef1"))
        assertEquals(2, Format.passwordStrengthId("Abcdef1!"))
        assertEquals(3, Format.passwordStrengthId("Abcdef1!xy"))
        assertEquals(0, Format.passwordBarPercent(""))
        assertEquals(100, Format.passwordBarPercent("Abcdef1!xy"))
    }

    @Test fun generatedPassword_hasRequestedLength() {
        assertEquals(20, Format.randomPassword(20).length)
        assertEquals(5, Format.nanoId(5).length)
    }

    @Test fun names() {
        assertEquals("photo" to ".jpg", Format.splitName("photo.jpg"))
        assertEquals("archive.tar" to ".gz", Format.splitName("archive.tar.gz"))
        assertEquals("README" to "", Format.splitName("README"))
        assertEquals("photo-abcde.jpg", Format.uniqueUploadName("photo.jpg", "abcde"))
        assertEquals("a-abcde.zip", Format.zipUploadName("a.txt", "abcde"))
    }

    @Test fun objectKeys() {
        assertEquals("files/a.txt", Format.objectKey("a.txt"))
        assertEquals("files/a.txt", Format.objectKey("files/a.txt"))
        assertEquals("files/a.txt", Format.objectKey("../../a.txt"))
        assertEquals(
            "files/my file.pdf",
            Format.keyFromDownloadUrl("https://x.app/api/storage/download?key=files%2Fmy%20file.pdf&name=my%20file.pdf", "zzz"),
        )
        assertEquals("files/fallback.txt", Format.keyFromDownloadUrl(null, "fallback.txt"))
    }

    @Test fun shareLink() {
        assertEquals(
            "https://share-anything.netlify.app/file?name=my%20file.pdf&id=abc123",
            Format.shareLink("my file.pdf", "abc123"),
        )
    }

    @Test fun expiry() {
        val created = "2026-01-01T00:00:00.000Z"
        val createdMs = Format.parseDateMillis(created)!!
        val day = 24L * 60 * 60 * 1000
        assertEquals("7 days", Format.expiresIn(created, createdMs))
        assertEquals("3 days", Format.expiresIn(created, createdMs + 4 * day))
        assertEquals("5 hours", Format.expiresIn(created, createdMs + 7 * day - 5 * 60 * 60 * 1000))
        assertEquals("Expired", Format.expiresIn(created, createdMs + 8 * day))
        assertFalse(Format.isExpired(created, createdMs + 6 * day))
        assertTrue(Format.isExpired(created, createdMs + 8 * day))
        assertNull(Format.expiresIn("not a date"))
    }

    @Test fun parsesFilesPayload_inAllShapes() {
        val item = """{"_id":"1","name":"a.txt","type":"text/plain","size":"1.00KB","createdAt":"2026-01-01T00:00:00.000Z","downloadUrl":"https://x/d?key=files%2Fa.txt","password":""}"""
        assertEquals(1, parseFilesPayload("""{"success":true,"files":[$item]}""").size)
        assertEquals(1, parseFilesPayload("""{"data":[$item]}""").size)
        assertEquals(1, parseFilesPayload("[$item]").size)
        val f = parseFilesPayload("[$item]").first()
        assertFalse(f.isProtected)
        assertEquals("a.txt", f.name)
        assertTrue(parseFilesPayload("""{"success":true,"files":[]}""").isEmpty())
    }
}
