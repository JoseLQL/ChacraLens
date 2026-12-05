package com.chacralens.app.ml

/** Port: turns encoded image bytes (JPEG/PNG) into the model input tensor. */
interface ImageDecoder {
    /**
     * Decodes [bytes], scales the shortest side to [size], center-crops to [size]x[size]
     * and returns an NCHW RGB tensor with values in `0..1`.
     *
     * @throws IllegalArgumentException if the bytes are not a supported image.
     */
    fun decodeToTensor(bytes: ByteArray, size: Int = ModelSpec.INPUT_SIZE): FloatArray
}
