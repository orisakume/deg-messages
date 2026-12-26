package com.example.messages.feature.lookup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.messages.core.design.AppColors
import com.example.messages.data.sms.MessageLookup
import com.example.messages.data.sms.SmsRecord
import com.example.messages.data.sms.SmsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.DateFormat
import java.util.Date
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MessageLookupViewModel @Inject constructor(
    private val state: SavedStateHandle,
    private val repository: SmsRepository,
) : ViewModel() {
    private val threadId = state.get<String>("threadId")?.toLongOrNull()
    val pinnedOnly = threadId == null
    val query = state.getStateFlow("lookupQuery", "")
    fun setQuery(value: String) { state["lookupQuery"] = value }

    val results: StateFlow<List<SmsRecord>?> = if (pinnedOnly) {
        repository.observePinnedMessages().combine(query) { records, q -> MessageLookup.results(records, q) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    } else {
        query.debounce(180).flatMapLatest { q -> repository.observeThreadMatches(requireNotNull(threadId), q) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    }

    fun unpin(id: Long) = viewModelScope.launch { repository.setMessagePinned(id, false) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MessageLookupScreen(
    onBack: () -> Unit,
    onOpen: (SmsRecord) -> Unit,
    viewModel: MessageLookupViewModel = hiltViewModel(),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    MessageLookupContent(viewModel.pinnedOnly, query, results, viewModel::setQuery, { viewModel.unpin(it) }, onBack, onOpen)
}

/** Pure content is independently testable with synthetic rows without accessing the phone's SMS provider. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MessageLookupContent(
    pinnedOnly: Boolean,
    query: String,
    results: List<SmsRecord>?,
    onQuery: (String) -> Unit,
    onUnpin: (Long) -> Unit,
    onBack: () -> Unit,
    onOpen: (SmsRecord) -> Unit,
) {
    val dateFormat = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = AppColors.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(title = { Text(if (pinnedOnly) "Pinned messages" else "Find in chat") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Background))
        },
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).padding(horizontal = 16.dp)) {
            Text(
                if (pinnedOnly) "Your important messages in one place. Pin any message from its press-and-hold menu."
                else "Search all messages in this conversation, including older messages.",
                color = AppColors.TextSecondary, style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                query, onQuery, modifier = Modifier.fillMaxWidth(),
                label = { Text(if (pinnedOnly) "Find a pinned message" else "Search this conversation") },
                singleLine = true, trailingIcon = { if (query.isNotEmpty()) TextButton({ onQuery("") }) { Text("Clear") } },
            )
            Spacer(Modifier.height(12.dp))
            when {
                !pinnedOnly && query.isBlank() -> Text("Enter text to find a message.", color = AppColors.TextSecondary)
                results == null -> Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                results.orEmpty().isEmpty() -> Text(
                    if (pinnedOnly && query.isBlank()) "No pinned messages yet." else "No matching messages.",
                    color = AppColors.TextSecondary,
                )
                else -> {
                    Text("${results.orEmpty().size} messages", color = AppColors.TextSecondary,
                        style = MaterialTheme.typography.labelMedium)
                    LazyColumn(
                        modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 8.dp),
                    ) {
                        items(results.orEmpty(), key = { it.id }) { message ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AppColors.SurfaceElevated)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f).clickable { onOpen(message) }.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(message.address.ifBlank { "Unknown sender" }, style = MaterialTheme.typography.titleMedium)
                                        Text(message.body.ifBlank { if (message.attachmentMime?.startsWith("video/") == true) "Video" else if (message.attachmentUri != null) "Attachment" else "Empty message" },
                                            maxLines = 4, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                                        Text(dateFormat.format(Date(message.date)), color = AppColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (pinnedOnly) IconButton(onClick = { onUnpin(message.id) }) {
                                        Icon(Icons.Default.PushPin, contentDescription = "Unpin message", tint = AppColors.Warning)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
