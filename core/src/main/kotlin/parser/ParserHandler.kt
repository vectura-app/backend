package com.github.vectura.backend.core.parser

import com.github.vectura.backend.core.config.Config
import com.github.vectura.backend.core.log
import com.github.vectura.backend.database.Importer
import com.github.vectura.backend.database.config.DatabaseConfig
import com.github.vectura.backend.parser.ParserInterface
import java.net.URLClassLoader
import kotlin.system.exitProcess
import java.net.URI
import kotlin.collections.forEach
import kotlin.time.Clock

private fun connectToDatabase(): Importer {
    if (System.getProperty("DB_URL").isNullOrBlank()) {
        log.error("Cannot find DB_URL")
        exitProcess(1)
    }
    if (System.getProperty("DB_USER").isNullOrBlank()) {
        log.error("Cannot find DB_USER")
        exitProcess(1)
    }
    if (System.getProperty("DB_PASS").isNullOrBlank()) {
        log.error("Cannot find DB_PASS")
        exitProcess(1)
    }

    val db = runCatching { DatabaseConfig.connect() }.getOrElse { it ->
        log.error("Cannot connect to the db: $it")
        exitProcess(1)
    }

    return Importer(db)
}

fun loadAllFromConfig(config: List<Config.Source>) {
    val importer = connectToDatabase()

    config.forEach { source ->
        loadSingleFromConfigEntry(source, importer)
    }
    log.info("Sources ready")
}

fun loadSingleFromConfigEntry(source: Config.Source, imp: Importer? = null) {
    val importer = imp?: connectToDatabase()
    importer.ensureSchema()
    importer.prepareCity(source.sourceId)

    try {
        log.info("Loading ${source.sourceId}...")
        val startedAt = Clock.System.now()
        val classLoader = URLClassLoader(arrayOf(URI(source.parserUrl).toURL()))
        classLoader.use { classLoader ->
            val module = classLoader
                .loadClass(source.parserClass)
                .getDeclaredConstructor()
                .newInstance() as ParserInterface

            module.configureModule(source.configurator)
            var count = 1
            try {
                importer.import(module, source.sourceId, onStep = {
                    log.info("Completed step $count/8"); count++
                }
                )
            } finally {
                module.cleanUp()
            }
        }
        log.info("Loaded ${source.sourceId} in ${Clock.System.now()-startedAt}")
    } catch (e: Exception) {
        throw e
    }
}