package com.EcoBit.PlanetGo.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.EcoBit.PlanetGo.AppViewModel
import com.EcoBit.PlanetGo.ui.components.GameButton
import com.EcoBit.PlanetGo.ui.components.PGCard
import com.EcoBit.PlanetGo.ui.components.Pill
import com.EcoBit.PlanetGo.ui.components.TopBar
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Cupón canjeado: QR con fecha de vencimiento para mostrar en el comercio aliado. */
@Composable
fun CouponScreen(vm: AppViewModel, nav: NavController) {
    val r = vm.openedCoupon ?: run { nav.popBackStack(); return }
    val c = vm.content.coupons.firstOrNull { it.id == r.couponId } ?: run { nav.popBackStack(); return }
    val qr = remember(r.code) { qrBitmap("PLANETGO|${r.couponId}|${r.code}|${r.expiresAt}") }
    val expires = Instant.ofEpochMilli(r.expiresAt).atZone(ZoneId.systemDefault()).toLocalDate()
        .format(DateTimeFormatter.ofPattern("d 'de' MMMM", Locale.forLanguageTag("es-MX")))

    Column(Modifier.fillMaxSize().background(PG.SunLight).systemBarsPadding()) {
        TopBar(onBack = { nav.popBackStack() })
        PGCard(Modifier.fillMaxWidth().padding(20.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(c.longTitle, style = PGType.Title.copy(fontSize = 24.sp))
                Spacer(Modifier.height(4.dp))
                Text(c.partner, style = PGType.Caption)
                Spacer(Modifier.height(16.dp))
                Image(qr.asImageBitmap(), "Código QR del cupón", Modifier.size(230.dp), filterQuality = FilterQuality.None)
                Spacer(Modifier.height(8.dp))
                Text(r.code, style = PGType.BodyBold.copy(letterSpacing = 2.sp, color = PG.InkSoft))
                Spacer(Modifier.height(12.dp))
                Pill("Vence el $expires", PG.Coral, PG.CoralLight)
            }
        }
        Spacer(Modifier.weight(1f))
        Column(Modifier.padding(20.dp)) { GameButton("Listo") { nav.popBackStack() } }
    }
}

private fun qrBitmap(text: String, size: Int = 512): Bitmap {
    val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, mapOf(EncodeHintType.MARGIN to 1))
    val ink = 0xFF173A2A.toInt(); val white = 0xFFFFFFFF.toInt()
    val pixels = IntArray(size * size) { i -> if (matrix[i % size, i / size]) ink else white }
    return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
}
