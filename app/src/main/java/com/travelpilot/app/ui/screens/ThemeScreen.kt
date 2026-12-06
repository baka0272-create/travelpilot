package com.travelpilot.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.travelpilot.app.data.repository.AiCompleteTripDraft
import com.travelpilot.app.data.repository.DestinationOverview
import com.travelpilot.app.ui.components.DestinationOverviewBox
import com.travelpilot.app.ui.components.FirebaseSampleAiNoticeBanner
import com.travelpilot.app.ui.components.IosSegmentedControl
import com.travelpilot.app.ui.components.PixelDrinkThemeSprite
import com.travelpilot.app.ui.components.PixelHeroAtmosphereOverlay
import com.travelpilot.app.ui.components.PixelPilotPortrait
import com.travelpilot.app.ui.components.PixelPlaneLoadingRow
import com.travelpilot.app.ui.components.RetroButtonTone
import com.travelpilot.app.ui.components.RetroCardTone
import com.travelpilot.app.ui.components.RetroPixelButton
import com.travelpilot.app.ui.components.RetroPixelCard
import com.travelpilot.app.ui.components.RetroPixelDottedDivider
import com.travelpilot.app.ui.components.bannerDrawableForKey
import com.travelpilot.app.ui.components.formatKrw
import com.travelpilot.app.ui.state.UiState
import com.travelpilot.app.ui.theme.TealSeafoam

private data class ThemeCoursePreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val city: String,
    val days: Int,
    val budgetKrw: Long,
    val bannerKey: String,
    val spotsPreview: List<String>,
    val keyLandmarks: String,
    val signatureFoods: String,
    val culturalFeatures: String
)

private data class DrinkThemeSpec(
    val key: String,
    val subtitle: String,
    val heroBannerKey: String,
    val courses: List<ThemeCoursePreset>
)

private val drinkThemes = listOf(
    DrinkThemeSpec(
        key = "맥주",
        subtitle = "양조장 투어부터 로컬 크래프트 탭룸까지 시원한 맥주 코스",
        heroBannerKey = "tokyo",
        courses = listOf(
            ThemeCoursePreset(
                id = "beer_sapporo",
                title = "삿포로 맥주원 & 오타루 펍 3일",
                subtitle = "갓 뽑은 생맥주와 징기스칸 · 운하 브루어리",
                city = "삿포로",
                days = 3,
                budgetKrw = 1_150_000L,
                bannerKey = "tokyo",
                spotsPreview = listOf("삿포로 맥주 박물관", "비어가든 징기스칸", "오타루 맥주 창고"),
                keyLandmarks = "삿포로 맥주 박물관 · 오타루 운하 · 오도리 공원",
                signatureFoods = "징기스칸 양고기 구이 · 미소 라멘 · 수프 카레",
                culturalFeatures = "붉은 벽돌 개척 건축과 일본 맥주 발상지의 양조 장인 문화"
            ),
            ThemeCoursePreset(
                id = "beer_tokyo",
                title = "도쿄 에비스 & 다이칸야마 수제맥주 3일",
                subtitle = "에비스 기념관 · 스프링밸리 브루어리 · 호피 거리",
                city = "도쿄",
                days = 3,
                budgetKrw = 1_350_000L,
                bannerKey = "tokyo",
                spotsPreview = listOf("에비스 맥주 기념관", "스프링밸리 브루어리", "아사쿠사 호피 거리"),
                keyLandmarks = "에비스 가든 플레이스 · 아사쿠사 호피 거리 · 시부야 미야시타 파크",
                signatureFoods = "이자카야 야키토리 · 몬자야키 · 크래프트 페어링 플래터",
                culturalFeatures = "세련된 다이칸야마 브루펍과 서민적인 아사쿠사 노포 거리의 공존"
            ),
            ThemeCoursePreset(
                id = "beer_jeju",
                title = "제주 로컬 브루어리 & 애월 펍 2일",
                subtitle = "감귤·유채 로컬 에일과 바다 노을 펍",
                city = "제주",
                days = 2,
                budgetKrw = 650_000L,
                bannerKey = "island",
                spotsPreview = listOf("한림 로컬 양조장", "애월 오션뷰 펍", "동문시장 캔 포장"),
                keyLandmarks = "애월 해안도로 · 협재 해수욕장 · 제주 동문시장",
                signatureFoods = "제주 흑돼지 · 감귤 에일 · 갈치회·딱새우",
                culturalFeatures = "제주 화산 암반수와 로컬 농산물을 활용한 수제 맥주·선셋 휴양 문화"
            )
        )
    ),
    DrinkThemeSpec(
        key = "와인",
        subtitle = "도심 내추럴 와인바부터 언덕 위 포도밭 와이너리 산책까지",
        heroBannerKey = "paris",
        courses = listOf(
            ThemeCoursePreset(
                id = "wine_paris",
                title = "파리 생제르맹 와인바 & 몽마르트 4일",
                subtitle = "내추럴 와인 셀러 · 센강 피크닉 · 몽마르트 포도밭",
                city = "파리",
                days = 4,
                budgetKrw = 2_400_000L,
                bannerKey = "paris",
                spotsPreview = listOf("생제르맹 와인바", "르 마레 셀러", "몽마르트 포도밭"),
                keyLandmarks = "에펠탑 · 생제르맹 데 프레 · 몽마르트 언덕 포도밭",
                signatureFoods = "아티장 치즈·샤퀴테리 · 바게트 · 부르고뉴 내추럴 와인",
                culturalFeatures = "테라스 카페에서 대화를 나누는 살롱 문화와 센강변 피크닉 일상"
            ),
            ThemeCoursePreset(
                id = "wine_florence",
                title = "피렌체 & 토스카나 키안티 와이너리 3일",
                subtitle = "트러플 파스타와 키안티 클라시코 오크통 시음",
                city = "피렌체",
                days = 3,
                budgetKrw = 2_100_000L,
                bannerKey = "paris",
                spotsPreview = listOf("피렌체 중앙시장", "키안티 와이너리", "미켈란젤로 선셋"),
                keyLandmarks = "피렌체 두오모 · 베키오 다리 · 미켈란젤로 광장",
                signatureFoods = "티본스테이크(비스테카) · 트러플 파스타 · 키안티 클라시코",
                culturalFeatures = "르네상스 예술 유산과 구릉 지대 가족 경영 와이너리 전통"
            )
        )
    ),
    DrinkThemeSpec(
        key = "니혼슈",
        subtitle = "명수(名水) 양조장 비교 시음과 제철 사시미·오반자이 페어링",
        heroBannerKey = "tokyo",
        courses = listOf(
            ThemeCoursePreset(
                id = "sake_kyoto",
                title = "교토 후시미 양조장 & 사케 로드 3일",
                subtitle = "겟케이칸 박물관 · 18종 사케 시음 · 기온 폰토초",
                city = "교토",
                days = 3,
                budgetKrw = 1_300_000L,
                bannerKey = "tokyo",
                spotsPreview = listOf("겟케이칸 박물관", "후시미 유메햐쿠슈", "기온 폰토초 골목"),
                keyLandmarks = "후시미 이나리·사케 지구 · 기온 폰토초 · 니시키 시장",
                signatureFoods = "교토 오반자이 · 유도후(두부요리) · 쥰마이 다이긴죠",
                culturalFeatures = "천년 고도의 목조 골목과 지하 명수(名水)를 빚은 정갈한 양조 전통"
            ),
            ThemeCoursePreset(
                id = "sake_tokyo",
                title = "도쿄 야에스·긴자 사케 타치노미 3일",
                subtitle = "전국 지자케 스탠드바 · 츠키지 사시미 & 아츠캉",
                city = "도쿄",
                days = 3,
                budgetKrw = 1_400_000L,
                bannerKey = "tokyo",
                spotsPreview = listOf("도쿄역 사케 스탠드", "츠키지 시장", "긴자 코리도 거리"),
                keyLandmarks = "츠키지 장외시장 · 긴자 거리 · 도쿄역 야에스",
                signatureFoods = "제철 참치 사시미 · 오뎅 & 아츠캉(따뜻한 사케)",
                culturalFeatures = "퇴근 후 서서 가볍게 한 잔 나누는 도쿄 특유의 타치노미(스탠딩 바) 문화"
            )
        )
    ),
    DrinkThemeSpec(
        key = "소츄",
        subtitle = "규슈 정통 고구마·보리 소츄 양조장과 야타이·온천의 여유",
        heroBannerKey = "island",
        courses = listOf(
            ThemeCoursePreset(
                id = "shochu_kagoshima",
                title = "가고시마 사츠마 고구마소츄 & 온천 3일",
                subtitle = "항아리 숙성 이모쇼추 · 흑돼지 오유와리 · 모래찜질",
                city = "가고시마",
                days = 3,
                budgetKrw = 1_250_000L,
                bannerKey = "island",
                spotsPreview = listOf("사츠마 양조장", "텐몬칸 흑돼지", "이부스키 온천"),
                keyLandmarks = "사쿠라지마 화산 · 센간엔 정원 · 이부스키 모래 온천",
                signatureFoods = "가고시마 흑돼지 샤부 · 사츠마아게 · 고구마 소츄(이모쇼추)",
                culturalFeatures = "활화산 풍경 속 온천 휴양과 따뜻한 물에 소주를 타 마시는 오유와리 전통"
            ),
            ThemeCoursePreset(
                id = "shochu_fukuoka",
                title = "후쿠오카 하카타 야타이 & 보리소츄 3일",
                subtitle = "나카스 포장마차 모츠나베 · 무기쇼추 온더락",
                city = "후쿠오카",
                days = 3,
                budgetKrw = 1_050_000L,
                bannerKey = "tokyo",
                spotsPreview = listOf("나카스 야타이", "다자이후 찻집", "하카타 야키토리"),
                keyLandmarks = "나카스 강변 야타이 거리 · 다자이후 텐만구 · 오호리 공원",
                signatureFoods = "모츠나베(곱창전골) · 돈코츠 라멘 · 야키토리 & 보리소츄",
                culturalFeatures = "강변 포장마차에서 현지인과 어깨를 맞대고 즐기는 정감 있는 규슈 밤 문화"
            )
        )
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeScreen(
    themePlanState: UiState<AiCompleteTripDraft>,
    onSelectCourse: (themeCategory: String, courseId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val activeTheme = drinkThemes[selectedTabIndex]

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PixelPilotPortrait(
                    isTalking = themePlanState is UiState.Loading,
                    size = 46.dp
                )
                Column {
                    Text(
                        text = "주류 테마 여행",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "테마를 고르고 코스만 누르면 바로 일정이 완성돼요",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 4 Theme Tabs: 맥주, 와인, 니혼슈, 소츄
        item {
            IosSegmentedControl(
                options = drinkThemes.map { it.key },
                selectedIndex = selectedTabIndex,
                onSelect = { selectedTabIndex = it },
                testTags = drinkThemes.map { "theme_tab_${it.key}" }
            )
        }

        // Featured Theme Card with 16-bit Pixel Drink Sprite + 1-Tap Retro Pixel CTA
        item {
            val primaryCourse = activeTheme.courses.first()
            RetroPixelCard(
                modifier = Modifier.fillMaxWidth(),
                tone = RetroCardTone.Parchment,
                cornerRadius = 16.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PixelDrinkThemeSprite(theme = activeTheme.key)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${activeTheme.key} 투어 테마",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = activeTheme.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    RetroPixelButton(
                        onClick = { onSelectCourse(activeTheme.key, primaryCourse.id) },
                        enabled = themePlanState !is UiState.Loading,
                        tone = RetroButtonTone.Cobalt,
                        cornerRadius = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("theme_quick_generate_button")
                    ) {
                        if (themePlanState is UiState.Loading) {
                            PixelPlaneLoadingRow(label = "테마 일정 생성 중...")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "딸깍! ${activeTheme.key} 베스트 일정 바로 짜기",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    AnimatedVisibility(visible = themePlanState is UiState.Success || themePlanState is UiState.Error) {
                        when (themePlanState) {
                            is UiState.Success -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = TealSeafoam.copy(alpha = 0.12f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = TealSeafoam,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "${themePlanState.data.title} 세팅 완료!",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            is UiState.Error -> {
                                Text(
                                    text = themePlanState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "추천 ${activeTheme.key} 코스 (${activeTheme.courses.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        // Clickable Retro Pixel Course Cards
        items(activeTheme.courses, key = { it.id }) { course ->
            RetroPixelCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("theme_course_${course.id}"),
                tone = RetroCardTone.IvoryClean,
                cornerRadius = 16.dp,
                onClick = if (themePlanState !is UiState.Loading) {
                    { onSelectCourse(activeTheme.key, course.id) }
                } else null
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    ) {
                        Image(
                            painter = painterResource(id = bannerDrawableForKey(course.bannerKey)),
                            contentDescription = "${course.city} 픽셀 배경",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        PixelHeroAtmosphereOverlay(modifier = Modifier.fillMaxSize())
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "${course.city} · ${course.days}일 · ${formatKrw(course.budgetKrw)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = course.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = course.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            course.spotsPreview.forEach { spot ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                                ) {
                                    Text(
                                        text = spot,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        DestinationOverviewBox(
                            overview = DestinationOverview(
                                cityName = course.city,
                                keyLandmarks = course.keyLandmarks,
                                signatureFoods = course.signatureFoods,
                                culturalFeatures = course.culturalFeatures
                            ),
                            modifier = Modifier.testTag("theme_course_briefing_${course.id}")
                        )

                        RetroPixelDottedDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "클릭해서 일정 만들기 →",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        item {
            FirebaseSampleAiNoticeBanner()
        }
    }
}
