package com.example.mymoney.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymoney.R
import com.example.mymoney.ui.components.vcnOutlinedTextFieldColors
import com.example.mymoney.ui.theme.*
import com.example.mymoney.util.VcnFeedbackManager
import kotlinx.coroutines.delay

@Composable
fun RegisterScreen(
    message: String,
    isLoading: Boolean = false,
    pendingVerificationEmail: String? = null,
    onRegister: (String, String) -> Unit,
    onCheckVerified: (Boolean) -> Unit = {},
    onResendVerification: () -> Unit = {},
    onCancelVerification: () -> Unit = {},
    onBack: () -> Unit
) {
    val view = LocalView.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }
    var localMessage by remember(message) { mutableStateOf(message) }

    LaunchedEffect(message) {
        if (message.isNotBlank()) {
            localMessage = message
        }
    }

    // Tự động kiểm tra ngầm mỗi 3 giây khi đang chờ người dùng bấm link xác minh trong hộp thư
    LaunchedEffect(pendingVerificationEmail) {
        if (pendingVerificationEmail != null) {
            while (true) {
                delay(3000L)
                onCheckVerified(true)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VcnSoftGray)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(VcnOrangeGradientStart, VcnOrangeGradientEnd)
                    )
                )
        ) {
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

            Image(
                painter = painterResource(id = R.drawable.vcn_logo_mark),
                contentDescription = "Logo VCN",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(120.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (pendingVerificationEmail != null) {
                    "Xác minh email để hoàn tất đăng ký"
                } else {
                    "Tạo tài khoản đồng bộ đám mây"
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.94f)
            )

            Spacer(modifier = Modifier.height(44.dp))

            Surface(
                shape = RoundedCornerShape(26.dp),
                color = VcnCardSurface,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, VcnDividerGray),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (pendingVerificationEmail != null) {
                    // Bước 2: Chờ người dùng xác nhận email thật rồi mới chuyển sang Đăng nhập
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .background(VcnOrangeLight, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MarkEmailRead,
                                contentDescription = null,
                                tint = VcnOrange,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Xác minh địa chỉ email",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = VcnTextPrimary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Chúng tôi đã gửi liên kết xác minh tới:\n$pendingVerificationEmail\n\nVui lòng mở hộp thư (hoặc Spam) bấm vào liên kết để kích hoạt tài khoản.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VcnTextSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            color = VcnOrangeLight,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, VcnOrangeBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    color = VcnOrange,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Đang chờ bạn bấm link xác nhận trong email...",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VcnOrange
                                )
                            }
                        }

                        if (localMessage.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            val isPositive = localMessage.contains("Đã gửi", true) ||
                                localMessage.contains("thành công", true)
                            Surface(
                                color = if (isPositive) VcnGreenBg else VcnRedBg,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isPositive) VcnGreen.copy(alpha = 0.25f) else VcnRed.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = localMessage,
                                    color = if (isPositive) VcnGreen else VcnRed,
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
                                onCheckVerified(false)
                            },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VcnOrange,
                                contentColor = Color.White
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
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Tôi đã xác nhận email", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = {
                                VcnFeedbackManager.playTap(view)
                                onResendVerification()
                            },
                            enabled = !isLoading,
                            border = BorderStroke(1.dp, VcnOrangeBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = VcnOrange),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text("Gửi lại email xác minh", fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        TextButton(
                            onClick = {
                                VcnFeedbackManager.playTap(view)
                                localMessage = ""
                                onCancelVerification()
                            },
                            enabled = !isLoading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Hủy / Dùng email khác",
                                color = VcnTextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    // Bước 1: Nhập thông tin đăng ký
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 26.dp)
                    ) {
                        Text(
                            text = "Đăng ký tài khoản",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = VcnTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Bạn cần xác nhận email thật để hoàn tất kích hoạt tài khoản",
                            style = MaterialTheme.typography.bodySmall,
                            color = VcnTextSecondary
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email") },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = VcnOrange) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            shape = RoundedCornerShape(14.dp),
                            colors = vcnOutlinedTextFieldColors(),
                            enabled = !isLoading,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Mật khẩu (tối thiểu 6 ký tự)") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = VcnOrange) },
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
                            enabled = !isLoading,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = { Text("Xác nhận mật khẩu") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = VcnOrange) },
                            trailingIcon = {
                                IconButton(onClick = { confirmVisible = !confirmVisible }) {
                                    Icon(
                                        imageVector = if (confirmVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = "Hiện/ẩn mật khẩu",
                                        tint = VcnTextSecondary
                                    )
                                }
                            },
                            visualTransformation = if (confirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = RoundedCornerShape(14.dp),
                            colors = vcnOutlinedTextFieldColors(),
                            enabled = !isLoading,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        if (localMessage.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            val isPositive = localMessage.contains("thành công", true) ||
                                localMessage.contains("Đã gửi", true)
                            Surface(
                                color = if (isPositive) VcnGreenBg else VcnOrangeLight,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isPositive) VcnGreen.copy(alpha = 0.25f) else VcnOrangeBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = localMessage,
                                    color = if (isPositive) VcnGreen else VcnOrange,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Button(
                            onClick = {
                                VcnFeedbackManager.playTap(view)
                                val trimmedEmail = email.trim()
                                val validEmail = android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() &&
                                    trimmedEmail.substringAfter('@', "").substringAfterLast('.', "").length >= 2
                                when {
                                    trimmedEmail.isBlank() -> localMessage = "Vui lòng nhập email."
                                    !validEmail -> localMessage = "Email không đúng định dạng (ví dụ: tenban@gmail.com)."
                                    password.length < 6 -> localMessage = "Mật khẩu phải có ít nhất 6 ký tự."
                                    password != confirmPassword -> localMessage = "Mật khẩu xác nhận không khớp."
                                    else -> {
                                        localMessage = "Đang gửi email xác minh..."
                                        onRegister(trimmedEmail, password)
                                    }
                                }
                            },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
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
                                Text("Đăng ký", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            if (pendingVerificationEmail == null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Đã có tài khoản? ", style = MaterialTheme.typography.bodySmall, color = VcnTextSecondary)
                    Text(
                        text = "Quay lại đăng nhập",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = VcnOrange,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = !isLoading) { onBack() }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
