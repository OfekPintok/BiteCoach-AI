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
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlin.random.Random
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

public typealias MockRouteHandler = suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData

@OptIn(ExperimentalTime::class)
public class MockBackendRouter(
    public var chaosConfig: ChaosConfig = ChaosConfig(),
    seedDefaultHistory: Boolean = false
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

    private class UserDataBucket {
        val mealsByServerId = linkedMapOf<String, JsonObject>()
        val serverIdByClientId = linkedMapOf<String, String>()
        val waterByDate = linkedMapOf<String, Int>()
    }

    private val routes = mutableListOf<RouteEntry>()
    private var rng = Random(chaosConfig.randomSeed)
    private val accountsByEmail = linkedMapOf<String, StoredUserAccount>()
    private val accountsById = linkedMapOf<String, StoredUserAccount>()
    private var currentUserId: String = "usr_alex_01"
    private var currentUserJson: String = DEFAULT_USER_ME_JSON
    private val bucketsByUserId = linkedMapOf<String, UserDataBucket>()

    init {
        val seedUser = StoredUserAccount(
            id = "usr_alex_01",
            email = "alex.rivera@bitecoach.ai",
            password = "password123",
            userJson = DEFAULT_USER_ME_JSON
        )
        accountsByEmail[seedUser.email.lowercase()] = seedUser
        accountsById[seedUser.id] = seedUser
        if (seedDefaultHistory) {
            seedDefaultMealsForUser(seedUser.id)
        }
        registerDefaultAuthRoutes()
        registerDefaultProfileRoutes()
        registerDefaultMealRoutes()
        registerDefaultHydrationRoutes()
        registerDefaultStatsRoutes()
    }

    private fun resolveUserId(request: HttpRequestData): String {
        val authHeader = request.headers[HttpHeaders.Authorization]?.trim().orEmpty()
        val token = authHeader.removePrefix("Bearer").trim()
        return if (token.startsWith("mock-jwt-")) {
            token.removePrefix("mock-jwt-").ifBlank { currentUserId }
        } else {
            currentUserId
        }
    }

    private fun bucketFor(request: HttpRequestData): UserDataBucket {
        val userId = resolveUserId(request)
        return bucketsByUserId.getOrPut(userId) { UserDataBucket() }
    }

    private fun registerDefaultHydrationRoutes() {
        register(HttpMethod.Get, "/hydration") { request ->
            val bucket = bucketFor(request)
            val dateParam = request.url.parameters["date"]?.trim().orEmpty()
            val waterMl = bucket.waterByDate[dateParam] ?: 0
            respondJson(
                content = buildJsonObject {
                    put("date", JsonPrimitive(dateParam))
                    put("waterMl", JsonPrimitive(waterMl))
                }.toString(),
                status = HttpStatusCode.OK
            )
        }

        register(HttpMethod.Post, "/hydration") { request ->
            val bucket = bucketFor(request)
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
            val updated = ((bucket.waterByDate[date] ?: 0) + deltaMl).coerceAtLeast(0)
            bucket.waterByDate[date] = updated
            respondJson(
                content = buildJsonObject {
                    put("date", JsonPrimitive(date))
                    put("waterMl", JsonPrimitive(updated))
                }.toString(),
                status = HttpStatusCode.OK
            )
        }
    }

    private fun registerDefaultStatsRoutes() {
        register(HttpMethod.Get, "/stats") { request ->
            val bucket = bucketFor(request)
            val rangeParam = request.url.parameters["range"]?.trim()?.uppercase() ?: "7D"
            val daysCount = if (rangeParam == "30D") 30 else 7
            val tzParam = request.url.parameters["tz"]?.trim()?.takeIf { it.isNotEmpty() }
            val tz = tzParam?.let { runCatching { TimeZone.of(it) }.getOrNull() }
                ?: TimeZone.currentSystemDefault()

            val now = kotlin.time.Clock.System.now()
            val todayDate = now.toLocalDateTime(tz).date

            val userId = resolveUserId(request)
            val account = accountsById[userId]
            val userObj = account?.userJson?.let { runCatching { Json.parseToJsonElement(it).jsonObject }.getOrNull() }
            val goalsObj = userObj?.get("dailyGoals")?.jsonObject
            val goalCal = goalsObj?.get("calories")?.jsonPrimitive?.doubleOrNull ?: 1850.0
            val goalPro = goalsObj?.get("proteinGrams")?.jsonPrimitive?.doubleOrNull ?: 139.0
            val goalCarbs = goalsObj?.get("carbsGrams")?.jsonPrimitive?.doubleOrNull ?: 208.0
            val goalFat = goalsObj?.get("fatGrams")?.jsonPrimitive?.doubleOrNull ?: 51.0
            val goalWater = goalsObj?.get("waterMl")?.jsonPrimitive?.doubleOrNull ?: 2500.0

            val mealsByDate = bucket.mealsByServerId.values.groupBy { mealObj ->
                val ts = mealObj["timestampEpochMillis"]?.jsonPrimitive?.longOrNull ?: 0L
                Instant.fromEpochMilliseconds(ts).toLocalDateTime(tz).date.toString()
            }

            val seriesArray = mutableListOf<JsonObject>()
            for (offset in (daysCount - 1) downTo 0) {
                val dateIso = todayDate.minus(offset, DateTimeUnit.DAY).toString()
                val mealsForDate = mealsByDate[dateIso].orEmpty()

                var totalCal = 0.0
                var totalPro = 0.0
                var totalCarb = 0.0
                var totalFat = 0.0
                var totalWater = (bucket.waterByDate[dateIso] ?: 0).toDouble()

                for (meal in mealsForDate) {
                    val totals = meal["totals"]?.jsonObject
                    totalCal += totals?.get("calories")?.jsonPrimitive?.doubleOrNull ?: 0.0
                    totalPro += totals?.get("proteinGrams")?.jsonPrimitive?.doubleOrNull
                        ?: totals?.get("protein")?.jsonPrimitive?.doubleOrNull ?: 0.0
                    totalCarb += totals?.get("carbsGrams")?.jsonPrimitive?.doubleOrNull
                        ?: totals?.get("carbs")?.jsonPrimitive?.doubleOrNull ?: 0.0
                    totalFat += totals?.get("fatGrams")?.jsonPrimitive?.doubleOrNull
                        ?: totals?.get("fat")?.jsonPrimitive?.doubleOrNull ?: 0.0
                    totalWater += totals?.get("waterMl")?.jsonPrimitive?.doubleOrNull ?: 0.0
                }

                seriesArray.add(
                    buildJsonObject {
                        put("date", JsonPrimitive(dateIso))
                        put("calories", JsonPrimitive(totalCal))
                        put("protein", JsonPrimitive(totalPro))
                        put("carbs", JsonPrimitive(totalCarb))
                        put("fat", JsonPrimitive(totalFat))
                        put("waterMl", JsonPrimitive(totalWater))
                    }
                )
            }

            // 7-Day Activity Strip
            val activityStripArray = mutableListOf<JsonObject>()
            for (offset in 6 downTo 0) {
                val dateIso = todayDate.minus(offset, DateTimeUnit.DAY).toString()
                val mealsForDate = mealsByDate[dateIso].orEmpty()
                var cal = 0.0
                var water = (bucket.waterByDate[dateIso] ?: 0).toDouble()
                for (meal in mealsForDate) {
                    val totals = meal["totals"]?.jsonObject
                    cal += totals?.get("calories")?.jsonPrimitive?.doubleOrNull ?: 0.0
                    water += totals?.get("waterMl")?.jsonPrimitive?.doubleOrNull ?: 0.0
                }
                val hasEntry = mealsForDate.isNotEmpty() || water > 0.0 || cal > 0.0
                val isBronze = hasEntry
                val isSilver = goalWater > 0.0 && water >= goalWater
                val isGold = goalCal > 0.0 && cal >= (goalCal * 0.85) && cal <= (goalCal * 1.15)
                val highestTier = when {
                    isGold -> "GOLD"
                    isSilver -> "SILVER"
                    isBronze -> "BRONZE"
                    else -> "NONE"
                }
                activityStripArray.add(
                    buildJsonObject {
                        put("date", JsonPrimitive(dateIso))
                        put("highestTier", JsonPrimitive(highestTier))
                        put("isToday", JsonPrimitive(offset == 0))
                    }
                )
            }

            // Streaks across 30 days
            fun calculateTierStreak(predicate: (Double, Double, Boolean) -> Boolean): JsonObject {
                var currentStreak = 0
                val todayIso = todayDate.toString()
                val yesterdayIso = todayDate.minus(1, DateTimeUnit.DAY).toString()

                fun dayQualifies(dateIso: String): Boolean {
                    val meals = mealsByDate[dateIso].orEmpty()
                    var c = 0.0
                    var w = (bucket.waterByDate[dateIso] ?: 0).toDouble()
                    for (m in meals) {
                        val t = m["totals"]?.jsonObject
                        c += t?.get("calories")?.jsonPrimitive?.doubleOrNull ?: 0.0
                        w += t?.get("waterMl")?.jsonPrimitive?.doubleOrNull ?: 0.0
                    }
                    val e = meals.isNotEmpty() || w > 0.0 || c > 0.0
                    return predicate(c, w, e)
                }

                val isTodayCompleted = dayQualifies(todayIso)
                val isYesterdayCompleted = dayQualifies(yesterdayIso)

                if (isTodayCompleted) {
                    var off = 0
                    while (off < 30 && dayQualifies(todayDate.minus(off, DateTimeUnit.DAY).toString())) {
                        currentStreak++
                        off++
                    }
                } else if (isYesterdayCompleted) {
                    var off = 1
                    while (off < 30 && dayQualifies(todayDate.minus(off, DateTimeUnit.DAY).toString())) {
                        currentStreak++
                        off++
                    }
                }

                var best = currentStreak
                var run = 0
                for (off in 29 downTo 0) {
                    if (dayQualifies(todayDate.minus(off, DateTimeUnit.DAY).toString())) {
                        run++
                        if (run > best) best = run
                    } else {
                        run = 0
                    }
                }

                return buildJsonObject {
                    put("currentStreakDays", JsonPrimitive(currentStreak))
                    put("bestStreakDays", JsonPrimitive(best))
                    put("isTodayCompleted", JsonPrimitive(isTodayCompleted))
                }
            }

            val bronzeStreak = calculateTierStreak { _, _, hasEntry -> hasEntry }
            val silverStreak = calculateTierStreak { _, water, _ -> goalWater > 0.0 && water >= goalWater }
            val goldStreak = calculateTierStreak { cal, _, _ -> goalCal > 0.0 && cal >= (goalCal * 0.85) && cal <= (goalCal * 1.15) }

            val bronzeDays = bronzeStreak["currentStreakDays"]?.jsonPrimitive?.intOrNull ?: 0
            val silverDays = silverStreak["currentStreakDays"]?.jsonPrimitive?.intOrNull ?: 0
            val goldDays = goldStreak["currentStreakDays"]?.jsonPrimitive?.intOrNull ?: 0

            val badgesArray = listOf(
                buildJsonObject {
                    put("id", JsonPrimitive("streak_7d"))
                    put("tier", JsonPrimitive("BRONZE"))
                    put("title", JsonPrimitive("7-Day Logger"))
                    put("description", JsonPrimitive("Log meals 7 days in a row"))
                    put("unlocked", JsonPrimitive(bronzeDays >= 7))
                    put("currentProgress", JsonPrimitive(bronzeDays.coerceAtMost(7)))
                    put("target", JsonPrimitive(7))
                },
                buildJsonObject {
                    put("id", JsonPrimitive("water_5d"))
                    put("tier", JsonPrimitive("SILVER"))
                    put("title", JsonPrimitive("Hydration Hero"))
                    put("description", JsonPrimitive("Hit water goal 5 days in a row"))
                    put("unlocked", JsonPrimitive(silverDays >= 5))
                    put("currentProgress", JsonPrimitive(silverDays.coerceAtMost(5)))
                    put("target", JsonPrimitive(5))
                },
                buildJsonObject {
                    put("id", JsonPrimitive("calorie_3d"))
                    put("tier", JsonPrimitive("GOLD"))
                    put("title", JsonPrimitive("Calorie Master"))
                    put("description", JsonPrimitive("Stay within calorie target 3 days in a row"))
                    put("unlocked", JsonPrimitive(goldDays >= 3))
                    put("currentProgress", JsonPrimitive(goldDays.coerceAtMost(3)))
                    put("target", JsonPrimitive(3))
                }
            )

            val responseObj = buildJsonObject {
                put("range", JsonPrimitive(rangeParam))
                put("series", JsonArray(seriesArray))
                put(
                    "goals",
                    buildJsonObject {
                        put("calories", JsonPrimitive(goalCal))
                        put("protein", JsonPrimitive(goalPro))
                        put("carbs", JsonPrimitive(goalCarbs))
                        put("fat", JsonPrimitive(goalFat))
                        put("waterMl", JsonPrimitive(goalWater))
                    }
                )
                put(
                    "streaks",
                    buildJsonObject {
                        put("bronze", bronzeStreak)
                        put("silver", silverStreak)
                        put("gold", goldStreak)
                    }
                )
                put("activityStrip", JsonArray(activityStripArray))
                put("badges", JsonArray(badgesArray))
            }

            respondJson(
                content = responseObj.toString(),
                status = HttpStatusCode.OK
            )
        }
    }

    private fun registerDefaultMealRoutes() {
        register(HttpMethod.Get, "/meals") { request ->
            val bucket = bucketFor(request)
            val dateParam = request.url.parameters["date"]?.trim()
            val matchingMeals = bucket.mealsByServerId.values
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

        register(HttpMethod.Get, "/meals/summary") { request ->
            val bucket = bucketFor(request)
            val fromParam = request.url.parameters["from"]?.trim()?.takeIf { it.isNotEmpty() }
            val toParam = request.url.parameters["to"]?.trim()?.takeIf { it.isNotEmpty() }
            val tzParam = request.url.parameters["tz"]?.trim()?.takeIf { it.isNotEmpty() }
            val tz = tzParam?.let { runCatching { TimeZone.of(it) }.getOrNull() }
                ?: TimeZone.currentSystemDefault()

            val grouped = bucket.mealsByServerId.values
                .groupBy { mealObj ->
                    val ts = mealObj["timestampEpochMillis"]?.jsonPrimitive?.longOrNull ?: 0L
                    Instant.fromEpochMilliseconds(ts).toLocalDateTime(tz).date.toString()
                }
                .filterKeys { dateIso ->
                    val afterFrom = fromParam == null || dateIso >= fromParam
                    val beforeTo = toParam == null || dateIso <= toParam
                    afterFrom && beforeTo
                }
                .mapNotNull { (dateIso, mealsForDate) ->
                    if (mealsForDate.isEmpty()) return@mapNotNull null
                    val sorted = mealsForDate.sortedBy {
                        it["timestampEpochMillis"]?.jsonPrimitive?.longOrNull ?: 0L
                    }
                    val totalCalories = sorted.sumOf { mealObj ->
                        mealObj["totals"]?.jsonObject?.get("calories")?.jsonPrimitive?.intOrNull ?: 0
                    }
                    val lastPreview = sorted.lastOrNull()?.get("rawInput")?.jsonPrimitive?.content
                    dateIso to buildJsonObject {
                        put("date", JsonPrimitive(dateIso))
                        put("mealCount", JsonPrimitive(sorted.size))
                        put("totalCalories", JsonPrimitive(totalCalories))
                        if (lastPreview != null) {
                            put("lastMealPreview", JsonPrimitive(lastPreview))
                        } else {
                            put("lastMealPreview", JsonNull)
                        }
                    }
                }
                .sortedByDescending { it.first }
                .map { it.second }

            respondJson(
                content = JsonArray(grouped).toString(),
                status = HttpStatusCode.OK
            )
        }

        register(HttpMethod.Post, "/meals") { request ->
            val bucket = bucketFor(request)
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
            val existingServerId = bucket.serverIdByClientId[clientId]
            if (existingServerId != null) {
                val existingMeal = bucket.mealsByServerId[existingServerId]
                if (existingMeal != null) {
                    return@register respondJson(
                        content = existingMeal.toString(),
                        status = HttpStatusCode.OK
                    )
                }
            }

            val serverId = "meal_srv_${bucket.mealsByServerId.size + 1}"
            val storedMeal = buildJsonObject {
                put("serverId", JsonPrimitive(serverId))
                payload.forEach { (k, v) -> put(k, v) }
            }
            bucket.mealsByServerId[serverId] = storedMeal
            bucket.serverIdByClientId[clientId] = serverId

            respondJson(
                content = storedMeal.toString(),
                status = HttpStatusCode.Created
            )
        }

        registerPrefix(HttpMethod.Patch, "/meals/") { request ->
            val bucket = bucketFor(request)
            val normalizedPath = normalizePath(request.url.encodedPath)
            val serverId = normalizedPath.removePrefix("/meals/").trim()
            val existing = bucket.mealsByServerId[serverId]

            val bodyText = request.body.toByteArray().decodeToString()
            val payload = Json.parseToJsonElement(bodyText).jsonObject
            val updated = if (existing != null) {
                buildJsonObject {
                    existing.forEach { (k, v) -> put(k, v) }
                    payload["items"]?.let { put("items", it) }
                    payload["totals"]?.let { put("totals", it) }
                    if (payload.containsKey("note")) {
                        put("note", payload["note"] ?: JsonNull)
                    }
                    payload["source"]?.let { put("source", it) }
                    payload["rawInput"]?.let { put("rawInput", it) }
                    payload["openingText"]?.let { put("openingText", it) }
                    payload["coachTip"]?.let { put("coachTip", it) }
                    payload["chatInteractions"]?.let { put("chatInteractions", it) }
                }
            } else {
                buildJsonObject {
                    put("serverId", JsonPrimitive(serverId))
                    put("clientId", JsonPrimitive("client_$serverId"))
                    put("timestampEpochMillis", JsonPrimitive(kotlin.time.Clock.System.now().toEpochMilliseconds()))
                    payload.forEach { (k, v) -> put(k, v) }
                }
            }
            bucket.mealsByServerId[serverId] = updated
            respondJson(
                content = updated.toString(),
                status = HttpStatusCode.OK
            )
        }

        registerPrefix(HttpMethod.Delete, "/meals/") { request ->
            val bucket = bucketFor(request)
            val normalizedPath = normalizePath(request.url.encodedPath)
            val serverId = normalizedPath.removePrefix("/meals/").trim()
            bucket.mealsByServerId.remove(serverId)
            bucket.serverIdByClientId.entries.removeAll { it.value == serverId }
            respondJson(
                content = """{"status":"deleted"}""",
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
            accountsById[userId] = account
            currentUserId = userId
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

            currentUserId = account.id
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
                ).also {
                    accountsByEmail[googleEmail] = it
                    accountsById[userId] = it
                }
            }

            currentUserId = account.id
            currentUserJson = account.userJson
            respondJson(
                content = buildAuthResponseJson(account),
                status = HttpStatusCode.OK
            )
        }
    }

    private fun registerDefaultProfileRoutes() {
        register(HttpMethod.Get, "/users/me") { request ->
            val userId = resolveUserId(request)
            val userJson = accountsById[userId]?.userJson ?: currentUserJson
            respondJson(userJson, HttpStatusCode.OK)
        }
        register(HttpMethod.Delete, "/users/me") { request ->
            val userId = resolveUserId(request)
            accountsById.remove(userId)?.let { acc ->
                accountsByEmail.remove(acc.email)
            }
            respondJson("{}", HttpStatusCode.NoContent)
        }
        register(HttpMethod.Put, "/users/me/goals") { request ->
            val userId = resolveUserId(request)
            val bodyText = request.body.toByteArray().decodeToString()
            val payload = Json.parseToJsonElement(bodyText).jsonObject
            val baseJson = accountsById[userId]?.userJson ?: currentUserJson
            val existing = Json.parseToJsonElement(baseJson).jsonObject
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
                    val updatedAcc = acc.copy(userJson = updatedJsonString)
                    accountsByEmail[email] = updatedAcc
                    accountsById[acc.id] = updatedAcc
                }
            }
            respondJson(updatedJsonString, HttpStatusCode.OK)
        }
        register(HttpMethod.Get, "/users/settings") { request ->
            val userId = resolveUserId(request)
            val baseJson = accountsById[userId]?.userJson ?: currentUserJson
            val existing = Json.parseToJsonElement(baseJson).jsonObject
            val settings = existing["settings"]?.jsonObject ?: buildJsonObject {
                put("language", "system")
                putJsonObject("notificationPreferences") {
                    put("skippedMealsEnabled", true)
                    put("hydrationAlertsEnabled", true)
                    putJsonObject("quietHours") {
                        put("startTime", "22:00")
                        put("endTime", "08:00")
                    }
                }
            }
            respondJson(settings.toString(), HttpStatusCode.OK)
        }
        register(HttpMethod.Patch, "/users/settings") { request ->
            val userId = resolveUserId(request)
            val bodyText = request.body.toByteArray().decodeToString()
            val payload = Json.parseToJsonElement(bodyText).jsonObject
            val baseJson = accountsById[userId]?.userJson ?: currentUserJson
            val existing = Json.parseToJsonElement(baseJson).jsonObject
            val existingSettings = existing["settings"]?.jsonObject ?: JsonObject(emptyMap())
            val updatedSettings = buildJsonObject {
                existingSettings.forEach { (k, v) -> put(k, v) }
                payload.forEach { (k, v) -> put(k, v) }
            }
            val updatedUser = buildJsonObject {
                existing.forEach { (k, v) -> put(k, v) }
                put("settings", updatedSettings)
            }
            val updatedJsonString = updatedUser.toString()
            currentUserJson = updatedJsonString
            val email = updatedUser["email"]?.jsonPrimitive?.content?.lowercase()
            if (email != null) {
                accountsByEmail[email]?.let { acc ->
                    val updatedAcc = acc.copy(userJson = updatedJsonString)
                    accountsByEmail[email] = updatedAcc
                    accountsById[acc.id] = updatedAcc
                }
            }
            respondJson(updatedSettings.toString(), HttpStatusCode.OK)
        }
    }

    private fun seedDefaultMealsForUser(userId: String) {
        val bucket = bucketsByUserId.getOrPut(userId) { UserDataBucket() }
        val nowMillis = kotlin.time.Clock.System.now().toEpochMilliseconds()
        val oneDayMs = 86_400_000L
        val seedEntries = listOf(
            Triple(1, "Oatmeal & 2 Eggs", 480),
            Triple(1, "Grilled chicken salad", 620),
            Triple(2, "Avocado Toast with poached egg", 510),
            Triple(3, "Salmon poke bowl", 690)
        )
        seedEntries.forEachIndexed { idx, (daysAgo, rawInput, kcal) ->
            val serverId = "meal_seed_${idx + 1}"
            val clientId = "seed_client_${idx + 1}"
            val ts = nowMillis - (daysAgo * oneDayMs) + (idx * 3_600_000L)
            val mealJson = Json.parseToJsonElement(
                """
                {
                  "serverId": "$serverId",
                  "clientId": "$clientId",
                  "timestampEpochMillis": $ts,
                  "rawInput": "$rawInput",
                  "openingText": "Logged $rawInput.",
                  "items": [
                    {
                      "id": "seed_item_${idx + 1}",
                      "name": "$rawInput",
                      "emoji": "🥗",
                      "portionDescription": "1 serving (250g)",
                      "grams": 250,
                      "macros": {
                        "calories": $kcal,
                        "proteinGrams": 32.0,
                        "carbsGrams": 45.0,
                        "fatGrams": 16.0,
                        "waterMl": 0
                      }
                    }
                  ],
                  "totals": {
                    "calories": $kcal,
                    "proteinGrams": 32.0,
                    "carbsGrams": 45.0,
                    "fatGrams": 16.0,
                    "waterMl": 0
                  },
                  "coachTip": "Great macro balance!",
                  "note": null,
                  "source": "AI"
                }
                """.trimIndent()
            ).jsonObject
            bucket.mealsByServerId[serverId] = mealJson
            bucket.serverIdByClientId[clientId] = serverId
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
