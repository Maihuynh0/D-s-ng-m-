package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.TemplateSlot
import com.example.service.ScreenScannerService
import com.example.ui.screens.AutoFarmScreen
import com.example.ui.screens.BarbarianHuntScreen
import com.example.ui.screens.FogExplorationScreen
import com.example.ui.screens.OverviewScanScreen
import com.example.ui.theme.AutoQuestTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

const val ROUTE_OVERVIEW = "overview"
const val ROUTE_FOG = "fog"
const val ROUTE_BARBARIAN = "barbarian"
const val ROUTE_FARM = "farm"

private data class NavDestinationItem(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      AutoQuestTheme {
        AutoQuestApp()
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoQuestApp(viewModel: MainViewModel = viewModel()) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  val profile by viewModel.profile.collectAsStateWithLifecycle()
  val logs by viewModel.logs.collectAsStateWithLifecycle()
  val runtimeState by viewModel.runtimeState.collectAsStateWithLifecycle()
  val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
  val previewScreenshotPath by viewModel.previewScreenshotPath.collectAsStateWithLifecycle()
  val testScanResults by viewModel.testScanResults.collectAsStateWithLifecycle()
  val isTestingScan by viewModel.isTestingScan.collectAsStateWithLifecycle()

  var pendingTemplateSlot by remember { mutableStateOf<TemplateSlot?>(null) }

  // Refresh accessibility service state on resume
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshAccessibilityStatus()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  // Android Photo Picker for template icons
  val templatePhotoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      val slot = pendingTemplateSlot
      if (uri != null && slot != null) {
        viewModel.saveTemplateFromUri(slot, uri) { msg ->
          scope.launch { snackbarHostState.showSnackbar(msg) }
        }
      }
      pendingTemplateSlot = null
    }

  // Android Photo Picker for test screenshot
  val previewPhotoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        viewModel.savePreviewScreenshot(uri)
        scope.launch { snackbarHostState.showSnackbar("Đã tải ảnh chụp màn hình để kiểm tra") }
      }
    }

  // MediaProjection launcher
  val projectionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      val data = result.data
      if (result.resultCode == Activity.RESULT_OK && data != null) {
        ScreenScannerService.start(context, result.resultCode, data)
        if (profile.autoLaunchOnStart) {
          viewModel.launchSelectedGame()
        }
        scope.launch { snackbarHostState.showSnackbar("Đã bật bộ quét màn hình AutoQuest") }
      } else {
        viewModel.logEvent("SCAN", "Người dùng từ chối cấp quyền quét màn hình", isSuccess = false)
        scope.launch { snackbarHostState.showSnackbar("Cần cấp quyền ghi màn hình để quét game") }
      }
    }

  val startMediaProjectionFlow: () -> Unit = {
    val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    projectionLauncher.launch(mpm.createScreenCaptureIntent())
  }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (!granted) {
        scope.launch {
          snackbarHostState.showSnackbar("Không có quyền thông báo — vẫn tiếp tục chạy quét màn hình")
        }
      }
      startMediaProjectionFlow()
    }

  val requestStartScan: () -> Unit = {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val hasNotif =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (hasNotif) {
        startMediaProjectionFlow()
      } else {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    } else {
      startMediaProjectionFlow()
    }
  }

  val destinations =
    listOf(
      NavDestinationItem(
        route = ROUTE_OVERVIEW,
        labelRes = R.string.nav_overview,
        selectedIcon = Icons.Filled.Radar,
        unselectedIcon = Icons.Outlined.Radar,
        testTag = "nav_overview",
      ),
      NavDestinationItem(
        route = ROUTE_FOG,
        labelRes = R.string.nav_fog,
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Outlined.Explore,
        testTag = "nav_fog",
      ),
      NavDestinationItem(
        route = ROUTE_BARBARIAN,
        labelRes = R.string.nav_barbarian,
        selectedIcon = Icons.Filled.Shield,
        unselectedIcon = Icons.Outlined.Shield,
        testTag = "nav_barbarian",
      ),
      NavDestinationItem(
        route = ROUTE_FARM,
        labelRes = R.string.nav_farm,
        selectedIcon = Icons.Filled.Agriculture,
        unselectedIcon = Icons.Outlined.Agriculture,
        testTag = "nav_farm",
      ),
    )

  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 700.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        CenterAlignedTopAppBar(
          title = {
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.titleLarge,
            )
          },
          colors =
            TopAppBarDefaults.centerAlignedTopAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
              titleContentColor = MaterialTheme.colorScheme.onBackground,
            ),
        )
      },
      bottomBar = {
        if (!useNavigationRail) {
          NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            destinations.forEach { dest ->
              val selected =
                currentDestination?.hierarchy?.any { it.route == dest.route } == true
              NavigationBarItem(
                selected = selected,
                onClick = {
                  navController.navigate(dest.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = stringResource(dest.labelRes),
                  )
                },
                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavigationRail) {
          NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
            destinations.forEach { dest ->
              val selected =
                currentDestination?.hierarchy?.any { it.route == dest.route } == true
              NavigationRailItem(
                selected = selected,
                onClick = {
                  navController.navigate(dest.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = stringResource(dest.labelRes),
                  )
                },
                label = { Text(stringResource(dest.labelRes)) },
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
          NavHost(
            navController = navController,
            startDestination = ROUTE_OVERVIEW,
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
          ) {
            composable(ROUTE_OVERVIEW) {
              OverviewScanScreen(
                profile = profile,
                runtimeState = runtimeState,
                logs = logs,
                installedApps = installedApps,
                previewScreenshotPath = previewScreenshotPath,
                testScanResults = testScanResults,
                isTestingScan = isTestingScan,
                onUpdateProfile = viewModel::updateProfile,
                onLaunchGame = {
                  val res = viewModel.launchSelectedGame()
                  res.onSuccess {
                    scope.launch { snackbarHostState.showSnackbar("Đang mở game...") }
                  }.onFailure { err ->
                    scope.launch {
                      snackbarHostState.showSnackbar(err.message ?: "Không thể mở game")
                    }
                  }
                },
                onStartScan = requestStartScan,
                onStopScan = {
                  ScreenScannerService.stop(context)
                  viewModel.logEvent("SCAN", "Đã dừng phiên quét")
                },
                onOpenAccessibilitySettings = {
                  val intent =
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                  context.startActivity(intent)
                },
                onPickPreviewScreenshot = {
                  previewPhotoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                onRunTestScan = { path -> viewModel.runTemplateScanOnPreview(path) },
                onClearLogs = viewModel::clearLogs,
              )
            }

            composable(ROUTE_FOG) {
              FogExplorationScreen(
                profile = profile,
                runtimeState = runtimeState,
                previewScreenshotPath = previewScreenshotPath,
                onUpdateProfile = viewModel::updateProfile,
                onPickTemplate = { slot ->
                  pendingTemplateSlot = slot
                  templatePhotoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                onClearTemplate = viewModel::clearTemplate,
                onSaveClicked = {
                  viewModel.logEvent("FOG", "Đã lưu cấu hình Tự động dò sương")
                  scope.launch { snackbarHostState.showSnackbar("Đã lưu cấu hình Dò sương") }
                },
              )
            }

            composable(ROUTE_BARBARIAN) {
              BarbarianHuntScreen(
                profile = profile,
                runtimeState = runtimeState,
                previewScreenshotPath = previewScreenshotPath,
                onUpdateProfile = viewModel::updateProfile,
                onPickTemplate = { slot ->
                  pendingTemplateSlot = slot
                  templatePhotoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                onClearTemplate = viewModel::clearTemplate,
                onSaveClicked = {
                  viewModel.logEvent(
                    "BARBARIAN",
                    "Đã lưu cấu hình Đánh man (Cấp ${profile.barbLevelFrom}-${profile.barbLevelTo}, ${profile.barbTroopCount} quân)",
                  )
                  scope.launch { snackbarHostState.showSnackbar("Đã lưu cấu hình Đánh man") }
                },
              )
            }

            composable(ROUTE_FARM) {
              AutoFarmScreen(
                profile = profile,
                runtimeState = runtimeState,
                previewScreenshotPath = previewScreenshotPath,
                onUpdateProfile = viewModel::updateProfile,
                onSaveClicked = {
                  viewModel.logEvent(
                    "FARM",
                    "Đã lưu cấu hình Farm (${profile.farmTroopType}, ${profile.farmTroopCount} quân)",
                  )
                  scope.launch { snackbarHostState.showSnackbar("Đã lưu cấu hình Tự động Farm") }
                },
              )
            }
          }
        }
      }
    }
  }
}
