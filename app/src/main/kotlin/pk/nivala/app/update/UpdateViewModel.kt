package pk.nivala.app.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import pk.nivala.core.domain.update.AppUpdater
import pk.nivala.core.domain.update.InstallResult
import pk.nivala.core.domain.update.UpdateState

data class UpdateUiState(
    val visible: Boolean = false,
    val current: String = "",
    val update: UpdateState = UpdateState.Idle,
    val needsPermission: Boolean = false,
)

sealed interface UpdateAction {
    data object OnDownload : UpdateAction
    data object OnCancel : UpdateAction
    data object OnInstall : UpdateAction
    data object OnLater : UpdateAction
    data object OnRetry : UpdateAction

    /** The app came to the foreground: check again if the last check is old enough. */
    data object OnAppStart : UpdateAction
}

class UpdateViewModel(private val updater: AppUpdater) : ViewModel() {

    private val needsPermission = kotlinx.coroutines.flow.MutableStateFlow(false)

    val state = combine(updater.state, updater.showPrompt, needsPermission) { update, show, permission ->
        UpdateUiState(
            visible = show && update !is UpdateState.Idle,
            current = updater.currentVersion.toString(),
            update = update,
            needsPermission = permission,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UpdateUiState(current = updater.currentVersion.toString()))

    fun onAction(action: UpdateAction) {
        when (action) {
            UpdateAction.OnDownload -> updater.download()
            UpdateAction.OnCancel -> updater.cancelDownload()
            UpdateAction.OnInstall -> needsPermission.value = updater.install() == InstallResult.NEEDS_PERMISSION
            UpdateAction.OnLater -> updater.dismiss()
            UpdateAction.OnRetry -> updater.check(manual = true)
            UpdateAction.OnAppStart -> updater.check(manual = false)
        }
    }
}
