package com.travelpilot.app.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.travelpilot.app.data.repository.AiBudgetAdvice
import com.travelpilot.app.data.repository.AiCompleteTripDraft
import com.travelpilot.app.data.repository.AiErrorClassifier
import com.travelpilot.app.data.repository.AiRepository
import com.travelpilot.app.data.repository.TripContextSnapshot
import com.travelpilot.app.ui.state.AiChatMessage
import com.travelpilot.app.ui.state.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class AiAgentViewModel(
    private val aiRepository: AiRepository
) : ViewModel() {

    val isSampleMode: Boolean get() = aiRepository.isSampleMode

    private val _messages = MutableStateFlow(
        listOf(
            AiChatMessage(
                id = "welcome",
                isUser = false,
                text = if (aiRepository.isSampleMode) {
                    "[샘플 AI 응답 · Firebase 필요]\n목적지와 일수만 고르거나 한 줄로 입력하면 일정·동선·예산을 세팅해 드립니다!"
                } else {
                    "Gemini AI(Firebase AI Logic)와 오픈 데이터 장소 검색이 연결되었습니다! 원하는 여행을 한 줄로 입력해 보세요."
                },
                isSampleMode = aiRepository.isSampleMode
            )
        )
    )
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _isChatBusy = MutableStateFlow(false)
    val isChatBusy: StateFlow<Boolean> = _isChatBusy.asStateFlow()

    private val _oneTapPlanState = MutableStateFlow<UiState<AiCompleteTripDraft>>(UiState.Idle)
    val oneTapPlanState: StateFlow<UiState<AiCompleteTripDraft>> = _oneTapPlanState.asStateFlow()

    private val _themePlanState = MutableStateFlow<UiState<AiCompleteTripDraft>>(UiState.Idle)
    val themePlanState: StateFlow<UiState<AiCompleteTripDraft>> = _themePlanState.asStateFlow()

    private val _budgetAdviceState = MutableStateFlow<UiState<AiBudgetAdvice>>(UiState.Idle)
    val budgetAdviceState: StateFlow<UiState<AiBudgetAdvice>> = _budgetAdviceState.asStateFlow()

    fun generateOneTapTrip(
        naturalPrompt: String,
        preferredStyle: String? = null,
        onDraftReady: (AiCompleteTripDraft) -> Unit
    ) {
        val prompt = naturalPrompt.trim().ifBlank { "도쿄 3박4일 150만원 미식" }
        if (_oneTapPlanState.value is UiState.Loading) return

        viewModelScope.launch {
            _oneTapPlanState.value = UiState.Loading
            try {
                val draft = aiRepository.generateOneTapTrip(
                    naturalPrompt = prompt,
                    preferredStyle = preferredStyle
                )
                onDraftReady(draft)
                _oneTapPlanState.value = UiState.Success(draft)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (AiErrorClassifier.isQuotaOrBillingDepleted(e)) {
                    Log.w(TAG, "One-tap trip generation blocked by depleted credits/quota: ${e.message}")
                } else {
                    Log.e(TAG, "One-tap trip generation failed", e)
                }
                _oneTapPlanState.value = UiState.Error(e.localizedMessage ?: "원클릭 여행 생성에 실패했습니다.")
            }
        }
    }

    fun generateThemedTrip(
        themeCategory: String,
        courseId: String,
        onDraftReady: (AiCompleteTripDraft) -> Unit
    ) {
        if (_themePlanState.value is UiState.Loading) return
        viewModelScope.launch {
            _themePlanState.value = UiState.Loading
            try {
                val draft = aiRepository.generateThemedTrip(themeCategory, courseId)
                onDraftReady(draft)
                _themePlanState.value = UiState.Success(draft)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (AiErrorClassifier.isQuotaOrBillingDepleted(e)) {
                    Log.w(TAG, "Themed trip generation blocked by depleted credits/quota: ${e.message}")
                } else {
                    Log.e(TAG, "Themed trip generation failed", e)
                }
                _themePlanState.value = UiState.Error(e.localizedMessage ?: "테마 일정 생성에 실패했습니다.")
            }
        }
    }

    fun clearOneTapStatus() {
        _oneTapPlanState.value = UiState.Idle
    }

    fun sendChatPrompt(prompt: String, context: TripContextSnapshot) {
        val trimmed = prompt.trim()
        if (trimmed.isBlank() || _isChatBusy.value) return

        val userMsg = AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = trimmed
        )
        _messages.value = _messages.value + userMsg
        _isChatBusy.value = true

        viewModelScope.launch {
            try {
                val reply = aiRepository.askTravelAgent(trimmed, context)
                val botMsg = AiChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = reply.message,
                    isSampleMode = reply.isSampleMode
                )
                _messages.value = _messages.value + botMsg
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (AiErrorClassifier.isQuotaOrBillingDepleted(e)) {
                    Log.w(TAG, "AI agent chat blocked by depleted credits/quota: ${e.message}")
                } else {
                    Log.e(TAG, "AI agent chat failed", e)
                }
                _messages.value = _messages.value + AiChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = e.localizedMessage ?: "AI 응답 처리 중 오류가 발생했습니다."
                )
            } finally {
                _isChatBusy.value = false
            }
        }
    }

    fun refreshBudgetAdvice(context: TripContextSnapshot) {
        viewModelScope.launch {
            _budgetAdviceState.value = UiState.Loading
            try {
                val advice = aiRepository.optimizeBudget(context)
                _budgetAdviceState.value = UiState.Success(advice)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (AiErrorClassifier.isQuotaOrBillingDepleted(e)) {
                    Log.w(TAG, "Budget advice blocked by depleted credits/quota: ${e.message}")
                } else {
                    Log.e(TAG, "Budget advice failed", e)
                }
                _budgetAdviceState.value = UiState.Error(e.localizedMessage ?: "예산 진단 실패")
            }
        }
    }

    companion object {
        private const val TAG = "AiAgentViewModel"

        fun factory(aiRepository: AiRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AiAgentViewModel(aiRepository) as T
                }
            }
    }
}
