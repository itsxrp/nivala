package pk.nivala.core.domain.label

import pk.nivala.core.domain.util.DataError
import pk.nivala.core.domain.util.Result

/** One line of text found in a photo, with its box in image pixels. */
data class TextLine(val text: String, val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val height: Int get() = bottom - top
    val centerY: Int get() = (top + bottom) / 2
}

/** Reads printed text from a photo, on the device. Nothing is uploaded. */
interface LabelReader {
    /** [imageUri] is a content:// or file:// uri of a photo. */
    suspend fun read(imageUri: String): Result<List<TextLine>, DataError.Local>
}

/** Whether a label's numbers are per 100 g (or ml) or per serving. */
enum class LabelBasis { PER_100G, PER_SERVING }

/** What a photo of a pack told us. Every field is null when it was not found; the user checks them all. */
data class ParsedLabel(
    val name: String? = null,
    val brand: String? = null,
    val basis: LabelBasis = LabelBasis.PER_100G,
    val servingGrams: Double? = null,
    val kcal: Double? = null,
    val proteinG: Double? = null,
    val carbsG: Double? = null,
    val fatG: Double? = null,
    val fiberG: Double? = null,
    val sugarG: Double? = null,
    val saturatedFatG: Double? = null,
    val sodiumMg: Double? = null,
    val ingredients: String? = null,
) {
    /** How many nutrition values were read. */
    val nutrientCount: Int
        get() = listOfNotNull(kcal, proteinG, carbsG, fatG, fiberG, sugarG, saturatedFatG, sodiumMg).size
}
