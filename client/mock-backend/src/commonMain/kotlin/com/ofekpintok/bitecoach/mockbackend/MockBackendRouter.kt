package com.ofekpintok.bitecoach.mockbackend

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlin.random.Random
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

public typealias MockRouteHandler = suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData

@OptIn(ExperimentalTime::class)
public class MockBackendRouter(
    public var chaosConfig: ChaosConfig = ChaosConfig()
) {
    private data class RouteEntry(
        val method: HttpMethod,
        val pathMatcher: (String) -> Boolean,
        val handler: MockRouteHandler
    )

    private data class StoredUserAccount(
        val id: String,
        val email: String,
        val password: String?,
        val userJson: String
    )

    private val routes = mutableListOf<RouteEntry>()
    private var rng = Random(chaosConfig.randomSeed)
    private val accountsByEmail = linkedMapOf<String, StoredUserAccount>()
    private var currentUserJson: String = DEFAULT_USER_ME_JSON
    private val mealsByServerId = linkedMapOf<String, JsonObject>()
    private val serverIdByClientId = linkedMapOf<String, String>()
    private val waterByDate = linkedMapOf<String, Int>()

    init {
        val seedUser = StoredUserAccount(
            id = "usr_alex_01",
            email = "alex.rivera@bitecoach.ai",
            password = "password123",
            userJson = DEFAULT_USER_ME_JSON
        )
        accountsByEmail[seedUser.email.lowercase()] = seedUser
        registerDefaultAuthRoutes()
        registerDefaultProfileRoutes()
        registerDefaultMealRoutes()
        registerDefaultHydrationRoutes()
    }

    private fun registerDefaultHydrationRoutes() {
        register(HttpMethod.Get, "/hydration") { request ->
            val dateParam = request.url.parameters["date"]?.trim().orEmpty()
            val waterMl = waterByDate[dateParam] ?: 0
            respondJson(
                content = buildJsonObject {
                    put("date", JsonPrimitive(dateParam))
                    put("waterMl", JsonPrimitive(waterMl))
                }.toString(),
                status = HttpStatusCode.OK
            )
        }

        register(HttpMethod.Post, "/hydration") { request ->
            val bodyText = request.body.toByteArray().decodeToString()
            val payload = Json.parseToJsonElement(bodyText).jsonObject
            val date = payload["date"]?.jsonPrimitive?.content?.trim().orEmpty()
            val deltaMl = payload["deltaMl"]?.jsonPrimitive?.intOrNull ?: 250
            if (date.isBlank()) {
                return@register respondJson(
                    content = """{"error":"date is required"}""",
                    status = HttpStatusCode.BadRequest
                )
            }
            val updated = ((waterByDate[date] ?: 0) + deltaMl).coerceAtLeast(0)
            waterByDate[date] = updated
            respondJson(
                content = buildJsonObject {
                    put("date", JsonPrimitive(date))
                    put("waterMl", JsonPrimitive(updated))
                }.toString(),
                status = HttpStatusCode.OK
            )
        }
    }

    private fun registerDefaultMealRoutes() {
        register(HttpMethod.Get, "/meals") { request ->
            val dateParam = request.url.parameters["date"]?.trim()
            val matchingMeals = mealsByServerId.values
                .filter { mealObj ->
                    if (dateParam.isNullOrBlank()) {
                        true
                    } else {
                        val ts = mealObj["timestampEpochMillis"]?.jsonPrimitive?.longOrNull ?: 0L
                        val utcDate = Instant.fromEpochMilliseconds(ts)
                            .toLocalDateTime(TimeZone.UTC).date.toString()
                        val localDate = Instant.fromEpochMilliseconds(ts)
                            .toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
                        utcDate == dateParam || localDate == dateParam
                    }
                }
                .sortedBy { it["timestampEpochMillis"]?.jsonPrimitive?.longOrNull ?: 0L }

            respondJson(
                content = JsonArray(matchingMeals).toString(),
                status = HttpStatusCode.OK
            )
        }

        register(HttpMethod.Post, "/meals") { request ->
            val bodyText = request.body.toByteArray().decodeToString()
            val payload = Json.parseToJsonElement(bodyText).jsonObject
            val clientId = payload["clientId"]?.jsonPrimitive?.content?.trim().orEmpty()
            if (clientId.isBlank()) {
                return@register respondJson(
                    content = """{"error":"clientId is required"}""",
                    status = HttpStatusCode.BadRequest
                )
            }

            // Idempotency: return existing meal if clientId was already synced
            val existingServerId = serverIdByClientId[clientId]
            if (existingServerId != null) {
                val existingMeal = mealsByServerId[existingServerId]
                if (existingMeal != null) {
                    return@register respondJson(
                        content = existingMeal.toString(),
                        status = HttpStatusCode.OK
                    )
                }
            }

            val serverId = "meal_srv_${mealsByServerId.size + 1}"
            val storedMeal = buildJsonObject {
                put("serverId", JsonPrimitive(serverId))
                payload.forEach { (k, v) -> put(k, v) }
            }
            mealsByServerId[serverId] = storedMeal
            serverIdByClientId[clientId] = serverId

            respondJson(
                content = storedMeal.toString(),
                status = HttpStatusCode.Created
            )
        }

        registerPrefix(HttpMethod.Patch, "/meals/") { request ->
            val normalizedPath = normalizePath(request.url.encodedPath)
            val serverId = normalizedPath.removePrefix("/meals/").trim()
            val existing = mealsByServerId[serverId]
                ?: return@registerPrefix respondJson(
                    content = """{"error":"Meal not found: $serverId"}""",
                    status = HttpStatusCode.NotFound
                )

            val bodyText = request.body.toByteArray().decodeToString()
            val payload = Json.parseToJsonElement(bodyText).jsonObject
            val updated = buildJsonObject {
                existing.forEach { (k, v) -> put(k, v) }
                payload["items"]?.let { put("items", it) }
                payload["totals"]?.let { put("totals", it) }
                if (payload.containsKey("note")) {
                    put("note", payload["note"] ?: JsonNull)
                }
                payload["source"]?.let { put("source", it) }
            }
            mealsByServerId[serverId] = updated
            respondJson(
                content = updated.toString(),
                status = HttpStatusCode.OK
            )
        }
    }

    private fun registerDefaultAuthRoutes() {
        register(HttpMethod.Post, "/auth/register") { request ->
            val bodyText = request.body.toByteArray().decodeToString()
            val payload = Json.parseToJsonElement(bodyText).jsonObject
            val email = payload["email"]?.jsonPrimitive?.content?.trim().orEmpty()
            val password = payload["password"]?.jsonPrimitive?.content.orEmpty()
            val normalizedEmail = email.lowercase()

            if (email.isBlank() || password.isBlank()) {
                return@register respondJson(
                    content = """{"error":"Email and password are required"}""",
                    status = HttpStatusCode.BadRequest
                )
            }
            if (accountsByEmail.containsKey(normalizedEmail)) {
                return@register respondJson(
                    content = """{"error":"Email already registered"}""",
                    status = HttpStatusCode.Conflict
                )
            }

            val userId = "usr_${accountsByEmail.size + 1}"
            val displayName = email.substringBefore('@').ifBlank { "BiteCoach User" }
            val newUserJson = buildNewUserJson(
                id = userId,
                name = displayName,
                email = email,
                goalsConfigured = false
            )
            val account = StoredUserAccount(
                id = userId,
                email = email,
                password = password,
                userJson = newUserJson
            )
            accountsByEmail[normalizedEmail] = account
            currentUserJson = newUserJson

            respondJson(
                content = buildAuthResponseJson(account),
                status = HttpStatusCode.Created
            )
        }

        register(HttpMethod.Post, "/auth/login") { request ->
            val bodyText = request.body.toByteArray().decodeToString()
            val payload = Json.parseToJsonElement(bodyText).jsonObject
            val email = payload["email"]?.jsonPrimitive?.content?.trim().orEmpty()
            val password = payload["password"]?.jsonPrimitive?.content.orEmpty()
            val account = accountsByEmail[email.lowercase()]

            if (account == null || account.password == null || account.password != password) {
                return@register respondJson(
                    content = """{"error":"Invalid email or password"}""",
                    status = HttpStatusCode.Unauthorized
                )
            }

            currentUserJson = account.userJson
            respondJson(
                content = buildAuthResponseJson(account),
                status = HttpStatusCode.OK
            )
        }

        register(HttpMethod.Post, "/auth/google") { request ->
            val bodyText = request.body.toByteArray().decodeToString()
            val payload = Json.parseToJsonElement(bodyText).jsonObject
            val idToken = payload["idToken"]?.jsonPrimitive?.content?.trim().orEmpty()

            if (idToken.isBlank()) {
                return@register respondJson(
                    content = """{"error":"Invalid Google ID token"}""",
                    status = HttpStatusCode.Unauthorized
                )
            }

            val googleEmail = if (idToken.contains("@")) {
                idToken.lowercase()
            } else {
                "google.$idToken@bitecoach.ai".lowercase()
            }
            val existing = accountsByEmail[googleEmail]
            val account = if (existing != null) {
                existing
            } else {
                val userId = "usr_google_${accountsByEmail.size + 1}"
                val newUserJson = buildNewUserJson(
                    id = userId,
                    name = "Google User",
                    email = googleEmail,
                    goalsConfigured = false
                )
                StoredUserAccount(
                    id = userId,
                    email = googleEmail,
                    password = null,
                    userJson = newUserJson
                ).also { accountsByEmail[googleEmail] = it }
            }

            currentUserJson = account.userJson
            respondJson(
                content = buildAuthResponseJson(account),
                status = HttpStatusCode.OK
            )
        }
    }

    private fun registerDefaultProfileRoutes() {
        register(HttpMethod.Get, "/users/me") {
            respondJson(currentUserJson, HttpStatusCode.OK)
        }
        register(HttpMethod.Put, "/users/me/goals") { request ->
            val bodyText = request.body.toByteArray().decodeToString()
            val payload = Json.parseToJsonElement(bodyText).jsonObject
            val existing = Json.parseToJsonElement(currentUserJson).jsonObject
            val updated: JsonObject = buildJsonObject {
                existing.forEach { (k, v) -> put(k, v) }
                payload["dailyGoals"]?.let { put("dailyGoals", it) }
                if (payload.containsKey("bodyMetrics")) {
                    payload["bodyMetrics"]?.let { put("bodyMetrics", it) }
                }
                put("goalsConfigured", JsonPrimitive(true))
            }
            val updatedJsonString = updated.toString()
            currentUserJson = updatedJsonString
            val email = updated["email"]?.jsonPrimitive?.content?.lowercase()
            if (email != null) {
                accountsByEmail[email]?.let { acc ->
                    accountsByEmail[email] = acc.copy(userJson = updatedJsonString)
                }
            }
            respondJson(currentUserJson, HttpStatusCode.OK)
        }
    }

    public fun updateChaos(config: ChaosConfig) {
        chaosConfig = config
        rng = Random(config.randomSeed)
    }

    public fun register(
        method: HttpMethod,
        exactPath: String,
        handler: MockRouteHandler
    ) {
        val normalizedTarget = normalizePath(exactPath)
        routes += RouteEntry(
            method = method,
            pathMatcher = { path -> normalizePath(path) == normalizedTarget },
            handler = handler
        )
    }

    public fun registerPrefix(
        method: HttpMethod,
        pathPrefix: String,
        handler: MockRouteHandler
    ) {
        val normalizedPrefix = normalizePath(pathPrefix)
        routes += RouteEntry(
            method = method,
            pathMatcher = { path -> normalizePath(path).startsWith(normalizedPrefix) },
            handler = handler
        )
    }

    public fun createEngine(): HttpClientEngine = MockEngine { request ->
        val config = chaosConfig
        if (config.latencyMs > 0L) {
            delay(config.latencyMs)
        }
        config.forcedHttpCode?.let { forcedCode ->
            return@MockEngine respondJson(
                content = """{"error":"Forced chaos HTTP $forcedCode"}""",
                status = HttpStatusCode.fromValue(forcedCode)
            )
        }
        if (config.failureRate > 0.0 && rng.nextDouble() < config.failureRate) {
            return@MockEngine respondJson(
                content = """{"error":"Simulated chaos server error"}""",
                status = HttpStatusCode.InternalServerError
            )
        }

        val encodedPath = request.url.encodedPath
        val match = routes.lastOrNull { entry ->
            entry.method == request.method && entry.pathMatcher(encodedPath)
        }

        if (match != null) {
            match.handler(this, request)
        } else {
            respondJson(
                content = """{"error":"Route not found: ${request.method.value} $encodedPath"}""",
                status = HttpStatusCode.NotFound
            )
        }
    }

    public companion object {
        public const val DEFAULT_USER_ME_JSON: String = """
            {
              "id": "usr_alex_01",
              "name": "Alex Rivera",
              "email": "alex.rivera@bitecoach.ai",
              "goalsConfigured": true,
              "dailyGoals": {
                "calories": 1850,
                "proteinGrams": 139.0,
                "carbsGrams": 208.0,
                "fatGrams": 51.0,
                "waterMl": 2500
              },
              "bodyMetrics": {
                "sex": "FEMALE",
                "ageYears": 29,
                "heightCm": 170,
                "weightKg": 67.0,
                "activityLevel": "LIGHTLY_ACTIVE",
                "objective": "MAINTAIN"
              }
            }
        """

        private fun buildNewUserJson(
            id: String,
            name: String,
            email: String,
            goalsConfigured: Boolean
        ): String = """
            {
              "id": "$id",
              "name": "$name",
              "email": "$email",
              "goalsConfigured": $goalsConfigured,
              "dailyGoals": {
                "calories": 1850,
                "proteinGrams": 139.0,
                "carbsGrams": 208.0,
                "fatGrams": 51.0,
                "waterMl": 2500
              }
            }
        """.trimIndent()

        private fun buildAuthResponseJson(account: StoredUserAccount): String {
            val userObj = Json.parseToJsonElement(account.userJson).jsonObject
            val goalsConfigured = userObj["goalsConfigured"]?.jsonPrimitive?.booleanOrNull ?: false
            val name = userObj["name"]?.jsonPrimitive?.content ?: account.email
            return buildJsonObject {
                put("accessToken", JsonPrimitive("mock-jwt-${account.id}"))
                put(
                    "user",
                    buildJsonObject {
                        put("id", JsonPrimitive(account.id))
                        put("email", JsonPrimitive(account.email))
                        put("name", JsonPrimitive(name))
                        put("goalsConfigured", JsonPrimitive(goalsConfigured))
                    }
                )
            }.toString()
        }

        private fun normalizePath(path: String): String =
            "/" + path.trim().removePrefix("/api/v1").trim('/')

        public fun MockRequestHandleScope.respondJson(
            content: String,
            status: HttpStatusCode = HttpStatusCode.OK
        ): HttpResponseData = respond(
            content = content,
            status = status,
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
        )
    }
}
