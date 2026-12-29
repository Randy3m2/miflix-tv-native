package com.miflix.native2.data

import com.miflix.native2.BuildConfig

internal object LiteEdition {
    const val enabled:Boolean = BuildConfig.BRUNIO_LITE
    fun sources()=listOf(BundledAddonsRP12.mandanguita)
}
