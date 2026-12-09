package app.zelton.feature.tool

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import app.zelton.designsystem.EmptyState
import app.zelton.domain.ToolCategory
import app.zelton.domain.ToolRegistry
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SearchOff

@Composable
fun ToolHost(toolId: String, onBack: () -> Unit) {
    val spec = ToolRegistry.byId[toolId]
    val viewModel: ToolViewModel = hiltViewModel()
    if (spec == null) {
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            EmptyState(
                icon = Icons.Rounded.SearchOff,
                title = "Unknown tool",
                message = "This tool is not in the current build of Zelton."
            )
            Text(
                "Check the Explore catalogue for available tools.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    when (spec.category) {
        ToolCategory.IMAGE -> ImageToolHost(toolId, spec, onBack, viewModel)
        ToolCategory.PDF -> PdfToolHost(toolId, spec, onBack, viewModel)
        ToolCategory.AUDIO, ToolCategory.VIDEO -> MediaToolHost(toolId, spec, onBack, viewModel)
        ToolCategory.UTILITY -> UtilityToolHost(toolId, spec, onBack, viewModel)
        ToolCategory.DEVELOPER, ToolCategory.TEXT -> TextToolHost(toolId, spec, onBack, viewModel)
        ToolCategory.DATA -> when (toolId) {
            "csv-viewer", "json-tree", "csv-merge", "csv-split", "http-request" ->
                TextCustomHost(toolId, spec, onBack, viewModel)
            else -> TextToolHost(toolId, spec, onBack, viewModel)
        }
    }
}
