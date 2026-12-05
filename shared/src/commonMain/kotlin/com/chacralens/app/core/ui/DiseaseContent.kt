package com.chacralens.app.core.ui

import chacralens.shared.generated.resources.Res
import chacralens.shared.generated.resources.disease_common_rust_prevention
import chacralens.shared.generated.resources.disease_common_rust_sci
import chacralens.shared.generated.resources.disease_common_rust_short
import chacralens.shared.generated.resources.disease_common_rust_source
import chacralens.shared.generated.resources.disease_common_rust_symptoms
import chacralens.shared.generated.resources.disease_common_rust_treatment
import chacralens.shared.generated.resources.disease_gray_leaf_spot_prevention
import chacralens.shared.generated.resources.disease_gray_leaf_spot_sci
import chacralens.shared.generated.resources.disease_gray_leaf_spot_short
import chacralens.shared.generated.resources.disease_gray_leaf_spot_source
import chacralens.shared.generated.resources.disease_gray_leaf_spot_symptoms
import chacralens.shared.generated.resources.disease_gray_leaf_spot_treatment
import chacralens.shared.generated.resources.disease_healthy_prevention
import chacralens.shared.generated.resources.disease_healthy_sci
import chacralens.shared.generated.resources.disease_healthy_short
import chacralens.shared.generated.resources.disease_healthy_source
import chacralens.shared.generated.resources.disease_healthy_symptoms
import chacralens.shared.generated.resources.disease_healthy_treatment
import chacralens.shared.generated.resources.disease_insect_damage_prevention
import chacralens.shared.generated.resources.disease_insect_damage_sci
import chacralens.shared.generated.resources.disease_insect_damage_short
import chacralens.shared.generated.resources.disease_insect_damage_source
import chacralens.shared.generated.resources.disease_insect_damage_symptoms
import chacralens.shared.generated.resources.disease_insect_damage_treatment
import chacralens.shared.generated.resources.disease_leaf_blight_prevention
import chacralens.shared.generated.resources.disease_leaf_blight_sci
import chacralens.shared.generated.resources.disease_leaf_blight_short
import chacralens.shared.generated.resources.disease_leaf_blight_source
import chacralens.shared.generated.resources.disease_leaf_blight_symptoms
import chacralens.shared.generated.resources.disease_leaf_blight_treatment
import chacralens.shared.generated.resources.disease_not_a_leaf_prevention
import chacralens.shared.generated.resources.disease_not_a_leaf_sci
import chacralens.shared.generated.resources.disease_not_a_leaf_short
import chacralens.shared.generated.resources.disease_not_a_leaf_source
import chacralens.shared.generated.resources.disease_not_a_leaf_symptoms
import chacralens.shared.generated.resources.disease_not_a_leaf_treatment
import com.chacralens.app.ml.DiseaseLabel
import org.jetbrains.compose.resources.StringResource

/** Localized agronomic content of one class, shared by Result and Guide. */
data class DiseaseContent(
    val scientificName: StringResource,
    val summary: StringResource,
    val symptoms: StringResource,
    val treatment: StringResource,
    val prevention: StringResource,
    /** Short citation of the references this card is based on. */
    val source: StringResource,
)

/** Content card for this class. */
val DiseaseLabel.content: DiseaseContent
    get() = when (this) {
        DiseaseLabel.INSECT_DAMAGE -> DiseaseContent(
            scientificName = Res.string.disease_insect_damage_sci,
            summary = Res.string.disease_insect_damage_short,
            symptoms = Res.string.disease_insect_damage_symptoms,
            treatment = Res.string.disease_insect_damage_treatment,
            prevention = Res.string.disease_insect_damage_prevention,
            source = Res.string.disease_insect_damage_source,
        )
        DiseaseLabel.GRAY_LEAF_SPOT -> DiseaseContent(
            scientificName = Res.string.disease_gray_leaf_spot_sci,
            summary = Res.string.disease_gray_leaf_spot_short,
            symptoms = Res.string.disease_gray_leaf_spot_symptoms,
            treatment = Res.string.disease_gray_leaf_spot_treatment,
            prevention = Res.string.disease_gray_leaf_spot_prevention,
            source = Res.string.disease_gray_leaf_spot_source,
        )
        DiseaseLabel.NOT_A_LEAF -> DiseaseContent(
            scientificName = Res.string.disease_not_a_leaf_sci,
            summary = Res.string.disease_not_a_leaf_short,
            symptoms = Res.string.disease_not_a_leaf_symptoms,
            treatment = Res.string.disease_not_a_leaf_treatment,
            prevention = Res.string.disease_not_a_leaf_prevention,
            source = Res.string.disease_not_a_leaf_source,
        )
        DiseaseLabel.COMMON_RUST -> DiseaseContent(
            scientificName = Res.string.disease_common_rust_sci,
            summary = Res.string.disease_common_rust_short,
            symptoms = Res.string.disease_common_rust_symptoms,
            treatment = Res.string.disease_common_rust_treatment,
            prevention = Res.string.disease_common_rust_prevention,
            source = Res.string.disease_common_rust_source,
        )
        DiseaseLabel.HEALTHY -> DiseaseContent(
            scientificName = Res.string.disease_healthy_sci,
            summary = Res.string.disease_healthy_short,
            symptoms = Res.string.disease_healthy_symptoms,
            treatment = Res.string.disease_healthy_treatment,
            prevention = Res.string.disease_healthy_prevention,
            source = Res.string.disease_healthy_source,
        )
        DiseaseLabel.LEAF_BLIGHT -> DiseaseContent(
            scientificName = Res.string.disease_leaf_blight_sci,
            summary = Res.string.disease_leaf_blight_short,
            symptoms = Res.string.disease_leaf_blight_symptoms,
            treatment = Res.string.disease_leaf_blight_treatment,
            prevention = Res.string.disease_leaf_blight_prevention,
            source = Res.string.disease_leaf_blight_source,
        )
    }
