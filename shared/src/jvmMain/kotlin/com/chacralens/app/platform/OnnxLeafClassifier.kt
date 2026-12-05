package com.chacralens.app.platform

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import com.chacralens.app.ml.LeafClassifier
import com.chacralens.app.ml.ModelSpec
import java.nio.FloatBuffer

/**
 * ONNX Runtime adapter for [LeafClassifier]. The session is created once and reused;
 * [OrtSession.run] is thread-safe.
 */
class OnnxLeafClassifier(modelBytes: ByteArray) : LeafClassifier {
    private val environment: OrtEnvironment = OrtEnvironment.getEnvironment()
    private val session: OrtSession = OrtSession.SessionOptions().use { options ->
        environment.createSession(modelBytes, options)
    }
    private val inputName: String = session.inputNames.first()

    override fun classify(input: FloatArray): FloatArray =
        OnnxTensor.createTensor(environment, FloatBuffer.wrap(input), ModelSpec.INPUT_SHAPE).use { tensor ->
            session.run(mapOf(inputName to tensor)).use { result ->
                @Suppress("UNCHECKED_CAST")
                val output = result[0].value as Array<FloatArray>
                output[0]
            }
        }

    override fun close() {
        session.close()
    }
}
