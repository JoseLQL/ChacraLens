package com.chacralens.app.ml

/** Fixed contract of the bundled ONNX model (SPEC §3). */
object ModelSpec {
    /** Width and height of the square model input. */
    const val INPUT_SIZE: Int = 224

    /** Number of color channels (RGB). */
    const val CHANNELS: Int = 3

    /** Path of the model inside compose resources. */
    const val MODEL_PATH: String = "files/best.onnx"

    /** Number of output classes. */
    val CLASS_COUNT: Int = DiseaseLabel.entries.size

    /** Input tensor shape in NCHW order. */
    val INPUT_SHAPE: LongArray = longArrayOf(1L, CHANNELS.toLong(), INPUT_SIZE.toLong(), INPUT_SIZE.toLong())
}
