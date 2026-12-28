package pk.nivala.core.data.label

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import pk.nivala.core.domain.label.LabelReader
import pk.nivala.core.domain.label.TextLine
import pk.nivala.core.domain.util.DataError
import pk.nivala.core.domain.util.Result
import kotlin.coroutines.resume

/**
 * On-device text recognition (ML Kit through Google Play services). The photo never leaves the
 * phone; Play services downloads the small model once, the first time it is used.
 */
class MlKitLabelReader(private val context: Context) : LabelReader {

    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    override suspend fun read(imageUri: String): Result<List<TextLine>, DataError.Local> = try {
        // fromFilePath applies the photo's EXIF rotation, so sideways photos read correctly.
        val image = InputImage.fromFilePath(context, Uri.parse(imageUri))
        val lines = suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { text ->
                    cont.resume(
                        text.textBlocks.flatMap { block -> block.lines }.mapNotNull { line ->
                            val box = line.boundingBox ?: return@mapNotNull null
                            TextLine(line.text, box.left, box.top, box.right, box.bottom)
                        },
                    )
                }
                .addOnFailureListener { e -> Log.w(TAG, "text recognition failed", e); cont.resume(null) }
        }
        if (lines == null) Result.Error(DataError.Local.UNKNOWN) else Result.Success(lines)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "could not open the photo", e)
        Result.Error(DataError.Local.UNKNOWN)
    }

    private companion object {
        const val TAG = "LabelReader"
    }
}
