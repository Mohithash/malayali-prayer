package com.malayaliprayer.app.persistence

import org.json.JSONObject

object BackupFormat {
    const val SCHEMA = "malayali-prayer-backup"
    const val VERSION = 1

    fun envelope(stateJson: JSONObject): JSONObject {
        return JSONObject()
            .put("schema", SCHEMA)
            .put("version", VERSION)
            .put("state", stateJson)
    }

    fun stateFromEnvelope(raw: String): JSONObject {
        val root = JSONObject(raw)
        require(root.optString("schema") == SCHEMA) { "Unsupported backup schema." }
        require(root.optInt("version", 0) == VERSION) { "Unsupported backup version." }
        return root.getJSONObject("state")
    }
}
