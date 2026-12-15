package io.github.datend3nker.openwrist

import android.content.Context
import androidx.room.RoomDatabase
import io.github.datend3nker.openwrist.install.ApkInstaller
import io.github.datend3nker.openwrist.install.ApkVerifier
import io.github.datend3nker.openwrist.install.InstallManager
import io.github.datend3nker.openwrist.repo.AppIcons
import io.github.datend3nker.openwrist.repo.DefaultRepositories
import io.github.datend3nker.openwrist.repo.RepoDownloaderFactory
import io.github.datend3nker.openwrist.repo.RepoRefresher
import io.github.datend3nker.openwrist.repo.WatchApps
import io.github.datend3nker.openwrist.repo.WatchCompatibilityChecker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.fdroid.database.FDroidDatabase
import org.fdroid.database.FDroidDatabaseHolder
import org.fdroid.download.HttpManager
import org.fdroid.index.RepoManager
import org.fdroid.index.RepoUpdater
import java.io.File

/**
 * Creates the objects that live as long as the app and wires them together.
 * Plain constructor calls instead of a dependency injection framework, so
 * the wiring stays in one readable place.
 */
class AppContainer(
    context: Context,
) {
    private val appContext = context.applicationContext

    /**
     * For work that must go on when the user leaves a screen, such as an
     * installation. Refreshes run in [RefreshWorker] instead, as the watch
     * may freeze work here once the app is in the background.
     */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val db: FDroidDatabase by lazy {
        FDroidDatabaseHolder.getDb(appContext, name = "openwrist", fixture = DefaultRepositories()).also { db ->
            // Room switches write-ahead logging off on devices with little memory, which
            // watches are. The database then has one connection, and every read waits while
            // an index is stored: on the first start, the add screen waited for the whole
            // f-droid.org import. The F-Droid library has no option for it, so it is switched
            // on here, before the first query opens the database file.
            // The cast relies on the library's database being a Room database, which its
            // interface does not promise. Should a library update change that, the app fails
            // here on its first start, instead of silently waiting for imports again.
            (db as RoomDatabase).openHelper.setWriteAheadLoggingEnabled(true)
        }
    }

    /** Must be the same for storing the index and for reading it, see [WatchApps]. */
    private val compatibilityChecker = WatchCompatibilityChecker(appContext.packageManager)

    private val httpManager by lazy { HttpManager(userAgent = "OpenWrist ${BuildConfig.VERSION_NAME}") }

    private val downloaderFactory by lazy { RepoDownloaderFactory(httpManager) }

    val repoRefresher: RepoRefresher by lazy {
        RepoRefresher(db) { listener ->
            RepoUpdater(
                tempDir = appContext.cacheDir,
                db = db,
                downloaderFactory = downloaderFactory,
                compatibilityChecker = compatibilityChecker,
                listener = listener,
            )
        }
    }

    /** Refreshes all enabled repositories in the background, see [RefreshWorker]. */
    fun startRefresh() = RefreshWorker.start(appContext)

    /**
     * Enables, disables and adds repositories. It stores the index of a new
     * repository itself, so it needs the same compatibility checker.
     */
    val repoManager: RepoManager by lazy {
        RepoManager(
            context = appContext,
            db = db,
            downloaderFactory = downloaderFactory,
            httpManager = httpManager,
            compatibilityChecker = compatibilityChecker,
        )
    }

    val watchApps: WatchApps by lazy { WatchApps(db, appContext.packageManager, compatibilityChecker) }

    val appIcons: AppIcons by lazy { AppIcons(db, downloaderFactory, File(appContext.cacheDir, "icons")) }

    val apkInstaller = ApkInstaller(appContext)

    val installManager: InstallManager by lazy {
        InstallManager(
            context = appContext,
            scope = appScope,
            downloaderFactory = downloaderFactory,
            verifier = ApkVerifier(appContext.packageManager),
            installer = apkInstaller,
        )
    }
}
