package com.travelpilot.app.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.travelpilot.app.data.local.EtiquetteProgressEntity
import com.travelpilot.app.data.model.EtiquetteAiFollowUpReply
import com.travelpilot.app.data.model.EtiquetteBadgeSpec
import com.travelpilot.app.data.model.EtiquetteCatalog
import com.travelpilot.app.data.model.EtiquetteChoice
import com.travelpilot.app.data.model.EtiquetteScenario
import com.travelpilot.app.data.model.PixelInteractiveObject
import com.travelpilot.app.data.model.PixelTownNpc
import com.travelpilot.app.data.model.PixelWalkCatalog
import com.travelpilot.app.data.model.PixelWalkGuideReply
import com.travelpilot.app.data.model.PixelWalkRoom
import com.travelpilot.app.data.repository.AiRepository
import com.travelpilot.app.data.repository.PlaceRecommendationRepository
import com.travelpilot.app.data.repository.TravelRepository
import com.travelpilot.app.ui.components.Pixel3dCamera
import com.travelpilot.app.ui.components.WalkRenderMode
import com.travelpilot.app.ui.state.UiState
import com.travelpilot.app.util.CozyPixelSoundPlayer
import com.travelpilot.app.util.CozySoundEffect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

enum class TravelerFacing {
    UP, DOWN, LEFT, RIGHT
}

data class PixelTravelerState(
    val xFraction: Float = 0.44f,
    val yFraction: Float = 0.80f,
    val facing: TravelerFacing = TravelerFacing.UP,
    val isWalking: Boolean = false,
    val stepToggle: Boolean = false,
    val targetX: Float? = null,
    val targetY: Float? = null,
    val nearbyObjectId: String? = null,
    val nearbyNpcId: String? = null
)

data class PixelWalkTripContext(
    val tripCity: String,
    val tripTitle: String,
    val existingStopTitles: List<String>,
    val weatherSummary: String?,
    val isLiveRaining: Boolean
)

sealed interface EtiquetteQuizModalState {
    data object Hidden : EtiquetteQuizModalState
    data class Presenting(val scenario: EtiquetteScenario) : EtiquetteQuizModalState
    data class Answered(
        val scenario: EtiquetteScenario,
        val selectedIndex: Int,
        val choice: EtiquetteChoice,
        val earnedPoints: Int,
        val unlockedBadgeNow: EtiquetteBadgeSpec?
    ) : EtiquetteQuizModalState
}

class PixelWalkViewModel(
    private val aiRepository: AiRepository,
    private val travelRepository: TravelRepository? = null,
    private val cloudSyncRepository: PlaceRecommendationRepository? = null
) : ViewModel() {

    private var guideJob: Job? = null
    private var walkJob: Job? = null
    private var deepAiJob: Job? = null
    private var stepAudioCounter = 0
    private var npcTalkCounter = 0

    // Session cache keyed by "(roomId, targetId, city, isRaining)" to avoid repeat Gemini quota usage
    private val aiReplyCache = mutableMapOf<String, PixelWalkGuideReply>()
    // Session cache for manual etiquette deep Q&A
    private val deepAiCache = mutableMapOf<String, EtiquetteAiFollowUpReply>()

    private val _selectedRoom = MutableStateFlow(PixelWalkRoom.RYOKAN)
    val selectedRoom: StateFlow<PixelWalkRoom> = _selectedRoom.asStateFlow()

    private val _activeObjectId = MutableStateFlow<String?>(null)
    val activeObjectId: StateFlow<String?> = _activeObjectId.asStateFlow()

    private val _activeNpcId = MutableStateFlow<String?>(null)
    val activeNpcId: StateFlow<String?> = _activeNpcId.asStateFlow()

    private val _pulseCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val pulseCounts: StateFlow<Map<String, Int>> = _pulseCounts.asStateFlow()

    private val _rainPreviewOverride = MutableStateFlow<Boolean?>(null)
    val rainPreviewOverride: StateFlow<Boolean?> = _rainPreviewOverride.asStateFlow()

    private val _soundMuted = MutableStateFlow(false)
    val soundMuted: StateFlow<Boolean> = _soundMuted.asStateFlow()

    private val _travelerState = MutableStateFlow(PixelTravelerState())
    val travelerState: StateFlow<PixelTravelerState> = _travelerState.asStateFlow()

    private val _immediateActionLine = MutableStateFlow<String?>(null)
    val immediateActionLine: StateFlow<String?> = _immediateActionLine.asStateFlow()

    private val _guideReplyState = MutableStateFlow<UiState<PixelWalkGuideReply>>(UiState.Idle)
    val guideReplyState: StateFlow<UiState<PixelWalkGuideReply>> = _guideReplyState.asStateFlow()

    private val _addedSpotMessage = MutableStateFlow<String?>(null)
    val addedSpotMessage: StateFlow<String?> = _addedSpotMessage.asStateFlow()

    private val _stampedObjectIds = MutableStateFlow<Set<String>>(emptySet())
    val stampedObjectIds: StateFlow<Set<String>> = _stampedObjectIds.asStateFlow()

    private val _justUnlockedStamp = MutableStateFlow<PixelInteractiveObject?>(null)
    val justUnlockedStamp: StateFlow<PixelInteractiveObject?> = _justUnlockedStamp.asStateFlow()

    // Cultural Etiquette Quiz & Mastery State
    private val _etiquetteProgressMap = MutableStateFlow<Map<String, EtiquetteProgressEntity>>(emptyMap())
    val etiquetteProgressMap: StateFlow<Map<String, EtiquetteProgressEntity>> = _etiquetteProgressMap.asStateFlow()

    private val _passedScenarioIds = MutableStateFlow<Set<String>>(emptySet())
    val passedScenarioIds: StateFlow<Set<String>> = _passedScenarioIds.asStateFlow()

    private val _totalMannerScore = MutableStateFlow(0)
    val totalMannerScore: StateFlow<Int> = _totalMannerScore.asStateFlow()

    private val _masteredRooms = MutableStateFlow<Set<PixelWalkRoom>>(emptySet())
    val masteredRooms: StateFlow<Set<PixelWalkRoom>> = _masteredRooms.asStateFlow()

    private val _newlyUnlockedBadge = MutableStateFlow<EtiquetteBadgeSpec?>(null)
    val newlyUnlockedBadge: StateFlow<EtiquetteBadgeSpec?> = _newlyUnlockedBadge.asStateFlow()

    private val _quizModalState = MutableStateFlow<EtiquetteQuizModalState>(EtiquetteQuizModalState.Hidden)
    val quizModalState: StateFlow<EtiquetteQuizModalState> = _quizModalState.asStateFlow()

    private val _deepAiState = MutableStateFlow<UiState<EtiquetteAiFollowUpReply>>(UiState.Idle)
    val deepAiState: StateFlow<UiState<EtiquetteAiFollowUpReply>> = _deepAiState.asStateFlow()

    // 6-Bit + 3D Diorama Engine & Interactive Camera State
    private val _renderMode = MutableStateFlow(WalkRenderMode.BIT6_3D)
    val renderMode: StateFlow<WalkRenderMode> = _renderMode.asStateFlow()

    private val _camera = MutableStateFlow(Pixel3dCamera())
    val camera: StateFlow<Pixel3dCamera> = _camera.asStateFlow()

    private var hasInitialized = false

    init {
        travelRepository?.let { repo ->
            viewModelScope.launch {
                repo.pixelWalkStamps.collect { rows ->
                    _stampedObjectIds.value = rows.map { it.objectId }.toSet()
                }
            }
            viewModelScope.launch {
                repo.etiquetteProgress.collect { rows ->
                    applyEtiquetteRows(rows.associateBy { it.scenarioId })
                }
            }
        }
    }

    fun syncCloudEtiquetteProgress() {
        val cloudRepo = cloudSyncRepository ?: return
        val localRepo = travelRepository ?: return
        viewModelScope.launch {
            cloudRepo.fetchEtiquetteProgressFromCloud().onSuccess { roomMap ->
                roomMap.forEach { (roomId, scenarioIds) ->
                    scenarioIds.forEach { scenarioId ->
                        val existing = _etiquetteProgressMap.value[scenarioId]
                        if (existing?.isPassed != true) {
                            localRepo.recordEtiquetteProgress(
                                scenarioId = scenarioId,
                                roomId = roomId,
                                isPassed = true,
                                bestScore = 20
                            )
                        }
                    }
                }
            }
        }
    }

    fun toggleSoundMuted() {
        _soundMuted.value = !_soundMuted.value
    }

    fun dismissJustUnlockedStamp() {
        _justUnlockedStamp.value = null
    }

    fun dismissNewlyUnlockedBadge() {
        _newlyUnlockedBadge.value = null
    }

    fun setRenderMode(mode: WalkRenderMode) {
        _renderMode.value = mode
    }

    fun cycleRenderMode() {
        _renderMode.value = _renderMode.value.next()
    }

    fun rotateCameraBy(deltaYawDeg: Float) {
        val current = _camera.value
        _camera.value = current.copy(
            yawDeg = (current.yawDeg + deltaYawDeg).coerceIn(-48f, 48f)
        )
    }

    fun tiltCameraBy(deltaPitchDeg: Float) {
        val current = _camera.value
        _camera.value = current.copy(
            pitchDeg = (current.pitchDeg + deltaPitchDeg).coerceIn(22f, 62f)
        )
    }

    fun toggleCameraTiltPreset() {
        val current = _camera.value
        val nextPitch = when {
            current.pitchDeg < 34f -> 38f
            current.pitchDeg < 50f -> 56f
            else -> 26f
        }
        _camera.value = current.copy(pitchDeg = nextPitch)
    }

    fun resetCamera() {
        _camera.value = Pixel3dCamera()
    }

    /**
     * Zero-AI initialization: serves immediate local village greeting so entering the screen uses 0 Gemini quota.
     */
    fun ensureInitialGreeting(context: PixelWalkTripContext) {
        if (hasInitialized) return
        hasInitialized = true
        val cur = _travelerState.value
        val (nearObj, nearNpc) = findClosestTargets(_selectedRoom.value, cur.xFraction, cur.yFraction)
        _travelerState.value = cur.copy(nearbyObjectId = nearObj, nearbyNpcId = nearNpc)
        val effectiveRain = _rainPreviewOverride.value ?: context.isLiveRaining
        serveCachedOrLocalGuide(
            room = _selectedRoom.value,
            tappedObject = null,
            activeNpc = null,
            context = context,
            isRaining = effectiveRain
        )
    }

    /**
     * Switches town room with 0 automatic Gemini calls; restores cached AI reply if available, else local RPG guide.
     */
    fun selectRoom(room: PixelWalkRoom, context: PixelWalkTripContext) {
        walkJob?.cancel()
        guideJob?.cancel()
        _selectedRoom.value = room
        _activeObjectId.value = null
        _activeNpcId.value = null
        _addedSpotMessage.value = null
        _justUnlockedStamp.value = null
        _immediateActionLine.value = "* [${room.fullTitle}] 공간에 입장했다! 문화 스탬프 4곳과 예절 퀴즈 3문제를 체험해 보세요."
        val spawnPos = when (room) {
            PixelWalkRoom.RYOKAN -> 0.44f to 0.82f
            PixelWalkRoom.ONSEN -> 0.44f to 0.82f
            PixelWalkRoom.NIGHT_IZAKAYA -> 0.42f to 0.80f
            PixelWalkRoom.AIRPORT -> 0.46f to 0.82f
            PixelWalkRoom.HOTEL -> 0.45f to 0.82f
            PixelWalkRoom.RESTAURANT -> 0.44f to 0.82f
        }
        val (nearObj, nearNpc) = findClosestTargets(room, spawnPos.first, spawnPos.second)
        _travelerState.value = PixelTravelerState(
            xFraction = spawnPos.first,
            yFraction = spawnPos.second,
            facing = TravelerFacing.UP,
            isWalking = false,
            stepToggle = false,
            targetX = null,
            targetY = null,
            nearbyObjectId = nearObj,
            nearbyNpcId = nearNpc
        )
        val effectiveRain = _rainPreviewOverride.value ?: context.isLiveRaining
        serveCachedOrLocalGuide(
            room = room,
            tappedObject = null,
            activeNpc = null,
            context = context,
            isRaining = effectiveRain
        )
    }

    /**
     * Moves the pixel traveler one step via D-Pad directional controls (◀ ▲ ▼ ▶).
     */
    fun moveByDpad(dx: Float, dy: Float) {
        walkJob?.cancel()
        val current = _travelerState.value
        val nextX = (current.xFraction + dx).coerceIn(MIN_WALK_X, MAX_WALK_X)
        val nextY = (current.yFraction + dy).coerceIn(MIN_WALK_Y, MAX_WALK_Y)
        val facing = resolveFacing(dx, dy, current.facing)
        val prevAlert = current.nearbyObjectId != null || current.nearbyNpcId != null
        val (nextNearbyObj, nextNearbyNpc) = findClosestTargets(_selectedRoom.value, nextX, nextY)
        val hasAlertNow = nextNearbyObj != null || nextNearbyNpc != null

        _travelerState.value = current.copy(
            xFraction = nextX,
            yFraction = nextY,
            facing = facing,
            isWalking = true,
            stepToggle = !current.stepToggle,
            targetX = null,
            targetY = null,
            nearbyObjectId = nextNearbyObj,
            nearbyNpcId = nextNearbyNpc
        )

        stepAudioCounter++
        if (stepAudioCounter % 2 == 1) {
            CozyPixelSoundPlayer.play(CozySoundEffect.FOOTSTEP, _soundMuted.value)
        }
        if (hasAlertNow && (!prevAlert || nextNearbyObj != current.nearbyObjectId || nextNearbyNpc != current.nearbyNpcId)) {
            CozyPixelSoundPlayer.play(CozySoundEffect.DISCOVER_ALERT, _soundMuted.value)
        }

        walkJob = viewModelScope.launch {
            delay(220L)
            _travelerState.value = _travelerState.value.copy(isWalking = false)
        }
    }

    /**
     * Smoothly walks the traveler toward any tapped location on the 3/4 diorama ground.
     */
    fun walkToPoint(targetXFraction: Float, targetYFraction: Float) {
        val clampedX = targetXFraction.coerceIn(MIN_WALK_X, MAX_WALK_X)
        val clampedY = targetYFraction.coerceIn(MIN_WALK_Y, MAX_WALK_Y)
        startSmoothWalk(clampedX, clampedY)
    }

    /**
     * Collects the object's stamp (persisted to Room) and opens instant local RPG dialog (0 Gemini quota used).
     */
    fun tapObject(obj: PixelInteractiveObject, context: PixelWalkTripContext) {
        guideJob?.cancel()
        _activeObjectId.value = obj.id
        _activeNpcId.value = null
        _addedSpotMessage.value = null
        val updated = _pulseCounts.value.toMutableMap()
        updated[obj.id] = (updated[obj.id] ?: 0) + 1
        _pulseCounts.value = updated
        _immediateActionLine.value = obj.actionSfx

        collectStamp(obj)

        val standX = obj.xFraction.coerceIn(MIN_WALK_X, MAX_WALK_X)
        val standY = (obj.yFraction + 0.08f).coerceIn(MIN_WALK_Y, MAX_WALK_Y)
        startSmoothWalk(standX, standY)

        val effectiveRain = _rainPreviewOverride.value ?: context.isLiveRaining
        serveCachedOrLocalGuide(
            room = obj.room,
            tappedObject = obj,
            activeNpc = null,
            context = context,
            isRaining = effectiveRain
        )
    }

    /**
     * Walks to the room's animated resident NPC and opens authentic cultural lore (0 Gemini quota used).
     */
    fun tapNpc(npc: PixelTownNpc, context: PixelWalkTripContext) {
        guideJob?.cancel()
        npcTalkCounter++
        _activeObjectId.value = null
        _activeNpcId.value = npc.id
        _addedSpotMessage.value = null
        _justUnlockedStamp.value = null

        val roomObjects = PixelWalkCatalog.objectsByRoom[npc.room].orEmpty()
        val roomStampCount = roomObjects.count { it.id in _stampedObjectIds.value }
        val roomCompleted = roomObjects.isNotEmpty() && roomStampCount >= roomObjects.size

        _immediateActionLine.value = "* [${npc.name}] ${npc.emoji}에게 말을 걸었다! (스탬프 $roomStampCount/${roomObjects.size})"

        val standX = (npc.baseXFraction - 0.08f).coerceIn(MIN_WALK_X, MAX_WALK_X)
        val standY = (npc.baseYFraction + 0.07f).coerceIn(MIN_WALK_Y, MAX_WALK_Y)
        startSmoothWalk(standX, standY)

        val effectiveRain = _rainPreviewOverride.value ?: context.isLiveRaining
        serveCachedOrLocalGuide(
            room = npc.room,
            tappedObject = null,
            activeNpc = npc,
            context = context,
            isRaining = effectiveRain,
            isRoomCompleted = roomCompleted
        )
    }

    /**
     * Investigates whichever landmark/object or resident NPC is currently in discovery range ('!' active).
     */
    fun investigateNearbyObject(context: PixelWalkTripContext) {
        val state = _travelerState.value
        val room = _selectedRoom.value
        val nearbyId = state.nearbyObjectId
        if (nearbyId != null) {
            val obj = PixelWalkCatalog.objectsByRoom[room]?.firstOrNull { it.id == nearbyId }
            if (obj != null) {
                CozyPixelSoundPlayer.playForObjectId(obj.id, _soundMuted.value)
                tapObject(obj, context)
                return
            }
        }
        val nearbyNpcId = state.nearbyNpcId
        if (nearbyNpcId != null) {
            val npc = PixelWalkCatalog.npcsByRoom[room]?.takeIf { it.id == nearbyNpcId }
            if (npc != null) {
                CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, _soundMuted.value)
                tapNpc(npc, context)
            }
        }
    }

    /**
     * Opens the local-first 3-choice Cultural Etiquette Quiz for the active room (0 AI quota used).
     */
    fun openEtiquetteQuiz(room: PixelWalkRoom = _selectedRoom.value) {
        deepAiJob?.cancel()
        _deepAiState.value = UiState.Idle
        val scenarios = EtiquetteCatalog.scenariosByRoom[room].orEmpty()
        if (scenarios.isEmpty()) return
        val nextUnpassed = scenarios.firstOrNull { it.id !in _passedScenarioIds.value } ?: scenarios.first()
        _quizModalState.value = EtiquetteQuizModalState.Presenting(nextUnpassed)
    }

    fun selectQuizScenario(scenario: EtiquetteScenario) {
        deepAiJob?.cancel()
        _deepAiState.value = UiState.Idle
        _quizModalState.value = EtiquetteQuizModalState.Presenting(scenario)
    }

    fun retryCurrentQuizScenario() {
        val current = _quizModalState.value
        val scenario = when (current) {
            is EtiquetteQuizModalState.Presenting -> current.scenario
            is EtiquetteQuizModalState.Answered -> current.scenario
            EtiquetteQuizModalState.Hidden -> return
        }
        deepAiJob?.cancel()
        _deepAiState.value = UiState.Idle
        _quizModalState.value = EtiquetteQuizModalState.Presenting(scenario)
    }

    fun advanceToNextScenario() {
        val current = _quizModalState.value
        val scenario = when (current) {
            is EtiquetteQuizModalState.Presenting -> current.scenario
            is EtiquetteQuizModalState.Answered -> current.scenario
            EtiquetteQuizModalState.Hidden -> return
        }
        val roomScenarios = EtiquetteCatalog.scenariosByRoom[scenario.room].orEmpty()
        if (roomScenarios.isEmpty()) return
        val nextIdx = (roomScenarios.indexOfFirst { it.id == scenario.id } + 1) % roomScenarios.size
        selectQuizScenario(roomScenarios[nextIdx])
    }

    /**
     * Grades the selected choice locally (0 AI calls), updates manner score, unlocks Room/Cloud badge when 3/3 passed.
     */
    fun submitQuizChoice(choiceIndex: Int) {
        val current = _quizModalState.value
        val scenario = when (current) {
            is EtiquetteQuizModalState.Presenting -> current.scenario
            is EtiquetteQuizModalState.Answered -> current.scenario
            EtiquetteQuizModalState.Hidden -> return
        }
        val choice = scenario.choices.getOrNull(choiceIndex) ?: return

        val roomScenarios = EtiquetteCatalog.scenariosByRoom[scenario.room].orEmpty()
        val wasMastered = scenario.room in _masteredRooms.value
        val prevEntry = _etiquetteProgressMap.value[scenario.id]
        val wasAlreadyPassed = prevEntry?.isPassed == true
        val earnedNow = if (choice.isCorrect && !wasAlreadyPassed) choice.points else 0

        if (choice.isCorrect) {
            val bestScore = maxOf(prevEntry?.bestScore ?: 0, choice.points)
            val newEntity = EtiquetteProgressEntity(
                scenarioId = scenario.id,
                roomId = scenario.room.id,
                isPassed = true,
                bestScore = bestScore
            )
            val updatedMap = _etiquetteProgressMap.value.toMutableMap().apply {
                put(scenario.id, newEntity)
            }
            applyEtiquetteRows(updatedMap)

            val nowMastered = roomScenarios.isNotEmpty() && roomScenarios.all { it.id in _passedScenarioIds.value }
            val unlockedBadgeNow = if (!wasMastered && nowMastered) {
                EtiquetteCatalog.badgesByRoom[scenario.room]
            } else {
                null
            }
            if (unlockedBadgeNow != null) {
                _newlyUnlockedBadge.value = unlockedBadgeNow
                CozyPixelSoundPlayer.play(CozySoundEffect.SPARKLE_ADD, _soundMuted.value)
            } else {
                CozyPixelSoundPlayer.play(CozySoundEffect.STAMP_COLLECT, _soundMuted.value)
            }

            _quizModalState.value = EtiquetteQuizModalState.Answered(
                scenario = scenario,
                selectedIndex = choiceIndex,
                choice = choice,
                earnedPoints = earnedNow,
                unlockedBadgeNow = unlockedBadgeNow
            )

            // Persist to Room & optionally sync to Firestore
            travelRepository?.let { repo ->
                viewModelScope.launch {
                    repo.recordEtiquetteProgress(
                        scenarioId = scenario.id,
                        roomId = scenario.room.id,
                        isPassed = true,
                        bestScore = bestScore
                    )
                }
            }
            cloudSyncRepository?.let { cloud ->
                val passedInRoom = roomScenarios.filter { it.id in _passedScenarioIds.value }.map { it.id }
                val roomScore = passedInRoom.sumOf { id -> _etiquetteProgressMap.value[id]?.bestScore ?: 20 }
                viewModelScope.launch {
                    cloud.syncEtiquetteRoomProgress(
                        roomId = scenario.room.id,
                        passedScenarioIds = passedInRoom,
                        mannerScore = roomScore,
                        badgeUnlocked = nowMastered
                    )
                }
            }
        } else {
            CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, _soundMuted.value)
            _quizModalState.value = EtiquetteQuizModalState.Answered(
                scenario = scenario,
                selectedIndex = choiceIndex,
                choice = choice,
                earnedPoints = 0,
                unlockedBadgeNow = null
            )
        }
    }

    fun dismissQuizModal() {
        deepAiJob?.cancel()
        _deepAiState.value = UiState.Idle
        _quizModalState.value = EtiquetteQuizModalState.Hidden
    }

    /**
     * Explicit manual Gemini AI Q&A trigger inside the etiquette sheet (never invoked automatically).
     */
    fun askDeepEtiquetteQuestion(
        scenario: EtiquetteScenario,
        userQuestion: String,
        tripCity: String
    ) {
        val cleanQuestion = userQuestion.trim()
        if (cleanQuestion.isBlank()) return
        val cacheKey = "${scenario.room.id}|${scenario.id}|${tripCity.trim()}|$cleanQuestion"
        val cached = deepAiCache[cacheKey]
        if (cached != null) {
            _deepAiState.value = UiState.Success(cached)
            return
        }

        deepAiJob?.cancel()
        deepAiJob = viewModelScope.launch {
            _deepAiState.value = UiState.Loading
            try {
                val reply = aiRepository.askEtiquetteDeepQuestion(
                    room = scenario.room,
                    scenarioTitle = scenario.situationTitle,
                    userQuestion = cleanQuestion,
                    tripCity = tripCity
                )
                deepAiCache[cacheKey] = reply
                _deepAiState.value = UiState.Success(reply)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Etiquette deep AI question failed: ${e.message}")
                _deepAiState.value = UiState.Error(
                    e.localizedMessage ?: "AI 현지인 답변을 불러오지 못했습니다. 다시 시도해 주세요."
                )
            }
        }
    }

    /**
     * Explicit manual Gemini trigger (invoked only when user clicks [AI 팁 듣기] button).
     * Reuses the in-memory session cache on repeat calls for the same (roomId, targetId, city, isRaining).
     */
    fun requestManualAiTip(context: PixelWalkTripContext) {
        val room = _selectedRoom.value
        val activeObj = PixelWalkCatalog.objectsByRoom[room]
            ?.firstOrNull { it.id == _activeObjectId.value }
        val activeNpc = PixelWalkCatalog.npcsByRoom[room]
            ?.takeIf { it.id == _activeNpcId.value }
        val effectiveRain = _rainPreviewOverride.value ?: context.isLiveRaining
        _addedSpotMessage.value = null

        val key = cacheKey(room, activeObj?.id ?: activeNpc?.id ?: "room_intro", context.tripCity, effectiveRain)
        val cached = aiReplyCache[key]
        if (cached != null) {
            _guideReplyState.value = UiState.Success(cached)
            return
        }

        requestAiGuide(
            cacheKey = key,
            room = room,
            tappedObject = activeObj,
            activeNpc = activeNpc,
            context = context,
            isRaining = effectiveRain
        )
    }

    fun refreshTip(context: PixelWalkTripContext) {
        requestManualAiTip(context)
    }

    fun toggleRainPreview(context: PixelWalkTripContext) {
        val next = when (_rainPreviewOverride.value) {
            null -> !context.isLiveRaining
            true -> false
            false -> null
        }
        _rainPreviewOverride.value = next
    }

    fun notifySpotAdded(placeName: String) {
        _addedSpotMessage.value = "✓ '$placeName' 일정에 추가 완료!"
    }

    fun clearSpotAddedFeedback() {
        _addedSpotMessage.value = null
    }

    private fun applyEtiquetteRows(map: Map<String, EtiquetteProgressEntity>) {
        _etiquetteProgressMap.value = map
        val passed = map.values.filter { it.isPassed }.map { it.scenarioId }.toSet()
        _passedScenarioIds.value = passed
        _totalMannerScore.value = map.values.sumOf { it.bestScore }
        _masteredRooms.value = PixelWalkRoom.entries.filter { room ->
            val roomScenarios = EtiquetteCatalog.scenariosByRoom[room].orEmpty()
            roomScenarios.isNotEmpty() && roomScenarios.all { it.id in passed }
        }.toSet()
    }

    private fun collectStamp(obj: PixelInteractiveObject) {
        val current = _stampedObjectIds.value
        if (obj.id !in current) {
            _stampedObjectIds.value = current + obj.id
            _justUnlockedStamp.value = obj
            CozyPixelSoundPlayer.play(CozySoundEffect.STAMP_COLLECT, _soundMuted.value)
            travelRepository?.let { repo ->
                viewModelScope.launch {
                    repo.recordPixelWalkStamp(obj.id, obj.room.id)
                }
            }
        }
    }

    private fun serveCachedOrLocalGuide(
        room: PixelWalkRoom,
        tappedObject: PixelInteractiveObject?,
        activeNpc: PixelTownNpc?,
        context: PixelWalkTripContext,
        isRaining: Boolean,
        isRoomCompleted: Boolean = false
    ) {
        val targetId = tappedObject?.id ?: activeNpc?.id ?: "room_intro"
        val key = cacheKey(room, targetId, context.tripCity, isRaining)
        val cached = aiReplyCache[key]
        if (cached != null) {
            _guideReplyState.value = UiState.Success(cached)
            return
        }
        val localReply = buildLocalGuideReply(
            room = room,
            tappedObject = tappedObject,
            activeNpc = activeNpc,
            context = context,
            isRaining = isRaining,
            isRoomCompleted = isRoomCompleted
        )
        _guideReplyState.value = UiState.Success(localReply)
    }

    private fun buildLocalGuideReply(
        room: PixelWalkRoom,
        tappedObject: PixelInteractiveObject?,
        activeNpc: PixelTownNpc?,
        context: PixelWalkTripContext,
        isRaining: Boolean,
        isRoomCompleted: Boolean
    ): PixelWalkGuideReply {
        val resolved = PixelWalkCatalog.resolveSpotForCity(room, tappedObject, context.tripCity)
        val rainNote = if (isRaining) " 촉촉한 빗소리까지 더해져 감성이 두 배로 살아나네요." else ""

        return when {
            activeNpc != null -> {
                val baseMsg = if (isRoomCompleted) {
                    activeNpc.secretLoreLine
                } else {
                    activeNpc.greetingLines[npcTalkCounter % activeNpc.greetingLines.size]
                }
                val secretSpot = PixelWalkCatalog.resolveSecretSpotForCity(room, context.tripCity)
                PixelWalkGuideReply(
                    speakerName = activeNpc.name,
                    message = baseMsg + rainNote,
                    spotTitle = if (isRoomCompleted) secretSpot.rewardTitle else activeNpc.spotTitle,
                    placeName = if (isRoomCompleted) secretSpot.spotPlaceName else resolved.placeName,
                    category = if (isRoomCompleted) secretSpot.category else activeNpc.spotCategory,
                    latitude = if (isRoomCompleted) secretSpot.latitude else resolved.latitude,
                    longitude = if (isRoomCompleted) secretSpot.longitude else resolved.longitude,
                    estimatedCostKrw = if (isRoomCompleted) secretSpot.estimatedCostKrw else activeNpc.estimatedCostKrw,
                    notes = "${activeNpc.name} 문화·예절 가이드 추천 (${context.tripCity})",
                    isSampleMode = false,
                    isLocalGuide = true
                )
            }
            tappedObject != null -> {
                PixelWalkGuideReply(
                    speakerName = room.defaultSpeaker,
                    message = "${tappedObject.openingLine} ${tappedObject.fallbackTip}$rainNote",
                    spotTitle = resolved.title,
                    placeName = resolved.placeName,
                    category = resolved.category,
                    latitude = resolved.latitude,
                    longitude = resolved.longitude,
                    estimatedCostKrw = resolved.estimatedCostKrw,
                    notes = "일본 문화·예절 스탬프 (${room.fullTitle})",
                    isSampleMode = false,
                    isLocalGuide = true
                )
            }
            else -> {
                val roomStampCount = PixelWalkCatalog.objectsByRoom[room].orEmpty()
                    .count { it.id in _stampedObjectIds.value }
                val roomScenarios = EtiquetteCatalog.scenariosByRoom[room].orEmpty()
                val roomQuizCount = roomScenarios.count { it.id in _passedScenarioIds.value }
                val totalStamps = _stampedObjectIds.value.size
                PixelWalkGuideReply(
                    speakerName = room.defaultSpeaker,
                    message = "${context.tripCity} 여행 전 [${room.fullTitle}] 에티켓 체험에 오신 걸 환영해요! 스탬프 4곳($roomStampCount/4) 탐험과 [예절 퀴즈 3문제($roomQuizCount/3)]를 풀면 마스터 배지가 발급됩니다! (누적 도장 $totalStamps/${PixelWalkCatalog.TOTAL_STAMP_COUNT})$rainNote",
                    spotTitle = resolved.title,
                    placeName = resolved.placeName,
                    category = resolved.category,
                    latitude = resolved.latitude,
                    longitude = resolved.longitude,
                    estimatedCostKrw = resolved.estimatedCostKrw,
                    notes = "일본 문화·예절 체험 (${room.fullTitle})",
                    isSampleMode = false,
                    isLocalGuide = true
                )
            }
        }
    }

    private fun startSmoothWalk(destX: Float, destY: Float) {
        walkJob?.cancel()
        walkJob = viewModelScope.launch {
            var tick = 0
            while (true) {
                val cur = _travelerState.value
                val dx = destX - cur.xFraction
                val dy = destY - cur.yFraction
                val dist = hypot(dx, dy)
                if (dist <= 0.016f) {
                    val prevHasAlert = cur.nearbyObjectId != null || cur.nearbyNpcId != null
                    val (nextNearbyObj, nextNearbyNpc) = findClosestTargets(_selectedRoom.value, destX, destY)
                    _travelerState.value = cur.copy(
                        xFraction = destX,
                        yFraction = destY,
                        isWalking = false,
                        targetX = null,
                        targetY = null,
                        nearbyObjectId = nextNearbyObj,
                        nearbyNpcId = nextNearbyNpc
                    )
                    if ((nextNearbyObj != null || nextNearbyNpc != null) && !prevHasAlert) {
                        CozyPixelSoundPlayer.play(CozySoundEffect.DISCOVER_ALERT, _soundMuted.value)
                    }
                    break
                }

                val stepSpeed = 0.022f
                val stepX = (dx / dist) * stepSpeed.coerceAtMost(dist)
                val stepY = (dy / dist) * stepSpeed.coerceAtMost(dist)
                val nextX = (cur.xFraction + stepX).coerceIn(MIN_WALK_X, MAX_WALK_X)
                val nextY = (cur.yFraction + stepY).coerceIn(MIN_WALK_Y, MAX_WALK_Y)
                val prevHasAlert = cur.nearbyObjectId != null || cur.nearbyNpcId != null
                val (nextNearbyObj, nextNearbyNpc) = findClosestTargets(_selectedRoom.value, nextX, nextY)

                _travelerState.value = cur.copy(
                    xFraction = nextX,
                    yFraction = nextY,
                    facing = resolveFacing(stepX, stepY, cur.facing),
                    isWalking = true,
                    stepToggle = (tick / 3) % 2 == 1,
                    targetX = destX,
                    targetY = destY,
                    nearbyObjectId = nextNearbyObj,
                    nearbyNpcId = nextNearbyNpc
                )

                if (tick % 6 == 0) {
                    CozyPixelSoundPlayer.play(CozySoundEffect.FOOTSTEP, _soundMuted.value)
                }
                if ((nextNearbyObj != null || nextNearbyNpc != null) && !prevHasAlert) {
                    CozyPixelSoundPlayer.play(CozySoundEffect.DISCOVER_ALERT, _soundMuted.value)
                }

                tick++
                delay(32L)
            }
        }
    }

    private fun findClosestTargets(room: PixelWalkRoom, x: Float, y: Float): Pair<String?, String?> {
        val objs = PixelWalkCatalog.objectsByRoom[room].orEmpty()
        var bestObjId: String? = null
        var bestObjDist = DISCOVERY_RADIUS
        objs.forEach { obj ->
            val d = hypot(obj.xFraction - x, obj.yFraction - y)
            if (d <= bestObjDist) {
                bestObjDist = d
                bestObjId = obj.id
            }
        }

        val npc = PixelWalkCatalog.npcsByRoom[room]
        val npcDist = if (npc != null) hypot(npc.baseXFraction - x, npc.baseYFraction - y) else Float.MAX_VALUE
        val bestNpcId = if (npc != null && npcDist <= DISCOVERY_RADIUS) npc.id else null

        return if (bestObjId != null && (bestNpcId == null || bestObjDist <= npcDist)) {
            bestObjId to null
        } else {
            null to bestNpcId
        }
    }

    private fun resolveFacing(dx: Float, dy: Float, fallback: TravelerFacing): TravelerFacing {
        if (abs(dx) < 0.001f && abs(dy) < 0.001f) return fallback
        return if (abs(dx) > abs(dy)) {
            if (dx >= 0f) TravelerFacing.RIGHT else TravelerFacing.LEFT
        } else {
            if (dy >= 0f) TravelerFacing.DOWN else TravelerFacing.UP
        }
    }

    private fun cacheKey(
        room: PixelWalkRoom,
        targetId: String,
        tripCity: String,
        isRaining: Boolean
    ): String = "${room.id}|$targetId|${tripCity.trim()}|rain=$isRaining"

    private fun requestAiGuide(
        cacheKey: String,
        room: PixelWalkRoom,
        tappedObject: PixelInteractiveObject?,
        activeNpc: PixelTownNpc?,
        context: PixelWalkTripContext,
        isRaining: Boolean
    ) {
        guideJob?.cancel()
        guideJob = viewModelScope.launch {
            _guideReplyState.value = UiState.Loading
            try {
                val reply = aiRepository.generatePixelWalkGuideLine(
                    room = room,
                    tappedObject = tappedObject,
                    tripCity = context.tripCity,
                    tripTitle = context.tripTitle,
                    existingStopTitles = context.existingStopTitles,
                    weatherSummary = context.weatherSummary,
                    isRaining = isRaining
                )
                val finalReply = if (activeNpc != null) {
                    reply.copy(speakerName = activeNpc.name)
                } else {
                    reply
                }
                aiReplyCache[cacheKey] = finalReply
                _guideReplyState.value = UiState.Success(finalReply)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Gemini Pixel Walk guide fallback/error: ${e.message}")
                _guideReplyState.value = UiState.Error(
                    e.localizedMessage ?: "AI 팁을 불러오지 못했습니다. 다시 눌러 주세요."
                )
            }
        }
    }

    companion object {
        private const val TAG = "PixelWalkViewModel"
        private const val MIN_WALK_X = 0.08f
        private const val MAX_WALK_X = 0.92f
        private const val MIN_WALK_Y = 0.30f
        private const val MAX_WALK_Y = 0.90f
        private const val DISCOVERY_RADIUS = 0.165f

        fun factory(
            aiRepository: AiRepository,
            travelRepository: TravelRepository? = null,
            cloudSyncRepository: PlaceRecommendationRepository? = null
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return PixelWalkViewModel(
                        aiRepository = aiRepository,
                        travelRepository = travelRepository,
                        cloudSyncRepository = cloudSyncRepository
                    ) as T
                }
            }
    }
}
