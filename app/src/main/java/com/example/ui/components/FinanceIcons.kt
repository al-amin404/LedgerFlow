package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.local.entity.CategoryEntity
import com.example.data.model.WalletType

object FinanceIcons {
    val categoryIconKeys = listOf(
        "FOOD" to Icons.Rounded.Restaurant,
        "COFFEE" to Icons.Rounded.LocalCafe,
        "FASTFOOD" to Icons.Rounded.Fastfood,
        "GROCERY" to Icons.Rounded.LocalGroceryStore,
        "SHOPPING" to Icons.Rounded.ShoppingBag,
        "CART" to Icons.Rounded.ShoppingCart,
        "TRANSPORT" to Icons.Rounded.DirectionsCar,
        "BUS" to Icons.Rounded.DirectionsBus,
        "FUEL" to Icons.Rounded.LocalGasStation,
        "TRAVEL" to Icons.Rounded.Flight,
        "BILLS" to Icons.Rounded.ReceiptLong,
        "HOME" to Icons.Rounded.Home,
        "ELECTRICITY" to Icons.Rounded.Bolt,
        "INTERNET" to Icons.Rounded.Wifi,
        "PHONE" to Icons.Rounded.Smartphone,
        "HEALTH" to Icons.Rounded.Favorite,
        "MEDICAL" to Icons.Rounded.LocalHospital,
        "FITNESS" to Icons.Rounded.FitnessCenter,
        "ENTERTAINMENT" to Icons.Rounded.SportsEsports,
        "MOVIE" to Icons.Rounded.Movie,
        "MUSIC" to Icons.Rounded.MusicNote,
        "SUBSCRIPTIONS" to Icons.Rounded.Subscriptions,
        "SALARY" to Icons.Rounded.AttachMoney,
        "BUSINESS" to Icons.Rounded.BusinessCenter,
        "FREELANCE" to Icons.Rounded.Laptop,
        "INVESTMENT" to Icons.Rounded.TrendingUp,
        "ALLOWANCE" to Icons.Rounded.Payments,
        "GIFT" to Icons.Rounded.CardGiftcard,
        "SAVINGS" to Icons.Rounded.Savings,
        "TROPHY" to Icons.Rounded.EmojiEvents,
        "FLAG" to Icons.Rounded.Flag,
        "BIKE" to Icons.Rounded.DirectionsBike,
        "BANK" to Icons.Rounded.AccountBalance,
        "EDUCATION" to Icons.Rounded.School,
        "BOOKS" to Icons.Rounded.MenuBook,
        "PETS" to Icons.Rounded.Pets,
        "REPAIRS" to Icons.Rounded.Build,
        "BEAUTY" to Icons.Rounded.Spa,
        "LAUNDRY" to Icons.Rounded.LocalLaundryService,
        "INSURANCE" to Icons.Rounded.Security,
        "CHARITY" to Icons.Rounded.VolunteerActivism,
        "FAMILY" to Icons.Rounded.ChildCare,
        "PHOTOGRAPHY" to Icons.Rounded.CameraAlt,
        "STAR" to Icons.Rounded.Star,
        "OTHER" to Icons.Rounded.MoreHoriz
    )

    val goalIconKeys = listOf(
        "SAVINGS",
        "TROPHY",
        "PHONE",
        "FREELANCE",
        "TRAVEL",
        "BIKE",
        "TRANSPORT",
        "HOME",
        "EDUCATION",
        "HEALTH",
        "SHOPPING",
        "GIFT",
        "FLAG",
        "STAR"
    )

    fun categoryIcon(key: String): ImageVector {
        return categoryIconKeys.firstOrNull { it.first == key }?.second ?: Icons.Rounded.Category
    }

    fun resolveCategoryIcon(name: String, categories: List<CategoryEntity>): ImageVector {
        val matched = categories.firstOrNull { it.name.equals(name, ignoreCase = true) }
        return if (matched != null) categoryIcon(matched.iconKey) else categoryIconByName(name)
    }

    fun categoryIconByName(name: String): ImageVector {
        val lower = name.lowercase()
        return when {
            lower.contains("coffee") || lower.contains("tea") || lower.contains("cafe") -> Icons.Rounded.LocalCafe
            lower.contains("burger") || lower.contains("snack") || lower.contains("fast") -> Icons.Rounded.Fastfood
            lower.contains("food") || lower.contains("dining") || lower.contains("meal") -> Icons.Rounded.Restaurant
            lower.contains("grocery") || lower.contains("market") -> Icons.Rounded.LocalGroceryStore
            lower.contains("shop") -> Icons.Rounded.ShoppingBag
            lower.contains("petrol") || lower.contains("fuel") || lower.contains("gas") -> Icons.Rounded.LocalGasStation
            lower.contains("bus") || lower.contains("train") || lower.contains("metro") -> Icons.Rounded.DirectionsBus
            lower.contains("transport") || lower.contains("car") || lower.contains("uber") -> Icons.Rounded.DirectionsCar
            lower.contains("rent") || lower.contains("home") || lower.contains("house") -> Icons.Rounded.Home
            lower.contains("electric") || lower.contains("power") -> Icons.Rounded.Bolt
            lower.contains("wifi") || lower.contains("internet") -> Icons.Rounded.Wifi
            lower.contains("phone") || lower.contains("mobile") -> Icons.Rounded.Smartphone
            lower.contains("bill") || lower.contains("util") -> Icons.Rounded.ReceiptLong
            lower.contains("hospital") || lower.contains("doctor") || lower.contains("clinic") -> Icons.Rounded.LocalHospital
            lower.contains("gym") || lower.contains("fit") -> Icons.Rounded.FitnessCenter
            lower.contains("health") || lower.contains("med") -> Icons.Rounded.Favorite
            lower.contains("movie") || lower.contains("cinema") -> Icons.Rounded.Movie
            lower.contains("music") -> Icons.Rounded.MusicNote
            lower.contains("subscr") -> Icons.Rounded.Subscriptions
            lower.contains("entertain") || lower.contains("game") -> Icons.Rounded.SportsEsports
            lower.contains("salary") || lower.contains("income") || lower.contains("loan") -> Icons.Rounded.AttachMoney
            lower.contains("business") -> Icons.Rounded.BusinessCenter
            lower.contains("freelance") -> Icons.Rounded.Laptop
            lower.contains("invest") -> Icons.Rounded.TrendingUp
            lower.contains("allowance") -> Icons.Rounded.Payments
            lower.contains("gift") -> Icons.Rounded.CardGiftcard
            lower.contains("saving") || lower.contains("emergency") || lower.contains("retire") -> Icons.Rounded.Savings
            lower.contains("edu") || lower.contains("tuition") -> Icons.Rounded.School
            lower.contains("book") -> Icons.Rounded.MenuBook
            lower.contains("travel") || lower.contains("flight") -> Icons.Rounded.Flight
            lower.contains("pet") -> Icons.Rounded.Pets
            lower.contains("repair") || lower.contains("maint") -> Icons.Rounded.Build
            lower.contains("charity") || lower.contains("donat") -> Icons.Rounded.VolunteerActivism
            lower.contains("family") || lower.contains("kid") || lower.contains("child") -> Icons.Rounded.ChildCare
            lower.contains("insur") -> Icons.Rounded.Security
            else -> Icons.Rounded.MoreHoriz
        }
    }

    fun walletIcon(type: WalletType): ImageVector = when (type) {
        WalletType.CASH -> Icons.Rounded.AccountBalanceWallet
        WalletType.MFS -> Icons.Rounded.Smartphone
        WalletType.BANK -> Icons.Rounded.AccountBalance
        WalletType.CREDIT_CARD -> Icons.Rounded.CreditCard
        WalletType.SAVINGS -> Icons.Rounded.Savings
    }
}
