package es.acompanha.feature.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ElderHomeViewModelTest {

    @Test
    fun initialState_hasGreetingAndDate() {
        val viewModel = ElderHomeViewModel()
        val state = viewModel.uiState.value

        assertTrue(state.greeting.isNotBlank())
        assertTrue(state.formattedDate.isNotBlank())
        assertFalse(state.nextReminderTitle.isBlank())
    }
}
