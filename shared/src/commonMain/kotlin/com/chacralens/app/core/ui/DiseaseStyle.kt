package com.chacralens.app.core.ui

import androidx.compose.ui.graphics.Color
import chacralens.shared.generated.resources.Res
import chacralens.shared.generated.resources.disease_common_rust
import chacralens.shared.generated.resources.disease_gray_leaf_spot
import chacralens.shared.generated.resources.disease_healthy
import chacralens.shared.generated.resources.disease_insect_damage
import chacralens.shared.generated.resources.disease_leaf_blight
import chacralens.shared.generated.resources.disease_not_a_leaf
import com.chacralens.app.ml.DiseaseLabel
import org.jetbrains.compose.resources.StringResource

/** Display color of each class (never the only cue: names are always shown too). */
val DiseaseLabel.color: Color
    get() = when (this) {
        DiseaseLabel.COMMON_RUST -> Color(0xFFC2410C)
        DiseaseLabel.LEAF_BLIGHT -> Color(0xFFB91C1C)
        DiseaseLabel.GRAY_LEAF_SPOT -> Color(0xFF7A5537)
        DiseaseLabel.INSECT_DAMAGE -> Color(0xFF6D28D9)
        DiseaseLabel.HEALTHY -> Color(0xFF15803D)
        DiseaseLabel.NOT_A_LEAF -> Color(0xFF6B7167)
    }

/** Localized display name of each class. */
val DiseaseLabel.displayName: StringResource
    get() = when (this) {
        DiseaseLabel.COMMON_RUST -> Res.string.disease_common_rust
        DiseaseLabel.LEAF_BLIGHT -> Res.string.disease_leaf_blight
        DiseaseLabel.GRAY_LEAF_SPOT -> Res.string.disease_gray_leaf_spot
        DiseaseLabel.INSECT_DAMAGE -> Res.string.disease_insect_damage
        DiseaseLabel.HEALTHY -> Res.string.disease_healthy
        DiseaseLabel.NOT_A_LEAF -> Res.string.disease_not_a_leaf
    }
