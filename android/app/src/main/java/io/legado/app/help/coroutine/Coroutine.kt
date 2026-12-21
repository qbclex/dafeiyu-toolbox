package io.legado.app.help.coroutine

import android.util.Log
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.coroutines.CoroutineContext

/** legado Coroutine 精简兼容层：包装 launch + 链式回调。 */
class Coroutine<T>(private val scope: CoroutineScope) {
    private var job: Job? = null
    private var errorHandler: ((Throwable) -> Unit)? = null
    private var cancelHandler: (() -> Unit)? = null
    private var finallyHandler: (() -> Unit)? = null

    fun cancel() { job?.cancel() }
    val isActive: Boolean get() = job?.isActive == true

    fun onError(action: (Throwable) -> Unit): Coroutine<T> { errorHandler = action; return this }
    fun onCancel(action: () -> Unit): Coroutine<T> { cancelHandler = action; return this }
    fun onFinally(action: () -> Unit): Coroutine<T> { finallyHandler = action; return this }

    fun start(block: suspend CoroutineScope.() -> T): Coroutine<T> {
        val handler = CoroutineExceptionHandler { _, e -> errorHandler?.invoke(e) }
        job = scope.launch(SupervisorJob() + Dispatchers.IO + handler, CoroutineStart.LAZY) {
            try { block() }
            catch (e: kotlinx.coroutines.CancellationException) { cancelHandler?.invoke() }
            finally { finallyHandler?.invoke() }
        }
        job?.start()
        return this
    }

    /** 启动由 async(LAZY) 创建的任务。 */
    fun start(): Coroutine<T> {
        job?.start()
        return this
    }

    companion object {
        fun <T> async(
            scope: CoroutineScope,
            context: CoroutineContext = Dispatchers.IO,
            start: CoroutineStart = CoroutineStart.DEFAULT,
            executeContext: CoroutineContext = Dispatchers.IO,
            block: suspend CoroutineScope.() -> T
        ): Coroutine<T> {
            val c = Coroutine<T>(scope)
            c.errorHandler = null
            val handler = CoroutineExceptionHandler { _, e ->
                Log.e("LegadoEngine", "Coroutine error", e)
                c.errorHandler?.invoke(e)
            }
            c.job = scope.launch(SupervisorJob() + executeContext + handler, start) {
                try { block() }
                catch (e: kotlinx.coroutines.CancellationException) { c.cancelHandler?.invoke() }
                finally { c.finallyHandler?.invoke() }
            }
            return c
        }
    }
}
