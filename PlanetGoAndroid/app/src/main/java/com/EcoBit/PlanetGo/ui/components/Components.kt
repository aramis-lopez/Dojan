package com.EcoBit.PlanetGo.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import com.EcoBit.PlanetGo.ui.theme.avatarColor

enum class ButtonStyle { Primary, Secondary, Premium, Danger, Water }

/** Botón con borde inferior 3D estilo juego. Se "hunde" al presionarlo. */
@Composable
fun GameButton(
    text: String,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Primary,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val depth = 4.dp
    val offset by animateDpAsState(if (pressed && enabled) depth else 0.dp, tween(60), label = "press")
    val (face, edge, content, border) = when {
        !enabled -> listOf(PG.Locked, PG.LockedDark, PG.Muted, Color.Transparent)
        style == ButtonStyle.Primary -> listOf(PG.Leaf, PG.LeafDark, Color.White, Color.Transparent)
        style == ButtonStyle.Secondary -> listOf(Color.White, PG.Line, PG.LeafDark, PG.Line)
        style == ButtonStyle.Premium -> listOf(PG.Sun, PG.SunDark, PG.Ink, Color.Transparent)
        style == ButtonStyle.Water -> listOf(PG.Water, PG.WaterDark, Color.White, Color.Transparent)
        else -> listOf(PG.Coral, Color(0xFFE0612F), Color.White, Color.Transparent)
    }
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(56.dp + depth)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
    ) {
        Box(
            Modifier.fillMaxWidth().height(56.dp).offset(y = depth).clip(shape).background(edge),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .offset(y = offset)
                .clip(shape)
                .background(face)
                .border(BorderStroke(2.dp, border), shape),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, null, tint = content, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text.uppercase(), style = PGType.Button, color = content)
        }
    }
}

/** Tarjeta blanca redondeada del sistema visual. */
@Composable
fun PGCard(
    modifier: Modifier = Modifier,
    color: Color = PG.Card,
    padding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, spring(), label = "card")
    Column(
        modifier
            .scale(scale)
            .clip(RoundedCornerShape(20.dp))
            .background(color)
            .then(if (onClick != null) Modifier.clickable(interaction, null, onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

/** Ícono dentro de un círculo de color suave. */
@Composable
fun IconBubble(icon: ImageVector, tint: Color, bg: Color, size: Dp = 44.dp, iconSize: Dp = 24.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun Avatar(name: String, colorIndex: Int, size: Dp = 40.dp, modifier: Modifier = Modifier, ring: Boolean = false, avatar: String = "") {
    val art = if (avatar.isBlank()) null else com.EcoBit.PlanetGo.data.Content.load(androidx.compose.ui.platform.LocalContext.current).avatar(avatar)
    if (art != null) {
        AvatarArt(art, size, modifier.then(if (ring) Modifier.border(3.dp, Color.White, CircleShape) else Modifier))
        return
    }
    val initial = name.trim().firstOrNull()?.uppercase() ?: "?"
    Box(
        modifier
            .size(size)
            .then(if (ring) Modifier.border(3.dp, Color.White, CircleShape) else Modifier)
            .clip(CircleShape)
            .background(avatarColor(colorIndex)),
        contentAlignment = Alignment.Center,
    ) {
        Text(initial, style = PGType.Heading.copy(fontSize = (size.value * 0.42f).sp, color = Color.White))
    }
}

/** Barra de progreso de lecciones y registro. */
@Composable
fun ProgressPill(progress: Float, modifier: Modifier = Modifier, color: Color = PG.Leaf) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), spring(dampingRatio = 0.7f), label = "prog")
    Box(modifier.height(14.dp).clip(RoundedCornerShape(50)).background(PG.Line)) {
        Box(Modifier.fillMaxWidth(p).height(14.dp).clip(RoundedCornerShape(50)).background(color)) {
            Box(Modifier.padding(start = 8.dp, end = 8.dp, top = 3.dp).fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.3f)))
        }
    }
}

/** Encabezado con botón atrás/cerrar y barra de progreso opcional. */
@Composable
fun TopBar(
    onBack: (() -> Unit)?,
    title: String? = null,
    close: Boolean = false,
    progress: Float? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                Icon(if (close) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBackIos, "Atrás", tint = PG.Muted, modifier = Modifier.size(if (close) 28.dp else 22.dp))
            }
        } else Spacer(Modifier.width(8.dp))
        if (progress != null) {
            ProgressPill(progress, Modifier.weight(1f).padding(horizontal = 8.dp))
        } else if (title != null) {
            Text(title, style = PGType.Title.copy(fontSize = 24.sp), modifier = Modifier.weight(1f).padding(start = 4.dp))
        } else Spacer(Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun StatChip(icon: ImageVector, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(4.dp))
        Text(value, style = PGType.BodyBold.copy(color = color, fontSize = 17.sp))
    }
}

@Composable
fun StreakStars(streak: Int, stars: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        StatChip(Icons.Rounded.LocalFireDepartment, streak.toString(), PG.Coral)
        StatChip(Icons.Rounded.Star, stars.toString(), PG.SunDark)
    }
}

@Composable
fun Pill(text: String, color: Color, bg: Color, icon: ImageVector? = null, modifier: Modifier = Modifier, style: TextStyle = PGType.Caption) {
    Row(
        modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = color, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
        }
        Text(text, style = style.copy(color = color))
    }
}

enum class Tab { Inicio, Eventos, Cuenta }

@Composable
fun BottomBar(selected: Tab, onSelect: (Tab) -> Unit) {
    Column(Modifier.fillMaxWidth().background(PG.Background)) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(PG.Line))
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            listOf(Tab.Inicio to Icons.Outlined.Home, Tab.Eventos to Icons.Outlined.CalendarMonth, Tab.Cuenta to Icons.Outlined.Person).forEach { (tab, icon) ->
                val sel = tab == selected
                val bg by animateColorAsState(if (sel) PG.LeafLight else Color.Transparent, label = "tab")
                Column(
                    Modifier.clip(RoundedCornerShape(14.dp)).background(bg).clickable { onSelect(tab) }.padding(horizontal = 18.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(icon, tab.name, tint = if (sel) PG.LeafDark else PG.InkSoft, modifier = Modifier.size(26.dp))
                    Text(tab.name, style = PGType.Caption.copy(color = if (sel) PG.LeafDark else PG.InkSoft, fontSize = 12.sp))
                }
            }
        }
    }
}

/** Opción grande seleccionable (quiz, "¿Cómo te mueves?"). */
@Composable
fun OptionTile(
    text: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    accent: Color = PG.Water,
    accentLight: Color = PG.WaterLight,
    state: TileState = TileState.Normal,
    onClick: () -> Unit,
) {
    val (bg, border, fg) = when (state) {
        TileState.Correct -> Triple(PG.LeafLight, PG.Leaf, PG.LeafDark)
        TileState.Wrong -> Triple(PG.CoralLight, PG.Coral, PG.Coral)
        TileState.Normal -> if (selected) Triple(accentLight, accent, accent) else Triple(Color.White, Color.White, PG.Ink)
    }
    val scale by animateFloatAsState(if (selected) 1.03f else 1f, spring(dampingRatio = 0.5f), label = "tile")
    Column(
        modifier
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(2.dp, border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 18.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = if (state == TileState.Normal && !selected) PG.Ink else fg, modifier = Modifier.size(30.dp))
        Spacer(Modifier.height(8.dp))
        Text(text, style = PGType.BodyBold.copy(color = fg, fontSize = 15.sp), textAlign = TextAlign.Center)
    }
}

enum class TileState { Normal, Correct, Wrong }

@Composable
fun Screen(bg: Color = PG.Background, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(bg), content = content)
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = PGType.Heading)
        Spacer(Modifier.width(8.dp))
        trailing?.invoke()
    }
}
