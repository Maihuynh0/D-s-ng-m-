package com.example.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlin.math.abs

data class TemplateMatchResult(
  val found: Boolean,
  val centerX: Int,
  val centerY: Int,
  val confidence: Float,
  val templateWidth: Int,
  val templateHeight: Int,
)

/**
 * Real pixel-based bitmap template matcher using coarse stride scanning
 * followed by local 1px refinement around the top candidate region.
 */
object TemplateMatcher {

  fun matchFromFile(
    screen: Bitmap,
    templatePath: String,
    threshold: Float,
  ): TemplateMatchResult? {
    val template = BitmapFactory.decodeFile(templatePath) ?: return null
    return try {
      match(screen = screen, template = template, threshold = threshold)
    } finally {
      template.recycle()
    }
  }

  fun match(
    screen: Bitmap,
    template: Bitmap,
    threshold: Float = 0.80f,
  ): TemplateMatchResult {
    val sw = screen.width
    val sh = screen.height
    val tw = template.width
    val th = template.height

    if (tw <= 0 || th <= 0 || tw > sw || th > sh) {
      return TemplateMatchResult(false, 0, 0, 0f, tw, th)
    }

    val screenPixels = IntArray(sw * sh)
    screen.getPixels(screenPixels, 0, sw, 0, 0, sw, sh)
    val templatePixels = IntArray(tw * th)
    template.getPixels(templatePixels, 0, tw, 0, 0, tw, th)

    val maxX = sw - tw
    val maxY = sh - th

    // Coarse step based on screen/template size for fast scanning
    val scanStep = maxOf(4, minOf(tw, th) / 6).coerceAtMost(12)
    val sampleStep = maxOf(2, minOf(tw, th) / 8).coerceAtMost(6)

    var bestScore = -1f
    var bestX = 0
    var bestY = 0

    var y = 0
    while (y <= maxY) {
      var x = 0
      while (x <= maxX) {
        val score =
          computeSimilarity(
            screenPixels = screenPixels,
            sw = sw,
            templatePixels = templatePixels,
            tw = tw,
            th = th,
            startX = x,
            startY = y,
            sampleStep = sampleStep,
          )
        if (score > bestScore) {
          bestScore = score
          bestX = x
          bestY = y
        }
        x += scanStep
      }
      y += scanStep
    }

    // Fine 1px local refinement around best coarse candidate
    val refineMinX = (bestX - scanStep).coerceAtLeast(0)
    val refineMaxX = (bestX + scanStep).coerceAtMost(maxX)
    val refineMinY = (bestY - scanStep).coerceAtLeast(0)
    val refineMaxY = (bestY + scanStep).coerceAtMost(maxY)

    for (ry in refineMinY..refineMaxY) {
      for (rx in refineMinX..refineMaxX) {
        val score =
          computeSimilarity(
            screenPixels = screenPixels,
            sw = sw,
            templatePixels = templatePixels,
            tw = tw,
            th = th,
            startX = rx,
            startY = ry,
            sampleStep = maxOf(1, sampleStep / 2),
          )
        if (score > bestScore) {
          bestScore = score
          bestX = rx
          bestY = ry
        }
      }
    }

    val confidence = bestScore.coerceIn(0f, 1f)
    return TemplateMatchResult(
      found = confidence >= threshold,
      centerX = bestX + tw / 2,
      centerY = bestY + th / 2,
      confidence = confidence,
      templateWidth = tw,
      templateHeight = th,
    )
  }

  private fun computeSimilarity(
    screenPixels: IntArray,
    sw: Int,
    templatePixels: IntArray,
    tw: Int,
    th: Int,
    startX: Int,
    startY: Int,
    sampleStep: Int,
  ): Float {
    var totalDiff = 0L
    var count = 0L

    var ty = 0
    while (ty < th) {
      val sRowOffset = (startY + ty) * sw + startX
      val tRowOffset = ty * tw
      var tx = 0
      while (tx < tw) {
        val sp = screenPixels[sRowOffset + tx]
        val tp = templatePixels[tRowOffset + tx]
        val dr = abs(((sp shr 16) and 0xFF) - ((tp shr 16) and 0xFF))
        val dg = abs(((sp shr 8) and 0xFF) - ((tp shr 8) and 0xFF))
        val db = abs((sp and 0xFF) - (tp and 0xFF))
        totalDiff += dr + dg + db
        count++
        tx += sampleStep
      }
      ty += sampleStep
    }

    if (count == 0L) return 0f
    val maxPossibleDiff = count * 3L * 255L
    return 1f - (totalDiff.toFloat() / maxPossibleDiff.toFloat())
  }
}
