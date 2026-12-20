package app.teil.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import app.teil.R
import app.teil.TeilApplication
import app.teil.data.HouseholdStore
import app.teil.data.OnboardingState
import app.teil.data.SyncStatus
import app.teil.domain.AppUpdateManifest
import app.teil.domain.HouseholdAction
import app.teil.domain.HouseholdState
import app.teil.update.AppUpdateManager
import app.teil.update.AppUpdateUiState
import kotlinx.coroutines.flow.StateFlow

/**
 * Thin Android lifecycle adapter over the shared local-first HouseholdStore seam.
 */
class TeilViewModel(
  application: Application,
) : AndroidViewModel(application) {
  private val store: HouseholdStore = TeilApplication.storeFrom(application)
  private val updateManager: AppUpdateManager = TeilApplication.updateManagerFrom(application)

  val state: StateFlow<HouseholdState> = store.state
  val onboardingState: StateFlow<OnboardingState> = store.onboardingState
  val syncStatus: StateFlow<SyncStatus> = store.syncStatus
  val linkedEmail: StateFlow<String?> = store.linkedEmail
  val updateState: StateFlow<AppUpdateUiState> = updateManager.uiState
  val installedVersionLabel: String = application.getString(
    R.string.update_installed_version,
    updateManager.currentVersionName,
    updateManager.currentVersionCode,
  )

  fun maybeAutoCheckUpdates() {
    updateManager.maybeAutoCheck()
  }

  fun checkForUpdates() {
    updateManager.checkForUpdates()
  }

  fun downloadUpdate(manifest: AppUpdateManifest) {
    updateManager.downloadUpdate(manifest)
  }

  fun installDownloadedUpdate(context: Context) {
    updateManager.installDownloadedUpdate(context)
  }

  fun dispatch(action: HouseholdAction) {
    store.dispatch(action)
  }

  suspend fun createHousehold(
    memberName: String,
    householdName: String,
    includeStarterChores: Boolean,
  ): Result<Unit> = store.createHousehold(memberName, householdName, includeStarterChores)

  suspend fun joinHousehold(
    memberName: String,
    inviteRaw: String,
  ): Result<Unit> = store.joinHousehold(memberName, inviteRaw)

  suspend fun linkEmailAccount(email: String, password: String): Result<Unit> =
    store.linkEmailAccount(email, password)

  suspend fun signInWithEmail(email: String, password: String): Result<Unit> =
    store.signInWithEmail(email, password)

  fun enterLocalPreview() {
    store.enterLocalPreview()
  }

  fun exitLocalPreview() {
    store.exitLocalPreview()
  }

  suspend fun leaveHousehold(): Result<Unit> = store.leaveHousehold()

  fun exportHouseholdJson(): String = store.exportHouseholdJson()
}
