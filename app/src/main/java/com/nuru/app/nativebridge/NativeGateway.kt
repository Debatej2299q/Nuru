package com.nuru.app.nativebridge

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Result of asking the Rust core whether it is available. */
sealed interface NativeHealth {
    data object Checking : NativeHealth

    data class Available(
        val version: String,
        val modules: List<String>,
    ) : NativeHealth

    data class Unavailable(
        val reason: String,
    ) : NativeHealth
}

/**
 * Stable Kotlin-facing boundary for the native core.
 *
 * Milestone 1 only exposes a health check. Later milestones add image, archive,
 * cache, download, processing, search and file operations here while keeping
 * Compose and data code insulated from the binding implementation.
 */
interface NativeGateway {
    val isAvailable: Boolean

    suspend fun healthCheck(): NativeHealth
}

internal object NativeLibraryLoader {
    private val loadResult: Result<Unit> by lazy {
        runCatching { System.loadLibrary("nuru_core") }
    }

    fun isLoaded(): Boolean = loadResult.isSuccess

    fun errorMessage(): String? =
        loadResult.exceptionOrNull()?.let { "${it::class.simpleName}: ${it.message ?: "load failed"}" }
}

internal fun parseHealthReport(report: String): NativeHealth {
    val parts = report.split('|')
    if (parts.size != 3 || parts[0] != "ok") {
        return NativeHealth.Unavailable("Unexpected native response: $report")
    }
    val version = parts[1].trim().takeIf { it.isNotEmpty() }
        ?: return NativeHealth.Unavailable("Native response was missing a version")
    val modules = parts[2].split(',').map { it.trim() }.filter { it.isNotEmpty() }
    return NativeHealth.Available(version = version, modules = modules)
}

private class JniNativeGateway : NativeGateway {
    override val isAvailable: Boolean
        get() = NativeLibraryLoader.isLoaded()

    override suspend fun healthCheck(): NativeHealth = withContext(Dispatchers.IO) {
        if (!isAvailable) {
            return@withContext NativeHealth.Unavailable(
                NativeLibraryLoader.errorMessage() ?: "Native library is unavailable",
            )
        }
        try {
            parseHealthReport(NativeBridge.healthCheck())
        } catch (t: Throwable) {
            NativeHealth.Unavailable("Native health check failed: ${t.message ?: t::class.simpleName}")
        }
    }
}

object NativeGatewayFactory {
    fun create(): NativeGateway = JniNativeGateway()
}
