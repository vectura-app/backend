package com.github.vectura.backend.core.config

import com.github.vectura.backend.parser.Configurator

data class Config (
    val sources: List<Source>
) {
    data class Source (
        val sourceId: String,
        val parserUrl: String,
        val parserClass: String,
        val configurator: Configurator, // TODO: Change for Map<String, Any?>
        val syncType: SyncType,
        val syncConfig: Map<String, Any?>
    )

    enum class SyncType {
        NONE,
        PERIODICAL
    }
}