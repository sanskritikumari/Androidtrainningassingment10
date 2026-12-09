package com.example.jetpackshop.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.cos
import kotlin.math.sin

// ------------------------------------------------------------------ 1. CUSTOM COMPOSABLE

/**
 * A custom composable: stars drawn with Canvas (no image assets). It is STATELESS: the current
 * [rating] comes in and taps go out through [onRatingChange] (state hoisting), so the parent decides
 * where the value lives (here: the shared ViewModel).
 */
@Composable
fun RatingBar(
    rating: Int,
    onRatingChange: ((Int) -> Unit)?,
    modifier: Modifier = Modifier,
    starSize: Int = 36,
    max: Int = 5
) {
    val filled = MaterialTheme.colorScheme.secondary
    val outline = MaterialTheme.colorScheme.outline
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 1..max) {
            Canvas(
                Modifier
                    .size(starSize.dp)
                    .testTag("star_$i")
                    .semantics { contentDescription = "Star $i of $max" }
                    .then(if (onRatingChange != null) Modifier.clickable { onRatingChange(i) } else Modifier)
            ) {
                val path = starPath(center = Offset(size.width / 2, size.height / 2), outer = size.minDimension / 2, inner = size.minDimension / 4.4f)
                if (i <= rating) drawPath(path, filled) else drawPath(path, outline, style = Stroke(width = 2.dp.toPx()))
            }
        }
    }
}

private fun starPath(center: Offset, outer: Float, inner: Float) = Path().apply {
    for (k in 0 until 10) {
        val r = if (k % 2 == 0) outer else inner
        val angle = Math.toRadians(-90.0 + k * 36.0)
        val p = Offset(center.x + (r * cos(angle)).toFloat(), center.y + (r * sin(angle)).toFloat())
        if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}

// ------------------------------------------------------------------ 2. CLASSIC CUSTOM VIEW

/**
 * A classic Android custom View (pre-Compose style): overrides onDraw and draws a pie chart.
 * Compose hosts it with AndroidView (see [PieChart]).
 */
class PieChartView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val oval = RectF()
    private var slices: List<Pair<Float, Int>> = emptyList()      // value to color
    var emptyColor: Int = 0xFFE0E0E0.toInt()

    /** Called from Compose's `update` lambda whenever the data changes. */
    fun setSlices(values: List<Pair<Float, Int>>) {
        slices = values.filter { it.first > 0f }
        invalidate()                                               // ask the View system to redraw
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val d = minOf(width, height).toFloat() - 8f
        oval.set((width - d) / 2, (height - d) / 2, (width + d) / 2, (height + d) / 2)
        val total = slices.sumOf { it.first.toDouble() }.toFloat()
        if (total <= 0f) {
            paint.color = emptyColor
            canvas.drawOval(oval, paint)
            return
        }
        var start = -90f
        slices.forEach { (value, color) ->
            val sweep = 360f * value / total
            paint.color = color
            canvas.drawArc(oval, start, sweep, true, paint)
            start += sweep
        }
    }
}

/** Compose wrapper: `factory` creates the View once; `update` runs on every recomposition. */
@Composable
fun PieChart(slices: List<Pair<Float, Color>>, modifier: Modifier = Modifier) {
    AndroidView(
        factory = { context -> PieChartView(context) },
        update = { view -> view.setSlices(slices.map { it.first to it.second.toArgb() }) },
        modifier = modifier.testTag("pie_chart")
    )
}

// ------------------------------------------------------------------ 3. SHARED UI BITS

/** Breadcrumb showing how deep we are in the navigation hierarchy. */
@Composable
fun LevelHeader(level: Int, path: String) {
    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, modifier = Modifier.fillMaxWidth()) {
        Text(
            "Level $level · $path",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .testTag("level_header")
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
