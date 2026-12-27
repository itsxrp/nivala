package pk.nivala.core.designsystem.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * A faint jaali (lattice) of eight-pointed stars behind a header. Decorative only.
 * Drawn in the draw phase, so it never causes recomposition.
 */
fun Modifier.jaali(color: Color, cell: Float = 64f, alpha: Float = 0.07f): Modifier = drawBehind {
    val c = color.copy(alpha = alpha)
    val stroke = Stroke(width = 1.2f)
    val s = cell * density / 2.75f
    var y = 0f
    var row = 0
    while (y < size.height + s) {
        var x = if (row % 2 == 0) 0f else s
        while (x < size.width + s) {
            val path = Path()
            for (i in 0 until 16) {
                val r = if (i % 2 == 0) s * 0.5f else s * 0.28f
                val a = Math.toRadians(i * 22.5 - 90.0)
                val p = Offset(x + (r * Math.cos(a)).toFloat(), y + (r * Math.sin(a)).toFloat())
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            path.close()
            drawPath(path, c, style = stroke)
            x += s * 2
        }
        y += s
        row++
    }
}
