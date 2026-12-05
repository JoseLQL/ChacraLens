package com.chacralens.app.ml

/**
 * Importance of each region of the model input for one class, row-major, values in `0..1`.
 *
 * @property gridSize number of cells per side.
 */
class Heatmap(val gridSize: Int, val values: FloatArray) {
    init {
        require(values.size == gridSize * gridSize) { "Expected ${gridSize * gridSize} values, got ${values.size}" }
    }

    /** Value of the cell at [row], [column]. */
    operator fun get(row: Int, column: Int): Float = values[row * gridSize + column]

    /** Smooth, larger version for display (bilinear, cell-centered). */
    fun upsample(targetSize: Int): Heatmap {
        require(targetSize >= gridSize) { "Target $targetSize must be >= $gridSize" }
        val out = FloatArray(targetSize * targetSize)
        val scale = gridSize.toFloat() / targetSize
        for (y in 0 until targetSize) {
            val sy = ((y + 0.5f) * scale - 0.5f).coerceIn(0f, gridSize - 1f)
            val y0 = sy.toInt()
            val y1 = minOf(y0 + 1, gridSize - 1)
            val fy = sy - y0
            for (x in 0 until targetSize) {
                val sx = ((x + 0.5f) * scale - 0.5f).coerceIn(0f, gridSize - 1f)
                val x0 = sx.toInt()
                val x1 = minOf(x0 + 1, gridSize - 1)
                val fx = sx - x0
                val top = this[y0, x0] * (1 - fx) + this[y0, x1] * fx
                val bottom = this[y1, x0] * (1 - fx) + this[y1, x1] * fx
                out[y * targetSize + x] = top * (1 - fy) + bottom * fy
            }
        }
        return Heatmap(targetSize, out)
    }
}
