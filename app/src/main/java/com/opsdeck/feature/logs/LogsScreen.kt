package com.opsdeck.feature.logs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Article
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.opsdeck.core.designsystem.Background
import com.opsdeck.core.designsystem.EmptyState
import com.opsdeck.core.designsystem.ScreenHeader

@Composable
fun LogsScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ScreenHeader(
            title = "Unified logs",
            subtitle = "One log explorer for both providers",
        )
        EmptyState(
            icon = Icons.Rounded.Article,
            title = "Log explorer comes next",
            message = "Provider data is the focus of this build. Log search and filters are added with the Supabase and Render data screens.",
        )
    }
}
