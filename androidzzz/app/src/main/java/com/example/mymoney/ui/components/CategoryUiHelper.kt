package com.example.mymoney.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.mymoney.ui.theme.*
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

data class CategoryVisual(
    val icon: ImageVector,
    val bgColor: Color,
    val tintColor: Color
)

object CategoryUiHelper {

    private val vndFormat: DecimalFormat by lazy {
        val symbols = DecimalFormatSymbols(Locale.GERMANY).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        DecimalFormat("#,###", symbols)
    }

    fun formatVnd(amount: Double?): String {
        val safe = amount ?: 0.0
        return "${vndFormat.format(safe)} đ"
    }

    fun formatNumberOnly(amount: Double?): String {
        val safe = amount ?: 0.0
        return vndFormat.format(safe)
    }

    fun getCategoryVisual(categoryName: String?): CategoryVisual {
        return when (categoryName) {
            "Ăn uống" -> CategoryVisual(Icons.Default.Fastfood, PastelOrange, VcnOrange)
            "Di chuyển" -> CategoryVisual(Icons.Default.DirectionsCar, PastelBlue, Color(0xFF1E88E5))
            "Mua sắm" -> CategoryVisual(Icons.Default.ShoppingBag, PastelPurple, Color(0xFF8E24AA))
            "Hóa đơn" -> CategoryVisual(Icons.Default.Receipt, PastelTeal, Color(0xFF00897B))
            "Giải trí" -> CategoryVisual(Icons.Default.Movie, PastelPink, Color(0xFFD81B60))
            "Sức khỏe" -> CategoryVisual(Icons.Default.Favorite, PastelGreen, VcnGreen)
            "Giáo dục" -> CategoryVisual(Icons.Default.School, PastelYellow, Color(0xFFF9A825))
            "Thu nhập" -> CategoryVisual(Icons.Default.Wallet, PastelGreen, VcnGreen)
            else -> CategoryVisual(Icons.Default.MoreHoriz, PastelYellow, Color(0xFFF59E0B))
        }
    }

    fun getWalletVisual(iconName: String?): CategoryVisual {
        return when (iconName) {
            "CreditCard" -> CategoryVisual(Icons.Default.CreditCard, PastelBlue, Color(0xFF1E88E5))
            "Cash" -> CategoryVisual(Icons.Default.Payments, PastelGreen, VcnGreen)
            "Savings" -> CategoryVisual(Icons.Default.AccountBalance, PastelPink, Color(0xFFD81B60))
            else -> CategoryVisual(Icons.Default.AccountBalanceWallet, PastelOrange, VcnOrange)
        }
    }
}
