package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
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

private enum class BarbCoordTarget(val title: String) {
  SEARCH("Chọn nút Tìm man"),
  ATTACK("Chọn nút Tấn công"),
  MARCH("Chọn nút Gửi quân / Hành quân"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BarbarianHuntScreen(
  profile: AutomationProfileEntity,
  runtimeState: AutomationRuntimeSnapshot,
  previewScreenshotPath: String?,
  onUpdateProfile: ((AutomationProfileEntity) -> AutomationProfileEntity) -> Unit,
  onPickTemplate: (TemplateSlot) -> Unit,
  onClearTemplate: (TemplateSlot) -> Unit,
  onSaveClicked: () -> Unit,
) {
  var activePicker by remember { mutableStateOf<BarbCoordTarget?>(null) }
  var troopInput by remember(profile.barbTroopCount) { mutableStateOf(profile.barbTroopCount.toString()) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Toggle + Chọn số lượng quân
    item {
      TacticalSectionCard(
        title = "Tự Đánh Man",
        subtitle = "Chọn số lượng quân • Chọn cấp man • Tự tìm man • Gửi quân",
        icon = Icons.Default.Shield,
        accentColor = MaterialTheme.colorScheme.secondary,
      ) {
        ModuleToggleRow(
          title = "Kích hoạt Tự đánh man",
          description = "Tự động tìm kiếm man rợ và điều quân tấn công",
          checked = profile.barbarianEnabled,
          onCheckedChange = { enabled ->
            onUpdateProfile { it.copy(barbarianEnabled = enabled) }
          },
          testTag = "barb_enabled_switch",
          accentColor = MaterialTheme.colorScheme.secondary,
        )

        OutlinedTextField(
          value = troopInput,
          onValueChange = { raw ->
            val digits = raw.filter { it.isDigit() }.take(7)
            troopInput = digits
            digits.toIntOrNull()?.let { count ->
              onUpdateProfile { it.copy(barbTroopCount = count.coerceIn(1000, 1_000_000)) }
            }
          },
          label = { Text("Chọn số lượng quân mỗi đạo") },
          suffix = { Text("quân") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          leadingIcon = { Icon(Icons.Default.Groups, contentDescription = null) },
          modifier = Modifier.fillMaxWidth().testTag("barb_troop_count_input"),
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          listOf(50_000, 100_000, 150_000, 200_000, 250_000).forEach { preset ->
            FilterChip(
              selected = profile.barbTroopCount == preset,
              onClick = {
                troopInput = preset.toString()
                onUpdateProfile { it.copy(barbTroopCount = preset) }
              },
              label = { Text("${preset / 1000}k") },
              modifier = Modifier.testTag("barb_troop_preset_$preset"),
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Số đạo quân xuất chinh", style = MaterialTheme.typography.bodyMedium)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..5).forEach { q ->
              FilterChip(
                selected = profile.barbMarchQueues == q,
                onClick = { onUpdateProfile { it.copy(barbMarchQueues = q) } },
                label = { Text("$q đạo") },
                modifier = Modifier.testTag("barb_queues_$q"),
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Đội hình tướng ưu tiên (Preset)", style = MaterialTheme.typography.bodyMedium)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..5).forEach { preset ->
              FilterChip(
                selected = profile.barbSquadPreset == preset,
                onClick = { onUpdateProfile { it.copy(barbSquadPreset = preset) } },
                label = { Text("Ô $preset") },
                modifier = Modifier.testTag("barb_preset_$preset"),
              )
            }
          }
        }
      }
    }

    // 2. Chọn cấp man từ ... đến ...
    item {
      TacticalSectionCard(
        title = "Chọn Cấp Man Từ ... Đến ...",
        subtitle = "Giới hạn cấp độ man rợ mục tiêu từ cấp 1 đến cấp 55",
        icon = Icons.Default.Radar,
        accentColor = MaterialTheme.colorScheme.primary,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          LevelStepper(
            label = "Từ cấp",
            value = profile.barbLevelFrom,
            onDecrement = {
              val next = (profile.barbLevelFrom - 1).coerceAtLeast(1)
              onUpdateProfile { it.copy(barbLevelFrom = next) }
            },
            onIncrement = {
              val next = (profile.barbLevelFrom + 1).coerceAtMost(profile.barbLevelTo)
              onUpdateProfile { it.copy(barbLevelFrom = next) }
            },
            testTagPrefix = "barb_lv_from",
          )

          Text(
            text = "Cấp ${profile.barbLevelFrom} – ${profile.barbLevelTo}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
          )

          LevelStepper(
            label = "Đến cấp",
            value = profile.barbLevelTo,
            onDecrement = {
              val next = (profile.barbLevelTo - 1).coerceAtLeast(profile.barbLevelFrom)
              onUpdateProfile { it.copy(barbLevelTo = next) }
            },
            onIncrement = {
              val next = (profile.barbLevelTo + 1).coerceAtMost(55)
              onUpdateProfile { it.copy(barbLevelTo = next) }
            },
            testTagPrefix = "barb_lv_to",
          )
        }

        RangeSlider(
          value = profile.barbLevelFrom.toFloat()..profile.barbLevelTo.toFloat(),
          onValueChange = { range ->
            val from = range.start.roundToInt().coerceIn(1, 55)
            val to = range.endInclusive.roundToInt().coerceIn(from, 55)
            onUpdateProfile { it.copy(barbLevelFrom = from, barbLevelTo = to) }
          },
          valueRange = 1f..55f,
          modifier = Modifier.testTag("barb_level_range_slider"),
        )
      }
    }

    // 3. Tự tìm man và gửi quân
    item {
      TacticalSectionCard(
        title = "Tự Tìm Man & Gửi Quân",
        subtitle = "Cấu hình tìm kiếm mục tiêu và thao tác điều quân",
        icon = Icons.Default.Send,
        accentColor = MaterialTheme.colorScheme.secondary,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Tự tìm man", style = MaterialTheme.typography.titleMedium)
            Text(
              "Tự nhấn nút Kính lúp tìm man theo cấp đã chọn",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = profile.autoSearchBarbarian,
            onCheckedChange = { checked ->
              onUpdateProfile { it.copy(autoSearchBarbarian = checked) }
            },
            modifier = Modifier.testTag("auto_search_barb_switch"),
          )
        }

        CoordinateFieldRow(
          label = "Tọa độ nút Tìm man",
          x = profile.barbSearchBtnX,
          y = profile.barbSearchBtnY,
          onCoordinatesChange = { nx, ny ->
            onUpdateProfile { it.copy(barbSearchBtnX = nx, barbSearchBtnY = ny) }
          },
          onOpenVisualPicker = { activePicker = BarbCoordTarget.SEARCH },
          testTagPrefix = "barb_search",
        )

        TemplateImagePickerCard(
          title = "Ảnh mục tiêu Man (tùy chọn)",
          helperText = "Dùng khi muốn quét nhận diện hình ảnh mục tiêu Man trên bản đồ",
          imagePath = profile.barbTargetImagePath,
          fallbackX = profile.barbAttackBtnX,
          fallbackY = profile.barbAttackBtnY,
          onPickImage = { onPickTemplate(TemplateSlot.BARB_TARGET) },
          onClearImage = { onClearTemplate(TemplateSlot.BARB_TARGET) },
          onFallbackCoordsChange = { nx, ny ->
            onUpdateProfile { it.copy(barbAttackBtnX = nx, barbAttackBtnY = ny) }
          },
          onOpenVisualPicker = { activePicker = BarbCoordTarget.ATTACK },
          testTagPrefix = "barb_target",
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Và gửi quân", style = MaterialTheme.typography.titleMedium)
            Text(
              "Tự nhấn Tấn công và Hành quân ngay khi thấy man",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = profile.autoDispatchBarbarian,
            onCheckedChange = { checked ->
              onUpdateProfile { it.copy(autoDispatchBarbarian = checked) }
            },
            modifier = Modifier.testTag("auto_dispatch_barb_switch"),
          )
        }

        CoordinateFieldRow(
          label = "Tọa độ nút Gửi quân / Hành quân",
          x = profile.barbMarchBtnX,
          y = profile.barbMarchBtnY,
          onCoordinatesChange = { nx, ny ->
            onUpdateProfile { it.copy(barbMarchBtnX = nx, barbMarchBtnY = ny) }
          },
          onOpenVisualPicker = { activePicker = BarbCoordTarget.MARCH },
          testTagPrefix = "barb_march",
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Tự dùng bình thể lực (AP)", style = MaterialTheme.typography.bodyMedium)
            Text(
              "Hồi phục điểm hành động khi cạn thể lực",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = profile.barbUseApPotion,
            onCheckedChange = { checked ->
              onUpdateProfile { it.copy(barbUseApPotion = checked) }
            },
            modifier = Modifier.testTag("barb_ap_switch"),
          )
        }

        Button(
          onClick = onSaveClicked,
          modifier =
            Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("save_barb_config_button"),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.secondary,
              contentColor = MaterialTheme.colorScheme.onSecondary,
            ),
        ) {
          Icon(Icons.Default.Save, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Lưu cấu hình Đánh man")
        }
      }
    }
  }

  activePicker?.let { target ->
    val (initX, initY) =
      when (target) {
        BarbCoordTarget.SEARCH -> profile.barbSearchBtnX to profile.barbSearchBtnY
        BarbCoordTarget.ATTACK -> profile.barbAttackBtnX to profile.barbAttackBtnY
        BarbCoordTarget.MARCH -> profile.barbMarchBtnX to profile.barbMarchBtnY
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
            BarbCoordTarget.SEARCH -> current.copy(barbSearchBtnX = newX, barbSearchBtnY = newY)
            BarbCoordTarget.ATTACK -> current.copy(barbAttackBtnX = newX, barbAttackBtnY = newY)
            BarbCoordTarget.MARCH -> current.copy(barbMarchBtnX = newX, barbMarchBtnY = newY)
          }
        }
        activePicker = null
      },
    )
  }
}

@Composable
private fun LevelStepper(
  label: String,
  value: Int,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  testTagPrefix: String,
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(
        onClick = onDecrement,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("${testTagPrefix}_dec"),
      ) {
        Icon(Icons.Default.Remove, contentDescription = "Giảm $label")
      }
      Text(text = "$value", style = MaterialTheme.typography.titleMedium)
      IconButton(
        onClick = onIncrement,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("${testTagPrefix}_inc"),
      ) {
        Icon(Icons.Default.Add, contentDescription = "Tăng $label")
      }
    }
  }
}
