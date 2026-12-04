package com.example.mymoney.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.example.mymoney.ui.theme.VcnCardSurface
import com.example.mymoney.ui.theme.VcnSoftGray
import com.example.mymoney.ui.theme.VcnThemeState

@Composable
private fun rememberSkeletonBrush(): Brush {
    val shimmerColors = if (VcnThemeState.isDark) {
        listOf(
            Color(0xFF252C38),
            Color(0xFF323B4B),
            Color(0xFF252C38)
        )
    } else {
        listOf(
            Color(0xFFE5E7EB),
            Color(0xFFF3F4F6),
            Color(0xFFE5E7EB)
        )
    }
    val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
    val translateAnim = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeleton_offset"
    )
    return Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnim.value - 300f, 0f),
        end = Offset(translateAnim.value, 300f)
    )
}

@Composable
private fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp)
) {
    val brush = rememberSkeletonBrush()
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
    )
}

@Composable
fun DashboardSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VcnSoftGray)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header skeleton
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SkeletonBox(Modifier.width(70.dp).height(12.dp))
                SkeletonBox(Modifier.width(120.dp).height(20.dp))
            }
            SkeletonBox(Modifier.size(38.dp), CircleShape)
        }

        // Balance Card skeleton
        SkeletonBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp),
            shape = RoundedCornerShape(20.dp)
        )

        // Daily limit card skeleton
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SkeletonBox(Modifier.width(120.dp).height(16.dp))
                    SkeletonBox(Modifier.width(90.dp).height(20.dp), RoundedCornerShape(12.dp))
                }
                SkeletonBox(Modifier.width(140.dp).height(26.dp))
                SkeletonBox(Modifier.fillMaxWidth().height(8.dp), RoundedCornerShape(4.dp))
                SkeletonBox(Modifier.fillMaxWidth(0.7f).height(12.dp))
            }
        }

        // Chart skeleton
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SkeletonBox(Modifier.width(150.dp).height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    listOf(0.4f, 0.6f, 0.3f, 0.8f, 0.5f, 0.45f, 0.9f).forEach { h ->
                        SkeletonBox(
                            modifier = Modifier
                                .width(18.dp)
                                .fillMaxHeight(h),
                            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                        )
                    }
                }
            }
        }

        // List items skeleton
        ListSkeletonItems(count = 3)
    }
}

@Composable
fun ListSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VcnSoftGray)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SkeletonBox(Modifier.width(140.dp).height(24.dp))
        SkeletonBox(Modifier.fillMaxWidth().height(46.dp), RoundedCornerShape(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonBox(Modifier.width(84.dp).height(30.dp), RoundedCornerShape(15.dp))
            SkeletonBox(Modifier.width(84.dp).height(30.dp), RoundedCornerShape(15.dp))
            SkeletonBox(Modifier.width(84.dp).height(30.dp), RoundedCornerShape(15.dp))
        }
        SkeletonBox(Modifier.fillMaxWidth().height(72.dp), RoundedCornerShape(14.dp))
        ListSkeletonItems(count = 5)
    }
}

@Composable
fun BudgetSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VcnSoftGray)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SkeletonBox(Modifier.width(140.dp).height(24.dp))
        SkeletonBox(Modifier.fillMaxWidth().height(130.dp), RoundedCornerShape(18.dp))
        SkeletonBox(Modifier.fillMaxWidth().height(44.dp), RoundedCornerShape(12.dp))
        ListSkeletonItems(count = 4)
    }
}

@Composable
private fun ListSkeletonItems(count: Int) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            repeat(count) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SkeletonBox(Modifier.size(40.dp), CircleShape)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SkeletonBox(Modifier.width(130.dp).height(14.dp))
                            SkeletonBox(Modifier.width(90.dp).height(10.dp))
                        }
                    }
                    SkeletonBox(Modifier.width(72.dp).height(14.dp))
                }
            }
        }
    }
}
