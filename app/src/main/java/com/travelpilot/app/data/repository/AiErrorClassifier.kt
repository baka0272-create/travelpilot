package com.travelpilot.app.data.repository

import kotlinx.coroutines.TimeoutCancellationException

/**
 * Classifies Firebase AI Logic / Gemini backend errors so billing/quota depletion
 * short-circuits cleanly without duplicate failing retries or noisy Log.e crashes.
 */
internal object AiErrorClassifier {

    fun isQuotaOrBillingDepleted(error: Throwable?): Boolean {
        var current = error
        var depth = 0
        while (current != null && depth < 6) {
            val className = current::class.java.simpleName
            val msg = (current.message.orEmpty() + " " + current.localizedMessage.orEmpty()).lowercase()

            if (className.contains("QuotaExceeded", ignoreCase = true)) {
                return true
            }
            if (msg.contains("credits are depleted") ||
                msg.contains("prepayment") ||
                msg.contains("gemini-api/docs/billing") ||
                msg.contains("resource_exhausted") ||
                msg.contains("quota exceeded") ||
                msg.contains("insufficient_quota") ||
                msg.contains("http 402") ||
                msg.contains("status 402")
            ) {
                return true
            }
            if (className.contains("ServerException", ignoreCase = true) &&
                (msg.contains("billing") || msg.contains("credit") || msg.contains("quota"))
            ) {
                return true
            }

            current = current.cause
            depth++
        }
        return false
    }

    fun toUserFriendlyMessage(error: Throwable, contextLabel: String): String {
        return when {
            isQuotaOrBillingDepleted(error) ->
                "AI Studio 선불 크레딧이 소진되어 실시간 Gemini $contextLabel 기능을 사용할 수 없습니다. AI Studio 프로젝트 결제/크레딧을 충전한 뒤 다시 시도해 주세요."
            error is TimeoutCancellationException ->
                "$contextLabel 요청 시간이 초과되었습니다. 네트워크 상태를 확인한 뒤 다시 시도해 주세요."
            else ->
                "$contextLabel 오류: ${error.localizedMessage ?: "네트워크 또는 AI 서버 연결을 확인해 주세요."}"
        }
    }
}
