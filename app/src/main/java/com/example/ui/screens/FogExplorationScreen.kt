package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationSearching
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AutomationProfileEntity
import com.example.data.model.TemplateSlot
import com.example.engine.AutomationRuntimeSnapshot
import com.example.ui.components.CoordinateFieldRow
import com.example.ui.components.CoordinatePickerDialog
import com.example.ui.components.ModuleToggleRow
import com.example.ui.components.TacticalSectionCard
import com.example.ui.components.TemplateImagePickerCard
import kotlin.math.roundToInt

private enum class FogCoordTarget(val title: String) {
  SCOUT_CAMP("Chọn vị trí Trại trinh sát"),
  MAGNIFIER("Chọn tọa độ Kính lúp"),
  FOG("Chọn tọa độ Sương"),
  SEND_SCOUT("Chọn tọa độ Gửi sương"),
  RETURN_CITY("Chọn tọa độ Về thành phố"),
}

@Composable
fun FogExplorationScreen(
  profile: AutomationProfileEntity,
  runtimeState: AutomationRuntimeSnapshot,
  previewScreenshotPath: String?,
  onUpdateProfile: ((AutomationProfileEntity) -> AutomationProfileEntity) -> Unit,
  onPickTemplate: (TemplateSlot) -> Unit,
  onClearTemplate: (TemplateSlot) -> Unit,
  onSaveClicked: () -> Unit,
) {
  var activePicker by remember { mutableStateOf<FogCoordTarget?>(null) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Master switch & Scout Camp Position
    item {
      TacticalSectionCard(
        title = "Tự Động Dò Sương",
        subtitle = "Trại trinh sát → Kính lúp → Sương → Gửi sương → Về thành phố",
        icon = Icons.Default.Explore,
        accentColor = MaterialTheme.colorScheme.tertiary,
      ) {
        ModuleToggleRow(
          title = "Kích hoạt Tự động dò sương",
          description = "Tự quét ảnh mẫu và điều phối trinh sát theo chu kỳ",
          checked = profile.fogEnabled,
          onCheckedChange = { enabled -> onUpdateProfile { it.copy(fogEnabled = enabled) } },
          testTag = "fog_enabled_switch",
          accentColor = MaterialTheme.colorScheme.tertiary,
        )

        CoordinateFieldRow(
          label = "1. Chọn vị trí Trại trinh sát",
          x = profile.scoutCampX,
          y = profile.scoutCampY,
          onCoordinatesChange = { nx, ny ->
            onUpdateProfile { it.copy(scoutCampX = nx, scoutCampY = ny) }
          },
          onOpenVisualPicker = { activePicker = FogCoordTarget.SCOUT_CAMP },
          testTagPrefix = "scout_camp",
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Số trinh sát hoạt động song song",
            style = MaterialTheme.typography.bodyMedium,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 2, 3).forEach { count ->
              FilterChip(
                selected = profile.scoutQueues == count,
                onClick = { onUpdateProfile { it.copy(scoutQueues = count) } },
                label = { Text("$count lính") },
                modifier = Modifier.testTag("scout_queue_$count"),
              )
            }
          }
        }
      }
    }

    // 2. Kính lúp, Sương, Gửi sương hình ảnh
    item {
      TacticalSectionCard(
        title = "Hình Ảnh Nhận Diện Dò Sương",
        subtitle = "Chọn ảnh mẫu cắt từ màn hình game để tự động tìm & chạm",
        icon = Icons.Default.CloudQueue,
        accentColor = MaterialTheme.colorScheme.primary,
      ) {
        TemplateImagePickerCard(
          title = "2. Kính lúp hình ảnh",
          helperText = "Ảnh biểu tượng Kính lúp / Thám hiểm trong Trại trinh sát",
          imagePath = profile.magnifierImagePath,
          fallbackX = profile.magnifierX,
          fallbackY = profile.magnifierY,
          onPickImage = { onPickTemplate(TemplateSlot.MAGNIFIER) },
          onClearImage = { onClearTemplate(TemplateSlot.MAGNIFIER) },
          onFallbackCoordsChange = { nx, ny ->
            onUpdateProfile { it.copy(magnifierX = nx, magnifierY = ny) }
          },
          onOpenVisualPicker = { activePicker = FogCoordTarget.MAGNIFIER },
          testTagPrefix = "magnifier",
        )

        TemplateImagePickerCard(
          title = "3. Sương hình ảnh",
          helperText = "Ảnh vùng sương mù hoặc nút Khám phá trên bản đồ",
          imagePath = profile.fogImagePath,
          fallbackX = profile.fogX,
          fallbackY = profile.fogY,
          onPickImage = { onPickTemplate(TemplateSlot.FOG) },
          onClearImage = { onClearTemplate(TemplateSlot.FOG) },
          onFallbackCoordsChange = { nx, ny ->
            onUpdateProfile { it.copy(fogX = nx, fogY = ny) }
          },
          onOpenVisualPicker = { activePicker = FogCoordTarget.FOG },
          testTagPrefix = "fog_tile",
        )

        TemplateImagePickerCard(
          title = "4. Gửi sương hình ảnh",
          helperText = "Ảnh nút 'Gửi' / 'Thám hiểm' để xuất phát trinh sát",
          imagePath = profile.sendScoutImagePath,
          fallbackX = profile.sendScoutX,
          fallbackY = profile.sendScoutY,
          onPickImage = { onPickTemplate(TemplateSlot.SEND_SCOUT) },
          onClearImage = { onClearTemplate(TemplateSlot.SEND_SCOUT) },
          onFallbackCoordsChange = { nx, ny ->
            onUpdateProfile { it.copy(sendScoutX = nx, sendScoutY = ny) }
          },
          onOpenVisualPicker = { activePicker = FogCoordTarget.SEND_SCOUT },
          testTagPrefix = "send_scout",
        )
      }
    }

    // 3. Về thành phố & Ngưỡng quét
    item {
      TacticalSectionCard(
        title = "5. Về Thành Phố & Chu Kỳ Quét",
        subtitle = "Quay về thành phố sau khi gửi trinh sát",
        icon = Icons.Default.Home,
        accentColor = MaterialTheme.colorScheme.secondary,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Tự động về thành phố", style = MaterialTheme.typography.titleMedium)
            Text(
              "Chạm biểu tượng Về thành phố sau mỗi lượt gửi sương",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = profile.autoReturnCityAfterFog,
            onCheckedChange = { checked ->
              onUpdateProfile { it.copy(autoReturnCityAfterFog = checked) }
            },
            modifier = Modifier.testTag("return_city_switch"),
          )
        }

        if (profile.autoReturnCityAfterFog) {
          TemplateImagePickerCard(
            title = "Ảnh nút Về thành phố",
            helperText = "Ảnh nút quay lại Thành phố góc dưới màn hình",
            imagePath = profile.returnCityImagePath,
            fallbackX = profile.returnCityX,
            fallbackY = profile.returnCityY,
            onPickImage = { onPickTemplate(TemplateSlot.RETURN_CITY) },
            onClearImage = { onClearTemplate(TemplateSlot.RETURN_CITY) },
            onFallbackCoordsChange = { nx, ny ->
              onUpdateProfile { it.copy(returnCityX = nx, returnCityY = ny) }
            },
            onOpenVisualPicker = { activePicker = FogCoordTarget.RETURN_CITY },
            testTagPrefix = "return_city",
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.width(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Độ chính xác nhận diện ảnh", style = MaterialTheme.typography.bodyMedium)
            }
            Text(
              text = "${(profile.fogMatchThreshold * 100).roundToInt()}%",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Slider(
            value = profile.fogMatchThreshold,
            onValueChange = { value ->
              onUpdateProfile { it.copy(fogMatchThreshold = value.coerceIn(0.60f, 0.98f)) }
            },
            valueRange = 0.60f..0.98f,
            modifier = Modifier.testTag("fog_threshold_slider"),
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.LocationSearching, contentDescription = null, modifier = Modifier.width(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Chu kỳ lặp lại", style = MaterialTheme.typography.bodyMedium)
            }
            Text(
              text = "${profile.fogLoopIntervalSec} giây",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
          Slider(
            value = profile.fogLoopIntervalSec.toFloat(),
            onValueChange = { value ->
              onUpdateProfile { it.copy(fogLoopIntervalSec = value.roundToInt().coerceIn(5, 60)) }
            },
            valueRange = 5f..60f,
            modifier = Modifier.testTag("fog_interval_slider"),
          )
        }

        Button(
          onClick = onSaveClicked,
          modifier =
            Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("save_fog_config_button"),
        ) {
          Icon(Icons.Default.Save, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Lưu cấu hình Dò sương")
        }
      }
    }
  }

  activePicker?.let { target ->
    val (initX, initY) =
      when (target) {
        FogCoordTarget.SCOUT_CAMP -> profile.scoutCampX to profile.scoutCampY
        FogCoordTarget.MAGNIFIER -> profile.magnifierX to profile.magnifierY
        FogCoordTarget.FOG -> profile.fogX to profile.fogY
        FogCoordTarget.SEND_SCOUT -> profile.sendScoutX to profile.sendScoutY
        FogCoordTarget.RETURN_CITY -> profile.returnCityX to profile.returnCityY
      }
    CoordinatePickerDialog(
      title = target.title,
      initialX = initX,
      initialY = initY,
      screenWidth = runtimeState.screenWidth,
      screenHeight = runtimeState.screenHeight,
      previewScreenshotPath = previewScreenshotPath,
      onDismiss = { activePicker = null },
      onConfirm = { newX, newY ->
        onUpdateProfile { current ->
          when (target) {
            FogCoordTarget.SCOUT_CAMP -> current.copy(scoutCampX = newX, scoutCampY = newY)
            FogCoordTarget.MAGNIFIER -> current.copy(magnifierX = newX, magnifierY = newY)
            FogCoordTarget.FOG -> current.copy(fogX = newX, fogY = newY)
            FogCoordTarget.SEND_SCOUT -> current.copy(sendScoutX = newX, sendScoutY = newY)
            FogCoordTarget.RETURN_CITY -> current.copy(returnCityX = newX, returnCityY = newY)
          }
        }
        activePicker = null
      },
    )
  }
}
