package com.example.pw12.network

import com.example.pw12.utils.FileErrorLogger
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.io.IOException

data class SubstationTelemetry(
    val station: String,
    val powerMw: Double,
    val frequencyHz: Double
)

interface SubstationErrorApi {
    @GET("api/substation/telemetry")
    suspend fun fetchTelemetry(@Query("mode") mode: String): SubstationTelemetry
}

/**
 * Імітатор відповідей сервера (200, 400, 401, 404, 500, 503-retry, IOException).
 */
class ErrorSimulationInterceptor : Interceptor {
    private var transientAttempts = 0

    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request()
        val mode = req.url.queryParameter("mode") ?: "ok"

        if (mode == "io_error") {
            throw IOException("Обрив TCP-з'єднання з сервером підстанції")
        }

        if (mode == "retry_503") {
            transientAttempts++
            if (transientAttempts < 3) {
                return jsonResponse(req, 503, """{"error":"Service Unavailable"}""")
            }
            transientAttempts = 0
            return jsonResponse(req, 200, """{"station":"Підстанція-17","powerMw":31.4,"frequencyHz":50.01}""")
        }

        return when (mode) {
            "400" -> jsonResponse(req, 400, """{"error":"Bad Request"}""")
            "401" -> jsonResponse(req, 401, """{"error":"Unauthorized"}""")
            "404" -> jsonResponse(req, 404, """{"error":"Not Found"}""")
            "500" -> jsonResponse(req, 500, """{"error":"Internal Server Error"}""")
            else -> jsonResponse(req, 200, """{"station":"Підстанція-17","powerMw":29.8,"frequencyHz":50.00}""")
        }
    }

    private fun jsonResponse(req: okhttp3.Request, code: Int, body: String): Response {
        return Response.Builder()
            .code(code)
            .message(if (code == 200) "OK" else "HTTP $code")
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()
    }
}

/**
 * Централізований обробник мережевих помилок із перетворенням HTTP-кодів у зрозумілі повідомлення.
 */
class CentralizedErrorHandler(private val logger: FileErrorLogger) {
    fun handle(throwable: Throwable, contextTag: String): String {
        val userMessage = when (throwable) {
            is IOException -> "Помилка мережі: перевірте з'єднання (${throwable.message})"
            is HttpException -> when (throwable.code()) {
                400 -> "HTTP 400: Некоректні параметри запиту"
                401 -> "HTTP 401: Помилка авторизації оператора"
                404 -> "HTTP 404: Вузол підстанції не знайдено"
                500 -> "HTTP 500: Внутрішня помилка сервера SCADA"
                503 -> "HTTP 503: Сервер перевантажений (тимчасовий збій)"
                else -> "HTTP ${throwable.code()}: Невідома помилка сервера"
            }
            else -> "Непередбачена помилка: ${throwable.localizedMessage}"
        }
        logger.logError(contextTag, userMessage)
        return userMessage
    }
}

object SubstationErrorClient {
    val api: SubstationErrorApi by lazy {
        val client = OkHttpClient.Builder()
            .addInterceptor(ErrorSimulationInterceptor())
            .build()
        Retrofit.Builder()
            .baseUrl("https://errors.substation17.local/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SubstationErrorApi::class.java)
    }
}