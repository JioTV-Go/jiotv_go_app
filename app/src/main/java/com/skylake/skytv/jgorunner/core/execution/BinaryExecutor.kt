package com.skylake.skytv.jgorunner.core.execution

import android.content.Context
import android.os.Build
import android.util.Log
import com.skylake.skytv.jgorunner.data.SkySharedPref
import java.io.File
import java.io.InputStream

object BinaryExecutor {

    private var binaryProcess: Process? = null
    private val outputBuilder = StringBuilder()
    private const val TAG = "BinaryExecutor"

    fun executeBinary(
        context: Context,
        binaryFile: File,
        arguments: Array<String>?,
        onOutput: (String) -> Unit,
        onError: (ExecutionError) -> Unit
    ) {
        Thread {
            try {
                if (!binaryFile.exists()) {
                    onError(
                        ExecutionError(
                            ExecutionError.ExecutionErrorType.BINARY_NOT_FOUND,
                            "Binary file not found"
                        )
                    )
                    return@Thread
                }

                setBinaryExecutable(binaryFile)

                val prefs = SkySharedPref.getInstance(context).myPrefs

                /*
                 * Generate/reuse the TLS certificate before
                 * starting the JioTV-Go binary, only if isHTTPS is true.
                 */
                if (arguments.isNullOrEmpty() && prefs.isHTTPS) {
                    val tlsFiles = TlsCertificateManager.getOrCreateCertificate(context)

                    if (tlsFiles != null) {
                        Log.i(TAG, "TLS enabled for ${tlsFiles.ipAddress}")
                    } else {
                        Log.w(TAG, "TLS certificate generation failed")
                    }
                }

                val args = buildArgsList(context, arguments)

                Log.d(TAG, "Executing binary: $args")

                binaryProcess = Runtime.getRuntime().exec(
                    arrayOf(
                        "sh",
                        "-c",
                        arrayOf(
                            binaryFile.absolutePath,
                            *args.toTypedArray()
                        ).joinToString(" ")
                    ),
                    null,
                    binaryFile.parentFile
                )

                Thread(StreamGobbler(binaryProcess!!.inputStream, onOutput)).start()
                Thread(ErrorStreamGobbler(binaryProcess!!.errorStream, onOutput)).start()

                Log.d(
                    TAG,
                    "Binary started successfully with PID: " + getProcessId(binaryProcess!!)
                )

                binaryProcess!!.waitFor()

            } catch (e: Exception) {
                Log.e(TAG, "Error executing binary", e)
                onError(
                    ExecutionError(
                        ExecutionError.ExecutionErrorType.BINARY_UNKNOWN_ERROR,
                        e.message ?: "Unknown error",
                        e
                    )
                )
            }
        }.start()
    }

    private fun buildArgsList(
        context: Context,
        arguments: Array<String>?
    ): List<String> {

        /*
         * If the caller explicitly supplied arguments,
         * don't modify them.
         */
        if (!arguments.isNullOrEmpty()) {
            return arguments.toList()
        }

        val prefs = SkySharedPref.getInstance(context).myPrefs
        val port = prefs.jtvGoServerPort
        val jtvConfigLocation = prefs.jtvConfigLocation

        val command = mutableListOf<String>()

        /*
         * JioTV-Go config
         */
        command.add("--config")
        command.add("\"$jtvConfigLocation\"")

        /*
         * Start server
         */
        command.add("run")

        /*
         * Port
         */
        if (port in 1..65535) {
            command.add("--port")
            command.add(port.toString())
        }

        /*
         * Existing behavior:
         * serveLocal == false -> expose server on LAN
         */
        if (!prefs.serveLocal) {
            command.add("--public")
        }

        /*
         * TLS
         * Apply only if isHTTPS preference is true
         */
        if (prefs.isHTTPS) {
            val certFile = File(context.filesDir, "cert.pem")
            val keyFile = File(context.filesDir, "key.pem")

            if (certFile.exists() && keyFile.exists()) {
                command.add("--tls")
                command.add("--tls-cert")
                command.add("\"${certFile.absolutePath}\"")
                command.add("--tls-key")
                command.add("\"${keyFile.absolutePath}\"")
                Log.i(TAG, "TLS arguments added")
            } else {
                Log.w(TAG, "TLS certificate files not found")
            }
        }

        return command
    }

    private fun setBinaryExecutable(binaryFile: File) {
        if (binaryFile.exists()) {
            val success = binaryFile.setExecutable(true, false)
            Log.d(TAG, "binaryPermissions: $success")
        }
    }

    fun stopBinary() {
        if (binaryProcess != null) {
            try {
                /*
                 * Close streams before killing the process.
                 */
                closeProcessStreams(binaryProcess!!)

                val pid = getProcessId(binaryProcess!!)

                if (pid != null) {
                    Log.i(TAG, "Killing process tree for PID: $pid")
                    killProcessTree(pid)
                }

                /*
                 * Graceful destroy
                 */
                binaryProcess!!.destroy()
                Log.i(TAG, "Process destroyed.")

                /*
                 * Force destroy if supported.
                 */
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    binaryProcess!!.destroyForcibly()
                    Log.i(TAG, "Process forcibly destroyed.")
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error while stopping binary process", e)
            } finally {
                binaryProcess = null
            }
        }
    }

    private fun getProcessId(process: Process): String? {
        return try {
            val pidField = process.javaClass.getDeclaredField("pid")
            pidField.isAccessible = true
            pidField.getInt(process).toString()
        } catch (e: Exception) {
            Log.e(TAG, "Error getting process ID", e)
            null
        }
    }

    private fun killProcessTree(pid: String) {
        try {
            val cmd = arrayOf("sh", "-c", "pkill -P $pid")
            val killProcess = Runtime.getRuntime().exec(cmd)
            killProcess.waitFor()
            Log.i(TAG, "Successfully killed process tree for PID: $pid")
        } catch (e: Exception) {
            Log.e(TAG, "Error killing process tree", e)
        }
    }

    private fun closeProcessStreams(process: Process) {
        try {
            process.inputStream.close()
            process.outputStream.close()
            process.errorStream.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing process streams", e)
        }
    }

    private class StreamGobbler(
        private val inputStream: InputStream,
        private val onOutput: (String) -> Unit
    ) : Runnable {
        override fun run() {
            try {
                val buffer = ByteArray(1024)
                var bytesRead: Int
                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    val output = String(buffer, 0, bytesRead)
                    outputBuilder.append(output).append("\n")
                    Log.d(TAG, "Process output: $output")
                    onOutput(output)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error reading binary output", e)
            }
        }
    }

    private class ErrorStreamGobbler(
        private val errorStream: InputStream,
        private val onError: (String) -> Unit
    ) : Runnable {
        override fun run() {
            try {
                val buffer = ByteArray(1024)
                var bytesRead: Int
                while (errorStream.read(buffer).also { bytesRead = it } != -1) {
                    val output = String(buffer, 0, bytesRead)
                    Log.e(TAG, "Process error: $output")
                    onError(output)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error reading binary error output", e)
            }
        }
    }
}