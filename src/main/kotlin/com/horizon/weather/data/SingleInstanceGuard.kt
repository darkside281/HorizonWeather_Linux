package com.horizon.weather.data

import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

/**
 * Prevents duplicate Horizon Weather processes and duplicate D-Bus tray icons.
 * Uses a loopback-only ServerSocket so the OS kernel automatically releases the lock
 * if the process terminates unexpectedly (no stale lockfile issues).
 */
object SingleInstanceGuard {
    private const val LOCK_PORT = 47392

    @Volatile
    private var lockSocket: ServerSocket? = null

    @Volatile
    private var onActivateCallback: (() -> Unit)? = null

    /**
     * Attempts to claim the primary instance lock.
     * Returns true if this process is the primary instance, or false if another instance
     * is already running (after signaling the existing instance to show its window if !startHidden).
     */
    fun tryAcquireOrNotifyExisting(startHidden: Boolean): Boolean {
        val bound = runCatching {
            ServerSocket(LOCK_PORT, 4, InetAddress.getByName("127.0.0.1"))
        }.getOrNull()

        if (bound != null) {
            lockSocket = bound
            thread(isDaemon = true, name = "HorizonSingleInstanceListener") {
                while (!bound.isClosed) {
                    val client = runCatching { bound.accept() }.getOrNull() ?: break
                    runCatching {
                        client.soTimeout = 1000
                        client.use { sock ->
                            val cmd = sock.getInputStream().bufferedReader().readLine()?.trim().orEmpty()
                            if (cmd == "SHOW") {
                                onActivateCallback?.invoke()
                            }
                        }
                    }
                }
            }
            return true
        }

        // Another instance is already running — tell it to focus its window (unless --hidden)
        if (!startHidden) {
            runCatching {
                Socket(InetAddress.getByName("127.0.0.1"), LOCK_PORT).use { sock ->
                    sock.soTimeout = 1000
                    sock.getOutputStream().write("SHOW\n".toByteArray(Charsets.UTF_8))
                    sock.getOutputStream().flush()
                }
            }
        }
        return false
    }

    fun setOnActivate(callback: () -> Unit) {
        onActivateCallback = callback
    }

    fun release() {
        runCatching { lockSocket?.close() }
        lockSocket = null
        onActivateCallback = null
    }
}
