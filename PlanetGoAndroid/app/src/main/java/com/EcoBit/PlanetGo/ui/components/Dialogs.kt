package com.EcoBit.PlanetGo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType

@Composable
fun PGDialog(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(PG.Background).padding(20.dp)) { content() }
    }
}

/** Teclado de PIN de 4 dígitos (control parental). */
@Composable
fun PinDialog(title: String, subtitle: String, onDismiss: () -> Unit, onComplete: (String) -> Boolean) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    PGDialog(onDismiss) {
        Text(title, style = PGType.Heading, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(subtitle, style = PGType.Caption, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)) {
            repeat(4) { i ->
                Box(Modifier.size(18.dp).clip(CircleShape).background(if (i < pin.length) (if (error) PG.Coral else PG.Leaf) else PG.Line))
            }
        }
        if (error) Text("Ese no es. Intenta de nuevo.", style = PGType.Caption.copy(color = PG.Coral), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        Spacer(Modifier.height(16.dp))
        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "<")
        keys.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { k ->
                    Box(
                        Modifier.size(64.dp).clip(CircleShape).background(if (k.isEmpty()) Color.Transparent else Color.White)
                            .clickable(enabled = k.isNotEmpty()) {
                                error = false
                                if (k == "<") pin = pin.dropLast(1)
                                else if (pin.length < 4) {
                                    pin += k
                                    if (pin.length == 4) {
                                        if (!onComplete(pin)) { error = true; pin = "" }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (k == "<") Icon(Icons.AutoMirrored.Rounded.Backspace, "Borrar", tint = PG.InkSoft)
                        else Text(k, style = PGType.Heading.copy(fontSize = 24.sp))
                    }
                }
            }
        }
    }
}

/** Diálogo de confirmación amable. */
@Composable
fun ConfirmDialog(
    title: String, text: String, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit,
    style: ButtonStyle = ButtonStyle.Primary, cancel: String = "Cancelar",
) {
    PGDialog(onDismiss) {
        Text(title, style = PGType.Heading)
        Spacer(Modifier.height(8.dp))
        Text(text, style = PGType.Body.copy(color = PG.InkSoft))
        Spacer(Modifier.height(20.dp))
        GameButton(confirm, style = style, onClick = onConfirm)
        Spacer(Modifier.height(8.dp))
        GameButton(cancel, style = ButtonStyle.Secondary, onClick = onDismiss)
    }
}

/** Añadir o editar un peque. */
@Composable
fun KidDialog(
    initialName: String = "", title: String = "Añadir peque", onDismiss: () -> Unit, onDelete: (() -> Unit)? = null,
    /** null = sin selector de avatar (al añadir un peque, su avatar se asigna al terminar su juego de bienvenida). */
    initialAvatar: String? = null,
    onSave: (String, Int, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var age by remember { mutableIntStateOf(7) }
    var avatar by remember { mutableStateOf(initialAvatar.orEmpty()) }
    PGDialog(onDismiss) {
        Text(title, style = PGType.Heading)
        Spacer(Modifier.height(12.dp))
        PGTextField(name, { name = it }, "Nombre")
        if (initialAvatar != null) {
            Spacer(Modifier.height(14.dp))
            Text("Avatar", style = PGType.Caption)
            Spacer(Modifier.height(6.dp))
            AvatarGrid(avatar, { avatar = it })
        } else if (onDelete == null) {
            Spacer(Modifier.height(12.dp))
            Text("Edad", style = PGType.Caption)
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(4 to "3-5", 7 to "6-8", 10 to "9-11", 13 to "12+").forEach { (a, label) ->
                    val sel = age == a
                    Box(
                        Modifier.clip(RoundedCornerShape(12.dp)).background(if (sel) PG.AirLight else Color.White)
                            .clickable { age = a }.padding(horizontal = 14.dp, vertical = 8.dp),
                    ) { Text(label, style = PGType.BodyBold.copy(color = if (sel) PG.AirDark else PG.InkSoft, fontSize = 14.sp)) }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        GameButton("Guardar", enabled = name.isNotBlank()) { onSave(name, age, avatar) }
        if (onDelete != null) {
            Spacer(Modifier.height(8.dp))
            GameButton("Quitar de la familia", style = ButtonStyle.Secondary, onClick = onDelete)
        }
    }
}
