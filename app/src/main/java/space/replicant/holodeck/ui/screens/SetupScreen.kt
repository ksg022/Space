package space.replicant.holodeck.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import space.replicant.holodeck.R
import space.replicant.holodeck.ui.components.HoloButton
import space.replicant.holodeck.ui.components.HoloButtonStyle
import space.replicant.holodeck.ui.components.HoloTextField
import space.replicant.holodeck.ui.theme.GlassBg
import space.replicant.holodeck.ui.theme.HoloCutShape
import space.replicant.holodeck.ui.theme.HoloCyan
import space.replicant.holodeck.ui.theme.LineColor
import space.replicant.holodeck.ui.theme.MuteText
import space.replicant.holodeck.ui.theme.RadialTopBg
import space.replicant.holodeck.ui.theme.VoidBg

@Composable
fun SetupScreen(
    connecting: Boolean,
    message: String,
    onConnect: (String) -> Unit
) {
    var keyInput by rememberSaveable { mutableStateOf("") }
    var showKey by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to RadialTopBg,
                        0.65f to VoidBg,
                        1.0f to VoidBg
                    )
                )
            )
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(HoloCutShape)
                .background(GlassBg)
                .border(1.dp, LineColor, HoloCutShape)
                .padding(horizontal = 18.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.setup_kicker),
                style = MaterialTheme.typography.labelSmall.copy(color = MuteText)
            )
            Text(
                text = stringResource(R.string.setup_title),
                style = MaterialTheme.typography.displayLarge.copy(color = HoloCyan)
            )
            Text(
                text = stringResource(R.string.setup_description),
                style = MaterialTheme.typography.bodyMedium.copy(color = MuteText)
            )
            HoloTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                label = stringResource(R.string.setup_key_label),
                placeholder = stringResource(R.string.setup_key_placeholder),
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                    autoCorrectEnabled = false
                ),
                keyboardActions = KeyboardActions(onDone = {
                    if (keyInput.isNotBlank() && !connecting) onConnect(keyInput)
                }),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            imageVector = if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = stringResource(R.string.cd_toggle_password),
                            tint = MuteText
                        )
                    }
                },
                testTag = "setup_api_key_input"
            )
            HoloButton(
                text = stringResource(R.string.setup_connect),
                onClick = { onConnect(keyInput) },
                style = HoloButtonStyle.HOT,
                enabled = keyInput.isNotBlank(),
                busy = connecting,
                modifier = Modifier.fillMaxWidth(),
                testTag = "setup_connect_button"
            )
            if (message.isNotBlank()) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall.copy(color = MuteText)
                )
            }
        }
    }
}
