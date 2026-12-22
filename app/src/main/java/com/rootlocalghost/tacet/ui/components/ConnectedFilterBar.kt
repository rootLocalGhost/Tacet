package com.rootlocalghost.tacet.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rootlocalghost.tacet.core.uad.model.PackageFilterTab

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConnectedFilterBar(
    selectedTab: PackageFilterTab,
    tabCounts: Map<PackageFilterTab, Int>,
    onTabSelected: (PackageFilterTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = PackageFilterTab.entries

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        tabs.forEachIndexed { index, tab ->
            val checked = selectedTab == tab
            val shapes = when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                tabs.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }

            val icon = when (tab) {
                PackageFilterTab.ALL -> if (checked) Icons.Rounded.Apps else Icons.Outlined.Apps
                PackageFilterTab.RECOMMENDED -> if (checked) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle
                PackageFilterTab.DISABLED -> if (checked) Icons.Rounded.PauseCircle else Icons.Outlined.PauseCircleOutline
                PackageFilterTab.UNINSTALLED -> if (checked) Icons.Rounded.Delete else Icons.Outlined.DeleteOutline
            }

            val count = tabCounts[tab]
            val labelText = if (count != null) "${tab.label} ($count)" else tab.label

            ToggleButton(
                checked = checked,
                onCheckedChange = { if (it || !checked) onTabSelected(tab) },
                shapes = shapes,
                modifier = Modifier.semantics { role = Role.RadioButton },
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(ToggleButtonDefaults.IconSize),
                )
                Spacer(Modifier.size(ToggleButtonDefaults.IconSpacing))
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}
