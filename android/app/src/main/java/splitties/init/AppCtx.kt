package splitties.init

import android.content.Context
import com.dafeiyu.toolsapp.DaFeiYuApplication

/** legado 引擎使用的全局 Context 兼容实现。 */
val appCtx: Context
    get() = DaFeiYuApplication.appContext
