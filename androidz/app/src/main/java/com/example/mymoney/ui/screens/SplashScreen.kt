package com.example.mymoney.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymoney.R
import com.example.mymoney.ui.theme.VcnOrange
import com.example.mymoney.ui.theme.VcnOrangeGradientEnd
import com.example.mymoney.ui.theme.VcnOrangeGradientStart
import com.example.mymoney.ui.theme.VcnTextPrimary
import com.example.mymoney.ui.theme.VcnTextSecondary
import com.example.mymoney.ui.theme.VcnThemeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Màn hình khởi động tối giản: nền gradient pastel dịu mắt cùng logo,
 * tên ứng dụng, dòng giới thiệu nhanh và thanh tải mảnh bên dưới.
 */
@Composable
fun VcnSplashScreen(
    onFinished: () -> Unit
) {
    val isDark = VcnThemeState.isDark
    val contentAlpha = remember { Animatable(0f) }
    val loadProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            contentAlpha.animateTo(1f, tween(durationMillis = 260, easing = FastOutSlowInEasing))
        }
        launch {
            loadProgress.animateTo(1f, tween(durationMillis = 920, easing = LinearEasing))
        }
        delay(980)
        onFinished()
    }

    val bgGradient = if (isDark) {
        listOf(Color(0xFF0F131C), Color(0xFF141926), Color(0xFF1A151B))
    } else {
        listOf(Color(0xFFFFF8F2), Color(0xFFFFFDFB), Color(0xFFFFF0E4))
    }
    val glowTopRight = if (isDark) Color(0x2EFF6E1A) else Color(0x32FF8A3D)
    val glowBottomLeft = if (isDark) Color(0x26FF9447) else Color(0x2EFFB47A)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(bgGradient))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowTopRight, Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.14f),
                    radius = size.width * 0.78f
                ),
                center = Offset(size.width * 0.88f, size.height * 0.14f),
                radius = size.width * 0.78f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowBottomLeft, Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.84f),
                    radius = size.width * 0.76f
                ),
                center = Offset(size.width * 0.12f, size.height * 0.84f),
                radius = size.width * 0.76f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp)
                .alpha(contentAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(1f))

            Image(
                painter = painterResource(id = R.drawable.vcn_logo),
                contentDescription = "Logo VCN",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(106.dp)
                    .shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(26.dp),
                        ambientColor = VcnOrange,
                        spotColor = VcnOrange
                    )
                    .clip(RoundedCornerShape(26.dp))
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "VCN",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.5.sp,
                color = VcnTextPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Quản lý chi tiêu cá nhân thông minh",
                style = MaterialTheme.typography.bodyMedium,
                color = VcnTextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .padding(bottom = 44.dp)
                    .width(140.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(VcnOrange.copy(alpha = if (isDark) 0.24f else 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fraction = loadProgress.value.coerceIn(0f, 1f))
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(VcnOrangeGradientStart, VcnOrangeGradientEnd)
                            )
                        )
                )
            }
        }
    }
}
