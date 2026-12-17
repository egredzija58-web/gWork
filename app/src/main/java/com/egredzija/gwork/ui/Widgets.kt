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
        Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 6.dp)) {
            Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically, content = start)
            Column(
                Modifier.align(Alignment.Center).widthIn(max = 180.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) Text(subtitle, fontSize = 12.sp, color = c.dim, maxLines = 1)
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
        Modifier.size(44.dp).clip(RoundedCornerShape(9.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, desc, tint = tint ?: c.text, modifier = Modifier.size(20.dp)) }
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
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.text, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** Adwaita "boxed-list": kartica sa zaobljenim rubovima i razdjelnicima. */
@Composable
fun BoxedList(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalAdw.current
    Column(
        modifier.fillMaxWidth()
            .shadow(if (c.dark) 0.dp else 2.dp, RoundedCornerShape(12.dp), clip = false)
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
    minHeight: Dp = 52.dp,
    titleColor: Color? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = LocalAdw.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = minHeight)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = titleColor ?: c.text)
            if (!subtitle.isNullOrBlank()) Text(subtitle, fontSize = 13.sp, color = c.dim)
        }
        trailing?.invoke()
    }
}

@Composable
fun AdwSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalAdw.current
    Switch(
        checked = checked, onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White, checkedTrackColor = c.accent, checkedBorderColor = c.accent,
            uncheckedThumbColor = Color.White, uncheckedTrackColor = c.buttonActive, uncheckedBorderColor = Color.Transparent,
        ),
    )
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

val PagePadding = PaddingValues(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 24.dp)
