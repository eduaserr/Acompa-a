package es.acompanha.feature.family

import org.junit.Assert.assertTrue
import org.junit.Test

class FamilyHomeViewModelTest {

    @Test
    fun initialState_hasTitleAndSummary() {
        val viewModel = FamilyHomeViewModel()
        val state = viewModel.uiState.value

        assertTrue(state.title.isNotBlank())
        assertTrue(state.summary.isNotBlank())
        assertTrue(state.pendingCountLabel.isNotBlank())
    }
}
