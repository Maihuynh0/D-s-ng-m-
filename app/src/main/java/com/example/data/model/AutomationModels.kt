package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "automation_profile")
data class AutomationProfileEntity(
  @PrimaryKey val id: Int = 1,
  val profileName: String = "Cấu hình chiến thuật",
  // Target game
  val targetPackageName: String = "com.lilithgame.roc.gp",
  val targetAppLabel: String = "Rise of Kingdoms",
  val autoLaunchOnStart: Boolean = true,
  // 1. Tự động dò sương (Auto Explore Fog)
  val fogEnabled: Boolean = true,
  val scoutCampX: Int = 540,
  val scoutCampY: Int = 960,
  val scoutQueues: Int = 2,
  val magnifierImagePath: String? = null,
  val magnifierX: Int = 120,
  val magnifierY: Int = 820,
  val fogImagePath: String? = null,
  val fogX: Int = 540,
  val fogY: Int = 540,
  val sendScoutImagePath: String? = null,
  val sendScoutX: Int = 780,
  val sendScoutY: Int = 1120,
  val returnCityImagePath: String? = null,
  val returnCityX: Int = 100,
  val returnCityY: Int = 1350,
  val autoReturnCityAfterFog: Boolean = true,
  val fogMatchThreshold: Float = 0.80f,
  val fogLoopIntervalSec: Int = 15,
  // 2. Tự đánh man (Auto Hunt Barbarians)
  val barbarianEnabled: Boolean = false,
  val barbTroopCount: Int = 150000,
  val barbMarchQueues: Int = 2,
  val barbSquadPreset: Int = 1,
  val barbLevelFrom: Int = 15,
  val barbLevelTo: Int = 25,
  val autoSearchBarbarian: Boolean = true,
  val autoDispatchBarbarian: Boolean = true,
  val barbSearchBtnX: Int = 120,
  val barbSearchBtnY: Int = 820,
  val barbAttackBtnX: Int = 640,
  val barbAttackBtnY: Int = 1020,
  val barbMarchBtnX: Int = 850,
  val barbMarchBtnY: Int = 1220,
  val barbTargetImagePath: String? = null,
  val barbUseApPotion: Boolean = false,
  // 3. Tự động farm (Auto Gather)
  val farmEnabled: Boolean = false,
  val farmResourceTypes: String = "FOOD,WOOD,STONE,GOLD",
  val farmResourceLevelFrom: Int = 4,
  val farmResourceLevelTo: Int = 7,
  val farmTroopType: String = "SIEGE",
  val farmTroopCount: Int = 120000,
  val farmMarchQueues: Int = 3,
  val farmSquadPreset: Int = 2,
  val farmAutoDispatch: Boolean = true,
  val farmSearchBtnX: Int = 120,
  val farmSearchBtnY: Int = 820,
  val farmGatherBtnX: Int = 660,
  val farmGatherBtnY: Int = 1040,
  val farmMarchBtnX: Int = 850,
  val farmMarchBtnY: Int = 1220,
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "execution_logs")
data class ExecutionLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val timestamp: Long = System.currentTimeMillis(),
  val module: String,
  val message: String,
  val isSuccess: Boolean = true,
)

enum class ResourceType(val code: String, val labelVi: String) {
  FOOD("FOOD", "Lương thực"),
  WOOD("WOOD", "Gỗ"),
  STONE("STONE", "Đá"),
  GOLD("GOLD", "Vàng"),
  GEM("GEM", "Đá quý"),
}

enum class TroopType(val code: String, val labelVi: String) {
  SIEGE("SIEGE", "Xe công thành"),
  INFANTRY("INFANTRY", "Bộ binh"),
  CAVALRY("CAVALRY", "Kỵ binh"),
  ARCHER("ARCHER", "Cung thủ"),
  BALANCED("BALANCED", "Tự động cân bằng"),
}

enum class TemplateSlot(val key: String, val labelVi: String) {
  MAGNIFIER("magnifier", "Kính lúp hình ảnh"),
  FOG("fog", "Sương hình ảnh"),
  SEND_SCOUT("send_scout", "Gửi sương hình ảnh"),
  RETURN_CITY("return_city", "Về thành phố hình ảnh"),
  BARB_TARGET("barb_target", "Mục tiêu Man hình ảnh"),
}
