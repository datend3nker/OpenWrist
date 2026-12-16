/**
 * Wear OS user interface of OpenWrist: screens, navigation and the
 * translations of everything the user sees.
 */
package io.github.datend3nker.openwrist.presentation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation3.rememberSwipeDismissableSceneStrategy
import io.github.datend3nker.openwrist.OpenWristApplication
import io.github.datend3nker.openwrist.presentation.theme.OpenWristTheme
import kotlinx.parcelize.Parcelize
import org.fdroid.repo.Adding

/** Entry point of the app on the watch. */
class MainActivity : ComponentActivity() {
    // The answer needs no handling: the update notification checks the
    // permission each time it would be shown.
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    /** A repository link that came while the app was open, until [WearApp] has shown it. */
    private var newRepositoryLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        val openUpdates = intent.getBooleanExtra(EXTRA_OPEN_UPDATES, false)
        val repositoryLink = linkOf(intent)
        setContent {
            WearApp(
                openUpdates = openUpdates,
                repositoryLink = repositoryLink,
                newRepositoryLink = newRepositoryLink,
                onNewRepositoryLinkShown = { newRepositoryLink = null },
            )
        }
        if (savedInstanceState == null) askForNotifications()
    }

    /**
     * A repository link opened while the app is in front. The activity is
     * single top, so the link comes here instead of to a second activity;
     * before, it only brought the open app to the front.
     *
     * The library keeps one add at a time. A preview or an error from before
     * is dropped, as the screen would show it instead of the new address. A
     * repository that is already being stored cannot be stopped: the library
     * would only forget it, and report it as added later, over whatever the
     * screen shows by then. It is left alone, and the add screen waits for it.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // getIntent() would keep returning the intent the activity started with.
        setIntent(intent)
        val link = linkOf(intent) ?: return
        val repoManager = (application as OpenWristApplication).container.repoManager
        if (repoManager.addRepoState.value !is Adding) repoManager.abortAddingRepository()
        newRepositoryLink = link
    }

    /** A repository link such as fdroidrepos://example.org/repo?fingerprint=…, or null. */
    private fun linkOf(intent: Intent): String? = intent.takeIf { it.action == Intent.ACTION_VIEW }?.dataString

    /** Since Android 13 the update notification needs the user's permission. */
    private fun askForNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val permission = Manifest.permission.POST_NOTIFICATIONS
        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(permission)
        }
    }

    companion object {
        /** Set by the update notification: start on the Updates screen. */
        const val EXTRA_OPEN_UPDATES = "io.github.datend3nker.openwrist.OPEN_UPDATES"
    }
}

/**
 * The screens of the app. Each one is an entry on the back stack, which is
 * saved as a list of them when Android creates the activity anew.
 */
sealed interface Screen : Parcelable {
    @Parcelize
    data object AppList : Screen

    @Parcelize
    data object Search : Screen

    @Parcelize
    data object Updates : Screen

    @Parcelize
    data object Repositories : Screen

    /**
     * [address] is filled in when the screen was opened from a repository
     * link, and [linkNumber] tells such links apart. Without it, a link
     * opened a second time would be the screen that is already open, with
     * whatever the user typed over the address, instead of a new one.
     */
    @Parcelize
    data class AddRepository(
        val address: String = "",
        val linkNumber: Int = 0,
    ) : Screen

    @Parcelize
    data class RepositoryDetails(
        val repoId: Long,
    ) : Screen

    @Parcelize
    data class AppDetails(
        val packageName: String,
    ) : Screen
}

/**
 * Root composable. Swiping right goes back to the previous screen. With
 * [openUpdates] it starts on the Updates screen, with [repositoryLink] on
 * the screen that adds that repository; both above the app list. A
 * [newRepositoryLink] that comes later opens that screen the same way, and
 * [onNewRepositoryLinkShown] says it was shown.
 */
@Composable
fun WearApp(
    openUpdates: Boolean = false,
    repositoryLink: String? = null,
    newRepositoryLink: String? = null,
    onNewRepositoryLinkShown: () -> Unit = {},
) {
    // Saved, so that when Android creates the activity anew, the user stays
    // where they were. The intent only picks the first screens: read again,
    // it would reopen a link the user had already left.
    val backStack =
        rememberSaveable(saver = backStackSaver) {
            val start =
                when {
                    repositoryLink != null -> addingFromLink(repositoryLink)
                    openUpdates -> listOf(Screen.AppList, Screen.Updates)
                    else -> listOf(Screen.AppList)
                }
            start.toMutableStateList()
        }
    // Saved with the back stack: a number that is counted again from zero
    // could give a new link the key of a screen that is still saved.
    var linksOpened by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(newRepositoryLink) {
        val link = newRepositoryLink ?: return@LaunchedEffect
        linksOpened++
        backStack.clear()
        backStack.addAll(addingFromLink(link, linkNumber = linksOpened))
        onNewRepositoryLinkShown()
    }
    OpenWristTheme {
        AppScaffold {
            NavDisplay(
                backStack = backStack,
                onBack = { backStack.removeLastOrNull() },
                sceneStrategies = listOf(rememberSwipeDismissableSceneStrategy()),
                entryProvider =
                    entryProvider {
                        entry<Screen.AppList> {
                            AppListScreen(
                                onAppClick = { backStack.add(Screen.AppDetails(it)) },
                                onSearchClick = { backStack.add(Screen.Search) },
                                onUpdatesClick = { backStack.add(Screen.Updates) },
                                onRepositoriesClick = { backStack.add(Screen.Repositories) },
                            )
                        }
                        entry<Screen.Search> {
                            SearchScreen(onAppClick = { backStack.add(Screen.AppDetails(it)) })
                        }
                        entry<Screen.Updates> {
                            UpdatesScreen(onAppClick = { backStack.add(Screen.AppDetails(it)) })
                        }
                        entry<Screen.Repositories> {
                            RepositoriesScreen(
                                onRepositoryClick = { backStack.add(Screen.RepositoryDetails(it)) },
                                onAddClick = { backStack.add(Screen.AddRepository()) },
                            )
                        }
                        entry<Screen.RepositoryDetails> {
                            RepositoryDetailsScreen(it.repoId, onRemoved = { backStack.removeLastOrNull() })
                        }
                        entry<Screen.AddRepository> {
                            AddRepositoryScreen(it.address, onAdded = { backStack.removeLastOrNull() })
                        }
                        entry<Screen.AppDetails> { AppDetailsScreen(it.packageName) }
                    },
            )
        }
    }
}

/** Saves the back stack as a plain list of its screens. */
private val backStackSaver =
    listSaver<SnapshotStateList<Screen>, Screen>(
        save = { it.toList() },
        restore = { it.toMutableStateList() },
    )

/** The screens a repository link opens: adding it, above the repositories and the app list. */
private fun addingFromLink(
    link: String,
    linkNumber: Int = 0,
) = listOf(Screen.AppList, Screen.Repositories, Screen.AddRepository(link, linkNumber))
