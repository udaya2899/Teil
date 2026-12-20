package app.teil

import android.app.Application
import android.content.Context
import app.teil.data.HouseholdStore
import app.teil.data.SyncedHouseholdStore

class TeilApplication : Application() {
  val householdStore: HouseholdStore by lazy {
    SyncedHouseholdStore(applicationContext)
  }

  companion object {
    fun storeFrom(context: Context): HouseholdStore =
      (context.applicationContext as TeilApplication).householdStore
  }
}
