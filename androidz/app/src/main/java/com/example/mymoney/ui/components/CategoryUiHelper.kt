package com.example.mymoney.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Work
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.mymoney.data.model.CategoryItem
import com.example.mymoney.ui.theme.*
import com.example.mymoney.util.CustomIconCodec
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

data class CategoryVisual(
    val icon: ImageVector,
    val bgColor: Color,
    val tintColor: Color,
    val customBitmap: ImageBitmap? = null
)

data class VcnIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val bgColor: Color,
    val tintColor: Color
) {
    fun toVisual(): CategoryVisual = CategoryVisual(icon, bgColor, tintColor)
}

object CategoryUiHelper {

    const val USD_EXCHANGE_RATE = 25_000.0

    var activeCurrencyCode by mutableStateOf("VND")

    // Tự động ánh xạ tên danh mục -> iconKey người dùng đã chọn để hiển thị đồng bộ toàn app
    var categoryIconMap by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    fun syncCategoryIcons(categories: List<CategoryItem>) {
        val mapped = buildMap {
            categories.forEach { cat ->
                val name = cat.name?.trim()
                val key = cat.iconName?.trim()
                if (!name.isNullOrBlank() && !key.isNullOrBlank()) {
                    put(name, key)
                }
            }
        }
        if (mapped != categoryIconMap) {
            categoryIconMap = mapped
        }
    }

    // Kho 18 icon đa dạng cho Ví & Tài khoản
    val walletIconCatalog: List<VcnIconOption>
        get() = listOf(
            VcnIconOption("Wallet", "Ví điện tử", Icons.Default.AccountBalanceWallet, PastelOrange, VcnOrange),
            VcnIconOption("CreditCard", "Thẻ ATM", Icons.Default.CreditCard, PastelBlue, Color(0xFF1E88E5)),
            VcnIconOption("Cash", "Tiền mặt", Icons.Default.Payments, PastelGreen, VcnGreen),
            VcnIconOption("Savings", "Ngân hàng", Icons.Default.AccountBalance, PastelPink, Color(0xFFD81B60)),
            VcnIconOption("Piggy", "Tiết kiệm", Icons.Default.Savings, PastelPurple, Color(0xFF8E24AA)),
            VcnIconOption("Trending", "Đầu tư", Icons.AutoMirrored.Filled.TrendingUp, PastelTeal, Color(0xFF00897B)),
            VcnIconOption("Exchange", "Ngoại tệ", Icons.Default.CurrencyExchange, PastelYellow, Color(0xFFF9A825)),
            VcnIconOption("QrCode", "QR Pay", Icons.Default.QrCode2, PastelOrange, VcnOrange),
            VcnIconOption("Phone", "Mobile Pay", Icons.Default.PhoneAndroid, PastelBlue, Color(0xFF1E88E5)),
            VcnIconOption("Dollar", "Tiền dự trữ", Icons.Default.AttachMoney, PastelGreen, VcnGreen),
            VcnIconOption("Business", "Công việc", Icons.Default.BusinessCenter, PastelPurple, Color(0xFF8E24AA)),
            VcnIconOption("Store", "Kinh doanh", Icons.Default.Storefront, PastelTeal, Color(0xFF00897B)),
            VcnIconOption("Family", "Gia đình", Icons.Default.Groups, PastelPink, Color(0xFFD81B60)),
            VcnIconOption("Home", "Quỹ nhà", Icons.Default.Home, PastelYellow, Color(0xFFF59E0B)),
            VcnIconOption("Travel", "Du lịch", Icons.Default.Flight, PastelBlue, Color(0xFF1E88E5)),
            VcnIconOption("Gift", "Quỹ thưởng", Icons.Default.CardGiftcard, PastelPink, Color(0xFFD81B60)),
            VcnIconOption("Shield", "Dự phòng", Icons.Default.Security, PastelGreen, VcnGreen),
            VcnIconOption("Star", "Ưu tiên", Icons.Default.Star, PastelOrange, VcnOrange)
        )

    // Kho 24 icon đa dạng cho Danh mục Thu / Chi
    val categoryIconCatalog: List<VcnIconOption>
        get() = listOf(
            VcnIconOption("Fastfood", "Ăn uống", Icons.Default.Fastfood, PastelOrange, VcnOrange),
            VcnIconOption("Cafe", "Cà phê", Icons.Default.Coffee, PastelYellow, Color(0xFFD97706)),
            VcnIconOption("DirectionsCar", "Di chuyển", Icons.Default.DirectionsCar, PastelBlue, Color(0xFF1E88E5)),
            VcnIconOption("Gas", "Xăng xe", Icons.Default.LocalGasStation, PastelOrange, VcnOrange),
            VcnIconOption("ShoppingBag", "Mua sắm", Icons.Default.ShoppingBag, PastelPurple, Color(0xFF8E24AA)),
            VcnIconOption("Grocery", "Siêu thị", Icons.Default.LocalGroceryStore, PastelGreen, VcnGreen),
            VcnIconOption("Clothes", "Thời trang", Icons.Default.Checkroom, PastelPink, Color(0xFFD81B60)),
            VcnIconOption("Receipt", "Hóa đơn", Icons.Default.Receipt, PastelTeal, Color(0xFF00897B)),
            VcnIconOption("Electric", "Điện nước", Icons.Default.Bolt, PastelYellow, Color(0xFFF59E0B)),
            VcnIconOption("Wifi", "Internet", Icons.Default.Wifi, PastelBlue, Color(0xFF1E88E5)),
            VcnIconOption("Home", "Nhà cửa", Icons.Default.Home, PastelTeal, Color(0xFF00897B)),
            VcnIconOption("Movie", "Giải trí", Icons.Default.Movie, PastelPink, Color(0xFFD81B60)),
            VcnIconOption("Game", "Trò chơi", Icons.Default.SportsEsports, PastelPurple, Color(0xFF8E24AA)),
            VcnIconOption("Music", "Âm nhạc", Icons.Default.MusicNote, PastelPink, Color(0xFFD81B60)),
            VcnIconOption("Favorite", "Sức khỏe", Icons.Default.Favorite, PastelGreen, VcnGreen),
            VcnIconOption("Fitness", "Thể thao", Icons.Default.FitnessCenter, PastelTeal, Color(0xFF00897B)),
            VcnIconOption("Beauty", "Làm đẹp", Icons.Default.Spa, PastelPink, Color(0xFFD81B60)),
            VcnIconOption("School", "Giáo dục", Icons.Default.School, PastelYellow, Color(0xFFF9A825)),
            VcnIconOption("Work", "Công việc", Icons.Default.Work, PastelBlue, Color(0xFF1E88E5)),
            VcnIconOption("Wallet", "Thu nhập", Icons.Default.Wallet, PastelGreen, VcnGreen),
            VcnIconOption("Gift", "Quà tặng", Icons.Default.CardGiftcard, PastelOrange, VcnOrange),
            VcnIconOption("Flight", "Du lịch", Icons.Default.Flight, PastelBlue, Color(0xFF1E88E5)),
            VcnIconOption("Pets", "Thú cưng", Icons.Default.Pets, PastelYellow, Color(0xFFD97706)),
            VcnIconOption("Child", "Gia đình", Icons.Default.ChildCare, PastelPurple, Color(0xFF8E24AA)),
            VcnIconOption("MoreHoriz", "Khác", Icons.Default.MoreHoriz, PastelYellow, Color(0xFFF59E0B))
        )

    private val vndFormat: ThreadLocal<DecimalFormat> = object : ThreadLocal<DecimalFormat>() {
        override fun initialValue(): DecimalFormat {
            val symbols = DecimalFormatSymbols(Locale.GERMANY).apply {
                groupingSeparator = '.'
                decimalSeparator = ','
            }
            return DecimalFormat("#,###", symbols)
        }
    }

    private val usdFormat: ThreadLocal<DecimalFormat> = object : ThreadLocal<DecimalFormat>() {
        override fun initialValue(): DecimalFormat {
            val symbols = DecimalFormatSymbols(Locale.US).apply {
                groupingSeparator = ','
                decimalSeparator = '.'
            }
            return DecimalFormat("#,##0.00", symbols)
        }
    }

    fun formatVnd(amount: Double?): String {
        val safe = amount ?: 0.0
        return if (activeCurrencyCode == "USD") {
            val usd = safe / USD_EXCHANGE_RATE
            val fmt = usdFormat.get()!!
            if (usd < 0) "-$${fmt.format(-usd)}" else "$${fmt.format(usd)}"
        } else {
            "${vndFormat.get()!!.format(safe)} đ"
        }
    }

    fun formatNumberOnly(amount: Double?): String {
        val safe = amount ?: 0.0
        return if (activeCurrencyCode == "USD") {
            usdFormat.get()!!.format(safe / USD_EXCHANGE_RATE)
        } else {
            vndFormat.get()!!.format(safe)
        }
    }

    fun formatRawVnd(amount: Double?): String = "${vndFormat.get()!!.format(amount ?: 0.0)} đ"

    fun defaultCategoryIconKey(categoryName: String?): String {
        return when (categoryName) {
            "Ăn uống" -> "Fastfood"
            "Di chuyển" -> "DirectionsCar"
            "Mua sắm" -> "ShoppingBag"
            "Hóa đơn" -> "Receipt"
            "Giải trí" -> "Movie"
            "Sức khỏe" -> "Favorite"
            "Giáo dục" -> "School"
            "Thu nhập" -> "Wallet"
            else -> "MoreHoriz"
        }
    }

    fun resolveCategoryIconKey(categoryName: String?, explicitIconName: String? = null): String {
        val candidate = explicitIconName?.takeIf { it.isNotBlank() }
            ?: categoryName?.trim()?.let { categoryIconMap[it] }
            ?: defaultCategoryIconKey(categoryName)
        if (CustomIconCodec.isCustomIcon(candidate)) return candidate
        return if (categoryIconCatalog.any { it.key == candidate }) candidate else defaultCategoryIconKey(categoryName)
    }

    fun resolveWalletIconKey(iconName: String?): String {
        val candidate = iconName?.takeIf { it.isNotBlank() } ?: "Wallet"
        if (CustomIconCodec.isCustomIcon(candidate)) return candidate
        return if (walletIconCatalog.any { it.key == candidate }) candidate else "Wallet"
    }

    fun getCategoryVisual(categoryName: String?, iconName: String? = null): CategoryVisual {
        val resolvedKey = resolveCategoryIconKey(categoryName, iconName)
        if (CustomIconCodec.isCustomIcon(resolvedKey)) {
            val bmp = CustomIconCodec.decodeIconToBitmap(resolvedKey)
            if (bmp != null) {
                return CategoryVisual(
                    icon = Icons.Default.Image,
                    bgColor = VcnSoftGray,
                    tintColor = VcnOrange,
                    customBitmap = bmp
                )
            }
        }
        return categoryIconCatalog.firstOrNull { it.key == resolvedKey }?.toVisual()
            ?: CategoryVisual(Icons.Default.MoreHoriz, PastelYellow, Color(0xFFF59E0B))
    }

    fun getWalletVisual(iconName: String?): CategoryVisual {
        val resolvedKey = resolveWalletIconKey(iconName)
        if (CustomIconCodec.isCustomIcon(resolvedKey)) {
            val bmp = CustomIconCodec.decodeIconToBitmap(resolvedKey)
            if (bmp != null) {
                return CategoryVisual(
                    icon = Icons.Default.Image,
                    bgColor = VcnSoftGray,
                    tintColor = VcnOrange,
                    customBitmap = bmp
                )
            }
        }
        return walletIconCatalog.firstOrNull { it.key == resolvedKey }?.toVisual()
            ?: CategoryVisual(Icons.Default.AccountBalanceWallet, PastelOrange, VcnOrange)
    }
}
