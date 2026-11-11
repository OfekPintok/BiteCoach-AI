package com.ofekpintok.bitecoach.core.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

public class SqliteMealDao(
    private val dbPath: String = ":memory:",
    private val driver: SQLiteDriver = BundledSQLiteDriver()
) : MealDao, AutoCloseable {

    private val mutex = Mutex()
    private var connection: SQLiteConnection? = null
    private val mealsVersion = MutableStateFlow(0L)
    private val hydrationVersion = MutableStateFlow(0L)
    private val summariesVersion = MutableStateFlow(0L)

    override fun observeAllMeals(): Flow<List<MealEntity>> =
        mealsVersion.map { getAllMeals() }

    override suspend fun getAllMeals(): List<MealEntity> =
        mutex.withLock {
            queryAllMeals(getOrCreateConnection())
        }

    override suspend fun getMealByClientId(clientId: String): MealEntity? =
        mutex.withLock {
            queryMealByClientId(getOrCreateConnection(), clientId)
        }

    override suspend fun upsertMeal(meal: MealEntity) {
        mutex.withLock {
            val conn = getOrCreateConnection()
            conn.inTransaction {
                insertOrReplaceMeal(conn, meal)
            }
            mealsVersion.update { it + 1L }
        }
    }

    override suspend fun updateMeal(
        clientId: String,
        transform: (MealEntity) -> MealEntity
    ): MealEntity? = mutex.withLock {
        val conn = getOrCreateConnection()
        val updated = conn.inTransaction {
            val existing = queryMealByClientId(conn, clientId) ?: return@inTransaction null
            val next = transform(existing)
            insertOrReplaceMeal(conn, next)
            next
        }
        if (updated != null) {
            mealsVersion.update { it + 1L }
        }
        updated
    }

    override suspend fun mergeRemoteMeals(
        remoteMeals: List<MealEntity>,
        maxRevisionByClientId: Map<String, Long>
    ) {
        if (remoteMeals.isEmpty()) return
        mutex.withLock {
            val conn = getOrCreateConnection()
            conn.inTransaction {
                remoteMeals.forEach { remote ->
                    val local = queryMealByClientId(conn, remote.clientId)
                    val maxAllowedRev = maxRevisionByClientId[remote.clientId]
                    val isNotStale = local == null ||
                        (maxRevisionByClientId.isEmpty() || (maxAllowedRev != null && local.localRevision <= maxAllowedRev))
                    if (local == null || (local.syncStatus == "SYNCED" && isNotStale)) {
                        val nextRevision = local?.localRevision ?: remote.localRevision
                        insertOrReplaceMeal(conn, remote.copy(localRevision = nextRevision))
                    }
                }
            }
            mealsVersion.update { it + 1L }
        }
    }

    override suspend fun upsertAll(meals: List<MealEntity>) {
        if (meals.isEmpty()) return
        mutex.withLock {
            val conn = getOrCreateConnection()
            conn.inTransaction {
                meals.forEach { meal ->
                    insertOrReplaceMeal(conn, meal)
                }
            }
            mealsVersion.update { it + 1L }
        }
    }

    override suspend fun deleteMeal(clientId: String) {
        mutex.withLock {
            val conn = getOrCreateConnection()
            conn.inTransaction {
                conn.useStatement("DELETE FROM meals WHERE client_id = ?") { stmt ->
                    stmt.bindText(1, clientId)
                    stmt.step()
                }
            }
            mealsVersion.update { it + 1L }
        }
    }

    override suspend fun clearAll() {
        mutex.withLock {
            val conn = getOrCreateConnection()
            conn.inTransaction {
                conn.execSQL("DELETE FROM meals")
                conn.execSQL("DELETE FROM daily_summaries")
            }
            mealsVersion.update { it + 1L }
            summariesVersion.update { it + 1L }
        }
    }

    internal suspend fun isForeignKeysEnabled(): Boolean =
        mutex.withLock {
            getOrCreateConnection().useStatement("PRAGMA foreign_keys") { stmt ->
                stmt.step() && stmt.getInt(0) == 1
            }
        }

    internal suspend fun countMealItems(): Int =
        mutex.withLock {
            getOrCreateConnection().useStatement("SELECT COUNT(*) FROM meal_items") { stmt ->
                if (stmt.step()) stmt.getInt(0) else 0
            }
        }

    override fun observeWaterIntakeMap(): Flow<Map<String, Int>> =
        hydrationVersion.map {
            mutex.withLock {
                queryWaterIntakeMap(getOrCreateConnection())
            }
        }

    override suspend fun getWaterIntakeMl(dateIso: String): Int =
        mutex.withLock {
            queryWaterIntakeForDate(getOrCreateConnection(), dateIso)
        }

    override suspend fun setWaterIntakeMl(dateIso: String, waterMl: Int) {
        mutex.withLock {
            val conn = getOrCreateConnection()
            val clamped = waterMl.coerceAtLeast(0)
            conn.inTransaction {
                upsertWaterIntake(conn, dateIso, clamped)
            }
            hydrationVersion.update { it + 1L }
        }
    }

    override suspend fun addWaterIntakeMl(dateIso: String, deltaMl: Int): Int =
        mutex.withLock {
            val conn = getOrCreateConnection()
            val updated = conn.inTransaction {
                val current = queryWaterIntakeForDate(conn, dateIso)
                val next = (current + deltaMl).coerceAtLeast(0)
                upsertWaterIntake(conn, dateIso, next)
                next
            }
            hydrationVersion.update { it + 1L }
            updated
        }

    override suspend fun mergeRemoteWaterIntakeMl(dateIso: String, remoteWaterMl: Int): Int =
        mutex.withLock {
            val conn = getOrCreateConnection()
            val resolved = conn.inTransaction {
                val current = queryWaterIntakeForDate(conn, dateIso)
                val next = maxOf(current, remoteWaterMl.coerceAtLeast(0))
                upsertWaterIntake(conn, dateIso, next)
                next
            }
            hydrationVersion.update { it + 1L }
            resolved
        }

    override suspend fun clearWaterIntake() {
        mutex.withLock {
            val conn = getOrCreateConnection()
            conn.inTransaction {
                conn.execSQL("DELETE FROM daily_hydration")
            }
            hydrationVersion.update { it + 1L }
        }
    }

    override fun observeDailySummaries(): Flow<List<DailySummaryEntity>> =
        summariesVersion.map { getDailySummaries() }

    override suspend fun getDailySummaries(): List<DailySummaryEntity> =
        mutex.withLock {
            queryDailySummaries(getOrCreateConnection())
        }

    override suspend fun replaceDailySummariesInRange(
        fromDateIso: String,
        toDateIso: String,
        summaries: List<DailySummaryEntity>
    ) {
        mutex.withLock {
            val conn = getOrCreateConnection()
            conn.inTransaction {
                conn.useStatement(
                    "DELETE FROM daily_summaries WHERE date_iso >= ? AND date_iso <= ?"
                ) { stmt ->
                    stmt.bindText(1, fromDateIso)
                    stmt.bindText(2, toDateIso)
                    stmt.step()
                }
                conn.useStatement(
                    """
                    INSERT OR REPLACE INTO daily_summaries (
                        date_iso, meal_count, total_calories, last_meal_preview
                    ) VALUES (?, ?, ?, ?)
                    """.trimIndent()
                ) { stmt ->
                    summaries.forEach { summary ->
                        stmt.reset()
                        stmt.bindText(1, summary.dateIso)
                        stmt.bindInt(2, summary.mealCount)
                        stmt.bindInt(3, summary.totalCalories)
                        stmt.bindNullableText(4, summary.lastMealPreview)
                        stmt.step()
                    }
                }
            }
            summariesVersion.update { it + 1L }
        }
    }

    override suspend fun clearDailySummaries() {
        mutex.withLock {
            val conn = getOrCreateConnection()
            conn.inTransaction {
                conn.execSQL("DELETE FROM daily_summaries")
            }
            summariesVersion.update { it + 1L }
        }
    }

    override fun close() {
        connection?.close()
        connection = null
    }

    private fun getOrCreateConnection(): SQLiteConnection {
        connection?.let { return it }
        val opened = driver.open(dbPath)
        initSchema(opened)
        connection = opened
        return opened
    }

    private fun initSchema(conn: SQLiteConnection) {
        conn.execSQL("PRAGMA foreign_keys = ON")
        conn.execSQL(
            """
            CREATE TABLE IF NOT EXISTS meals (
                client_id TEXT PRIMARY KEY NOT NULL,
                server_id TEXT,
                timestamp_epoch_millis INTEGER NOT NULL,
                raw_input TEXT NOT NULL,
                opening_text TEXT NOT NULL,
                total_calories INTEGER NOT NULL,
                total_protein_grams REAL NOT NULL,
                total_carbs_grams REAL NOT NULL,
                total_fat_grams REAL NOT NULL,
                total_water_ml INTEGER NOT NULL,
                coach_tip TEXT NOT NULL,
                note TEXT,
                source TEXT NOT NULL,
                sync_status TEXT NOT NULL,
                local_revision INTEGER NOT NULL
            )
            """.trimIndent()
        )
        conn.execSQL(
            """
            CREATE TABLE IF NOT EXISTS meal_items (
                meal_client_id TEXT NOT NULL,
                item_order INTEGER NOT NULL,
                id TEXT NOT NULL,
                name TEXT NOT NULL,
                emoji TEXT NOT NULL,
                portion_description TEXT NOT NULL,
                grams INTEGER NOT NULL,
                calories INTEGER NOT NULL,
                protein_grams REAL NOT NULL,
                carbs_grams REAL NOT NULL,
                fat_grams REAL NOT NULL,
                water_ml INTEGER NOT NULL,
                PRIMARY KEY (meal_client_id, item_order),
                FOREIGN KEY (meal_client_id) REFERENCES meals(client_id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        conn.execSQL(
            """
            CREATE TABLE IF NOT EXISTS meal_chat_interactions (
                meal_client_id TEXT NOT NULL,
                interaction_order INTEGER NOT NULL,
                id TEXT NOT NULL,
                raw_input TEXT NOT NULL,
                opening_text TEXT NOT NULL,
                timestamp_epoch_millis INTEGER NOT NULL,
                PRIMARY KEY (meal_client_id, interaction_order),
                FOREIGN KEY (meal_client_id) REFERENCES meals(client_id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        conn.execSQL(
            """
            CREATE TABLE IF NOT EXISTS daily_hydration (
                date_iso TEXT PRIMARY KEY NOT NULL,
                water_ml INTEGER NOT NULL
            )
            """.trimIndent()
        )
        conn.execSQL(
            """
            CREATE TABLE IF NOT EXISTS daily_summaries (
                date_iso TEXT PRIMARY KEY NOT NULL,
                meal_count INTEGER NOT NULL,
                total_calories INTEGER NOT NULL,
                last_meal_preview TEXT
            )
            """.trimIndent()
        )
        conn.execSQL("CREATE INDEX IF NOT EXISTS idx_meals_timestamp ON meals(timestamp_epoch_millis ASC)")
    }

    private fun queryAllMeals(conn: SQLiteConnection): List<MealEntity> {
        val itemsByMeal = mutableMapOf<String, MutableList<MealItemEntity>>()
        conn.useStatement(
            """
            SELECT meal_client_id, id, name, emoji, portion_description,
                   grams, calories, protein_grams, carbs_grams, fat_grams, water_ml
            FROM meal_items
            ORDER BY meal_client_id ASC, item_order ASC
            """.trimIndent()
        ) { stmt ->
            while (stmt.step()) {
                val mealClientId = stmt.getText(0)
                val item = MealItemEntity(
                    id = stmt.getText(1),
                    name = stmt.getText(2),
                    emoji = stmt.getText(3),
                    portionDescription = stmt.getText(4),
                    grams = stmt.getInt(5),
                    calories = stmt.getInt(6),
                    proteinGrams = stmt.getDouble(7),
                    carbsGrams = stmt.getDouble(8),
                    fatGrams = stmt.getDouble(9),
                    waterMl = stmt.getInt(10)
                )
                itemsByMeal.getOrPut(mealClientId) { mutableListOf() }.add(item)
            }
        }

        val interactionsByMeal = mutableMapOf<String, MutableList<MealChatInteractionEntity>>()
        conn.useStatement(
            """
            SELECT meal_client_id, id, raw_input, opening_text, timestamp_epoch_millis
            FROM meal_chat_interactions
            ORDER BY meal_client_id ASC, interaction_order ASC
            """.trimIndent()
        ) { stmt ->
            while (stmt.step()) {
                val mealClientId = stmt.getText(0)
                val interaction = MealChatInteractionEntity(
                    id = stmt.getText(1),
                    rawInput = stmt.getText(2),
                    openingText = stmt.getText(3),
                    timestampEpochMillis = stmt.getLong(4)
                )
                interactionsByMeal.getOrPut(mealClientId) { mutableListOf() }.add(interaction)
            }
        }

        val meals = mutableListOf<MealEntity>()
        conn.useStatement(
            """
            SELECT client_id, server_id, timestamp_epoch_millis, raw_input, opening_text,
                   total_calories, total_protein_grams, total_carbs_grams, total_fat_grams,
                   total_water_ml, coach_tip, note, source, sync_status, local_revision
            FROM meals
            ORDER BY timestamp_epoch_millis ASC, rowid ASC
            """.trimIndent()
        ) { stmt ->
            while (stmt.step()) {
                val clientId = stmt.getText(0)
                val rawInput = stmt.getText(3)
                val openingText = stmt.getText(4)
                val timestampEpochMillis = stmt.getLong(2)
                val chatInteractions = interactionsByMeal[clientId]?.takeIf { it.isNotEmpty() }
                    ?: listOf(
                        MealChatInteractionEntity(
                            id = "init_$clientId",
                            rawInput = rawInput,
                            openingText = openingText,
                            timestampEpochMillis = timestampEpochMillis
                        )
                    )

                meals.add(
                    MealEntity(
                        clientId = clientId,
                        serverId = stmt.getNullableText(1),
                        timestampEpochMillis = timestampEpochMillis,
                        rawInput = rawInput,
                        openingText = openingText,
                        items = itemsByMeal[clientId].orEmpty(),
                        totalCalories = stmt.getInt(5),
                        totalProteinGrams = stmt.getDouble(6),
                        totalCarbsGrams = stmt.getDouble(7),
                        totalFatGrams = stmt.getDouble(8),
                        totalWaterMl = stmt.getInt(9),
                        coachTip = stmt.getText(10),
                        note = stmt.getNullableText(11),
                        source = stmt.getText(12),
                        syncStatus = stmt.getText(13),
                        localRevision = stmt.getLong(14),
                        chatInteractions = chatInteractions
                    )
                )
            }
        }
        return meals
    }

    private fun queryMealByClientId(conn: SQLiteConnection, clientId: String): MealEntity? {
        val items = mutableListOf<MealItemEntity>()
        conn.useStatement(
            """
            SELECT id, name, emoji, portion_description,
                   grams, calories, protein_grams, carbs_grams, fat_grams, water_ml
            FROM meal_items
            WHERE meal_client_id = ?
            ORDER BY item_order ASC
            """.trimIndent()
        ) { stmt ->
            stmt.bindText(1, clientId)
            while (stmt.step()) {
                items.add(
                    MealItemEntity(
                        id = stmt.getText(0),
                        name = stmt.getText(1),
                        emoji = stmt.getText(2),
                        portionDescription = stmt.getText(3),
                        grams = stmt.getInt(4),
                        calories = stmt.getInt(5),
                        proteinGrams = stmt.getDouble(6),
                        carbsGrams = stmt.getDouble(7),
                        fatGrams = stmt.getDouble(8),
                        waterMl = stmt.getInt(9)
                    )
                )
            }
        }

        val interactions = mutableListOf<MealChatInteractionEntity>()
        conn.useStatement(
            """
            SELECT id, raw_input, opening_text, timestamp_epoch_millis
            FROM meal_chat_interactions
            WHERE meal_client_id = ?
            ORDER BY interaction_order ASC
            """.trimIndent()
        ) { stmt ->
            stmt.bindText(1, clientId)
            while (stmt.step()) {
                interactions.add(
                    MealChatInteractionEntity(
                        id = stmt.getText(0),
                        rawInput = stmt.getText(1),
                        openingText = stmt.getText(2),
                        timestampEpochMillis = stmt.getLong(3)
                    )
                )
            }
        }

        return conn.useStatement(
            """
            SELECT client_id, server_id, timestamp_epoch_millis, raw_input, opening_text,
                   total_calories, total_protein_grams, total_carbs_grams, total_fat_grams,
                   total_water_ml, coach_tip, note, source, sync_status, local_revision
            FROM meals
            WHERE client_id = ?
            """.trimIndent()
        ) { stmt ->
            stmt.bindText(1, clientId)
            if (!stmt.step()) {
                null
            } else {
                val rawInput = stmt.getText(3)
                val openingText = stmt.getText(4)
                val timestampEpochMillis = stmt.getLong(2)
                val chatInteractions = interactions.takeIf { it.isNotEmpty() }
                    ?: listOf(
                        MealChatInteractionEntity(
                            id = "init_$clientId",
                            rawInput = rawInput,
                            openingText = openingText,
                            timestampEpochMillis = timestampEpochMillis
                        )
                    )

                MealEntity(
                    clientId = stmt.getText(0),
                    serverId = stmt.getNullableText(1),
                    timestampEpochMillis = timestampEpochMillis,
                    rawInput = rawInput,
                    openingText = openingText,
                    items = items,
                    totalCalories = stmt.getInt(5),
                    totalProteinGrams = stmt.getDouble(6),
                    totalCarbsGrams = stmt.getDouble(7),
                    totalFatGrams = stmt.getDouble(8),
                    totalWaterMl = stmt.getInt(9),
                    coachTip = stmt.getText(10),
                    note = stmt.getNullableText(11),
                    source = stmt.getText(12),
                    syncStatus = stmt.getText(13),
                    localRevision = stmt.getLong(14),
                    chatInteractions = chatInteractions
                )
            }
        }
    }

    private fun insertOrReplaceMeal(conn: SQLiteConnection, meal: MealEntity) {
        conn.useStatement("DELETE FROM meal_items WHERE meal_client_id = ?") { stmt ->
            stmt.bindText(1, meal.clientId)
            stmt.step()
        }
        conn.useStatement("DELETE FROM meal_chat_interactions WHERE meal_client_id = ?") { stmt ->
            stmt.bindText(1, meal.clientId)
            stmt.step()
        }
        conn.useStatement(
            """
            INSERT OR REPLACE INTO meals (
                client_id, server_id, timestamp_epoch_millis, raw_input, opening_text,
                total_calories, total_protein_grams, total_carbs_grams, total_fat_grams,
                total_water_ml, coach_tip, note, source, sync_status, local_revision
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent()
        ) { stmt ->
            stmt.bindText(1, meal.clientId)
            stmt.bindNullableText(2, meal.serverId)
            stmt.bindLong(3, meal.timestampEpochMillis)
            stmt.bindText(4, meal.rawInput)
            stmt.bindText(5, meal.openingText)
            stmt.bindInt(6, meal.totalCalories)
            stmt.bindDouble(7, meal.totalProteinGrams)
            stmt.bindDouble(8, meal.totalCarbsGrams)
            stmt.bindDouble(9, meal.totalFatGrams)
            stmt.bindInt(10, meal.totalWaterMl)
            stmt.bindText(11, meal.coachTip)
            stmt.bindNullableText(12, meal.note)
            stmt.bindText(13, meal.source)
            stmt.bindText(14, meal.syncStatus)
            stmt.bindLong(15, meal.localRevision)
            stmt.step()
        }
        conn.useStatement(
            """
            INSERT INTO meal_items (
                meal_client_id, item_order, id, name, emoji, portion_description,
                grams, calories, protein_grams, carbs_grams, fat_grams, water_ml
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent()
        ) { stmt ->
            meal.items.forEachIndexed { index, item ->
                stmt.reset()
                stmt.bindText(1, meal.clientId)
                stmt.bindInt(2, index)
                stmt.bindText(3, item.id)
                stmt.bindText(4, item.name)
                stmt.bindText(5, item.emoji)
                stmt.bindText(6, item.portionDescription)
                stmt.bindInt(7, item.grams)
                stmt.bindInt(8, item.calories)
                stmt.bindDouble(9, item.proteinGrams)
                stmt.bindDouble(10, item.carbsGrams)
                stmt.bindDouble(11, item.fatGrams)
                stmt.bindInt(12, item.waterMl)
                stmt.step()
            }
        }
        val interactions = meal.chatInteractions.ifEmpty {
            listOf(
                MealChatInteractionEntity(
                    id = "init_${meal.clientId}",
                    rawInput = meal.rawInput,
                    openingText = meal.openingText,
                    timestampEpochMillis = meal.timestampEpochMillis
                )
            )
        }
        conn.useStatement(
            """
            INSERT INTO meal_chat_interactions (
                meal_client_id, interaction_order, id, raw_input, opening_text, timestamp_epoch_millis
            ) VALUES (?, ?, ?, ?, ?, ?)
            """.trimIndent()
        ) { stmt ->
            interactions.forEachIndexed { index, interaction ->
                stmt.reset()
                stmt.bindText(1, meal.clientId)
                stmt.bindInt(2, index)
                stmt.bindText(3, interaction.id)
                stmt.bindText(4, interaction.rawInput)
                stmt.bindText(5, interaction.openingText)
                stmt.bindLong(6, interaction.timestampEpochMillis)
                stmt.step()
            }
        }
    }

    private fun queryWaterIntakeMap(conn: SQLiteConnection): Map<String, Int> {
        val result = mutableMapOf<String, Int>()
        conn.useStatement("SELECT date_iso, water_ml FROM daily_hydration") { stmt ->
            while (stmt.step()) {
                result[stmt.getText(0)] = stmt.getInt(1)
            }
        }
        return result
    }

    private fun queryWaterIntakeForDate(conn: SQLiteConnection, dateIso: String): Int =
        conn.useStatement("SELECT water_ml FROM daily_hydration WHERE date_iso = ?") { stmt ->
            stmt.bindText(1, dateIso)
            if (stmt.step()) stmt.getInt(0) else 0
        }

    private fun upsertWaterIntake(conn: SQLiteConnection, dateIso: String, waterMl: Int) {
        conn.useStatement(
            "INSERT OR REPLACE INTO daily_hydration (date_iso, water_ml) VALUES (?, ?)"
        ) { stmt ->
            stmt.bindText(1, dateIso)
            stmt.bindInt(2, waterMl)
            stmt.step()
        }
    }

    private fun queryDailySummaries(conn: SQLiteConnection): List<DailySummaryEntity> {
        val result = mutableListOf<DailySummaryEntity>()
        conn.useStatement(
            """
            SELECT date_iso, meal_count, total_calories, last_meal_preview
            FROM daily_summaries
            ORDER BY date_iso DESC
            """.trimIndent()
        ) { stmt ->
            while (stmt.step()) {
                result.add(
                    DailySummaryEntity(
                        dateIso = stmt.getText(0),
                        mealCount = stmt.getInt(1),
                        totalCalories = stmt.getInt(2),
                        lastMealPreview = stmt.getNullableText(3)
                    )
                )
            }
        }
        return result
    }
}

private inline fun <T> SQLiteConnection.inTransaction(block: (SQLiteConnection) -> T): T {
    execSQL("BEGIN IMMEDIATE TRANSACTION")
    try {
        val result = block(this)
        execSQL("COMMIT")
        return result
    } catch (t: Throwable) {
        runCatching { execSQL("ROLLBACK") }
        throw t
    }
}

private inline fun <T> SQLiteConnection.useStatement(
    sql: String,
    block: (SQLiteStatement) -> T
): T {
    val stmt = prepare(sql)
    try {
        return block(stmt)
    } finally {
        stmt.close()
    }
}

private fun SQLiteStatement.bindNullableText(index: Int, value: String?) {
    if (value == null) {
        bindNull(index)
    } else {
        bindText(index, value)
    }
}

private fun SQLiteStatement.getNullableText(index: Int): String? =
    if (isNull(index)) null else getText(index)
