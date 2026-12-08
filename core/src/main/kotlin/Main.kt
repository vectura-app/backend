package com.github.vectura.backend.core

import io.github.cdimascio.dotenv.Dotenv
import com.github.vectura.backend.api.launchApi
import com.github.vectura.backend.core.config.ConfigParser
import java.io.File
import com.github.vectura.backend.core.parser.loadAllFromConfig
import com.github.vectura.backend.core.sync.launchSyncHandler
import com.github.vectura.backend.database.di.databaseModule
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import org.koin.core.context.startKoin
import kotlin.system.exitProcess

suspend fun main() {
    val cfg = runCatching {
        File("config.yaml").readText()
    }.getOrElse {
        exitProcess(78)
    }

    val config = ConfigParser().parse(cfg)

    val dotenv = Dotenv.configure()
        .ignoreIfMissing()
        .filename(".env")
        .load()

    dotenv.entries().forEach { System.setProperty(it!!.key, it.value) }

    startKoin {
        modules(databaseModule)
    }

    coroutineScope {
        log.info("Preloading sources")
        loadAllFromConfig(config.sources)

        log.info("Launching sync dispatcher")
        launchSyncHandler(config)

        log.info("Launching api")
        launchApi()

        awaitCancellation()
    }
}
