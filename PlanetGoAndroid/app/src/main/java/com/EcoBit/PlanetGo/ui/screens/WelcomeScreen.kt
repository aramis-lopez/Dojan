package com.EcoBit.PlanetGo.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.EcoBit.PlanetGo.AppViewModel
import com.EcoBit.PlanetGo.ui.components.ButtonStyle
import com.EcoBit.PlanetGo.ui.components.GameButton
import com.EcoBit.PlanetGo.ui.components.Screen
import com.EcoBit.PlanetGo.ui.mascot.Brote
import com.EcoBit.PlanetGo.ui.mascot.BroteMood
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import kotlinx.coroutines.launch

@Composable
fun WelcomeScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val pop = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }

    Screen(bg = PG.LeafLight) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            Box(Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }) {
                Brote(size = 200.dp, mood = if (loading) BroteMood.Think else BroteMood.Wave)
            }
            Spacer(Modifier.height(24.dp))
            Text("PlanetGo", style = PGType.Display.copy(color = PG.LeafDark, fontSize = 40.sp))
            Spacer(Modifier.height(8.dp))
            Text("Cuida el planeta en familia, jugando", style = PGType.Body.copy(color = PG.InkSoft), textAlign = TextAlign.Center)
            Spacer(Modifier.weight(1.2f))

            error?.let {
                Text(it, style = PGType.Caption.copy(color = PG.Coral), textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 12.dp))
            }
            if (loading) {
                CircularProgressIndicator(color = PG.Leaf, modifier = Modifier.padding(bottom = 16.dp))
            }
            GameButton("Empezar con Google", enabled = !loading) {
                loading = true; error = null
                scope.launch {
                    vm.signInWithGoogle(context).onFailure { e -> error = signInErrorMessage(e) }
                    loading = false
                }
            }
            Spacer(Modifier.height(12.dp))
            GameButton("Ya tengo cuenta", style = ButtonStyle.Secondary, enabled = !loading) {
                loading = true; error = null
                scope.launch {
                    vm.signInWithGoogle(context).onFailure { e -> error = signInErrorMessage(e) }
                    loading = false
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "Explorar sin cuenta (modo demo)",
                style = PGType.Caption.copy(color = PG.LeafDark),
                modifier = Modifier.clickable(enabled = !loading) { vm.startDemo() }.padding(8.dp).alpha(if (loading) 0.4f else 1f),
            )
            Text(
                "Al continuar aceptas el aviso de privacidad",
                style = PGType.Caption.copy(fontSize = 11.sp, color = PG.Muted),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Traduce el error de inicio de sesión a un mensaje claro (y deja el detalle técnico en Logcat). */
private fun signInErrorMessage(e: Throwable): String? {
    android.util.Log.e("PlanetGoAuth", "Error al iniciar sesión con Google", e)
    val msg = e.message.orEmpty()
    return when {
        e is androidx.credentials.exceptions.GetCredentialCancellationException -> null
        e is androidx.credentials.exceptions.NoCredentialException ->
            "No encontramos una cuenta de Google en este teléfono. Agrega una en Ajustes > Cuentas e inténtalo de nuevo."
        "OPERATION_NOT_ALLOWED" in msg || "operation-not-allowed" in msg ->
            "El inicio con Google no está activado en Firebase (Authentication > Método de acceso > Google)."
        "network" in msg.lowercase() -> "Sin conexión. Revisa tu internet o prueba el modo demo."
        else -> "No pudimos iniciar sesión con Google. Detalle: ${msg.take(140)}"
    }
}
