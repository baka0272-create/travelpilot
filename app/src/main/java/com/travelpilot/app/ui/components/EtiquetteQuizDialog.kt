package com.travelpilot.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.travelpilot.app.data.model.EtiquetteAiFollowUpReply
import com.travelpilot.app.data.model.EtiquetteBadgeSpec
import com.travelpilot.app.data.model.EtiquetteScenario
import com.travelpilot.app.ui.state.UiState
import com.travelpilot.app.ui.theme.GowunDodumFontFamily
import com.travelpilot.app.ui.theme.PixelDotGothicFontFamily
import com.travelpilot.app.ui.theme.PixelSilkscreenFontFamily
import com.travelpilot.app.ui.viewmodel.EtiquetteQuizModalState

private val QuizParchment = Color(0xFFFFF6DD)
private val QuizParchmentWarm = Color(0xFFF2DCB4)
private val QuizInnerCream = Color(0xFFFFFCF2)
private val QuizOutline = Color(0xFF3B2214)
private val QuizWoodDark = Color(0xFF5C3419)
private val QuizWoodMid = Color(0xFF8B552B)
private val QuizWoodBevel = Color(0xFFE4B678)
private val QuizOliveDark = Color(0xFF47642E)
private val QuizOliveMid = Color(0xFF6B8E44)
private val QuizOliveLight = Color(0xFF96BA63)
private val QuizOliveSoft = Color(0xFFE3EED1)
private val QuizAmberGold = Color(0xFFFFCF70)
private val QuizAmberWarm = Color(0xFFE38A3E)
private val QuizButterCream = Color(0xFFFFF3BE)
private val QuizSealRed = Color(0xFFC94435)
private val QuizSealSoft = Color(0xFFFDE4DF)
private val QuizMutedInk = Color(0xFF6F4D32)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EtiquetteQuizDialog(
    modalState: EtiquetteQuizModalState,
    scenariosForRoom: List<EtiquetteScenario>,
    passedScenarioIds: Set<String>,
    badgeSpec: EtiquetteBadgeSpec?,
    cityName: String,
    deepAiState: UiState<EtiquetteAiFollowUpReply>,
    onSelectScenario: (EtiquetteScenario) -> Unit,
    onSubmitChoice: (Int) -> Unit,
    onRetryScenario: () -> Unit,
    onNextScenario: () -> Unit,
    onAskDeepAi: (EtiquetteScenario, String) -> Unit,
    onAddRecommendedSpot: (
        title: String,
        placeName: String,
        category: String,
        lat: Double,
        lon: Double,
        costKrw: Long,
        notes: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val activeScenario = when (modalState) {
        is EtiquetteQuizModalState.Presenting -> modalState.scenario
        is EtiquetteQuizModalState.Answered -> modalState.scenario
        EtiquetteQuizModalState.Hidden -> return
    }

    var customQuestion by remember(activeScenario.id) { mutableStateOf("") }
    val roomPassedCount = scenariosForRoom.count { it.id in passedScenarioIds }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .stardewPixelWoodFrame(fillColor = QuizParchment, showRivets = true)
                .padding(14.dp)
                .testTag("etiquette_quiz_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${activeScenario.room.emoji} ${activeScenario.room.fullTitle} 예절 퀴즈",
                            fontFamily = PixelDotGothicFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = QuizOutline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "통과 $roomPassedCount/${scenariosForRoom.size} · ${badgeSpec?.badgeTitle ?: "마스터 배지 도전"}",
                            fontFamily = GowunDodumFontFamily,
                            fontSize = 11.5.sp,
                            color = QuizMutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("etiquette_quiz_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "예절 퀴즈 닫기",
                            tint = QuizOutline
                        )
                    }
                }

                // Scenario Selector Tabs (1..3)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    scenariosForRoom.forEachIndexed { idx, scenario ->
                        val isSelected = scenario.id == activeScenario.id
                        val isPassed = scenario.id in passedScenarioIds
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .stardewPixelWoodFrame(
                                    fillColor = when {
                                        isSelected -> QuizAmberGold
                                        isPassed -> QuizOliveSoft
                                        else -> QuizParchmentWarm
                                    },
                                    woodColor = if (isSelected) QuizAmberWarm else QuizWoodMid,
                                    bevelLight = if (isSelected) QuizButterCream else QuizWoodBevel,
                                    bevelShadow = QuizWoodDark,
                                    showRivets = false
                                )
                                .clickable { onSelectScenario(scenario) }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("etiquette_scenario_tab_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isPassed) "✓ 상황 ${idx + 1}" else "상황 ${idx + 1}",
                                fontFamily = PixelDotGothicFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isPassed && !isSelected) QuizOliveDark else QuizOutline,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Situation Prompt Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(QuizWoodMid)
                            .padding(2.dp)
                            .background(QuizInnerCream)
                            .padding(11.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(QuizOutline)
                                        .padding(1.dp)
                                        .background(QuizButterCream)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = activeScenario.room.defaultSpeaker,
                                        fontFamily = PixelDotGothicFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = QuizOutline
                                    )
                                }
                                Text(
                                    text = activeScenario.situationTitle,
                                    fontFamily = PixelDotGothicFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = QuizOutline,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = activeScenario.situationPrompt,
                                fontFamily = GowunDodumFontFamily,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                color = QuizOutline
                            )
                        }
                    }

                    // 3 Choice Options
                    val answeredState = modalState as? EtiquetteQuizModalState.Answered
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        activeScenario.choices.forEachIndexed { idx, choice ->
                            val isSelected = answeredState?.selectedIndex == idx
                            val choiceBg = when {
                                answeredState == null -> QuizInnerCream
                                isSelected && choice.isCorrect -> QuizOliveSoft
                                isSelected && !choice.isCorrect -> QuizSealSoft
                                answeredState.choice.isCorrect.not() && choice.isCorrect -> QuizButterCream
                                else -> QuizParchmentWarm.copy(alpha = 0.65f)
                            }
                            val borderWood = when {
                                isSelected && choice.isCorrect -> QuizOliveDark
                                isSelected && !choice.isCorrect -> QuizSealRed
                                else -> QuizWoodMid
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .stardewPixelWoodFrame(
                                        fillColor = choiceBg,
                                        woodColor = borderWood,
                                        bevelLight = if (isSelected && choice.isCorrect) QuizOliveLight else QuizWoodBevel,
                                        bevelShadow = QuizOutline,
                                        showRivets = false
                                    )
                                    .clickable(enabled = answeredState == null) {
                                        onSubmitChoice(idx)
                                    }
                                    .padding(horizontal = 11.dp, vertical = 10.dp)
                                    .testTag("etiquette_choice_$idx")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${idx + 1}.",
                                        fontFamily = PixelSilkscreenFontFamily,
                                        fontSize = 11.sp,
                                        color = QuizWoodDark
                                    )
                                    Text(
                                        text = choice.label,
                                        fontFamily = GowunDodumFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        lineHeight = 18.sp,
                                        color = QuizOutline,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Immediate Answer Feedback + Cultural Explanation + Japanese Phrase
                    if (answeredState != null) {
                        val isCorrect = answeredState.choice.isCorrect
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isCorrect) QuizOliveDark else QuizSealRed)
                                .padding(2.dp)
                                .background(if (isCorrect) QuizOliveSoft else QuizSealSoft)
                                .padding(11.dp)
                                .testTag("etiquette_quiz_feedback")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isCorrect) "💮 정답! 매너 포인트 적립" else "💡 아쉽네요! 다시 생각해 볼까요?",
                                        fontFamily = PixelDotGothicFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCorrect) QuizOliveDark else QuizSealRed
                                    )
                                    if (answeredState.earnedPoints > 0) {
                                        Box(
                                            modifier = Modifier
                                                .background(QuizOliveDark)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "+${answeredState.earnedPoints}pt",
                                                fontFamily = PixelSilkscreenFontFamily,
                                                fontSize = 10.sp,
                                                color = QuizButterCream
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "\"${answeredState.choice.npcReactionLine}\"",
                                    fontFamily = GowunDodumFontFamily,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    color = QuizOutline
                                )

                                // Newly unlocked room badge celebration
                                val unlockedBadge = answeredState.unlockedBadgeNow
                                if (unlockedBadge != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(QuizOutline)
                                            .padding(1.5.dp)
                                            .background(QuizAmberGold)
                                            .padding(8.dp)
                                            .testTag("etiquette_badge_earned_inline"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            tint = QuizSealRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "🏅 배지 해금: ${unlockedBadge.badgeEmoji} ${unlockedBadge.badgeTitle}",
                                                fontFamily = PixelDotGothicFontFamily,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = QuizOutline
                                            )
                                            Text(
                                                text = unlockedBadge.badgeDescription,
                                                fontFamily = GowunDodumFontFamily,
                                                fontSize = 11.5.sp,
                                                color = QuizWoodDark
                                            )
                                        }
                                    }
                                }

                                // Cultural Background
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(QuizInnerCream)
                                        .padding(9.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = "📖 왜 이런 예절이 생겼을까요?",
                                            fontFamily = PixelDotGothicFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = QuizWoodDark
                                        )
                                        Text(
                                            text = activeScenario.culturalReason,
                                            fontFamily = GowunDodumFontFamily,
                                            fontSize = 12.sp,
                                            lineHeight = 18.sp,
                                            color = QuizOutline
                                        )
                                    }
                                }

                                // Useful Japanese Phrase Card
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(QuizButterCream)
                                        .padding(9.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Translate,
                                            contentDescription = null,
                                            tint = QuizAmberWarm,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = activeScenario.keyPhraseJapanese,
                                                fontFamily = GowunDodumFontFamily,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = QuizOutline
                                            )
                                            Text(
                                                text = "발음: ${activeScenario.keyPhrasePronunciation}",
                                                fontFamily = GowunDodumFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = QuizOliveDark
                                            )
                                            Text(
                                                text = "뜻: ${activeScenario.keyPhraseMeaning}",
                                                fontFamily = GowunDodumFontFamily,
                                                fontSize = 11.5.sp,
                                                color = QuizMutedInk
                                            )
                                        }
                                    }
                                }

                                // Retry / Next Scenario Action Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 48.dp)
                                            .stardewPixelWoodFrame(
                                                fillColor = QuizParchmentWarm,
                                                woodColor = QuizWoodMid,
                                                bevelLight = QuizWoodBevel,
                                                bevelShadow = QuizWoodDark,
                                                showRivets = false
                                            )
                                            .clickable { onRetryScenario() }
                                            .padding(horizontal = 8.dp, vertical = 8.dp)
                                            .testTag("etiquette_retry_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                tint = QuizOutline,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "다시 풀기",
                                                fontFamily = PixelDotGothicFontFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = QuizOutline
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 48.dp)
                                            .stardewPixelWoodFrame(
                                                fillColor = QuizOliveMid,
                                                woodColor = QuizOliveDark,
                                                bevelLight = QuizOliveLight,
                                                bevelShadow = QuizOutline,
                                                showRivets = false
                                            )
                                            .clickable { onNextScenario() }
                                            .padding(horizontal = 8.dp, vertical = 8.dp)
                                            .testTag("etiquette_next_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "다음 상황 ▶",
                                            fontFamily = PixelDotGothicFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = QuizInnerCream
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Manual Gemini AI Deep Etiquette Q&A Panel (Zero auto-calls)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(QuizWoodMid)
                            .padding(2.dp)
                            .background(QuizParchmentWarm.copy(alpha = 0.72f))
                            .padding(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = QuizAmberWarm,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "AI 현지인 심화 질문 (수동 호출 · 무료 할당량 절약)",
                                    fontFamily = PixelDotGothicFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = QuizOutline
                                )
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                activeScenario.suggestedAiQuestions.forEachIndexed { idx, chipQ ->
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 42.dp)
                                            .background(QuizOutline)
                                            .padding(1.dp)
                                            .background(QuizInnerCream)
                                            .clickable(enabled = deepAiState !is UiState.Loading) {
                                                customQuestion = chipQ
                                                onAskDeepAi(activeScenario, chipQ)
                                            }
                                            .padding(horizontal = 9.dp, vertical = 7.dp)
                                            .testTag("etiquette_ai_followup_chip_$idx"),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(
                                            text = "💬 $chipQ",
                                            fontFamily = GowunDodumFontFamily,
                                            fontSize = 11.5.sp,
                                            color = QuizOutline
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = customQuestion,
                                onValueChange = { customQuestion = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("etiquette_ai_question_input"),
                                placeholder = {
                                    Text(
                                        text = "${activeScenario.room.tabLabel} 예절에 대해 궁금한 점을 입력해 보세요",
                                        fontFamily = GowunDodumFontFamily,
                                        fontSize = 12.sp
                                    )
                                },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = QuizInnerCream,
                                    unfocusedContainerColor = QuizInnerCream,
                                    focusedBorderColor = QuizOliveDark,
                                    unfocusedBorderColor = QuizWoodMid,
                                    focusedTextColor = QuizOutline,
                                    unfocusedTextColor = QuizOutline
                                )
                            )

                            val questionToSend = customQuestion.ifBlank {
                                activeScenario.suggestedAiQuestions.firstOrNull()
                                    ?: "${activeScenario.situationTitle} 실전 팁 알려주세요"
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .stardewPixelWoodFrame(
                                        fillColor = QuizAmberGold,
                                        woodColor = QuizAmberWarm,
                                        bevelLight = QuizButterCream,
                                        bevelShadow = QuizWoodDark,
                                        showRivets = false
                                    )
                                    .clickable(enabled = deepAiState !is UiState.Loading) {
                                        onAskDeepAi(activeScenario, questionToSend)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                                    .testTag("etiquette_ai_followup_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (deepAiState is UiState.Loading) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = QuizOutline
                                        )
                                        Text(
                                            text = "Gemini AI 현지인이 답변을 정리 중...",
                                            fontFamily = PixelDotGothicFontFamily,
                                            fontSize = 12.sp,
                                            color = QuizOutline
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "✨ AI 현지인에게 심화 질문",
                                        fontFamily = PixelDotGothicFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = QuizOutline
                                    )
                                }
                            }

                            when (deepAiState) {
                                is UiState.Error -> {
                                    Text(
                                        text = deepAiState.message,
                                        fontFamily = GowunDodumFontFamily,
                                        fontSize = 12.sp,
                                        color = QuizSealRed
                                    )
                                }
                                is UiState.Success -> {
                                    val reply = deepAiState.data
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(QuizOliveDark)
                                            .padding(1.5.dp)
                                            .background(QuizInnerCream)
                                            .padding(10.dp)
                                            .testTag("etiquette_ai_reply_card")
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = QuizOliveDark,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = if (reply.isSampleMode) {
                                                        "LOCAL SAMPLE · ${reply.question}"
                                                    } else {
                                                        "GEMINI AI · ${reply.question}"
                                                    },
                                                    fontFamily = PixelDotGothicFontFamily,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = QuizOliveDark,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = reply.answer,
                                                fontFamily = GowunDodumFontFamily,
                                                fontSize = 12.5.sp,
                                                lineHeight = 19.sp,
                                                color = QuizOutline
                                            )
                                            Text(
                                                text = "🗣 ${reply.usefulPhraseJp} (${reply.usefulPhraseKo})",
                                                fontFamily = GowunDodumFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = QuizWoodDark
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .minimumInteractiveComponentSize()
                                                    .heightIn(min = 48.dp)
                                                    .stardewPixelWoodFrame(
                                                        fillColor = QuizOliveMid,
                                                        woodColor = QuizOliveDark,
                                                        bevelLight = QuizOliveLight,
                                                        bevelShadow = QuizOutline,
                                                        showRivets = false
                                                    )
                                                    .clickable {
                                                        onAddRecommendedSpot(
                                                            "${activeScenario.room.tabLabel} 예절 추천: ${reply.recommendedSpotName}",
                                                            reply.recommendedSpotName,
                                                            reply.recommendedSpotCategory,
                                                            reply.recommendedLat,
                                                            reply.recommendedLon,
                                                            reply.recommendedCostKrw,
                                                            "$cityName ${activeScenario.room.fullTitle} 예절 추천 스팟 (${reply.usefulPhraseJp})"
                                                        )
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                                    .testTag("etiquette_ai_add_spot_button"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "+ ${reply.recommendedSpotName} 일정에 담기",
                                                    fontFamily = PixelDotGothicFontFamily,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = QuizInnerCream,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                                else -> Unit
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}
