package com.example

import android.app.Application
import android.content.Context
import com.example.ai.GeminiAiService
import com.example.ai.LocalModelRegistry
import com.example.data.database.AlexPlusDatabase
import com.example.data.repository.AlexPlusRepository
import com.example.data.repository.PreferencesManager
import com.example.utils.FeedbackManager
import com.example.voice.TurkishVoiceAssistant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

class AppContainer(context: Context) {
    val applicationContext: Context = context.applicationContext
    val database: AlexPlusDatabase = AlexPlusDatabase.getInstance(applicationContext)
    val preferencesManager: PreferencesManager = PreferencesManager(applicationContext)
    val repository: AlexPlusRepository = AlexPlusRepository(applicationContext, database, preferencesManager)
    val modelRegistry: LocalModelRegistry = LocalModelRegistry(applicationContext)
    val geminiAiService: GeminiAiService = GeminiAiService()
    val voiceAssistant: TurkishVoiceAssistant = TurkishVoiceAssistant(applicationContext)
    val feedbackManager: FeedbackManager = FeedbackManager(applicationContext)
}

class AlexPlusApplication : Application() {
    lateinit var container: AppContainer
        private set

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        installCrashSafeLogger()
    }

    private fun installCrashSafeLogger() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val logFile = File(filesDir, "last_crash_log.txt")
                logFile.writeText(
                    "ALEX PLUS LASER Crash Report\nTime: ${System.currentTimeMillis()}\nThread: ${thread.name}\n${throwable.stackTraceToString().take(4000)}"
                )
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }
}
