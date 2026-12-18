package network.cardinal.client

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** People you have seen (D148), from Settings: each with where they were seen, and the same-name warning. */
@Composable
fun PeopleSeenPage(app: AppModel, notes: SnackbarHostState) {
    Scaffold(
        topBar = { BackBar(app, PEOPLE_SEEN) },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        LazyColumn(contentPadding = inner) {
            item { Text(PEOPLE_SEEN_WHY, Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) }
            items(app.seen) { s ->
                ListItem(
                    headlineContent = { Text(if (s.contact) "${s.lead} $CONTACT_MARK" else s.lead) },
                    supportingContent = {
                        Column {
                            for (l in s.lines) Text(l, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            s.sameName?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            if (s.oldDevices) Text("Noted by your old devices", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                )
            }
        }
    }
}
