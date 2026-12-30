package com.taskflow.app.ui.planner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import androidx.compose.ui.graphics.lerp
import com.taskflow.app.data.model.AppTheme
import com.taskflow.app.ui.theme.LocalAppTheme

@Composable
internal fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
internal fun Section(icon: ImageVector, title: String, modifier: Modifier = Modifier) {
    Row(modifier.semantics { heading() }, verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, null, Modifier.size(21.dp), tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
internal fun EmptyPlanner(icon: ImageVector, title: String, hint: String = "") {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(68.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (hint.isNotBlank()) Text(hint, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun DayHeader(day: String, agenda: Agenda, monday: Boolean, marked: Set<String>, select: (String) -> Unit) {
    val date = remember(day) { day.instant("12:00") }
    val first = remember(day, monday) { Period.WEEK.window(day, monday)!!.start.instant("12:00") }
    val events = agenda.daily.count { it.isEvent } + agenda.sessions.count { it.isEvent }
    val colors = MaterialTheme.colorScheme
    val sky = when (LocalAppTheme.current) {
        AppTheme.LIGHT -> Color(0xFF5123C4)
        AppTheme.DARK -> Color(0xFF311175)
        else -> colors.surfaceContainer
    }
    val classic = LocalAppTheme.current == AppTheme.LIGHT || LocalAppTheme.current == AppTheme.DARK
    Surface(shape = MaterialTheme.shapes.large) {
        Column {
            Box(Modifier.fillMaxWidth().background(sky)) {
                Landscape(Modifier.matchParentSize(), classic)
                Column(Modifier.fillMaxWidth(.65f).padding(start = 20.dp, top = 20.dp, bottom = 32.dp)) {
                    Text(date.format("EEEE").uppercase(), style = MaterialTheme.typography.labelMedium,
                        letterSpacing = 2.sp, color = if (classic) Color(0xFFEAE1FF) else colors.onSurface)
                    Text(date.format("d MMMM"), style = MaterialTheme.typography.displayLarge,
                        letterSpacing = (-1).sp, color = Color.White)
                    Spacer(Modifier.height(6.dp))
                    Text("${agenda.count} tugas · $events kegiatan", style = MaterialTheme.typography.bodyMedium,
                        color = Color.White)
                }
            }
            Row(Modifier.padding(vertical = 10.dp, horizontal = 4.dp)) {
                repeat(7) { index ->
                    val instant = first.shift(Calendar.DATE, index)
                    val key = instant.day()
                    val active = key == day
                    val ink = if (active) colors.onPrimary else colors.onSurface
                    Column(Modifier.weight(1f).clickable { select(key) }
                        .semantics {
                            selected = active
                            contentDescription = instant.format("EEEE, d MMMM yyyy")
                            if (key in marked) stateDescription = "Ada agenda"
                        }
                        .background(if (active) colors.primary else Color.Transparent, MaterialTheme.shapes.small)
                        .padding(vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(instant.format("EEE"), style = MaterialTheme.typography.labelMedium,
                            color = if (active) ink else colors.onSurfaceVariant)
                        Text(instant.format("d"), style = MaterialTheme.typography.titleMedium, color = ink)
                        Box(Modifier.size(5.dp).background(if (key in marked) ink else Color.Transparent, CircleShape))
                    }
                }
            }
        }
    }
}

// Layered hills use relative coordinates so the horizon scales with the card.
@Composable
private fun Landscape(modifier: Modifier, classic: Boolean) {
    val colors = MaterialTheme.colorScheme
    val sky = colors.surfaceContainer
    val halo = if (classic) Color(0xFF815BF1) else lerp(sky, colors.tertiary, .22f)
    val sunColor = if (classic) Color(0xFFFFFFFF) else colors.tertiary
    val distant = if (classic) Color(0xFF9874FF) else lerp(sky, colors.primary, .55f)
    val near = if (classic) Color(0xFF6E45DC) else lerp(sky, colors.secondary, .25f)
    val forest = if (classic) Color(0xFF31117C) else colors.background
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val radius = minOf(h, w * .48f)
        val sun = Offset(.8f * w, .42f * h)
        drawCircle(halo, radius * .32f, sun)
        drawCircle(sunColor, radius * .22f, sun)
        fun ridge(color: Color, vararg points: Pair<Float, Float>) {
            drawPath(Path().apply {
                moveTo(0f, h)
                for ((x, y) in points) lineTo(w * x, h * y)
                lineTo(w, h)
                close()
            }, color)
        }
        ridge(distant, .42f to .98f, .68f to .45f, .81f to .61f, 1f to .32f)
        ridge(near, .22f to 1f, .59f to .70f, .78f to .79f, 1f to .54f)
        ridge(forest, .21f to .89f, .55f to .97f, .83f to .79f, 1f to .67f)
        for ((x, y, scale) in listOf(Triple(.72f,.88f,.16f), Triple(.77f,.85f,.26f),
            Triple(.88f,.78f,.33f), Triple(.95f,.74f,.5f), Triple(.99f,.71f,.28f))) {
            val height = radius * scale
            val base = y * h
            drawPath(Path().apply {
                moveTo(x*w, base-height)
                lineTo(x*w-height*.22f, base)
                lineTo(x*w+height*.22f, base)
                close()
            }, forest)
        }
    }
}
