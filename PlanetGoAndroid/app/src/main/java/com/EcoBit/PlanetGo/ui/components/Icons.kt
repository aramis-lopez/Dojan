package com.EcoBit.PlanetGo.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Compost
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Factory
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.IceSkating
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsBar
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WineBar
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.rounded.Plumbing
import androidx.compose.ui.graphics.vector.ImageVector

/** Vocabulario de íconos usado por content.json (mismo mapa en iOS con SF Symbols). */
fun pgIcon(key: String): ImageVector = when (key) {
    "plug" -> Icons.Rounded.Power
    "bulb" -> Icons.Outlined.Lightbulb
    "sun" -> Icons.Rounded.WbSunny
    "tv" -> Icons.Rounded.Tv
    "fridge" -> Icons.Rounded.Kitchen
    "washer" -> Icons.Rounded.LocalLaundryService
    "fan" -> Icons.Rounded.Air
    "bolt" -> Icons.Rounded.Bolt
    "drop" -> Icons.Rounded.WaterDrop
    "shower" -> Icons.Rounded.Shower
    "faucet" -> Icons.Rounded.Plumbing
    "toilet" -> Icons.Rounded.Wc
    "bucket" -> Icons.Rounded.Opacity
    "car" -> Icons.Rounded.DirectionsCar
    "bus" -> Icons.Rounded.DirectionsBus
    "bike" -> Icons.AutoMirrored.Rounded.DirectionsBike
    "walk" -> Icons.AutoMirrored.Rounded.DirectionsWalk
    "tree" -> Icons.Rounded.Park
    "leaf" -> Icons.Rounded.Eco
    "wind" -> Icons.Rounded.Air
    "smoke", "cloud" -> Icons.Rounded.Cloud
    "fire" -> Icons.Rounded.LocalFireDepartment
    "factory" -> Icons.Rounded.Factory
    "trash" -> Icons.Rounded.Delete
    "recycle" -> Icons.Rounded.Recycling
    "battery" -> Icons.Rounded.BatteryChargingFull
    "bottle" -> Icons.Rounded.LocalDrink
    "box" -> Icons.Rounded.Inventory2
    "paper" -> Icons.Rounded.Description
    "apple" -> Icons.Rounded.Compost
    "can" -> Icons.Rounded.SportsBar
    "glass" -> Icons.Rounded.WineBar
    "shirt" -> Icons.Rounded.Checkroom
    "shoe" -> Icons.Rounded.IceSkating
    "bag" -> Icons.Rounded.ShoppingBag
    "cup" -> Icons.Rounded.Coffee
    "seed" -> Icons.Rounded.Spa
    "worm" -> Icons.Rounded.BugReport
    "fish" -> Icons.Rounded.SetMeal
    "bear" -> Icons.Rounded.Pets
    "money" -> Icons.Rounded.AttachMoney
    "clock" -> Icons.Rounded.Schedule
    "home" -> Icons.Rounded.Home
    "plant" -> Icons.Rounded.LocalFlorist
    "pizza", "meat", "beans" -> Icons.Rounded.Restaurant
    "sprout" -> Icons.Rounded.Grass
    "earth" -> Icons.Rounded.Public
    "ice" -> Icons.Rounded.AcUnit
    "star" -> Icons.Rounded.Star
    "check" -> Icons.Rounded.Check
    "heart" -> Icons.Rounded.Favorite
    "tools" -> Icons.Rounded.Build
    "store" -> Icons.Rounded.Storefront
    "phone" -> Icons.Rounded.Phone
    else -> Icons.Rounded.Eco
}
