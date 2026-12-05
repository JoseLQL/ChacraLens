package com.chacralens.app.data.ml

import com.chacralens.app.domain.port.LeafDiagnoser
import com.chacralens.app.ml.DiagnosisEngine
import com.chacralens.app.ml.DiseaseLabel
import com.chacralens.app.ml.Heatmap
import com.chacralens.app.ml.Prediction
import com.chacralens.app.platform.createDiagnosisEngine
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Adapter: [LeafDiagnoser] backed by the bundled ONNX model.
 * The model is loaded lazily, once, on first use.
 */
class OnnxLeafDiagnoser(
    private val loadModel: suspend () -> ByteArray,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : LeafDiagnoser, AutoCloseable {
    private val mutex = Mutex()
    private var engine: DiagnosisEngine? = null

    override suspend fun diagnose(imageBytes: ByteArray): Prediction = withContext(dispatcher) {
        engine().diagnose(imageBytes)
    }

    override suspend fun explain(imageBytes: ByteArray, label: DiseaseLabel): Heatmap = withContext(dispatcher) {
        engine().explain(imageBytes, label)
    }

    override fun close() {
        engine?.close()
        engine = null
    }

    private suspend fun engine(): DiagnosisEngine = mutex.withLock {
        engine ?: createDiagnosisEngine(loadModel()).also { engine = it }
    }
}
