package com.opsdeck.core.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class TopDestination(val route: String, val label: String, val icon: ImageVector) {
    Overview("overview", "Overview", Icons.Rounded.Dashboard),
    Supabase("supabase", "Supabase", Icons.Rounded.Bolt),
    Render("render", "Render", Icons.Rounded.Cloud),
    Logs("logs", "Logs", Icons.AutoMirrored.Rounded.Article),
    Settings("settings", "Settings", Icons.Rounded.Settings),
}

const val ROUTE_ADD_CONNECTION = "add_connection?provider={provider}"
fun addConnectionRoute(provider: String? = null) = "add_connection?provider=${provider.orEmpty()}"

const val ROUTE_SUPABASE_PROJECT = "supabase_project/{connectionId}/{ref}"
fun supabaseProjectRoute(connectionId: String, ref: String) = "supabase_project/$connectionId/$ref"

const val ROUTE_RENDER_SERVICE = "render_service/{connectionId}/{serviceId}"
fun renderServiceRoute(connectionId: String, serviceId: String) = "render_service/$connectionId/$serviceId"
