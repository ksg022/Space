package space.replicant.holodeck.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.min

class ApiException(
    override val message: String,
    val status: Int? = null,
    val data: JsonElement? = null
) : Exception(message)

class ReplicantApi(
    private val onUnreadCount: (Int) -> Unit
) {
    companion object {
        const val BASE_URL = "https://api.replicant.space/v1"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val sseClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS) // infinite read timeout for SSE
        .build()

    suspend fun request(
        path: String,
        apiKey: String,
        method: String = "GET",
        body: JsonElement? = null,
        retry: Boolean = true
    ): JsonElement = withContext(Dispatchers.IO) {
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        val reqBuilder = Request.Builder()
            .url(BASE_URL + normalizedPath)
            .header("Authorization", "Bearer $apiKey")

        val upper = method.uppercase()
        val reqBody = when {
            upper == "GET" || upper == "HEAD" -> null
            body != null -> body.toString().toRequestBody(JSON_MEDIA)
            upper == "POST" || upper == "PATCH" || upper == "PUT" -> "".toRequestBody(null)
            else -> null
        }

        if (body != null && upper != "GET") {
            reqBuilder.header("Content-Type", "application/json")
        }
        reqBuilder.method(upper, reqBody)

        val response: Response = try {
            client.newCall(reqBuilder.build()).execute()
        } catch (e: IOException) {
            throw ApiException("Can't reach the game server. Check your connection.", null, null)
        }

        response.use { res ->
            res.header("X-Replicant-Space-Unread-Count")?.toIntOrNull()?.let(onUnreadCount)

            if (res.code == 429 && retry && upper == "GET") {
                val waitSec = min(30L, res.header("Retry-After")?.toLongOrNull() ?: 5L)
                delay(waitSec * 1000L)
                return@withContext request(path, apiKey, method, body, retry = false)
            }

            val text = res.body?.string().orEmpty()
            val parsed: JsonElement = if (text.isBlank()) {
                JsonObject(emptyMap())
            } else {
                runCatching { holoJson.parseToJsonElement(text) }
                    .getOrElse { buildJsonObject { put("raw", JsonPrimitive(text)) } }
            }

            if (!res.isSuccessful) {
                val obj = parsed as? JsonObject
                val msg = obj?.str("error")
                    ?: obj?.str("status")
                    ?: obj?.str("raw")
                    ?: "HTTP ${res.code}"
                throw ApiException(msg, res.code, parsed)
            }
            parsed
        }
    }

    suspend fun requestObject(
        path: String,
        apiKey: String,
        method: String = "GET",
        body: JsonElement? = null
    ): JsonObject {
        val el = request(path, apiKey, method, body)
        return (el as? JsonObject) ?: buildJsonObject { put("data", el) }
    }

    suspend fun apiAll(
        path: String,
        arrayKey: String,
        apiKey: String,
        maxPages: Int = 10
    ): List<JsonObject> {
        val out = mutableListOf<JsonObject>()
        var cursor: String? = null
        for (i in 0 until maxPages) {
            val sep = if (path.contains("?")) "&" else "?"
            val fullPath = if (cursor != null) {
                "$path${sep}cursor=${URLEncoder.encode(cursor, "UTF-8")}"
            } else path
            val data = requestObject(fullPath, apiKey)
            out.addAll(data.objList(arrayKey))
            val next = data.str("next_cursor")
            if (next.isNullOrBlank()) break
            cursor = next
        }
        return out
    }

    fun openEventStream(
        apiKey: String,
        lastEventId: String?,
        onOpen: () -> Unit,
        onEvent: (id: String?, event: JsonObject) -> Unit,
        onClosedOrError: () -> Unit
    ): EventSource {
        val q = if (!lastEventId.isNullOrBlank()) {
            "?cursor=${URLEncoder.encode(lastEventId, "UTF-8")}"
        } else ""
        val request = Request.Builder()
            .url("$BASE_URL/events/stream$q")
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", "text/event-stream")
            .build()

        val factory = EventSources.createFactory(sseClient)
        return factory.newEventSource(request, object : EventSourceListener() {
            override fun onOpen(eventSource: EventSource, response: Response) {
                onOpen()
            }

            override fun onEvent(
                eventSource: EventSource,
                id: String?,
                type: String?,
                data: String
            ) {
                if (data.isBlank()) return
                val obj = runCatching { holoJson.parseToJsonElement(data) as? JsonObject }.getOrNull()
                    ?: return
                onEvent(id, obj)
            }

            override fun onClosed(eventSource: EventSource) {
                onClosedOrError()
            }

            override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
                onClosedOrError()
            }
        })
    }
}
