package es.acompanha.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UiStateTest {

    @Test
    fun success_holdsData() {
        val state = UiState.Success("hola")
        assertEquals("hola", state.data)
    }

    @Test
    fun error_holdsMessage() {
        val state = UiState.Error("fallo")
        assertEquals("fallo", state.message)
    }

    @Test
    fun loading_isSingleton() {
        assertTrue(UiState.Loading === UiState.Loading)
    }
}
