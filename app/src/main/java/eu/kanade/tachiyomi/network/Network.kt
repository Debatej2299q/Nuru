package eu.kanade.tachiyomi.network

import okhttp3.CacheControl
import okhttp3.FormBody
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import java.util.concurrent.TimeUnit

class NetworkHelper {
    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
    val cloudflareClient: OkHttpClient get() = client
}

fun GET(url: String, headers: Headers = Headers.headersOf(), cache: CacheControl? = null): Request {
    val builder = Request.Builder().url(url).headers(headers)
    if (cache != null) builder.cacheControl(cache)
    return builder.build()
}

fun POST(url: String, headers: Headers = Headers.headersOf(), body: RequestBody = FormBody.Builder().build(), cache: CacheControl? = null): Request {
    val builder = Request.Builder().url(url).headers(headers).post(body)
    if (cache != null) builder.cacheControl(cache)
    return builder.build()
}
