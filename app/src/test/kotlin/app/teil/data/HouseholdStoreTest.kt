package app.teil.data

import app.teil.domain.HouseholdAction
import app.teil.domain.SampleHousehold
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class HouseholdStoreTest {
  @Test
  fun sharedStoreUpdatesStateAcrossCallersAndSupportsUndo() {
    var seq = 0
    val store: HouseholdStore = InMemoryHouseholdStore(
      initialState = SampleHousehold.initial,
      nextId = { "t-${++seq}" },
    )
    val hero = store.state.value.nextUpRound!!
    val beforeCount = store.state.value.contributions.size

    // Simulates widget completing the next-up round
    store.dispatch(HouseholdAction.CompleteRound(hero.id))
    assertEquals(beforeCount + 1, store.state.value.contributions.size)
    assertFalse(store.state.value.rounds.any { it.id == hero.id })

    // Simulates Compose app tapping Undo on the snackbar
    store.dispatch(HouseholdAction.Undo)
    assertEquals(beforeCount, store.state.value.contributions.size)
  }
}
