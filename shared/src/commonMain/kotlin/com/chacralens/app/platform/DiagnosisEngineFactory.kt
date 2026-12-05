package com.chacralens.app.platform

import com.chacralens.app.ml.DiagnosisEngine

/** Creates a [DiagnosisEngine] wired with this platform's image decoder and ONNX runtime. */
expect fun createDiagnosisEngine(modelBytes: ByteArray): DiagnosisEngine
