package com.EcoBit.PlanetGo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.EcoBit.PlanetGo.AppViewModel
import com.EcoBit.PlanetGo.data.AuthState
import com.EcoBit.PlanetGo.data.Profile
import com.EcoBit.PlanetGo.ui.components.Avatar
import com.EcoBit.PlanetGo.ui.components.AvatarPickerDialog
import com.EcoBit.PlanetGo.ui.components.ButtonStyle
import com.EcoBit.PlanetGo.ui.components.ConfirmDialog
import com.EcoBit.PlanetGo.ui.components.GameButton
import com.EcoBit.PlanetGo.ui.components.KidDialog
import com.EcoBit.PlanetGo.ui.components.PGCard
import com.EcoBit.PlanetGo.ui.components.PinDialog
import com.EcoBit.PlanetGo.ui.mascot.Brote
import com.EcoBit.PlanetGo.ui.mascot.BroteMood
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType

@Composable
fun AccountScreen(vm: AppViewModel, nav: NavController, onSwitchProfile: () -> Unit) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val p = profile ?: return
    if (p.isKid) KidAccount(vm, p, onSwitchProfile) else ParentAccount(vm, nav, p, onSwitchProfile)
}

@Composable
private fun KidAccount(vm: AppViewModel, p: Profile, onSwitch: () -> Unit) {
    var picking by remember { mutableStateOf(false) }
    if (picking) AvatarPickerDialog(p.avatar, "Elige tu compañero", onDismiss = { picking = false }) { vm.setAvatar(p.id, it); picking = false }
    Column(Modifier.fillMaxSize().background(PG.AirLight).statusBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(16.dp))
        com.EcoBit.PlanetGo.ui.components.EditableAvatar(p.name, p.colorIndex, p.avatar, 96.dp) { picking = true }
        Spacer(Modifier.height(10.dp))
        Text(p.name, style = PGType.Title)
        Text("Guardián del Planeta", style = PGType.Caption)
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KidStat(Modifier.weight(1f), Icons.Rounded.LocalFireDepartment, p.visibleStreak().toString(), "días", PG.Coral)
            KidStat(Modifier.weight(1f), Icons.Rounded.Star, p.stars.toString(), "estrellas", PG.SunDark)
            KidStat(Modifier.weight(1f), Icons.Rounded.TaskAlt, p.lessonsDone.toString(), "lecciones", PG.LeafDark)
        }
        Spacer(Modifier.height(24.dp))
        Brote(size = 130.dp, mood = BroteMood.Happy)
        Text("¡Cada día cuidas más el planeta!", style = PGType.Subheading)
        Spacer(Modifier.height(24.dp))
        GameButton("Cambiar de perfil", style = ButtonStyle.Secondary, icon = Icons.Rounded.SwapHoriz, onClick = onSwitch)
    }
}

@Composable
private fun KidStat(modifier: Modifier, icon: ImageVector, value: String, label: String, color: Color) {
    PGCard(modifier) {
        Icon(icon, null, tint = color, modifier = Modifier.align(Alignment.CenterHorizontally))
        Text(value, style = PGType.Heading.copy(color = color), modifier = Modifier.align(Alignment.CenterHorizontally))
        Text(label, style = PGType.Caption, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun ParentAccount(vm: AppViewModel, nav: NavController, p: Profile, onSwitch: () -> Unit) {
    val family by vm.family.collectAsStateWithLifecycle()
    val auth by vm.authState.collectAsStateWithLifecycle()
    val f = family ?: return
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Profile?>(null) }
    var pinStep by remember { mutableStateOf(0) } // 1 = nuevo PIN
    var askDelete by remember { mutableStateOf(false) }
    var askLogout by remember { mutableStateOf(false) }
    var editingSelf by remember { mutableStateOf(false) }
    val email = (auth as? AuthState.SignedIn)?.let { if (it.demo) "Modo demo (sin cuenta)" else it.email }.orEmpty()

    Column(Modifier.fillMaxSize().background(PG.Background).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { editingSelf = true }) {
            Avatar(p.name, p.colorIndex, 64.dp, avatar = p.avatar)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(p.name, style = PGType.Title)
                Text("Administra la familia · $email", style = PGType.Caption)
            }
        }
        Spacer(Modifier.height(16.dp))
        // Misiones de peques por aprobar
        f.approvals.forEach { a ->
            val kid = f.profile(a.profileId)
            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(18.dp)).background(PG.CoralLight).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(a.profileName, kid?.colorIndex ?: 1, 34.dp, avatar = kid?.avatar.orEmpty())
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(a.text, style = PGType.BodyBold.copy(fontSize = 14.sp))
                    Text("+${a.xp} ⭐ si lo confirmas", style = PGType.Caption)
                }
                Box(Modifier.size(38.dp).clip(CircleShape).background(Color.White).clickable { vm.resolveApproval(a, false) }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, "Todavía no", tint = PG.Coral)
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(38.dp).clip(CircleShape).background(PG.Leaf).clickable { vm.resolveApproval(a, true); vm.toast("¡${a.profileName} ganó ${a.xp} ⭐!") }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, "Confirmar", tint = Color.White)
                }
            }
        }
        // Peques
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            f.kids.forEach { k ->
                Column(Modifier.clip(RoundedCornerShape(12.dp)).clickable { editing = k }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Avatar(k.name, k.colorIndex, 56.dp, avatar = k.avatar)
                    Text(k.name, style = PGType.Caption.copy(color = PG.Ink), textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2, modifier = Modifier.widthIn(max = 90.dp))
                    Text("${k.stars} ⭐", style = PGType.Caption.copy(fontSize = 11.sp))
                }
            }
            Column(Modifier.clip(RoundedCornerShape(12.dp)).clickable { adding = true }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(56.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, null, tint = PG.Muted)
                }
                Text("Añadir", style = PGType.Caption)
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White)) {
            val voiceOn by vm.voiceActive.collectAsStateWithLifecycle()
            SettingRow(Icons.AutoMirrored.Outlined.VolumeUp, if (!voiceOn && vm.voice.mutedToday) "Voz de Brote · silenciada hoy" else "Voz de Brote") {
                Switch(voiceOn, { vm.setVoiceEnabled(it) }, colors = SwitchDefaults.colors(checkedTrackColor = PG.Leaf, checkedThumbColor = Color.White))
            }
            Divider()
            SettingRow(Icons.Outlined.ChatBubbleOutline, "Amigo Brote para peques") {
                Switch(f.kidsChatEnabled, { vm.setKidsChat(it) }, colors = SwitchDefaults.colors(checkedTrackColor = PG.Leaf, checkedThumbColor = Color.White))
            }
            Divider()
            SettingRow(Icons.Outlined.Lock, if (vm.hasPin()) "PIN de adulto · activo" else "PIN de adulto", onClick = { pinStep = 1 }) { Chevron() }
            Divider()
            SettingRow(Icons.Rounded.WorkspacePremium, if (f.premium) "Premium · activo" else "Premium", tint = PG.SunDark, onClick = { nav.navigate("premium") }) { Chevron() }
            if (f.premium) {
                Divider()
                SettingRow(Icons.Rounded.Sensors, "Mis medidores · ${f.deviceCode}", onClick = { nav.navigate("week") }) { Chevron() }
            }
            Divider()
            SettingRow(Icons.Rounded.SwapHoriz, "Cambiar de perfil", onClick = onSwitch) { Chevron() }
            Divider()
            SettingRow(Icons.AutoMirrored.Rounded.Logout, "Cerrar sesión", onClick = { askLogout = true }) { Chevron() }
            Divider()
            SettingRow(Icons.Rounded.DeleteOutline, "Borrar mis datos", tint = PG.Coral, textColor = PG.Coral, onClick = { askDelete = true }) {}
        }
        if (f.premium) {
            Text(
                "Cancelar Premium (demo)", style = PGType.Caption.copy(color = PG.Muted),
                modifier = Modifier.padding(top = 12.dp).clickable { vm.cancelPremium() }.padding(6.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
    }

    if (adding) KidDialog(onDismiss = { adding = false }) { n, a, _ -> vm.addKid(n, a); adding = false }
    editing?.let { k ->
        KidDialog(k.name, "Editar a ${k.name}", onDismiss = { editing = null }, onDelete = { vm.removeKid(k.id); editing = null }, initialAvatar = k.avatar) { n, _, av ->
            vm.renameProfile(k.id, n); if (av.isNotBlank()) vm.setAvatar(k.id, av); editing = null
        }
    }
    if (editingSelf) {
        KidDialog(p.name, "Tu perfil", onDismiss = { editingSelf = false }, onDelete = null, initialAvatar = p.avatar) { n, _, av ->
            vm.renameProfile(p.id, n); if (av.isNotBlank()) vm.setAvatar(p.id, av); editingSelf = false
        }
    }
    if (pinStep == 1) {
        PinDialog("Nuevo PIN", "Los peques lo necesitarán para entrar a tu perfil", onDismiss = { pinStep = 0 }) { pin ->
            vm.setPin(pin); vm.toast("PIN guardado 🔒"); pinStep = 0; true
        }
    }
    if (askLogout) {
        ConfirmDialog("¿Cerrar sesión?", "Tus datos quedan guardados en tu cuenta.", "Cerrar sesión", { askLogout = false }, { askLogout = false; vm.signOut() })
    }
    if (askDelete) {
        ConfirmDialog(
            "¿Borrar todos tus datos?",
            "Se eliminarán tu familia, perfiles, progreso, recibos y lecturas de medidores. Esta acción no se puede deshacer.",
            "Sí, borrar todo", { askDelete = false }, { askDelete = false; vm.deleteAllData { } }, style = ButtonStyle.Danger,
        )
    }
}

@Composable
private fun SettingRow(icon: ImageVector, text: String, tint: Color = PG.InkSoft, textColor: Color = PG.Ink, onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(text, style = PGType.BodyBold.copy(color = textColor), modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable private fun Chevron() = Icon(Icons.Rounded.ChevronRight, null, tint = PG.Muted)
@Composable private fun Divider() = Box(Modifier.fillMaxWidth().height(1.dp).background(PG.Line))
