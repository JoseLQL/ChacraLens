package com.chacralens.app.data.catalog

import chacralens.shared.generated.resources.Res
import com.chacralens.app.domain.port.SampleImageSource
import com.chacralens.app.ml.DiseaseLabel
import org.jetbrains.compose.resources.ExperimentalResourceApi

/** Adapter: reads the sample photos bundled in compose resources. */
class ResourceSampleImageSource : SampleImageSource {
    @OptIn(ExperimentalResourceApi::class)
    override suspend fun load(label: DiseaseLabel): ByteArray = Res.readBytes("files/samples/${label.key}.jpg")
}
