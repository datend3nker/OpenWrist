package io.github.datend3nker.openwrist.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.paint
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import io.github.datend3nker.openwrist.R
import io.github.datend3nker.openwrist.repo.RefreshState

@Composable
fun AppListScreen(
    onAppClick: (packageName: String) -> Unit,
    onSearchClick: () -> Unit,
    onUpdatesClick: () -> Unit,
    onRepositoriesClick: () -> Unit,
) {
    val viewModel =
        containerViewModel { AppListViewModel(it.watchApps, it.repoRefresher, it::startRefresh) }
    val apps by viewModel.apps.collectAsStateWithLifecycle(initialValue = null)
    val refreshState by viewModel.refreshState.collectAsStateWithLifecycle()
    val listState = rememberTransformingLazyColumnState()

    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item { LauncherLogo() }
            item { ListHeader { Text(stringResource(R.string.app_name)) } }
            item {
                Button(
                    onClick = onSearchClick,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.search)) },
                )
            }
            item {
                Button(
                    onClick = onUpdatesClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    label = { Text(stringResource(R.string.updates)) },
                )
            }
            item { RefreshButton(refreshState, onRefresh = viewModel::refresh) }
            item {
                Button(
                    onClick = onRepositoriesClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    label = { Text(stringResource(R.string.repositories)) },
                )
            }
            val list = apps
            if (list != null && list.isEmpty() && refreshState !is RefreshState.Running) {
                item {
                    Text(
                        stringResource(R.string.app_list_empty),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            items(list.orEmpty(), key = { it.packageName }) { app ->
                AppItem(app, onClick = { onAppClick(app.packageName) })
            }
            item {
                Text(
                    stringResource(R.string.unofficial_client),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun RefreshButton(
    state: RefreshState,
    onRefresh: () -> Unit,
) {
    when (state) {
        is RefreshState.Running ->
            Button(
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth(),
                icon = { ProgressIcon(state.progress) },
                label = { Text(stringResource(R.string.refreshing)) },
            )
        is RefreshState.Failed ->
            Button(
                onClick = onRefresh,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.filledTonalButtonColors(),
                label = { Text(stringResource(R.string.refresh_failed)) },
                secondaryLabel = {
                    Text(state.repoAddresses.joinToString(), maxLines = 2, overflow = TextOverflow.Ellipsis)
                },
            )
        RefreshState.Idle ->
            Button(
                onClick = onRefresh,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.filledTonalButtonColors(),
                label = { Text(stringResource(R.string.refresh)) },
            )
    }
}

/**
 * The launcher icon as a round logo. It is built from the two launcher
 * drawables, so release builds show it blue and debug builds orange.
 */
@Composable
private fun LauncherLogo() {
    Box(
        modifier =
            Modifier
                .size(LogoSize)
                .clip(CircleShape)
                .paint(painterResource(R.drawable.ic_launcher_background)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.size(LogoSize),
        )
    }
}

private val LogoSize = 48.dp
