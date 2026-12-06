package com.travelpilot.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.travelpilot.app.R
import com.travelpilot.app.ui.components.PixelParchment
import com.travelpilot.app.ui.components.PixelPilotPortrait
import com.travelpilot.app.ui.components.RetroButtonTone
import com.travelpilot.app.ui.components.RetroCardTone
import com.travelpilot.app.ui.components.RetroPixelButton
import com.travelpilot.app.ui.components.RetroPixelCard
import com.travelpilot.app.ui.components.RetroPixelDottedDivider
import com.travelpilot.app.ui.theme.IosBlue
import com.travelpilot.app.ui.theme.RoseAlert
import com.travelpilot.app.ui.theme.SkyBlue
import com.travelpilot.app.ui.theme.TealSeafoam
import com.travelpilot.app.util.GoogleAuthHelper
import com.travelpilot.app.util.GoogleAuthHelper.findActivity
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    onSignedIn: (FirebaseUser) -> Unit,
    onContinueWithoutLogin: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (onContinueWithoutLogin != null) {
        BackHandler(onBack = onContinueWithoutLogin)
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var isCheckingAutoSignIn by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val activity = context.findActivity()
        if (activity == null) {
            isCheckingAutoSignIn = false
            return@LaunchedEffect
        }
        GoogleAuthHelper.attemptAutoSignIn(
            activity = activity,
            onSuccess = { user ->
                isCheckingAutoSignIn = false
                onSignedIn(user)
            },
            onNoSavedCredential = {
                isCheckingAutoSignIn = false
            },
            onError = { err ->
                isCheckingAutoSignIn = false
                errorMessage = err
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        PixelParchment,
                        Color(0xFFFDF8EE),
                        SkyBlue.copy(alpha = 0.14f)
                    )
                )
            )
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            PixelPilotPortrait(
                isTalking = isLoading || isCheckingAutoSignIn,
                size = 84.dp
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.auth_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            RetroPixelCard(
                modifier = Modifier.fillMaxWidth(),
                tone = RetroCardTone.IvoryClean,
                cornerRadius = 18.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.auth_benefits_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    RetroPixelDottedDivider()
                    AuthFeatureBullet(
                        icon = Icons.Rounded.Timeline,
                        tint = IosBlue,
                        title = "이곳을 다녀간 사람이 이어서 간 곳",
                        desc = "다른 여행자가 실제로 연달아 방문한 다음 코스를 실시간으로 확인합니다."
                    )
                    AuthFeatureBullet(
                        icon = Icons.Rounded.Search,
                        tint = TealSeafoam,
                        title = "특정 장소를 검색한 사람이 함께 찾은 곳",
                        desc = "검색한 명소와 함께 조회된 인기 스팟을 홈·일정·지도에서 바로 담을 수 있습니다."
                    )
                    AuthFeatureBullet(
                        icon = Icons.Rounded.Explore,
                        tint = Color(0xFFD97706),
                        title = "내 동선과 검색 이력 안전 보관",
                        desc = "Google 계정으로 방문·검색 기록을 안전하게 보호하면서 전체 동선 통계를 공유합니다."
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoseAlert.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_error_banner")
                ) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = RoseAlert,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            RetroPixelButton(
                onClick = {
                    val activity = context.findActivity()
                    if (activity == null) {
                        errorMessage = "로그인 화면을 시작할 수 없습니다. 앱을 다시 열어 주세요."
                        return@RetroPixelButton
                    }
                    errorMessage = null
                    scope.launch {
                        GoogleAuthHelper.signInWithGoogleButton(
                            activity = activity,
                            onLoading = { isLoading = it },
                            onSuccess = onSignedIn,
                            onError = { errorMessage = it }
                        )
                    }
                },
                enabled = !isLoading && !isCheckingAutoSignIn,
                tone = RetroButtonTone.Cobalt,
                cornerRadius = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("google_sign_in_button")
            ) {
                if (isLoading || isCheckingAutoSignIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isCheckingAutoSignIn) "로그인 상태 확인 중..." else "Google 인증 중...",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Login,
                        contentDescription = stringResource(R.string.auth_google_cta),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.auth_google_cta),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (onContinueWithoutLogin != null) {
                RetroPixelButton(
                    onClick = onContinueWithoutLogin,
                    tone = RetroButtonTone.Wood,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("continue_without_login_button")
                ) {
                    Text(
                        text = "로그인 없이 계속 둘러보기 (개발 모드)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun AuthFeatureBullet(
    icon: ImageVector,
    tint: Color,
    title: String,
    desc: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = tint.copy(alpha = 0.14f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier
                    .padding(7.dp)
                    .size(18.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
