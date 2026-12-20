package app.teil

import android.app.Application
import android.content.Context
import app.teil.data.HouseholdStore
import app.teil.data.SyncedHouseholdStore
import app.teil.update.AppUpdateManager

class TeilApplication : Application() {
  val householdStore: HouseholdStore by lazy {
    SyncedHouseholdStore(applicationContext)
  }

  val updateManager: AppUpdateManager by lazy {
    AppUpdateManager(applicationContext)
  }

  companion object {
    fun storeFrom(context: Context): HouseholdStore =
      (context.applicationContext as TeilApplication).householdStore

    fun updateManagerFrom(context: Context): AppUpdateManager =
      (context.applicationContext as TeilApplication).updateManager
  }
}
