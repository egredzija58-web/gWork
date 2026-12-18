package com.egredzija.gwork.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.getValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.egredzija.gwork.ui.theme.LocalAdw

/** Adwaita header bar: lijevo, naslov u sredini, desno. */
@Composable
fun HeaderBar(
    title: String,
    subtitle: String? = null,
    start: @Composable RowScope.() -> Unit = {},
    end: @Composable RowScope.() -> Unit = {},
) {
    val c = LocalAdw.current
    Column(Modifier.background(c.header).statusBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(50.dp).padding(horizontal = 4.dp)) {
            Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically, content = start)
            Column(
                Modifier.align(Alignment.Center).widthIn(max = 180.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(title, fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) Text(subtitle, fontSize = 11.sp, lineHeight = 14.sp, color = c.dim, maxLines = 1)
            }
            Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically, content = end)
        }
        HorizontalDivider(color = c.separator, thickness = 1.dp)
    }
}

@Composable
fun IconBtn(icon: ImageVector, desc: String, tint: Color? = null, onClick: () -> Unit) {
    val c = LocalAdw.current
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, desc, tint = tint ?: c.text, modifier = Modifier.size(22.dp)) }
}

@Composable
fun BackBtn(onClick: () -> Unit) = IconBtn(Icons.AutoMirrored.Filled.ArrowBack, "Natrag", onClick = onClick)

/** Siva "flat" tipka (Adwaita button). */
@Composable
fun FlatButton(text: String, modifier: Modifier = Modifier, destructive: Boolean = false, onClick: () -> Unit) {
    val c = LocalAdw.current
    Box(
        modifier.height(34.dp).clip(RoundedCornerShape(9.dp))
            .background(if (destructive) c.destructive.copy(alpha = 0.12f) else c.button)
            .clickable(onClick = onClick).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (destructive) c.destructive else c.text, maxLines = 1)
    }
}

/** Plava "suggested-action" tipka. */
@Composable
fun SuggestedButton(text: String, modifier: Modifier = Modifier, pill: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val c = LocalAdw.current
    Box(
        modifier.height(if (pill) 48.dp else 34.dp)
            .clip(RoundedCornerShape(if (pill) 24.dp else 9.dp))
            .background(if (enabled) c.accent else c.button)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = if (pill) 28.dp else 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = if (pill) 15.sp else 14.sp, fontWeight = FontWeight.Bold, color = if (enabled) Color.White else c.dim)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    val c = LocalAdw.current
    Row(modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.text, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** Adwaita "boxed-list": kartica sa zaobljenim rubovima i razdjelnicima. */
@Composable
fun BoxedList(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalAdw.current
    Column(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(c.card),
        content = content,
    )
}

@Composable
fun RowSeparator() = HorizontalDivider(color = LocalAdw.current.separator, thickness = 1.dp)

@Composable
fun ActionRow(
    title: String,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    minHeight: Dp = 0.dp,
    titleColor: Color? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = LocalAdw.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = minHeight)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = titleColor ?: c.text)
            if (!subtitle.isNullOrBlank()) Text(subtitle, fontSize = 12.sp, color = c.dim)
        }
        trailing?.invoke()
    }
}

/** Miješanje dviju boja (t = udio boje b). */
fun mix(a: Color, b: Color, t: Float) = Color(
    red = a.red + (b.red - a.red) * t, green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t, alpha = 1f,
)

/** Prekidač kao u WeMailu / GNOME-u: 46×26, bijeli kružić 20. */
@Composable
fun AdwSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalAdw.current
    val x by androidx.compose.animation.core.animateDpAsState(if (checked) 23.dp else 3.dp, label = "thumb")
    val track by androidx.compose.animation.animateColorAsState(if (checked) c.accent else mix(c.card, c.text, 0.45f), label = "track")
    Box(
        Modifier.size(46.dp, 26.dp).clip(RoundedCornerShape(13.dp)).background(track)
            .clickable(role = androidx.compose.ui.semantics.Role.Switch) { onChange(!checked) },
    ) {
        Box(Modifier.padding(start = x, top = 3.dp).size(20.dp).clip(CircleShape).background(Color.White))
    }
}

/** Segmentirani odabir kao u WeMailu (npr. Sustav / Svijetla / Tamna). */
@Composable
fun <T> StyleSegmented(options: List<Pair<T, String>>, selected: T, modifier: Modifier = Modifier, onSelect: (T) -> Unit) {
    val c = LocalAdw.current
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(mix(c.card, c.text, 0.08f)).padding(3.dp)) {
        options.forEach { (v, label) ->
            val on = v == selected
            Box(
                Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(8.dp))
                    .background(if (on) (if (c.dark) mix(c.card, Color.White, 0.14f) else Color.White) else Color.Transparent)
                    .clickable(role = androidx.compose.ui.semantics.Role.RadioButton) { onSelect(v) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = c.text, fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Krug boje kao u WeMailu: 32, obrub 2 kad je odabran, kvačica 14. */
@Composable
fun AccentDot(color: Color, on: Boolean, desc: String, onClick: () -> Unit) {
    val c = LocalAdw.current
    Box(
        Modifier.size(32.dp).clip(CircleShape).border(2.dp, if (on) c.text else Color.Transparent, CircleShape).padding(3.dp).clip(CircleShape)
            .background(color).clickable(role = androidx.compose.ui.semantics.Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { if (on) Icon(Icons.Filled.Check, desc, tint = Color.White, modifier = Modifier.size(14.dp)) }
}

@Composable
fun SwitchRow(title: String, subtitle: String? = null, checked: Boolean, leading: (@Composable () -> Unit)? = null, onChange: (Boolean) -> Unit) =
    ActionRow(title, subtitle, leading = leading, trailing = { AdwSwitch(checked, onChange) }, onClick = { onChange(!checked) })

@Composable
fun ColorDot(color: Color, size: Dp = 12.dp) = Box(Modifier.size(size).clip(CircleShape).background(color))

@Composable
fun Chip(text: String, fg: Color, bg: Color, icon: ImageVector? = null) {
    Row(
        Modifier.clip(RoundedCornerShape(13.dp)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = fg, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp)) }
        Text(text, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

/** Povezana grupa tipki (Adwaita linked toggle). */
@Composable
fun <T> Segmented(options: List<Pair<T, String>>, selected: T, modifier: Modifier = Modifier, onSelect: (T) -> Unit) {
    val c = LocalAdw.current
    Row(modifier.clip(RoundedCornerShape(10.dp)).background(c.separator), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        options.forEach { (v, label) ->
            val on = v == selected
            Box(
                Modifier.weight(1f).height(44.dp).background(if (on) c.accent else if (c.dark) c.card else Color(0xFFEBEBED))
                    .clickable { onSelect(v) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (on) Color.White else c.text, fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold, fontSize = 15.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

val PagePadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 24.dp)
