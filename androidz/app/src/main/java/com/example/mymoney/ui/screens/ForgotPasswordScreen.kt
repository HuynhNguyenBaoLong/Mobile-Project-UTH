package com.example.mymoney.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mymoney.R
import com.example.mymoney.ui.components.vcnOutlinedTextFieldColors
import com.example.mymoney.ui.theme.*

@Composable
fun ForgotPasswordScreen(
    message: String,
    isLoading: Boolean = false,
    onReset: (String) -> Unit,
    onBack: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var isSent by remember { mutableStateOf(false) }
    var localMessage by remember(message) { mutableStateOf(message) }

    LaunchedEffect(message) {
        if (message.isNotBlank()) {
            localMessage = message
            if (message.contains("thành công", ignoreCase = true) || message.contains("Đã gửi", ignoreCase = true)) {
                isSent = true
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
                text = "Khôi phục mật khẩu tài khoản",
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isSent) {
                        Text(
                            text = "Đã gửi email khôi phục!",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = VcnGreen,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Đã gửi liên kết đặt lại mật khẩu đến:\n$email\n\nVui lòng kiểm tra hộp thư (hoặc Spam) để đổi mật khẩu.",
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium,
                            color = VcnTextSecondary
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = onBack,
                            colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Text("Quay lại đăng nhập", fontWeight = FontWeight.Bold)
                        }
                        TextButton(
                            onClick = {
                                isSent = false
                                localMessage = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Nhập email khác / Gửi lại", color = VcnOrange, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Text(
                            text = "Quên mật khẩu",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = VcnTextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Nhập email đã đăng ký để nhận liên kết đặt lại mật khẩu.",
                            textAlign = TextAlign.Center,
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
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        if (localMessage.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(text = localMessage, color = VcnOrange, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = {
                                if (email.isBlank()) {
                                    localMessage = "Vui lòng nhập email."
                                } else {
                                    localMessage = "Đang gửi email..."
                                    onReset(email.trim())
                                }
                            },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Text("Gửi email đặt lại mật khẩu", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                            Text("Quay lại đăng nhập", color = VcnTextSecondary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
