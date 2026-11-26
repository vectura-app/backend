package com.github.vectura.backend.core.sync

import com.cronutils.model.CronType
import com.cronutils.model.definition.CronDefinitionBuilder
import com.cronutils.model.time.ExecutionTime
import com.cronutils.parser.CronParser
import com.github.vectura.backend.core.config.Config
import com.github.vectura.backend.core.log
import com.github.vectura.backend.core.parser.loadSingleFromConfigEntry
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.time.ZonedDateTime
import java.util.concurrent.Executors
import kotlin.system.exitProcess
import kotlin.time.Duration.Companion.milliseconds

fun launchSyncHandler(config: Config) {
    val handler = SyncHandler()

    handler.launch(config)
}

class SyncHandler {
    private val syncDispatcher = Executors.newCachedThreadPool { r ->
        Thread(r, "SyncHandlerCoroutine").apply { isDaemon = true }
    }.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + syncDispatcher + CoroutineName("SyncHandlerCoroutine"))

    val jobs = mutableListOf<Job>()

    fun launch(config: Config) {
        init(config)
        startAll()
    }

    fun init(config: Config) {
        config.sources.forEach { source ->
            when (source.syncType) {
                Config.SyncType.NONE -> return@forEach
                Config.SyncType.PERIODICAL -> {
                    jobs.add(scope.launch(start = CoroutineStart.LAZY) {
                        val parser = CronParser(CronDefinitionBuilder.instanceDefinitionFor(CronType.UNIX))
                        val executionTime = run{
                            try {
                                ExecutionTime.forCron(
                                    parser.parse(
                                        source.syncConfig["cron"]?.toString() ?: "0 */3 * * *"
                                    )
                                )
                            } catch (e: IllegalArgumentException) {
                                log.error("Error has occurred when parsing cron in ${source.sourceId}: $e")
                                exitProcess(1)
                            }
                        }

                        while (isActive) {
                            val now = ZonedDateTime.now()
                            val nextDelay = executionTime.timeToNextExecution(now).get().toMillis().milliseconds

                            delay(nextDelay)

                            log.info("Sync triggered for ${source.sourceId}")
                            loadSingleFromConfigEntry(source)
                        }
                    })
                }
            }
        }
    }

    fun startAll() = jobs.forEach { it.start() }

    fun stopAll() = scope.cancel()
}