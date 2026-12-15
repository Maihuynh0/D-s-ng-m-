package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.ScreenshotMonitor
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AutomationProfileEntity
import com.example.data.model.ExecutionLogEntity
import com.example.engine.AutomationRuntimeSnapshot
import com.example.ui.components.ModuleToggleRow
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalSectionCard
import com.example.ui.viewmodel.InstalledAppInfo
import com.example.ui.viewmodel.TemplateScanSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverviewScanScreen(
  profile: AutomationProfileEntity,
  runtimeState: AutomationRuntimeSnapshot,
  logs: List<ExecutionLogEntity>,
  installedApps: List<InstalledAppInfo>,
  previewScreenshotPath: String?,
  testScanResults: List<TemplateScanSummary>,
  isTestingScan: Boolean,
  onUpdateProfile: ((AutomationProfileEntity) -> AutomationProfileEntity) -> Unit,
  onLaunchGame: () -> Unit,
  onStartScan: () -> Unit,
  onStopScan: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  onPickPreviewScreenshot: () -> Unit,
  onRunTestScan: (String) -> Unit,
  onClearLogs: () -> Unit,
) {
  var showAppPickerSheet by remember { mutableStateOf(false) }
  var packageInput by remember(profile.targetPackageName) { mutableStateOf(profile.targetPackageName) }
  val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Tactical Hero Banner
    item {
      Card(
        modifier = Modifier.fillMaxWidth().height(172.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          Image(
            painter = painterResource(id = R.drawable.img_tactical_banner_1797300739738),
            contentDescription = stringResource(R.string.banner_title),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier =
              Modifier.fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    colors =
                      listOf(
                        MaterialTheme.colorScheme.background.copy(alpha = 0.25f),
                        MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                      )
                  )
                )
          )
          Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              StatusPill(
                text = if (runtimeState.isScanning) "ĐANG QUÉT" else "CHỜ LỆNH",
                active = runtimeState.isScanning,
              )
              StatusPill(
                text = if (runtimeState.accessibilityConnected) "TRỢ NĂNG BẬT" else "TRỢ NĂNG TẮT",
                active = runtimeState.accessibilityConnected,
              )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = stringResource(R.string.banner_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Text(
                text = runtimeState.currentStepLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    // 2. Vào game (Launch Target Game)
    item {
      TacticalSectionCard(
        title = "Vào Game Mục Tiêu",
        subtitle = "Chọn ứng dụng game trên máy và mở nhanh trước khi quét",
        icon = Icons.Default.SportsEsports,
        accentColor = MaterialTheme.colorScheme.secondary,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = packageInput,
            onValueChange = { value ->
              packageInput = value
              onUpdateProfile { it.copy(targetPackageName = value.trim()) }
            },
            label = { Text("Package Name Game") },
            placeholder = { Text("com.lilithgame.roc.gp") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("target_package_input"),
          )
          OutlinedButton(
            onClick = { showAppPickerSheet = true },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("choose_app_button"),
          ) {
            Icon(Icons.Default.Apps, contentDescription = "Chọn từ danh sách")
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Tự vào game khi bấm Bắt đầu quét",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Switch(
            checked = profile.autoLaunchOnStart,
            onCheckedChange = { checked ->
              onUpdateProfile { it.copy(autoLaunchOnStart = checked) }
            },
            modifier = Modifier.testTag("auto_launch_switch"),
          )
        }

        Button(
          onClick = onLaunchGame,
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(min = 50.dp)
              .testTag("launch_game_button"),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.secondary,
              contentColor = MaterialTheme.colorScheme.onSecondary,
            ),
        ) {
          Icon(Icons.Default.RocketLaunch, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Vào game: ${profile.targetAppLabel.ifBlank { profile.targetPackageName }}")
        }
      }
    }

    // 3. Quét dữ liệu màn hình & Trợ năng
    item {
      TacticalSectionCard(
        title = "Hệ Thống Quét & Tự Động Chạm",
        subtitle = "Dùng MediaProjection quét màn hình và Trợ năng để thao tác",
        icon = Icons.Default.Radar,
        accentColor = MaterialTheme.colorScheme.primary,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onOpenAccessibilitySettings,
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("accessibility_settings_button"),
          ) {
            Icon(Icons.Default.AccessibilityNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = if (runtimeState.accessibilityConnected) "Trợ năng: Đã bật" else "Bật Trợ năng",
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Button(
            onClick = if (runtimeState.isScanning) onStopScan else onStartScan,
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("toggle_scan_button"),
            colors =
              ButtonDefaults.buttonColors(
                containerColor =
                  if (runtimeState.isScanning) MaterialTheme.colorScheme.error
                  else MaterialTheme.colorScheme.primary,
              ),
          ) {
            Icon(
              imageVector = if (runtimeState.isScanning) Icons.Default.Stop else Icons.Default.PlayArrow,
              contentDescription = null,
            )
            Spacer(Modifier.width(6.dp))
            Text(if (runtimeState.isScanning) "Dừng quét" else "Bắt đầu quét")
          }
        }

        // Quick toggles for the 3 main modules
        ModuleToggleRow(
          title = "Tự động dò sương",
          description = "Trại trinh sát • Kính lúp • Sương • Gửi sương • Về thành phố",
          checked = profile.fogEnabled,
          onCheckedChange = { enabled -> onUpdateProfile { it.copy(fogEnabled = enabled) } },
          testTag = "overview_fog_switch",
          accentColor = MaterialTheme.colorScheme.tertiary,
        )
        ModuleToggleRow(
          title = "Tự đánh man",
          description = "Cấp man ${profile.barbLevelFrom}-${profile.barbLevelTo} • ${profile.barbTroopCount} quân",
          checked = profile.barbarianEnabled,
          onCheckedChange = { enabled -> onUpdateProfile { it.copy(barbarianEnabled = enabled) } },
          testTag = "overview_barb_switch",
          accentColor = MaterialTheme.colorScheme.secondary,
        )
        ModuleToggleRow(
          title = "Tự động farm",
          description = "${profile.farmMarchQueues} đạo ${profile.farmTroopType} • ${profile.farmTroopCount} quân",
          checked = profile.farmEnabled,
          onCheckedChange = { enabled -> onUpdateProfile { it.copy(farmEnabled = enabled) } },
          testTag = "overview_farm_switch",
          accentColor = MaterialTheme.colorScheme.primary,
        )
      }
    }

    // 4. Kiểm tra quét mẫu trên ảnh chụp màn hình game
    item {
      TacticalSectionCard(
        title = "Kiểm Tra Quét Dữ Liệu Ảnh Mẫu",
        subtitle = "Chọn 1 ảnh chụp màn hình game để kiểm tra nhận diện các nút",
        icon = Icons.Default.ScreenshotMonitor,
        accentColor = MaterialTheme.colorScheme.tertiary,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onPickPreviewScreenshot,
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("pick_preview_screenshot_btn"),
          ) {
            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (previewScreenshotPath == null) "Chọn ảnh màn hình" else "Đổi ảnh màn hình")
          }
          if (previewScreenshotPath != null) {
            Button(
              onClick = { onRunTestScan(previewScreenshotPath) },
              enabled = !isTestingScan,
              modifier =
                Modifier.minimumInteractiveComponentSize().testTag("run_test_scan_btn"),
            ) {
              if (isTestingScan) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
              } else {
                Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Quét thử")
              }
            }
          }
        }

        if (testScanResults.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            testScanResults.forEach { res ->
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column {
                    Text(res.slot.labelVi, style = MaterialTheme.typography.bodyMedium)
                    Text(
                      text = "Tọa độ (${res.x}, ${res.y}) • Độ khớp ${res.confidencePercent}%",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  StatusPill(
                    text = if (res.found) "KHỚP" else "THẤP",
                    active = res.found,
                  )
                }
              }
            }
          }
        } else {
          Text(
            text = "Chưa có kết quả quét thử. Hãy gắn ảnh mẫu ở tab Dò sương và chọn ảnh chụp màn hình game.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // 5. Nhật ký quét & thực thi
    item {
      TacticalSectionCard(
        title = "Nhật Ký Quét & Thực Thi",
        subtitle = "${logs.size} sự kiện gần nhất",
        icon = Icons.Default.History,
        trailingContent = {
          if (logs.isNotEmpty()) {
            IconButton(
              onClick = onClearLogs,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_logs_btn"),
            ) {
              Icon(Icons.Default.DeleteSweep, contentDescription = "Xóa nhật ký")
            }
          }
        },
      ) {
        if (logs.isEmpty()) {
          Text(
            text = "Chưa có hoạt động nào. Bấm 'Vào game' hoặc 'Bắt đầu quét' để theo dõi tiến trình.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            logs.take(15).forEach { log ->
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Text(
                  text = timeFormatter.format(Date(log.timestamp)),
                  style = MaterialTheme.typography.labelSmall,
                  color =
                    if (log.isSuccess) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "[${log.module}] ${log.message}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAppPickerSheet) {
    ModalBottomSheet(
      onDismissRequest = { showAppPickerSheet = false },
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text("Chọn Game Đã Cài Đặt", style = MaterialTheme.typography.titleLarge)
        if (installedApps.isEmpty()) {
          Text(
            text = "Không tìm thấy ứng dụng launcher khác trên thiết bị.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(installedApps, key = { it.packageName }) { app ->
              Surface(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                      packageInput = app.packageName
                      onUpdateProfile {
                        it.copy(targetPackageName = app.packageName, targetAppLabel = app.label)
                      }
                      showAppPickerSheet = false
                    },
                color = MaterialTheme.colorScheme.surfaceVariant,
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(app.label, style = MaterialTheme.typography.titleMedium)
                    Text(
                      app.packageName,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  TextButton(onClick = {
                    packageInput = app.packageName
                    onUpdateProfile {
                      it.copy(targetPackageName = app.packageName, targetAppLabel = app.label)
                    }
                    showAppPickerSheet = false
                  }) {
                    Text("Chọn")
                  }
                }
              }
            }
          }
        }
        Spacer(Modifier.height(16.dp))
      }
    }
  }
}
