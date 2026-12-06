package com.travelpilot.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.travelpilot.app.data.model.PixelRoomSecretSpot
import com.travelpilot.app.data.model.PixelWalkCatalog
import com.travelpilot.app.data.model.PixelWalkRoom
import com.travelpilot.app.ui.theme.GowunDodumFontFamily
import com.travelpilot.app.ui.theme.PixelDotGothicFontFamily
import com.travelpilot.app.ui.theme.PixelSilkscreenFontFamily

private val BookParchment = Color(0xFFFFF6DD)
private val BookParchmentWarm = Color(0xFFF2DCB4)
private val BookInnerCream = Color(0xFFFFFCF2)
private val BookOutline = Color(0xFF3B2214)
private val BookWoodDark = Color(0xFF5C3419)
private val BookWoodMid = Color(0xFF8B552B)
private val BookWoodBevel = Color(0xFFE4B678)
private val BookOliveDark = Color(0xFF47642E)
private val BookOliveMid = Color(0xFF6B8E44)
private val BookOliveLight = Color(0xFF96BA63)
private val BookOliveSoft = Color(0xFFE3EED1)
private val BookAmberGold = Color(0xFFFFCF70)
private val BookAmberWarm = Color(0xFFE38A3E)
private val BookButterCream = Color(0xFFFFF3BE)
private val BookSealRed = Color(0xFFC94435)
private val BookSealSoft = Color(0xFFFDE4DF)
private val BookMutedInk = Color(0xFF6F4D32)

/**
 * Cozy Stardew-inspired Stamp & Etiquette Collector's Ledger showing all 24 diorama stamps,
 * 6 Space Etiquette Master Badges, secret room spot rewards (unlocked at 4/4 per room),
 * and the Grand Master Explorer Title at 24/24 stamps + 6/6 badges.
 */
@Composable
fun PixelWalkStampBookDialog(
    stampedIds: Set<String>,
    cityName: String,
    passedScenarioIds: Set<String> = emptySet(),
    masteredRooms: Set<PixelWalkRoom> = emptySet(),
    totalMannerScore: Int = 0,
    onAddSecretSpotToItinerary: (PixelRoomSecretSpot) -> Unit,
    onDismiss: () -> Unit
) {
    val totalCollected = stampedIds.size.coerceAtMost(PixelWalkCatalog.TOTAL_STAMP_COUNT)
    val badgeCount = masteredRooms.size
    val totalBadges = com.travelpilot.app.data.model.EtiquetteCatalog.TOTAL_BADGE_COUNT
    val isMasterUnlocked = totalCollected >= PixelWalkCatalog.TOTAL_STAMP_COUNT && badgeCount >= totalBadges

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .stardewPixelWoodFrame(fillColor = BookParchment, showRivets = true)
                .padding(14.dp)
                .testTag("pixel_walk_stamp_book_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 580.dp),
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
                            text = "📕 일본 문화·예절 도감",
                            fontFamily = PixelDotGothicFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = BookOutline
                        )
                        Text(
                            text = "스탬프 $totalCollected/${PixelWalkCatalog.TOTAL_STAMP_COUNT} · 예절 배지 $badgeCount/$totalBadges · 매너 ${totalMannerScore}pt",
                            fontFamily = GowunDodumFontFamily,
                            fontSize = 11.5.sp,
                            color = BookMutedInk
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pixel_walk_stamp_book_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "스탬프 도감 닫기",
                            tint = BookOutline
                        )
                    }
                }

                // Master Explorer Banner (24/24 + 6/6 Badges)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BookOutline)
                        .padding(2.dp)
                        .background(if (isMasterUnlocked) BookAmberGold else BookParchmentWarm)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("pixel_walk_master_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = if (isMasterUnlocked) BookSealRed else BookMutedInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMasterUnlocked) {
                                    "🏆 칭호 획득: ${PixelWalkCatalog.MASTER_EXPLORER_TITLE}"
                                } else {
                                    "그랜드 마스터 도전: ${PixelWalkCatalog.MASTER_EXPLORER_TITLE} ($totalCollected/${PixelWalkCatalog.TOTAL_STAMP_COUNT} · 배지 $badgeCount/$totalBadges)"
                                },
                                fontFamily = PixelDotGothicFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = BookOutline
                            )
                            Text(
                                text = if (isMasterUnlocked) {
                                    "료칸·온천·이자카야·공항·호텔·식당 6대 공간 문화와 예절을 완전 정복했습니다!"
                                } else {
                                    "공간별 4/4 스탬프로 히든 스팟을 열고, 3/3 예절 퀴즈로 마스터 배지를 모으세요."
                                },
                                fontFamily = GowunDodumFontFamily,
                                fontSize = 11.sp,
                                color = BookMutedInk
                            )
                        }
                    }
                }

                // Scrollable 6 Room Chapters
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PixelWalkRoom.entries.forEach { room ->
                        val objs = PixelWalkCatalog.objectsByRoom[room].orEmpty()
                        val roomCollectedCount = objs.count { it.id in stampedIds }
                        val isRoomUnlocked = objs.isNotEmpty() && roomCollectedCount >= objs.size
                        val roomScenarios = com.travelpilot.app.data.model.EtiquetteCatalog.scenariosByRoom[room].orEmpty()
                        val roomQuizPassed = roomScenarios.count { it.id in passedScenarioIds }
                        val isRoomBadgeEarned = room in masteredRooms
                        val badgeSpec = com.travelpilot.app.data.model.EtiquetteCatalog.badgesByRoom[room]
                        val secretSpot = PixelWalkCatalog.resolveSecretSpotForCity(room, cityName)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(BookWoodMid)
                                .padding(2.dp)
                                .background(BookInnerCream)
                                .padding(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${room.emoji} ${room.fullTitle}",
                                        fontFamily = PixelDotGothicFontFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BookOutline,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .background(BookOutline)
                                                .padding(1.dp)
                                                .background(if (isRoomBadgeEarned) BookAmberGold else BookParchmentWarm)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (isRoomBadgeEarned) {
                                                    "🏅 ${badgeSpec?.badgeTitle ?: "마스터"}"
                                                } else {
                                                    "퀴즈 $roomQuizPassed/${roomScenarios.size}"
                                                },
                                                fontFamily = PixelDotGothicFontFamily,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = BookOutline,
                                                maxLines = 1
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .background(BookOutline)
                                                .padding(1.dp)
                                                .background(if (isRoomUnlocked) BookOliveSoft else BookButterCream)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "$roomCollectedCount/${objs.size}",
                                                fontFamily = PixelSilkscreenFontFamily,
                                                fontSize = 10.sp,
                                                color = if (isRoomUnlocked) BookOliveDark else BookWoodDark
                                            )
                                        }
                                    }
                                }

                                // 2x2 Stamp Grid
                                val rows = objs.chunked(2)
                                rows.forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        pair.forEach { obj ->
                                            val stamped = obj.id in stampedIds
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .background(if (stamped) BookSealRed else BookWoodMid.copy(alpha = 0.4f))
                                                    .padding(1.5.dp)
                                                    .background(if (stamped) BookSealSoft else BookParchmentWarm.copy(alpha = 0.45f))
                                                    .padding(horizontal = 8.dp, vertical = 7.dp)
                                                    .testTag("stamp_cell_${obj.id}")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = if (stamped) obj.emoji else "❔",
                                                        fontSize = 15.sp
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = obj.shortLabel,
                                                            fontFamily = PixelDotGothicFontFamily,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (stamped) BookOutline else BookMutedInk,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = if (stamped) "인장 완료💮" else "미수집",
                                                            fontFamily = GowunDodumFontFamily,
                                                            fontSize = 10.5.sp,
                                                            color = if (stamped) BookSealRed else BookMutedInk
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }

                                // Room Secret Golden Spot Reward Card
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isRoomUnlocked) BookOliveDark else BookWoodMid.copy(alpha = 0.6f))
                                        .padding(1.5.dp)
                                        .background(if (isRoomUnlocked) BookOliveSoft else BookParchmentWarm.copy(alpha = 0.65f))
                                        .padding(9.dp)
                                ) {
                                    if (isRoomUnlocked) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = BookAmberWarm,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = secretSpot.rewardTitle,
                                                    fontFamily = PixelDotGothicFontFamily,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = BookOliveDark
                                                )
                                            }
                                            Text(
                                                text = "📍 ${secretSpot.spotPlaceName} · ${secretSpot.rewardDescription}",
                                                fontFamily = GowunDodumFontFamily,
                                                fontSize = 11.5.sp,
                                                color = BookOutline
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 44.dp)
                                                    .stardewPixelWoodFrame(
                                                        fillColor = BookOliveMid,
                                                        woodColor = BookOliveDark,
                                                        bevelLight = BookOliveLight,
                                                        bevelShadow = BookOutline,
                                                        showRivets = false
                                                    )
                                                    .clickable { onAddSecretSpotToItinerary(secretSpot) }
                                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                                    .testTag("stamp_secret_add_${room.id}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "✨ 히든 스팟 내 일정에 담기",
                                                    fontFamily = PixelDotGothicFontFamily,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = BookInnerCream
                                                )
                                            }
                                        }
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = "잠김",
                                                tint = BookMutedInk,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "${secretSpot.stampTitle}: ${objs.size}곳 모두 수집 시 ${cityName} 히든 스팟 해금",
                                                fontFamily = GowunDodumFontFamily,
                                                fontSize = 11.5.sp,
                                                color = BookMutedInk
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}
