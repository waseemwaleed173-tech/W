package com.example.ui.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.ui.screens.JobDetailScreen
import com.example.ui.screens.JobsScreen
import com.example.ui.screens.ServerScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.viewmodel.MainViewModel

object Routes {
    const val STUDIO = "studio"
    const val JOBS = "jobs"
    const val SERVER = "server"
    const val JOB_DETAIL = "job_detail/{jobId}"

    fun jobDetail(jobId: String): String = "job_detail/$jobId"
}

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    TopLevelDestination(
        route = Routes.STUDIO,
        labelRes = R.string.nav_studio,
        selectedIcon = Icons.Filled.MovieCreation,
        unselectedIcon = Icons.Outlined.MovieCreation,
        testTag = "nav_studio"
    ),
    TopLevelDestination(
        route = Routes.JOBS,
        labelRes = R.string.nav_jobs,
        selectedIcon = Icons.Filled.VideoLibrary,
        unselectedIcon = Icons.Outlined.VideoLibrary,
        testTag = "nav_jobs"
    ),
    TopLevelDestination(
        route = Routes.SERVER,
        labelRes = R.string.nav_server,
        selectedIcon = Icons.Filled.Dns,
        unselectedIcon = Icons.Outlined.Dns,
        testTag = "nav_server"
    )
)

@Composable
fun WaleedAppScaffold(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val studioState by viewModel.studioState.collectAsStateWithLifecycle()
    val serverUrl by viewModel.serverUrl.collectAsStateWithLifecycle()
    val jobs by viewModel.allJobs.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val isTrackingExternal by viewModel.isTrackingExternal.collectAsStateWithLifecycle()
    val trackError by viewModel.trackJobError.collectAsStateWithLifecycle()
    val playingAudioKey by viewModel.playingAudioKey.collectAsStateWithLifecycle()

    val activeJobCount = jobs.count { !it.isTerminal }
    val showTopLevelChrome = currentRoute in topLevelDestinations.map { it.route }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showTopLevelChrome && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    NavTabIcon(
                                        dest = dest,
                                        selected = selected,
                                        activeJobCount = activeJobCount
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelChrome && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    NavTabIcon(
                                        dest = dest,
                                        selected = selected,
                                        activeJobCount = activeJobCount
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("${dest.testTag}_rail")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.STUDIO,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.STUDIO) {
                        StudioScreen(
                            state = studioState,
                            serverUrl = serverUrl,
                            playingAudioKey = playingAudioKey,
                            onAiTopicChange = viewModel::updateAiTopic,
                            onGenerateAiStory = viewModel::generateRomanUrduStoryWithGemini,
                            onGenerateDirectorScenes = viewModel::generateDirectorScenesWithGemini,
                            onStoryChange = viewModel::updateStory,
                            onMinutesChange = viewModel::updateMinutes,
                            onCategoryChange = viewModel::updateCategory,
                            onRatioChange = viewModel::updateRatio,
                            onVoiceGenderChange = viewModel::updateVoiceGender,
                            onVoiceActorChange = viewModel::updateVoiceActor,
                            onVoiceMoodChange = viewModel::updateVoiceMood,
                            onVideoQualityChange = viewModel::updateVideoQuality,
                            onMusicStyleChange = viewModel::updateMusicStyle,
                            onToggleAutoDialogue = viewModel::toggleAutoDialogue,
                            onToggleSeparateAudio = viewModel::toggleSeparateAudio,
                            onToggleSyncVoiceover = viewModel::toggleSyncVoiceover,
                            onToggleConsistentVoice = viewModel::toggleConsistentVoice,
                            onToggleMusicAndSfx = viewModel::toggleMusicAndSfx,
                            onToggleAutoSubtitles = viewModel::toggleAutoSubtitles,
                            onToggleCharacterConsistency = viewModel::toggleCharacterConsistency,
                            onTestSampleVoice = viewModel::testSamplePakistaniVoice,
                            onSynthesizeSceneVoice = viewModel::synthesizeAndPlaySceneVoice,
                            onToggleScenePreview = viewModel::toggleScenePreview,
                            onApplyTemplate = viewModel::applyTemplate,
                            onClearError = viewModel::clearStudioError,
                            onOpenServerSettings = { navigateTopLevel(Routes.SERVER) },
                            onSubmitJob = {
                                viewModel.submitVideoJob { newJobId ->
                                    navController.navigate(Routes.jobDetail(newJobId))
                                }
                            }
                        )
                    }

                    composable(Routes.JOBS) {
                        JobsScreen(
                            jobs = jobs,
                            isTrackingExternal = isTrackingExternal,
                            trackError = trackError,
                            onOpenJob = { jobId ->
                                navController.navigate(Routes.jobDetail(jobId))
                            },
                            onDeleteJob = viewModel::deleteJob,
                            onTrackExternalJob = viewModel::trackExistingJob,
                            onClearTrackError = viewModel::clearTrackError,
                            onGoToStudio = { navigateTopLevel(Routes.STUDIO) }
                        )
                    }

                    composable(Routes.SERVER) {
                        ServerScreen(
                            currentServerUrl = serverUrl,
                            connectionState = connectionState,
                            onSaveAndTest = viewModel::saveAndTestServerUrl,
                            onResetConnectionState = viewModel::resetConnectionState
                        )
                    }

                    composable(
                        route = Routes.JOB_DETAIL,
                        arguments = listOf(navArgument("jobId") { type = NavType.StringType })
                    ) { entry ->
                        val jobId = entry.arguments?.getString("jobId").orEmpty()
                        val job by viewModel.observeJob(jobId).collectAsStateWithLifecycle(initialValue = null)
                        val decodedScenes = remember(job?.scenesJson) {
                            viewModel.decodeJobScenes(job?.scenesJson.orEmpty())
                        }
                        JobDetailScreen(
                            job = job,
                            decodedScenes = decodedScenes,
                            onBack = { navController.popBackStack() },
                            onRefreshNow = viewModel::refreshJobNow,
                            onReuseScript = { entity ->
                                viewModel.loadJobIntoStudio(entity)
                                navigateTopLevel(Routes.STUDIO)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavTabIcon(
    dest: TopLevelDestination,
    selected: Boolean,
    activeJobCount: Int
) {
    val iconVector = if (selected) dest.selectedIcon else dest.unselectedIcon
    val label = stringResource(dest.labelRes)
    if (dest.route == Routes.JOBS && activeJobCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(activeJobCount.toString())
                }
            }
        ) {
            Icon(imageVector = iconVector, contentDescription = label)
        }
    } else {
        Icon(imageVector = iconVector, contentDescription = label)
    }
}
