package com.nijobenny.carenest

import android.content.Context
import com.nijobenny.carenest.di.initKoin
import com.nijobenny.carenest.platform.AndroidContextHolder

/** Call once from MainActivity before showing [App]. */
fun initCareNest(context: Context) {
    AndroidContextHolder.init(context)
    initKoin()
}
