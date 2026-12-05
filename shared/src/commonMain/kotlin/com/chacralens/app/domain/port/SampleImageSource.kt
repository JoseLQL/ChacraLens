package com.chacralens.app.domain.port

import com.chacralens.app.ml.DiseaseLabel

/** Port: bundled sample photos, one per class, so judges can try the app without a corn field. */
interface SampleImageSource {
    /** Encoded sample photo for [label]. */
    suspend fun load(label: DiseaseLabel): ByteArray
}
