package com.miflix.native2.data

import com.miflix.native2.BuildConfig

internal object LiteEdition {
    val enabled:Boolean get()=BuildConfig.APPLICATION_ID.startsWith("com.brunio.lite")
    fun sources()=listOf(BundledAddonsRP12.mandanguita)
}
