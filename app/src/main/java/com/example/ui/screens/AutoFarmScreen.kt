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
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AutomationProfileEntity
import com.example.data.model.ResourceType
import com.example.data.model.TroopType
import com.example.engine.AutomationRuntimeSnapshot
import com.example.ui.components.CoordinateFieldRow
import com.example.ui.components.CoordinatePickerDialog
import com.example.ui.components.ModuleToggleRow
import com.example.ui.components.TacticalSectionCard
import kotlin.math.roundToInt

private enum class FarmCoordTarget(val title: String) {
  SEARCH("Chọn tọa độ nút Tìm mỏ"),
  GATHER("Chọn tọa độ nút Thu thập"),
  MARCH("Chọn tọa độ nút Gửi quân"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoFarmScreen(
  profile: AutomationProfileEntity,
  runtimeState: AutomationRuntimeSnapshot,
  previewScreenshotPath: String?,
  onUpdateProfile: ((AutomationProfileEntity) -> AutomationProfileEntity) -> Unit,
  onSaveClicked: () -> Unit,
) {
  var activePicker by remember { mutableStateOf<FarmCoordTarget?>(null) }
  var troopInput by remember(profile.farmTroopCount) { mutableStateOf(profile.farmTroopCount.toString()) }
  val selectedResources =
    remember(profile.farmResourceTypes) {
      profile.farmResourceTypes.split(",").filter { it.isNotBlank() }.toSet()
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Master toggle & Resource types
    item {
      TacticalSectionCard(
        title = "Tự Động Farm Tài Nguyên",
        subtitle = "Chọn loại mỏ • Chọn quân • Tự tìm và gửi quân thu thập",
        icon = Icons.Default.Agriculture,
        accentColor = MaterialTheme.colorScheme.primary,
      ) {
        ModuleToggleRow(
          title = "Kích hoạt Tự động farm",
          description = "Tự quét mỏ tài nguyên và điều đạo quân thu thập",
          checked = profile.farmEnabled,
          onCheckedChange = { enabled -> onUpdateProfile { it.copy(farmEnabled = enabled) } },
          testTag = "farm_enabled_switch",
          accentColor = MaterialTheme.colorScheme.primary,
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Ưu tiên loại tài nguyên", style = MaterialTheme.typography.bodyMedium)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            ResourceType.entries.forEach { res ->
              val isSelected = selectedResources.contains(res.code)
              FilterChip(
                selected = isSelected,
                onClick = {
                  val nextSet =
                    if (isSelected && selectedResources.size > 1) selectedResources - res.code
                    else selectedResources + res.code
                  onUpdateProfile {
                    it.copy(farmResourceTypes = nextSet.joinToString(","))
                  }
                },
                label = { Text(res.labelVi) },
                modifier = Modifier.testTag("farm_res_${res.code.lowercase()}"),
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Terrain, contentDescription = null)
              Spacer(Modifier.width(6.dp))
              Text("Cấp mỏ tài nguyên", style = MaterialTheme.typography.bodyMedium)
            }
            Text(
              text = "Cấp ${profile.farmResourceLevelFrom} – ${profile.farmResourceLevelTo}",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          RangeSlider(
            value = profile.farmResourceLevelFrom.toFloat()..profile.farmResourceLevelTo.toFloat(),
            onValueChange = { range ->
              val from = range.start.roundToInt().coerceIn(1, 8)
              val to = range.endInclusive.roundToInt().coerceIn(from, 8)
              onUpdateProfile { it.copy(farmResourceLevelFrom = from, farmResourceLevelTo = to) }
            },
            valueRange = 1f..8f,
            steps = 6,
            modifier = Modifier.testTag("farm_level_range_slider"),
          )
        }
      }
    }

    // 2. Chọn quân
    item {
      TacticalSectionCard(
        title = "Chọn Quân Thu Thập",
        subtitle = "Chọn chủng loại quân, số lượng và đội hình xuất phát",
        icon = Icons.Default.Groups,
        accentColor = MaterialTheme.colorScheme.secondary,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Chủng loại quân farm", style = MaterialTheme.typography.bodyMedium)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            TroopType.entries.forEach { troop ->
              FilterChip(
                selected = profile.farmTroopType == troop.code,
                onClick = { onUpdateProfile { it.copy(farmTroopType = troop.code) } },
                label = { Text(troop.labelVi) },
                modifier = Modifier.testTag("farm_troop_${troop.code.lowercase()}"),
              )
            }
          }
        }

        OutlinedTextField(
          value = troopInput,
          onValueChange = { raw ->
            val digits = raw.filter { it.isDigit() }.take(7)
            troopInput = digits
            digits.toIntOrNull()?.let { count ->
              onUpdateProfile { it.copy(farmTroopCount = count.coerceIn(1000, 1_000_000)) }
            }
          },
          label = { Text("Số lượng quân mỗi đạo") },
          suffix = { Text("quân") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth().testTag("farm_troop_count_input"),
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Số đạo quân farm song song", style = MaterialTheme.typography.bodyMedium)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..5).forEach { q ->
              FilterChip(
                selected = profile.farmMarchQueues == q,
                onClick = { onUpdateProfile { it.copy(farmMarchQueues = q) } },
                label = { Text("$q đạo") },
                modifier = Modifier.testTag("farm_queues_$q"),
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Đội hình tướng farm (Preset)", style = MaterialTheme.typography.bodyMedium)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..5).forEach { preset ->
              FilterChip(
                selected = profile.farmSquadPreset == preset,
                onClick = { onUpdateProfile { it.copy(farmSquadPreset = preset) } },
                label = { Text("Ô $preset") },
                modifier = Modifier.testTag("farm_preset_$preset"),
              )
            }
          }
        }
      }
    }

    // 3. Và gửi
    item {
      TacticalSectionCard(
        title = "Và Gửi Quân Farm",
        subtitle = "Tọa độ các nút Tìm mỏ → Thu thập → Hành quân",
        icon = Icons.Default.Send,
        accentColor = MaterialTheme.colorScheme.primary,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Tự động gửi quân", style = MaterialTheme.typography.titleMedium)
            Text(
              "Tự nhấn nút Thu thập và Hành quân ngay sau khi tìm thấy mỏ",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = profile.farmAutoDispatch,
            onCheckedChange = { checked ->
              onUpdateProfile { it.copy(farmAutoDispatch = checked) }
            },
            modifier = Modifier.testTag("farm_auto_dispatch_switch"),
          )
        }

        CoordinateFieldRow(
          label = "1. Tọa độ nút Tìm mỏ",
          x = profile.farmSearchBtnX,
          y = profile.farmSearchBtnY,
          onCoordinatesChange = { nx, ny ->
            onUpdateProfile { it.copy(farmSearchBtnX = nx, farmSearchBtnY = ny) }
          },
          onOpenVisualPicker = { activePicker = FarmCoordTarget.SEARCH },
          testTagPrefix = "farm_search",
        )

        CoordinateFieldRow(
          label = "2. Tọa độ nút Thu thập",
          x = profile.farmGatherBtnX,
          y = profile.farmGatherBtnY,
          onCoordinatesChange = { nx, ny ->
            onUpdateProfile { it.copy(farmGatherBtnX = nx, farmGatherBtnY = ny) }
          },
          onOpenVisualPicker = { activePicker = FarmCoordTarget.GATHER },
          testTagPrefix = "farm_gather",
        )

        CoordinateFieldRow(
          label = "3. Tọa độ nút Gửi quân / Hành quân",
          x = profile.farmMarchBtnX,
          y = profile.farmMarchBtnY,
          onCoordinatesChange = { nx, ny ->
            onUpdateProfile { it.copy(farmMarchBtnX = nx, farmMarchBtnY = ny) }
          },
          onOpenVisualPicker = { activePicker = FarmCoordTarget.MARCH },
          testTagPrefix = "farm_march",
        )

        Button(
          onClick = onSaveClicked,
          modifier =
            Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("save_farm_config_button"),
        ) {
          Icon(Icons.Default.Save, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Lưu cấu hình Farm")
        }
      }
    }
  }

  activePicker?.let { target ->
    val (initX, initY) =
      when (target) {
        FarmCoordTarget.SEARCH -> profile.farmSearchBtnX to profile.farmSearchBtnY
        FarmCoordTarget.GATHER -> profile.farmGatherBtnX to profile.farmGatherBtnY
        FarmCoordTarget.MARCH -> profile.farmMarchBtnX to profile.farmMarchBtnY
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
            FarmCoordTarget.SEARCH -> current.copy(farmSearchBtnX = newX, farmSearchBtnY = newY)
            FarmCoordTarget.GATHER -> current.copy(farmGatherBtnX = newX, farmGatherBtnY = newY)
            FarmCoordTarget.MARCH -> current.copy(farmMarchBtnX = newX, farmMarchBtnY = newY)
          }
        }
        activePicker = null
      },
    )
  }
}
