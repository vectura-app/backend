package com.github.vectura.backend.database.config

import org.jetbrains.exposed.v1.jdbc.Database

object DatabaseConfig {
    fun connect(): Database {
        val rawUrl = System.getProperty("DB_URL") ?: ""
        val url = when {
            rawUrl.contains("reWriteBatchedInserts") -> rawUrl
            rawUrl.contains("?") -> "$rawUrl&reWriteBatchedInserts=true"
            else -> "$rawUrl?reWriteBatchedInserts=true"
        }
        val user = System.getProperty("DB_USER")
        val password = System.getProperty("DB_PASS")
        val driver = "org.postgresql.Driver"
        return Database.connect(url, driver, user, password)
    }
}
