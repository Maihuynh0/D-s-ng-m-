package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import java.io.File
import kotlin.math.roundToInt

@Composable
fun TacticalSectionCard(
  title: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  subtitle: String? = null,
  trailingContent: @Composable (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier.size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accentColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = icon,
              contentDescription = title,
              tint = accentColor,
              modifier = Modifier.size(20.dp),
            )
          }
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
              Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        if (trailingContent != null) {
          trailingContent()
        }
      }
      content()
    }
  }
}

@Composable
fun StatusPill(
  text: String,
  active: Boolean,
  modifier: Modifier = Modifier,
  activeColor: Color = MaterialTheme.colorScheme.primary,
  inactiveColor: Color = MaterialTheme.colorScheme.error,
) {
  val tint = if (active) activeColor else inactiveColor
  Surface(
    modifier = modifier,
    shape = CircleShape,
    color = tint.copy(alpha = 0.15f),
    border = BorderStroke(1.dp, tint.copy(alpha = 0.5f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = if (active) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(14.dp),
      )
      Text(text = text, style = MaterialTheme.typography.labelSmall, color = tint)
    }
  }
}

@Composable
fun ModuleToggleRow(
  title: String,
  description: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
  accentColor: Color = MaterialTheme.colorScheme.primary,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
        .padding(horizontal = 14.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = if (checked) accentColor else MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
fun CoordinateFieldRow(
  label: String,
  x: Int,
  y: Int,
  onCoordinatesChange: (Int, Int) -> Unit,
  onOpenVisualPicker: (() -> Unit)? = null,
  testTagPrefix: String,
) {
  var xText by remember(x) { mutableStateOf(x.toString()) }
  var yText by remember(y) { mutableStateOf(y.toString()) }

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (onOpenVisualPicker != null) {
        TextButton(
          onClick = onOpenVisualPicker,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("${testTagPrefix}_pick_btn"),
        ) {
          Icon(
            imageVector = Icons.Default.GpsFixed,
            contentDescription = "Chấm tọa độ",
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text("Chấm điểm", style = MaterialTheme.typography.labelMedium)
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedTextField(
        value = xText,
        onValueChange = { raw ->
          val filtered = raw.filter { it.isDigit() }.take(5)
          xText = filtered
          filtered.toIntOrNull()?.let { onCoordinatesChange(it, y) }
        },
        label = { Text("Tọa độ X") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.weight(1f).testTag("${testTagPrefix}_x_input"),
      )
      OutlinedTextField(
        value = yText,
        onValueChange = { raw ->
          val filtered = raw.filter { it.isDigit() }.take(5)
          yText = filtered
          filtered.toIntOrNull()?.let { onCoordinatesChange(x, it) }
        },
        label = { Text("Tọa độ Y") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.weight(1f).testTag("${testTagPrefix}_y_input"),
      )
    }
  }
}

@Composable
fun TemplateImagePickerCard(
  title: String,
  helperText: String,
  imagePath: String?,
  fallbackX: Int,
  fallbackY: Int,
  onPickImage: () -> Unit,
  onClearImage: () -> Unit,
  onFallbackCoordsChange: (Int, Int) -> Unit,
  onOpenVisualPicker: () -> Unit,
  testTagPrefix: String,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(64.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.outlineVariant)
              .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
          contentAlignment = Alignment.Center,
        ) {
          if (!imagePath.isNullOrBlank() && File(imagePath).exists()) {
            AsyncImage(
              model = File(imagePath),
              contentDescription = title,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          } else {
            Icon(
              imageVector = Icons.Default.Image,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(28.dp),
            )
          }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = helperText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          StatusPill(
            text = if (!imagePath.isNullOrBlank()) "Đã gắn ảnh mẫu" else "Chưa chọn ảnh",
            active = !imagePath.isNullOrBlank(),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onPickImage,
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("${testTagPrefix}_pick_image_btn"),
        ) {
          Icon(
            imageVector = Icons.Default.AddPhotoAlternate,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(if (imagePath.isNullOrBlank()) "Chọn hình ảnh" else "Đổi ảnh mẫu")
        }
        if (!imagePath.isNullOrBlank()) {
          IconButton(
            onClick = onClearImage,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("${testTagPrefix}_clear_image_btn"),
          ) {
            Icon(
              imageVector = Icons.Default.DeleteOutline,
              contentDescription = "Xóa ảnh mẫu",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }

      CoordinateFieldRow(
        label = "Tọa độ dự phòng khi chưa khớp ảnh",
        x = fallbackX,
        y = fallbackY,
        onCoordinatesChange = onFallbackCoordsChange,
        onOpenVisualPicker = onOpenVisualPicker,
        testTagPrefix = testTagPrefix,
      )
    }
  }
}

@Composable
fun CoordinatePickerDialog(
  title: String,
  initialX: Int,
  initialY: Int,
  screenWidth: Int,
  screenHeight: Int,
  previewScreenshotPath: String?,
  onDismiss: () -> Unit,
  onConfirm: (Int, Int) -> Unit,
) {
  var selectedX by remember { mutableStateOf(initialX) }
  var selectedY by remember { mutableStateOf(initialY) }
  var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
  val safeW = screenWidth.coerceAtLeast(360)
  val safeH = screenHeight.coerceAtLeast(640)
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
  val markerColor = MaterialTheme.colorScheme.primary
  val markerInner = MaterialTheme.colorScheme.secondary

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(title, style = MaterialTheme.typography.titleMedium)
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Đóng")
          }
        }

        Text(
          text = "Chạm lên khung mô phỏng màn hình (${safeW}x${safeH}) để chọn vị trí chính xác.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Box(
          modifier =
            Modifier.fillMaxWidth(0.72f)
              .aspectRatio(safeW.toFloat() / safeH.toFloat())
              .align(Alignment.CenterHorizontally)
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.outlineVariant)
              .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
              .onSizeChanged { canvasSize = it }
              .pointerInput(safeW, safeH) {
                detectTapGestures { offset ->
                  val w = canvasSize.width.coerceAtLeast(1)
                  val h = canvasSize.height.coerceAtLeast(1)
                  selectedX = ((offset.x / w) * safeW).roundToInt().coerceIn(0, safeW)
                  selectedY = ((offset.y / h) * safeH).roundToInt().coerceIn(0, safeH)
                }
              }
        ) {
          if (!previewScreenshotPath.isNullOrBlank() && File(previewScreenshotPath).exists()) {
            AsyncImage(
              model = File(previewScreenshotPath),
              contentDescription = "Ảnh chụp màn hình game",
              contentScale = ContentScale.FillBounds,
              modifier = Modifier.fillMaxSize(),
            )
          }

          Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = 4
            val rows = 8
            for (i in 1 until cols) {
              val gx = size.width * i / cols
              drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
            }
            for (j in 1 until rows) {
              val gy = size.height * j / rows
              drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
            }

            val cx = (selectedX.toFloat() / safeW) * size.width
            val cy = (selectedY.toFloat() / safeH) * size.height
            drawLine(markerColor, Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 2f)
            drawLine(markerColor, Offset(0f, cy), Offset(size.width, cy), strokeWidth = 2f)
            drawCircle(markerColor.copy(alpha = 0.25f), radius = 28f, center = Offset(cx, cy))
            drawCircle(markerInner, radius = 10f, center = Offset(cx, cy))
          }
        }

        Text(
          text = "Vị trí đã chọn: X = $selectedX, Y = $selectedY",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.align(Alignment.CenterHorizontally),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
          ) {
            Text("Hủy")
          }
          Button(
            onClick = { onConfirm(selectedX, selectedY) },
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("confirm_coord_picker_btn"),
          ) {
            Text("Áp dụng")
          }
        }
      }
    }
  }
}
