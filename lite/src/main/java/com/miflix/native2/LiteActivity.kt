package com.miflix.native2

import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import com.miflix.native2.data.BrunioImageCacheRP204
import com.miflix.native2.data.CrashReportRP135
import com.miflix.native2.ui.LiteApp

/** Independent launcher; no full-app shell, account setup, cast host or usage tracker. */
class LiteActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        BrunioImageCacheRP204.install(applicationContext)
        CrashReportRP135.install(applicationContext) // local diagnostic only; never show previous-crash dialog
        WindowCompat.setDecorFitsSystemWindows(window,false)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility=View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        setContent { LiteApp() }
    }
    override fun onTrimMemory(level:Int) {
        super.onTrimMemory(level)
        BrunioImageCacheRP204.trimMobile(applicationContext,level)
    }
}
