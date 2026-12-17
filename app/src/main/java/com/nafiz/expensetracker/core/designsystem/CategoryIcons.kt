package com.nafiz.expensetracker.core.designsystem

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

object CategoryIcons {

    val AVAILABLE_ICONS: List<String> = listOf(
        "utensils",
        "shopping-bag",
        "car",
        "graduation-cap",
        "heart-pulse",
        "wifi",
        "film",
        "smartphone",
        "zap",
        "home",
        "user",
        "plane",
        "wallet",
        "laptop",
        "store",
        "gift",
        "coins",
        "coffee",
        "bus",
        "book-open",
        "briefcase",
        "shield",
        "tag"
    )

    val CATEGORY_COLOR_SWATCHES: List<String> = listOf(
        "#229ED9",
        "#16A085",
        "#E76F51",
        "#8B6FC0",
        "#E9A23B",
        "#E11D48",
        "#0EA5E9",
        "#10B981",
        "#F59E0B",
        "#64748B"
    )

    fun resolve(iconKey: String): ImageVector = when (iconKey.lowercase()) {
        "utensils" -> Icons.Rounded.Restaurant
        "shopping-bag" -> Icons.Rounded.ShoppingBag
        "car" -> Icons.Rounded.DirectionsCar
        "graduation-cap" -> Icons.Rounded.School
        "heart-pulse" -> Icons.Rounded.MedicalServices
        "wifi" -> Icons.Rounded.Wifi
        "film" -> Icons.Rounded.Movie
        "smartphone" -> Icons.Rounded.PhoneAndroid
        "zap" -> Icons.Rounded.ElectricBolt
        "home" -> Icons.Rounded.Home
        "user" -> Icons.Rounded.Person
        "plane" -> Icons.Rounded.Flight
        "wallet" -> Icons.Rounded.AccountBalanceWallet
        "laptop" -> Icons.Rounded.Laptop
        "store" -> Icons.Rounded.Storefront
        "gift" -> Icons.Rounded.CardGiftcard
        "coins" -> Icons.Rounded.MonetizationOn
        "coffee" -> Icons.Rounded.LocalCafe
        "bus" -> Icons.Rounded.DirectionsBus
        "book-open" -> Icons.Rounded.Book
        "briefcase" -> Icons.Rounded.Work
        "shield" -> Icons.Rounded.Security
        else -> Icons.Rounded.Tag
    }
}
