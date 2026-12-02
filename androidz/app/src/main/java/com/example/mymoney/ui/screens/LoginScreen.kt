package com.example.mymoney.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymoney.R
import com.example.mymoney.ui.components.vcnOutlinedTextFieldColors
import com.example.mymoney.ui.theme.*
import com.example.mymoney.util.VcnFeedbackManager

@Composable
fun LoginScreen(
    message: String = "",
    isLoading: Boolean = false,
    isGoogleLoading: Boolean = false,
    onLogin: (String, String) -> Unit,
    onGoogleSignIn: () -> Unit = {},
    onRegister: () -> Unit,
    onForgotPassword: () -> Unit,
    onResendVerification: (String, String) -> Unit,
    onContinueAsGuest: () -> Unit = {}
) {
    val view = LocalView.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val anyLoading = isLoading || isGoogleLoading
    val canSubmit = !anyLoading && email.isNotBlank() && password.isNotBlank()
    val isPositiveMessage = message.contains("thành công", true) ||
        message.contains("Đã gửi", true) ||
        message.contains("Đã đăng ký", true) ||
        message.contains("nâng cấp", true)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VcnSoftGray)
    ) {
        // Nền Hero cam thương hiệu tràn liền mạch lên tận thanh WiFi/pin/giờ
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(346.dp)
                .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(VcnOrangeGradientStart, VcnOrangeGradientEnd)
                    )
                )
        ) {
            // Họa tiết ánh sáng tròn tối giản tăng độ sâu sang trọng
            Box(
                modifier = Modifier
                    .size(230.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 68.dp, y = (-52).dp)
                    .background(Color.White.copy(alpha = 0.10f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(165.dp)
                    .align(Alignment.BottomStart)
                    .offset(x = (-44).dp, y = 44.dp)
                    .background(Color.White.copy(alpha = 0.08f), CircleShape)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(36.dp))

            // Logo ví trắng sắc nét kích thước lớn nổi bật trên nền Hero cam
            Image(
                painter = painterResource(id = R.drawable.vcn_logo_mark),
                contentDescription = "Logo VCN",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(124.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Quản lý chi tiêu cá nhân thông minh",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.94f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(44.dp))

            // Thẻ Đăng nhập trắng nổi trên nền Hero cam
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = VcnCardSurface,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, VcnDividerGray),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 24.dp)
                ) {
                    Text(
                        text = "Đăng nhập",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = VcnTextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Chào mừng bạn quay lại sổ chi tiêu",
                        style = MaterialTheme.typography.bodySmall,
                        color = VcnTextSecondary
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "Email",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = VcnTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        placeholder = { Text("tenban@gmail.com", color = VcnTextSecondary) },
                        leadingIcon = {
                            Icon(Icons.Default.Email, contentDescription = null, tint = VcnOrange)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(14.dp),
                        colors = vcnOutlinedTextFieldColors(),
                        enabled = !anyLoading,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Mật khẩu",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = VcnTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        placeholder = { Text("Nhập mật khẩu của bạn", color = VcnTextSecondary) },
                        leadingIcon = {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = VcnOrange)
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = "Hiện/ẩn mật khẩu",
                                    tint = VcnTextSecondary
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(14.dp),
                        colors = vcnOutlinedTextFieldColors(),
                        enabled = !anyLoading,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        Text(
                            text = "Quên mật khẩu?",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = VcnOrange,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = !anyLoading) { onForgotPassword() }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                    }

                    if (message.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = if (isPositiveMessage) VcnGreenBg else VcnRedBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isPositiveMessage) VcnGreen.copy(alpha = 0.25f) else VcnRed.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = message,
                                color = if (isPositiveMessage) VcnGreen else VcnRed,
                                style = MaterialTheme.typography.bodySmall,
                                lineHeight = 18.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            VcnFeedbackManager.playTap(view)
                            onLogin(email.trim(), password)
                        },
                        enabled = canSubmit,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VcnOrange,
                            contentColor = Color.White,
                            disabledContainerColor = if (VcnThemeState.isDark) Color(0xFF2B3344) else Color(0xFFE5E7EB),
                            disabledContentColor = VcnTextSecondary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text("Đăng nhập", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (email.isNotBlank() && password.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(
                            onClick = { onResendVerification(email.trim(), password) },
                            enabled = !anyLoading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Gửi lại email xác minh",
                                style = MaterialTheme.typography.labelMedium,
                                color = VcnTextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Đăng nhập nhanh Google — nằm ngay dưới bảng Đăng nhập và trên "Chưa có tài khoản? Đăng ký ngay"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = VcnDividerGray)
                Text(
                    text = "Hoặc đăng nhập nhanh",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = VcnTextSecondary
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = VcnDividerGray)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = VcnCardSurface,
                shadowElevation = 2.dp,
                border = BorderStroke(1.2.dp, VcnDividerGray),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = !anyLoading) {
                        VcnFeedbackManager.playTap(view)
                        onGoogleSignIn()
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isGoogleLoading) {
                        CircularProgressIndicator(
                            color = VcnOrange,
                            strokeWidth = 2.2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Đang mở chọn tài khoản Gmail...",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = VcnTextPrimary
                        )
                    } else {
                        GoogleBrandGlyph(size = 22.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Tiếp tục với Google",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = VcnTextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Chưa có tài khoản? ",
                    style = MaterialTheme.typography.bodySmall,
                    color = VcnTextSecondary
                )
                Text(
                    text = "Đăng ký ngay",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = VcnOrange,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(enabled = !anyLoading) { onRegister() }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
                onClick = onContinueAsGuest,
                enabled = !anyLoading
            ) {
                Icon(
                    imageVector = Icons.Default.PersonOutline,
                    contentDescription = null,
                    tint = VcnTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Tiếp tục với chế độ Khách",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = VcnTextSecondary
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

/**
 * Biểu tượng chữ G 4 màu chuẩn Google sắc nét vẽ bằng Canvas (không mờ trên mọi DPI).
 */
@Composable
private fun GoogleBrandGlyph(size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val strokeWidth = this.size.minDimension * 0.20f
        val inset = strokeWidth / 2f
        val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 150f,
            sweepAngle = 68f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 42f,
            sweepAngle = 112f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -8f,
            sweepAngle = 54f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(this.size.width * 0.52f, this.size.height * 0.50f),
            end = Offset(this.size.width - inset * 0.4f, this.size.height * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt
        )
    }
}
