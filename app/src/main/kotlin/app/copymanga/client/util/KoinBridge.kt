package app.copymanga.client.util

import org.koin.core.context.GlobalContext

inline fun <reified T : Any> koinGet(): T = GlobalContext.get().get()
