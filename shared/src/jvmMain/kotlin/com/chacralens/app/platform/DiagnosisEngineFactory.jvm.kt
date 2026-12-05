package com.chacralens.app.platform

import com.chacralens.app.ml.DiagnosisEngine

actual fun createDiagnosisEngine(modelBytes: ByteArray): DiagnosisEngine =
    DiagnosisEngine(
        decoder = JvmImageDecoder(),
        classifier = OnnxLeafClassifier(modelBytes),
    )
