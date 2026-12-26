package app.copymanga.core.network.core

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Executes an OkHttp [Call] asynchronously and cancels the underlying network call
 * immediately when the parent coroutine is cancelled.
 */
suspend fun Call.awaitResponse(): Response = suspendCancellableCoroutine { cont ->
    cont.invokeOnCancellation { cancel() }
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) {
            if (cont.isActive) {
                cont.resumeWithException(e)
            }
        }

        override fun onResponse(call: Call, response: Response) {
            if (cont.isActive) {
                cont.resume(response)
            } else {
                response.close()
            }
        }
    })
}

/**
 * Like [runCatching], but always rethrows [CancellationException] so structured concurrency is preserved.
 */
inline fun <T> suspendRunCatching(block: () -> T): Result<T> {
    return try {
        Result.success(block())
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(t)
    }
}

/**
 * Returns true if [e] indicates the request failed before reaching the server,
 * making it safe to retry even for non-idempotent POST requests.
 */
fun isPreSendConnectionFailure(e: IOException): Boolean =
    e is ConnectException ||
        e is UnknownHostException ||
        e is NoRouteToHostException ||
        e is SSLHandshakeException
