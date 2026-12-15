package com.opsdeck.feature.connections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opsdeck.core.designsystem.Accent
import com.opsdeck.core.designsystem.AccentDim
import com.opsdeck.core.designsystem.Background
import com.opsdeck.core.designsystem.CardBorder
import com.opsdeck.core.designsystem.MessageBanner
import com.opsdeck.core.designsystem.OpsLabel
import com.opsdeck.core.designsystem.OutlineColor
import com.opsdeck.core.designsystem.SurfaceHigh
import com.opsdeck.core.designsystem.TextPrimary
import com.opsdeck.core.designsystem.TextSecondary
import com.opsdeck.domain.model.Provider

@Composable
fun AddConnectionScreen(
    viewModel: AddConnectionViewModel = hiltViewModel(),
    onBack: () -> Unit,
    onConnected: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.connected) {
        if (state.connected) onConnected()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, enabled = !state.submitting) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary,
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Add connection",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
        }

        Spacer(Modifier.height(20.dp))
        OpsLabel("Provider")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProviderOption(
                provider = Provider.SUPABASE,
                subtitle = "Personal Access Token",
                selected = state.provider == Provider.SUPABASE,
                enabled = !state.submitting,
                onClick = { viewModel.selectProvider(Provider.SUPABASE) },
                modifier = Modifier.weight(1f),
            )
            ProviderOption(
                provider = Provider.RENDER,
                subtitle = "API key",
                selected = state.provider == Provider.RENDER,
                enabled = !state.submitting,
                onClick = { viewModel.selectProvider(Provider.RENDER) },
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = when (state.provider) {
                Provider.SUPABASE ->
                    "In the Supabase Dashboard open Account → Access Tokens and create a Personal Access Token. " +
                        "Give it the organizations:read and projects:read scopes."
                Provider.RENDER ->
                    "In the Render Dashboard open Account Settings → API Keys and create a new API key. " +
                        "OpsDeck reads the workspaces and services the key can reach."
            },
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )

        Spacer(Modifier.height(22.dp))
        OutlinedTextField(
            value = state.label,
            onValueChange = viewModel::updateLabel,
            label = { Text("Connection name (optional)") },
            placeholder = { Text("e.g. Personal") },
            singleLine = true,
            enabled = !state.submitting,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = opsFieldColors(),
        )

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = state.secret,
            onValueChange = viewModel::updateSecret,
            label = {
                Text(if (state.provider == Provider.SUPABASE) "Personal Access Token" else "Render API key")
            },
            singleLine = true,
            enabled = !state.submitting,
            visualTransformation = if (state.secretVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = viewModel::toggleSecretVisibility) {
                    Icon(
                        imageVector = if (state.secretVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (state.secretVisible) "Hide credential" else "Show credential",
                        tint = TextSecondary,
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = opsFieldColors(),
        )

        state.error?.let { error ->
            Spacer(Modifier.height(14.dp))
            MessageBanner(message = error, isError = true)
        }

        Spacer(Modifier.height(22.dp))
        Button(
            onClick = viewModel::submit,
            enabled = state.canSubmit,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Accent,
                contentColor = Color(0xFF06121F),
                disabledContainerColor = AccentDim,
                disabledContentColor = TextSecondary,
            ),
        ) {
            if (state.submitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Color(0xFF06121F),
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(8.dp))
                Text("Checking credential…", fontWeight = FontWeight.SemiBold)
            } else {
                Text("Connect", fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "OpsDeck sends this credential only to ${state.provider.displayName} over HTTPS. " +
                "It is encrypted with a key held in the Android Keystore and is never written to logs.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ProviderOption(
    provider: Provider,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) AccentDim else SurfaceHigh,
        border = if (selected) BorderStroke(1.dp, Accent) else CardBorder,
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                text = provider.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) TextPrimary else TextPrimary,
            )
            Spacer(Modifier.height(2.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

@Composable
private fun opsFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Accent,
    unfocusedBorderColor = OutlineColor,
    focusedLabelColor = Accent,
    unfocusedLabelColor = TextSecondary,
    cursorColor = Accent,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    disabledTextColor = TextSecondary,
    disabledBorderColor = OutlineColor,
    focusedContainerColor = SurfaceHigh,
    unfocusedContainerColor = SurfaceHigh,
    disabledContainerColor = SurfaceHigh,
)
