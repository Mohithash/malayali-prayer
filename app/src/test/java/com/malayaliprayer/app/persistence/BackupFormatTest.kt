package com.malayaliprayer.app.persistence

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupFormatTest {
    @Test
    fun validatesVersionedBackupEnvelope() {
        val envelope = BackupFormat.envelope(JSONObject().put("language", "EN"))

        val state = BackupFormat.stateFromEnvelope(envelope.toString())

        assertEquals("EN", state.getString("language"))
    }

    @Test
    fun rejectsUnknownBackupSchema() {
        val error = runCatching {
            BackupFormat.stateFromEnvelope("""{"schema":"other","version":1,"state":{}}""")
        }.exceptionOrNull()

        assertTrue(error?.message?.contains("Unsupported backup schema") == true)
    }
}
