package com.zelton.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonCategoryChip
import com.zelton.designsystem.components.ZeltonPrimaryButton
import com.zelton.designsystem.components.ZeltonSearchBar
import com.zelton.designsystem.components.ZeltonToolCompactRow
import com.zelton.designsystem.components.ZeltonTopBar
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.domain.model.StudentItemKind
import com.zelton.domain.model.StudentItemRecord
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.registry.ToolRegistry
import com.zelton.domain.repository.StudentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StudentHubViewModel @Inject constructor(
    private val registry: ToolRegistry,
    private val studentRepository: StudentRepository
) : ViewModel() {
    val savedItems = studentRepository.observeItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studentTools: List<ToolDefinition> by lazy {
        registry.filter(category = ToolCategory.STUDENT)
    }

    val writingTools: List<ToolDefinition> by lazy {
        listOf("doc_citation_gen", "doc_bibliography_gen", "doc_docx_to_pdf", "doc_pdf_to_docx", "text_word_count")
            .mapNotNull { registry.getDescriptor(it) }
    }

    fun addQuickItem(kind: StudentItemKind, title: String, note: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            studentRepository.upsertItem(
                StudentItemRecord(
                    kind = kind,
                    title = title.trim(),
                    payloadJson = note.trim(),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteItem(id: Long) {
        viewModelScope.launch { studentRepository.deleteItem(id) }
    }
}

@HiltViewModel
class DevCenterViewModel @Inject constructor(
    private val registry: ToolRegistry
) : ViewModel() {
    val playgroundTools: List<ToolDefinition> by lazy {
        listOf("dev_html_preview", "dev_js_playground", "dev_python_playground", "dev_sql_playground")
            .mapNotNull { registry.getDescriptor(it) }
    }

    val cssAndSvgTools: List<ToolDefinition> by lazy {
        listOf("dev_css_gradient", "dev_css_shadow", "dev_css_flexbox", "dev_css_grid", "dev_svg_optimizer", "dev_svg_to_png")
            .mapNotNull { registry.getDescriptor(it) }
    }

    val allDevTools: List<ToolDefinition> by lazy {
        registry.filter(category = ToolCategory.DEVELOPER)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentHubScreen(
    onBack: () -> Unit,
    onOpenTool: (String) -> Unit,
    viewModel: StudentHubViewModel = hiltViewModel()
) {
    val colors = ZeltonTheme.colors
    val items by viewModel.savedItems.collectAsStateWithLifecycle()
    var filterQuery by rememberSaveable { mutableStateOf("") }
    var newTitle by rememberSaveable { mutableStateOf("") }
    var newDateNote by rememberSaveable { mutableStateOf("") }
    var newKind by rememberSaveable { mutableStateOf(StudentItemKind.ASSIGNMENT) }

    val filteredTools = remember(filterQuery, viewModel.studentTools) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) viewModel.studentTools
        else viewModel.studentTools.filter {
            it.name.lowercase().contains(q) || it.shortDescription.lowercase().contains(q) || it.tags.any { t -> t.contains(q) }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ZeltonTopBar(
                title = "Student Hub",
                subtitle = "${viewModel.studentTools.size} academic & STEM tools",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(ZeltonSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
        ) {
            item(key = "student_search") {
                ZeltonSearchBar(
                    query = filterQuery,
                    onQueryChange = { filterQuery = it },
                    placeholder = "Filter GPA, attendance, STEM, quizzes…"
                )
            }

            item(key = "student_quick_track") {
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.School, null, tint = colors.primaryAccent)
                        Spacer(Modifier.width(ZeltonSpacing.xs))
                        Text("Quick Saved Exams & Deadlines (Room)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                        ZeltonCategoryChip("Assignment", newKind == StudentItemKind.ASSIGNMENT, { newKind = StudentItemKind.ASSIGNMENT })
                        ZeltonCategoryChip("Exam", newKind == StudentItemKind.EXAM, { newKind = StudentItemKind.EXAM })
                        ZeltonCategoryChip("Timetable", newKind == StudentItemKind.TIMETABLE, { newKind = StudentItemKind.TIMETABLE })
                    }
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Title (e.g. Calculus Midterm)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    OutlinedTextField(
                        value = newDateNote,
                        onValueChange = { newDateNote = it },
                        label = { Text("Due Date / Notes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    ZeltonPrimaryButton(
                        text = "Save to Student Hub",
                        onClick = {
                            viewModel.addQuickItem(newKind, newTitle, newDateNote)
                            newTitle = ""
                            newDateNote = ""
                        },
                        leadingIcon = Icons.Rounded.Add,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (items.isNotEmpty()) {
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        items.take(8).forEach { rec ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("[${rec.kind.name}] ${rec.title}", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                    if (rec.payloadJson.isNotBlank() && !rec.payloadJson.startsWith("[")) {
                                        Text(rec.payloadJson, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    }
                                }
                                IconButton(onClick = { viewModel.deleteItem(rec.id) }) {
                                    Icon(Icons.Rounded.Delete, "Delete", tint = colors.textMuted)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "student_tools_header") {
                Text("All Student & Academic Tools (${filteredTools.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            }
            items(filteredTools, key = { it.id }) { tool ->
                ZeltonToolCompactRow(
                    title = tool.name,
                    description = tool.shortDescription,
                    categoryId = tool.category.id,
                    onClick = { onOpenTool(tool.id) }
                )
            }

            item(key = "student_writing_header") {
                Text("Academic Writing & Citations", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            }
            items(viewModel.writingTools, key = { "w_${it.id}" }) { tool ->
                ZeltonToolCompactRow(
                    title = tool.name,
                    description = tool.shortDescription,
                    categoryId = tool.category.id,
                    onClick = { onOpenTool(tool.id) }
                )
            }
        }
    }
}

@Composable
fun DevCenterScreen(
    onBack: () -> Unit,
    onOpenTool: (String) -> Unit,
    viewModel: DevCenterViewModel = hiltViewModel()
) {
    val colors = ZeltonTheme.colors
    var filterQuery by rememberSaveable { mutableStateOf("") }
    val filteredAll = remember(filterQuery, viewModel.allDevTools) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) viewModel.allDevTools
        else viewModel.allDevTools.filter {
            it.name.lowercase().contains(q) || it.shortDescription.lowercase().contains(q) || it.tags.any { t -> t.contains(q) }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ZeltonTopBar(
                title = "Developer Center",
                subtitle = "${viewModel.allDevTools.size} offline dev & playground tools",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(ZeltonSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
        ) {
            item(key = "dev_search") {
                ZeltonSearchBar(
                    query = filterQuery,
                    onQueryChange = { filterQuery = it },
                    placeholder = "Filter Python, SQL, JS, CSS, JSON, Subnet…"
                )
            }
            if (filterQuery.isBlank()) {
                item(key = "dev_playgrounds_hdr") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Terminal, null, tint = colors.primaryAccent)
                        Spacer(Modifier.width(ZeltonSpacing.xs))
                        Text("Sandboxed Playgrounds & Previews", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                }
                items(viewModel.playgroundTools, key = { "pg_${it.id}" }) { tool ->
                    ZeltonToolCompactRow(
                        title = tool.name,
                        description = tool.shortDescription,
                        categoryId = tool.category.id,
                        onClick = { onOpenTool(tool.id) }
                    )
                }

                item(key = "dev_css_hdr") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Code, null, tint = colors.primaryAccent)
                        Spacer(Modifier.width(ZeltonSpacing.xs))
                        Text("CSS & SVG Visual Generators", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                }
                items(viewModel.cssAndSvgTools, key = { "css_${it.id}" }) { tool ->
                    ZeltonToolCompactRow(
                        title = tool.name,
                        description = tool.shortDescription,
                        categoryId = tool.category.id,
                        onClick = { onOpenTool(tool.id) }
                    )
                }
            }

            item(key = "dev_all_hdr") {
                Text("All Developer Tools (${filteredAll.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            }
            items(filteredAll, key = { "all_${it.id}" }) { tool ->
                ZeltonToolCompactRow(
                    title = tool.name,
                    description = tool.shortDescription,
                    categoryId = tool.category.id,
                    onClick = { onOpenTool(tool.id) }
                )
            }
        }
    }
}

@Composable
fun QuickSearchCommandDialog(
    onDismiss: () -> Unit,
    onOpenTool: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = ZeltonTheme.colors
    var query by remember { mutableStateOf("") }
    val matches = remember(query, state.popularTools, viewModel) {
        if (query.isBlank()) state.popularTools else viewModel.searchDirect(query).take(20)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ZeltonSpacing.lg),
            shape = ZeltonTheme.shapes.large,
            color = colors.surfaceCard,
            border = BorderStroke(1.2.dp, colors.primaryAccent.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(ZeltonSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Search, null, tint = colors.primaryAccent)
                        Spacer(Modifier.width(ZeltonSpacing.xs))
                        Text("Quick Search (${state.totalToolCount} tools)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Text("ESC", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }
                ZeltonSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Jump to any of ${state.totalToolCount} tools…"
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
                ) {
                    items(matches, key = { "cmd_${it.id}" }) { tool ->
                        ZeltonToolCompactRow(
                            title = tool.name,
                            description = "${tool.category.displayName} · ${tool.shortDescription}",
                            categoryId = tool.category.id,
                            onClick = {
                                onDismiss()
                                onOpenTool(tool.id)
                            }
                        )
                    }
                }
            }
        }
    }
}
