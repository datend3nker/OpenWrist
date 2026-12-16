package io.github.datend3nker.openwrist.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.fdroid.database.Repository
import org.fdroid.index.RepoManager

class RepositoriesViewModel(
    private val repoManager: RepoManager,
    private val appScope: CoroutineScope,
    private val startRefresh: () -> Unit,
) : ViewModel() {
    /**
     * All repositories in the database, enabled or not, each once.
     *
     * Right after a repository was added, the F-Droid library (0.2.0) lists
     * it twice: the database already reports it when
     * [RepoManager.addFetchedRepository] appends it to the list once more.
     * The screen uses the repository ID as list key, and Compose crashes on a
     * key that appears twice. The first entry is the one from the database,
     * which is newer. F-Droid's main branch no longer appends a repository
     * that is already listed, so this can go with the next library release.
     */
    val repositories: StateFlow<List<Repository>> =
        repoManager.repositoriesState
            .map(::withoutDuplicates)
            .stateIn(viewModelScope, SharingStarted.Eagerly, withoutDuplicates(repoManager.repositoriesState.value))

    /**
     * Enables or disables [repository]. Apps of disabled repositories are no
     * longer listed. An enabled repository may have no index yet, so it is
     * refreshed right away. Both run in the background, so leaving the screen
     * does not stop them.
     */
    fun setEnabled(
        repository: Repository,
        enabled: Boolean,
    ) {
        appScope.launch(Dispatchers.IO) {
            repoManager.setRepositoryEnabled(repository.repoId, enabled)
            if (enabled) startRefresh()
        }
    }

    private fun withoutDuplicates(repositories: List<Repository>) = repositories.distinctBy { it.repoId }
}
