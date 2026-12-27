package pk.nivala.core.presentation

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pk.nivala.core.domain.util.DataError

sealed interface UiText {
    data class DynamicString(val value: String) : UiText

    class StringResource(@param:StringRes val id: Int, val args: Array<Any> = emptyArray()) : UiText

    @Composable
    fun asString(): String = when (this) {
        is DynamicString -> value
        is StringResource -> stringResource(id, *args)
    }

    fun asString(context: android.content.Context): String = when (this) {
        is DynamicString -> value
        is StringResource -> context.getString(id, *args)
    }
}

fun DataError.toUiText(): UiText = UiText.StringResource(
    when (this) {
        DataError.Network.NO_INTERNET -> R.string.error_no_internet
        DataError.Network.NOT_FOUND -> R.string.error_not_found
        DataError.Network.REQUEST_TIMEOUT -> R.string.error_timeout
        DataError.Network.TOO_MANY_REQUESTS -> R.string.error_too_many
        DataError.Network.SERVER_ERROR -> R.string.error_server
        DataError.Network.SERIALIZATION -> R.string.error_bad_data
        DataError.Network.UNKNOWN -> R.string.error_unknown
        DataError.Local.DISK_FULL -> R.string.error_disk_full
        DataError.Local.NOT_FOUND -> R.string.error_not_found
        DataError.Local.UNKNOWN -> R.string.error_unknown
    }
)
