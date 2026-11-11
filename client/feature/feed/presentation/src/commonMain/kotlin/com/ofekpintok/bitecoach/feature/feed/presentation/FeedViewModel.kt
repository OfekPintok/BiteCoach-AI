package com.ofekpintok.bitecoach.feature.feed.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.CurrentDateProvider
import com.ofekpintok.bitecoach.core.common.DefaultCurrentDateProvider
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.core.model.MacroNutrients
import com.ofekpintok.bitecoach.core.model.MealSlot
import com.ofekpintok.bitecoach.feature.feed.domain.ActiveParseSession
import com.ofekpintok.bitecoach.feature.feed.domain.AddMealNoteUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.AddWaterGlassUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.DeleteMealUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.GroupMealsBySlotUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.LocalDateUtils
import com.ofekpintok.bitecoach.feature.feed.domain.Meal
import com.ofekpintok.bitecoach.feature.feed.domain.MealItem
import com.ofekpintok.bitecoach.feature.feed.domain.ObserveDailyLogUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.ObserveHudUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.ParseAndLogMealUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.RefreshDailyLogUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.RescaleMealItemUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.RetrySyncUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.SyncStatus
import com.ofekpintok.bitecoach.feature.feed.domain.UpdateMealPortionsUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
public class FeedViewModel(
    private val observeDailyLogUseCase: ObserveDailyLogUseCase,
    private val refreshDailyLogUseCase: RefreshDailyLogUseCase,
    private val observeHudUseCase: ObserveHudUseCase,
    private val parseAndLogMealUseCase: ParseAndLogMealUseCase,
    private val rescaleMealItemUseCase: RescaleMealItemUseCase,
    private val updateMealPortionsUseCase: UpdateMealPortionsUseCase,
    private val addMealNoteUseCase: AddMealNoteUseCase,
    private val addWaterGlassUseCase: AddWaterGlassUseCase,
    private val retrySyncUseCase: RetrySyncUseCase,
    private val groupMealsBySlotUseCase: GroupMealsBySlotUseCase,
    private val clockProvider: ClockProvider,
    private val timeZoneProvider: TimeZoneProvider,
    private val currentDateProvider: CurrentDateProvider = DefaultCurrentDateProvider(clockProvider, timeZoneProvider),
    private val deleteMealUseCase: DeleteMealUseCase? = null,
    dateIso: String? = null
) : ViewModel() {

    private data class TransientState(
        val inputText: String = "",
        val isRefreshing: Boolean = false,
        val editSheetMeal: Meal? = null,
        val editSheetBaselineItems: Map<String, MealItem> = emptyMap(),
        val editSheetDraftInputs: Map<String, String> = emptyMap(),
        val editSheetDeletedItemIds: Set<String> = emptySet(),
        val isSavingEditPortions: Boolean = false,
        val noteSheet: AddNoteSheetUiState? = null
    )

    private val parsedExplicitDate: LocalDate? = dateIso?.takeIf { it.isNotBlank() }?.let {
        runCatching { LocalDate.parse(it) }.getOrNull()
    }

    private val initialMode: FeedMode = if (parsedExplicitDate != null) {
        FeedMode.ReadOnly(parsedExplicitDate)
    } else {
        FeedMode.Live(currentDateProvider.currentDate())
    }

    private val _mode = MutableStateFlow(initialMode)

    public val mode: FeedMode
        get() = _mode.value

    private val modeFlow: Flow<FeedMode> = _mode.asStateFlow()

    private val transient = MutableStateFlow(TransientState())
    private val latestMeals = MutableStateFlow<List<Meal>>(emptyList())

    private val _effects = Channel<FeedEffect>(Channel.BUFFERED)
    public val effects: Flow<FeedEffect> = _effects.receiveAsFlow()

    public val uiState: StateFlow<FeedUiState> = modeFlow
        .flatMapLatest { currentMode ->
            combine(
                observeHudUseCase(currentMode.date),
                observeDailyLogUseCase(currentMode.date),
                parseAndLogMealUseCase.activeParseSession,
                transient
            ) { hudSnapshot, dailyLog, activeSession, t ->
                latestMeals.value = dailyLog.meals
                val hudUi = NutritionHudUi.fromDomain(hudSnapshot, currentMode.date)
                val inFlightParse = if (currentMode.isReadOnly) {
                    InFlightParseState.Idle
                } else {
                    when (activeSession) {
                        ActiveParseSession.Idle -> InFlightParseState.Idle
                        is ActiveParseSession.Parsing -> InFlightParseState.Parsing(
                            rawInput = activeSession.rawInput,
                            statusMessage = activeSession.statusMessage
                        )
                        is ActiveParseSession.Error -> InFlightParseState.Error(
                            rawInput = activeSession.rawInput,
                            errorMessage = activeSession.errorMessage
                        )
                    }
                }
                val slottedMeals = groupMealsBySlotUseCase(dailyLog.meals)
                val tz = timeZoneProvider.currentTimeZone()
                val activeSlot = if (!currentMode.isReadOnly) {
                    val currentHour = com.ofekpintok.bitecoach.feature.feed.domain.LocalDateUtils.epochMillisToLocalHour(
                        clockProvider.nowEpochMillis(),
                        tz
                    )
                    MealSlot.fromLocalTime(currentHour)
                } else {
                    null
                }
                val timeline = FeedTimelineMapper.map(
                    slottedMeals = slottedMeals,
                    calorieGoal = hudUi.calorieGoal,
                    totalDailyCalories = hudUi.caloriesConsumed,
                    isToday = !currentMode.isReadOnly,
                    isReadOnly = currentMode.isReadOnly,
                    timeZone = tz,
                    totalDayWaterMl = hudUi.hydration.consumedMl,
                    waterGoalMl = hudUi.hydration.goalMl,
                    inFlightParse = inFlightParse,
                    activeSlot = activeSlot
                )
                val isSending = inFlightParse is InFlightParseState.Parsing
                val showEmptyState = dailyLog.meals.isEmpty() && inFlightParse is InFlightParseState.Idle
                val editSheetUi = t.editSheetMeal?.let { meal ->
                    buildEditPortionsSheetUi(
                        meal = meal,
                        baselineItemsById = t.editSheetBaselineItems,
                        draftInputs = t.editSheetDraftInputs,
                        deletedItemIds = t.editSheetDeletedItemIds,
                        isSaving = t.isSavingEditPortions
                    )
                }

                val state = FeedUiState(
                    isLoading = false,
                    isRefreshing = t.isRefreshing,
                    mode = currentMode,
                    hud = hudUi,
                    timeline = timeline,
                    showEmptyState = showEmptyState,
                    inputText = t.inputText,
                    isSending = isSending,
                    canSend = !currentMode.isReadOnly && !isSending && t.inputText.trim().isNotEmpty(),
                    editSheet = editSheetUi,
                    noteSheet = t.noteSheet
                )
                println("[FeedScrollDiag] FeedViewModel.uiState emit: isSending=$isSending, showEmptyState=$showEmptyState, timelineSize=${timeline.size}, lastKey=${timeline.lastOrNull()?.key}")
                state
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = FeedUiState.initial(initialMode)
        )

    init {
        refreshSilently()
        if (parsedExplicitDate == null) {
            viewModelScope.launch {
                parseAndLogMealUseCase.activeParseSession.collect { session ->
                    if (session is ActiveParseSession.Parsing) {
                        ensureTodayMode()
                    }
                }
            }
            viewModelScope.launch {
                parseAndLogMealUseCase.loggedMeals.collect { meal ->
                    ensureTodayMode()
                    _effects.trySend(FeedEffect.ScrollToBottom)
                }
            }
        } else {
            viewModelScope.launch {
                parseAndLogMealUseCase.loggedMeals.collect { meal ->
                    _effects.trySend(FeedEffect.ScrollToBottom)
                }
            }
        }
    }

    private fun ensureTodayMode(): Boolean {
        if (parsedExplicitDate != null) return false
        val today = currentDateProvider.currentDate()
        if (_mode.value.date != today) {
            _mode.value = FeedMode.Live(today)
            viewModelScope.launch {
                refreshDailyLogUseCase(today)
            }
            return true
        }
        return false
    }

    public fun onAction(action: FeedAction) {
        when (action) {
            is FeedAction.InputChanged -> {
                if (mode.isReadOnly) return
                transient.update { it.copy(inputText = action.text) }
            }
            FeedAction.SendMessage -> handleSendMessage()
            is FeedAction.RetryParse -> handleRetryParse(action.rawInput)
            FeedAction.DismissParseError -> {
                parseAndLogMealUseCase.dismissError()
            }
            FeedAction.AddWaterGlass -> handleAddWaterGlass()
            FeedAction.Refresh -> handleRefresh()
            is FeedAction.RetrySync -> handleRetrySync(action.mealClientId)
            is FeedAction.OpenEditPortions -> handleOpenEditPortions(action.mealClientId)
            is FeedAction.UpdatePortionGrams -> handleUpdatePortionGrams(action.itemId, action.gramsText)
            is FeedAction.StepPortionGrams -> handleStepPortionGrams(action.itemId, action.deltaGrams)
            is FeedAction.DeletePortionItem -> handleDeletePortionItem(action.itemId)
            FeedAction.SaveEditedPortions -> handleSaveEditedPortions()
            FeedAction.DismissEditPortions -> {
                transient.update {
                    it.copy(
                        editSheetMeal = null,
                        editSheetBaselineItems = emptyMap(),
                        editSheetDraftInputs = emptyMap(),
                        editSheetDeletedItemIds = emptySet(),
                        isSavingEditPortions = false
                    )
                }
            }
            is FeedAction.OpenAddNote -> handleOpenAddNote(action.mealClientId)
            is FeedAction.NoteTextChanged -> handleNoteTextChanged(action.text)
            FeedAction.SaveMealNote -> handleSaveMealNote()
            FeedAction.DismissAddNote -> {
                transient.update { it.copy(noteSheet = null) }
            }
        }
    }

    private fun handleSendMessage() {
        if (mode.isReadOnly) return
        val rawText = transient.value.inputText.trim()
        if (rawText.isEmpty() || parseAndLogMealUseCase.activeParseSession.value is ActiveParseSession.Parsing) return

        ensureTodayMode()
        transient.update { it.copy(inputText = "") }
        executeStreamParse(rawText)
    }

    private fun handleRetryParse(rawInput: String) {
        if (mode.isReadOnly) return
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return

        ensureTodayMode()
        executeStreamParse(trimmed)
    }

    private fun executeStreamParse(rawText: String) {
        viewModelScope.launch {
            parseAndLogMealUseCase.stream(rawText, isReadOnly = mode.isReadOnly).collect()
        }
    }

    private fun handleAddWaterGlass() {
        if (mode.isReadOnly) return
        ensureTodayMode()
        viewModelScope.launch {
            addWaterGlassUseCase(date = mode.date, isReadOnly = mode.isReadOnly).onFailure { err ->
                _effects.trySend(FeedEffect.ShowSnackbar(err.message ?: "Failed to log water glass."))
            }
        }
    }

    private fun handleRefresh() {
        viewModelScope.launch {
            transient.update { it.copy(isRefreshing = true) }
            ensureTodayMode()
            refreshDailyLogUseCase(mode.date)
                .onFailure { err ->
                    _effects.trySend(FeedEffect.ShowSnackbar(err.message ?: "Failed to refresh feed."))
                }
            transient.update { it.copy(isRefreshing = false) }
        }
    }

    private fun refreshSilently() {
        viewModelScope.launch {
            refreshDailyLogUseCase(mode.date)
        }
    }

    private fun handleRetrySync(mealClientId: String) {
        viewModelScope.launch {
            val tz = timeZoneProvider.currentTimeZone()
            val targetMeal = latestMeals.value.firstOrNull { it.clientId == mealClientId }
            val targetSlot = targetMeal?.let {
                val hour = com.ofekpintok.bitecoach.feature.feed.domain.LocalDateUtils.epochMillisToLocalHour(it.timestampEpochMillis, tz)
                MealSlot.fromLocalTime(hour)
            }

            val mealsToSync = if (targetSlot != null) {
                latestMeals.value.filter { meal ->
                    val hour = com.ofekpintok.bitecoach.feature.feed.domain.LocalDateUtils.epochMillisToLocalHour(meal.timestampEpochMillis, tz)
                    MealSlot.fromLocalTime(hour) == targetSlot && meal.syncStatus != SyncStatus.SYNCED
                }.ifEmpty { listOfNotNull(targetMeal) }
            } else {
                listOfNotNull(targetMeal)
            }

            var anyFailure = false
            var lastErrorMessage: String? = null
            for (meal in mealsToSync) {
                retrySyncUseCase(meal.clientId).onFailure { err ->
                    anyFailure = true
                    lastErrorMessage = err.message
                }
            }
            if (anyFailure) {
                _effects.trySend(FeedEffect.ShowSnackbar(lastErrorMessage ?: "Sync failed. Will retry when online."))
            }
        }
    }

    private fun handleOpenEditPortions(mealClientId: String) {
        if (mode.isReadOnly) return
        val meal = latestMeals.value.firstOrNull { it.clientId == mealClientId } ?: return
        val baselineItems = meal.items.associateBy { it.id }
        val initialInputs = meal.items.associate { it.id to it.grams.toString() }
        transient.update {
            it.copy(
                editSheetMeal = meal,
                editSheetBaselineItems = baselineItems,
                editSheetDraftInputs = initialInputs,
                editSheetDeletedItemIds = emptySet(),
                isSavingEditPortions = false
            )
        }
    }

    private fun handleDeletePortionItem(itemId: String) {
        if (mode.isReadOnly) return
        val state = transient.value
        val meal = state.editSheetMeal ?: return
        val nextDeleted = state.editSheetDeletedItemIds + itemId
        val remaining = meal.items.filter { it.id !in nextDeleted }
        if (remaining.isEmpty()) {
            viewModelScope.launch {
                val deleteResult = deleteMealUseCase?.invoke(meal.clientId, isReadOnly = mode.isReadOnly)
                    ?: Result.success(Unit)
                deleteResult.fold(
                    onSuccess = {
                        transient.update {
                            it.copy(
                                editSheetMeal = null,
                                editSheetBaselineItems = emptyMap(),
                                editSheetDraftInputs = emptyMap(),
                                editSheetDeletedItemIds = emptySet(),
                                isSavingEditPortions = false
                            )
                        }
                    },
                    onFailure = { err ->
                        _effects.trySend(FeedEffect.ShowSnackbar(err.message ?: "Failed to delete meal."))
                    }
                )
            }
        } else {
            transient.update {
                it.copy(editSheetDeletedItemIds = nextDeleted)
            }
        }
    }

    private fun handleUpdatePortionGrams(itemId: String, gramsText: String) {
        if (mode.isReadOnly) return
        val digitsOnly = gramsText.filter { it.isDigit() }.take(5)
        transient.update { state ->
            if (state.editSheetMeal == null) return@update state
            state.copy(
                editSheetDraftInputs = state.editSheetDraftInputs + (itemId to digitsOnly)
            )
        }
    }

    private fun handleStepPortionGrams(itemId: String, deltaGrams: Int) {
        if (mode.isReadOnly) return
        transient.update { state ->
            val meal = state.editSheetMeal ?: return@update state
            val currentItem = meal.items.firstOrNull { it.id == itemId } ?: return@update state
            val currentGrams = state.editSheetDraftInputs[itemId]?.toIntOrNull() ?: currentItem.grams
            val nextGrams = (currentGrams + deltaGrams).coerceAtLeast(5)
            state.copy(
                editSheetDraftInputs = state.editSheetDraftInputs + (itemId to nextGrams.toString())
            )
        }
    }

    private fun handleSaveEditedPortions() {
        if (mode.isReadOnly) return
        val state = transient.value
        val meal = state.editSheetMeal ?: return
        val remainingItems = meal.items.filter { it.id !in state.editSheetDeletedItemIds }
        if (remainingItems.isEmpty()) {
            viewModelScope.launch {
                val deleteResult = deleteMealUseCase?.invoke(meal.clientId, isReadOnly = mode.isReadOnly)
                    ?: Result.success(Unit)
                deleteResult.fold(
                    onSuccess = {
                        transient.update {
                            it.copy(
                                editSheetMeal = null,
                                editSheetBaselineItems = emptyMap(),
                                editSheetDraftInputs = emptyMap(),
                                editSheetDeletedItemIds = emptySet(),
                                isSavingEditPortions = false
                            )
                        }
                    },
                    onFailure = { err ->
                        _effects.trySend(FeedEffect.ShowSnackbar(err.message ?: "Failed to delete meal."))
                    }
                )
            }
            return
        }

        val gramsByItemId = mutableMapOf<String, Int>()
        for (item in remainingItems) {
            val parsed = state.editSheetDraftInputs[item.id]?.toIntOrNull()
            if (parsed == null || parsed <= 0) {
                return
            }
            gramsByItemId[item.id] = parsed
        }

        viewModelScope.launch {
            transient.update { it.copy(isSavingEditPortions = true) }
            updateMealPortionsUseCase(
                clientId = meal.clientId,
                gramsByItemId = gramsByItemId,
                baselineItemsById = state.editSheetBaselineItems,
                deletedItemIds = state.editSheetDeletedItemIds,
                isReadOnly = mode.isReadOnly
            ).fold(
                onSuccess = {
                    transient.update {
                        it.copy(
                            editSheetMeal = null,
                            editSheetBaselineItems = emptyMap(),
                            editSheetDraftInputs = emptyMap(),
                            editSheetDeletedItemIds = emptySet(),
                            isSavingEditPortions = false
                        )
                    }
                },
                onFailure = { err ->
                    transient.update { it.copy(isSavingEditPortions = false) }
                    _effects.trySend(FeedEffect.ShowSnackbar(err.message ?: "Failed to update portions."))
                }
            )
        }
    }

    private fun handleOpenAddNote(mealClientId: String) {
        if (mode.isReadOnly) return
        val meal = latestMeals.value.firstOrNull { it.clientId == mealClientId } ?: return
        transient.update {
            it.copy(
                noteSheet = AddNoteSheetUiState(
                    mealClientId = meal.clientId,
                    noteText = meal.note.orEmpty()
                )
            )
        }
    }

    private fun handleNoteTextChanged(text: String) {
        if (mode.isReadOnly) return
        transient.update { state ->
            val sheet = state.noteSheet ?: return@update state
            val err = if (text.trim().length > AddMealNoteUseCase.MAX_NOTE_LENGTH) {
                "Note cannot exceed ${AddMealNoteUseCase.MAX_NOTE_LENGTH} characters."
            } else {
                null
            }
            state.copy(
                noteSheet = sheet.copy(
                    noteText = text,
                    errorMessage = err
                )
            )
        }
    }

    private fun handleSaveMealNote() {
        if (mode.isReadOnly) return
        val sheet = transient.value.noteSheet ?: return
        if (sheet.errorMessage != null) return

        viewModelScope.launch {
            transient.update { it.copy(noteSheet = sheet.copy(isSaving = true)) }
            addMealNoteUseCase(
                clientId = sheet.mealClientId,
                note = sheet.noteText,
                isReadOnly = mode.isReadOnly
            ).fold(
                onSuccess = {
                    transient.update { it.copy(noteSheet = null) }
                },
                onFailure = { err ->
                    transient.update {
                        it.copy(
                            noteSheet = sheet.copy(
                                isSaving = false,
                                errorMessage = err.message
                            )
                        )
                    }
                }
            )
        }
    }

    private fun buildEditPortionsSheetUi(
        meal: Meal,
        baselineItemsById: Map<String, MealItem>,
        draftInputs: Map<String, String>,
        deletedItemIds: Set<String>,
        isSaving: Boolean
    ): EditPortionsSheetUiState {
        var allValid = true
        val remainingItems = meal.items.filter { it.id !in deletedItemIds }
        val itemUis = remainingItems.map { item ->
            val rawInput = draftInputs[item.id] ?: item.grams.toString()
            val parsedGrams = rawInput.toIntOrNull()
            if (parsedGrams == null || parsedGrams <= 0) {
                allValid = false
            }
            val baseline = baselineItemsById[item.id] ?: item
            val previewItem = if (parsedGrams != null && parsedGrams > 0) {
                rescaleMealItemUseCase(
                    item = item,
                    newGrams = parsedGrams,
                    baselineGrams = baseline.grams,
                    baselineMacros = baseline.macros
                ).getOrDefault(item)
            } else {
                item
            }
            EditPortionItemUi(
                id = item.id,
                name = item.name,
                emoji = item.emoji,
                grams = parsedGrams ?: 0,
                gramsInput = rawInput,
                previewMacros = previewItem.macros
            )
        }
        val previewTotals = itemUis.fold(MacroNutrients.ZERO) { acc, itemUi ->
            acc + itemUi.previewMacros
        }
        return EditPortionsSheetUiState(
            mealClientId = meal.clientId,
            items = itemUis,
            previewTotals = previewTotals,
            isValid = allValid && itemUis.isNotEmpty(),
            isSaving = isSaving
        )
    }
}

