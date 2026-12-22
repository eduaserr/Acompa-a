package es.acompanha.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import es.acompanha.core.design.components.AcompanhaPrimaryButton
import es.acompanha.core.design.components.AcompanhaSecondaryButton

@Composable
fun RoleSelectScreen(
    onElderSelected: () -> Unit,
    onFamilySelected: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Acompaña",
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = "¿Quién usa este dispositivo?",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Podrás cambiar de perfil más adelante. " +
                "La cuenta y la vinculación familiar llegarán en otro sprint.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        AcompanhaPrimaryButton(
            text = "Soy el usuario",
            onClick = onElderSelected,
            contentDescription = "Continuar como usuario de la aplicación",
        )
        AcompanhaSecondaryButton(
            text = "Soy el familiar",
            onClick = onFamilySelected,
            contentDescription = "Continuar como familiar o cuidador",
        )
    }
}
