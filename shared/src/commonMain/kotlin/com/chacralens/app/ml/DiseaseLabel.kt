package com.chacralens.app.ml

/**
 * The six classes predicted by the model, in the exact output order of `best.onnx` (SPEC §3).
 *
 * @property key stable identifier used in resources, storage and the remote database.
 */
enum class DiseaseLabel(val key: String) {
    INSECT_DAMAGE("dano_insectos"),
    GRAY_LEAF_SPOT("mancha_gris"),
    NOT_A_LEAF("no_hoja"),
    COMMON_RUST("roya_comun"),
    HEALTHY("sana"),
    LEAF_BLIGHT("tizon_foliar"),
    ;

    companion object {
        /** Returns the label for a model output [index]. */
        fun fromIndex(index: Int): DiseaseLabel = entries[index]

        /** Returns the label with the given [key], or `null` if it is unknown. */
        fun fromKey(key: String): DiseaseLabel? = entries.firstOrNull { it.key == key }
    }
}
