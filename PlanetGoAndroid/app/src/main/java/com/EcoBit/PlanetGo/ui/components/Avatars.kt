package com.EcoBit.PlanetGo.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.EcoBit.PlanetGo.data.AvatarDef
import com.EcoBit.PlanetGo.data.Content
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType

private val pathCache = HashMap<String, List<Path>>()
private val colorCache = HashMap<String, Color>()
private fun color(hex: String): Color = colorCache.getOrPut(hex) { Color(android.graphics.Color.parseColor(hex)) }
private fun paths(def: AvatarDef): List<Path> = pathCache.getOrPut(def.id) { def.layers.map { PathParser().parsePathString(it.d).toPath() } }

/** Dibuja un avatar (ilustración vectorial de content.json) dentro de un círculo. */
@Composable
fun AvatarArt(def: AvatarDef, size: Dp, modifier: Modifier = Modifier) {
    val ps = remember(def.id) { paths(def) }
    Canvas(modifier.size(size).semantics { contentDescription = "Avatar: ${def.name}" }) {
        val s = this.size.minDimension / 100f
        val circle = Path().apply { addOval(androidx.compose.ui.geometry.Rect(0f, 0f, this@Canvas.size.width, this@Canvas.size.height)) }
        clipPath(circle) {
            drawRect(color(def.bg))
            scale(s, s, pivot = Offset.Zero) {
                def.layers.forEachIndexed { i, l ->
                    when {
                        l.stroke != null -> drawPath(ps[i], color(l.stroke), alpha = l.alpha, style = Stroke(l.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        l.fill != null -> drawPath(ps[i], color(l.fill), alpha = l.alpha)
                    }
                }
            }
        }
    }
}

/** Avatar grande con un lápiz: al tocarlo se abre el selector. */
@Composable
fun EditableAvatar(name: String, colorIndex: Int, avatar: String, size: Dp, onClick: () -> Unit) {
    Box(Modifier.clip(CircleShape).clickable(onClick = onClick).semantics { contentDescription = "Cambiar avatar" }) {
        Avatar(name, colorIndex, size, avatar = avatar)
        Box(
            Modifier.align(Alignment.BottomEnd).size(size * 0.3f).clip(CircleShape).background(Color.White).border(2.dp, PG.Line, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Edit, null, tint = PG.Ink, modifier = Modifier.size(size * 0.16f)) }
    }
}

/** Cuadrícula para elegir avatar (4 por fila). */
@Composable
fun AvatarGrid(selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val avatars = Content.load(LocalContext.current).avatars
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        avatars.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                row.forEach { a ->
                    val sel = a.id == selected
                    Column(
                        Modifier.clip(RoundedCornerShape(14.dp)).clickable { onSelect(a.id) }.padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box {
                            AvatarArt(a, 56.dp, Modifier.border(if (sel) 3.dp else 0.dp, if (sel) PG.Leaf else Color.Transparent, CircleShape))
                            if (sel) Box(
                                Modifier.align(Alignment.TopEnd).size(20.dp).clip(CircleShape).background(PG.Leaf),
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
                        }
                        Text(
                            a.name, style = PGType.Caption.copy(fontSize = 12.sp, color = if (sel) PG.LeafDark else PG.InkSoft),
                            textAlign = TextAlign.Center, maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** Diálogo para cambiar de avatar. */
@Composable
fun AvatarPickerDialog(current: String, title: String = "Elige tu avatar", onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var sel by remember { mutableStateOf(current) }
    val def = Content.load(LocalContext.current).avatar(sel)
    PGDialog(onDismiss) {
        Text(title, style = PGType.Heading)
        if (def != null) Text("${def.name}: ${def.blurb}", style = PGType.Caption, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(14.dp))
        AvatarGrid(sel, { sel = it })
        Spacer(Modifier.height(18.dp))
        GameButton("Guardar", enabled = sel.isNotBlank()) { onSave(sel) }
    }
}
