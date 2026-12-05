package com.chacralens.app.core.ui

import kotlin.math.roundToInt

/** Formats a probability (0..1) as a whole percentage, e.g. `0.942f` → `94%`. */
fun formatPercent(value: Float): String = "${(value * 100).roundToInt()}%"
