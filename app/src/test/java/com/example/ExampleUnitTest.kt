package com.example

import com.example.data.model.AspectRatioOption
import com.example.data.model.AudioTransformMode
import com.example.data.model.AutoEditConfig
import com.example.data.model.AutoEditPreset
import com.example.data.model.RenderSpeedProfile
import com.example.data.model.VisualStylePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun autoRemixPresetDefaultsAreTransformative() {
    val config = AutoEditConfig.forPreset(AutoEditPreset.AUTO_REMIX)
    assertTrue(config.zoomScale > 1.0f)
    assertTrue(config.mirrorHorizontal)
    assertTrue(config.speedFactor > 1.0f)
    assertTrue(config.pitchFactor > 1.0f)
    assertTrue(config.summaryString().contains("Mirror"))
  }

  @Test
  fun cartoon2DPresetEnablesCartoonShader() {
    val config = AutoEditConfig.forPreset(AutoEditPreset.CARTOON_2D)
    assertEquals(VisualStylePreset.CARTOON_2D, config.visualStyle)
    assertTrue(config.edgeStrength > 0.5f)
    assertTrue(config.summaryString().contains("2D Cartoon"))
  }

  @Test
  fun muteVisualPresetDisablesAudio() {
    val config = AutoEditConfig.forPreset(AutoEditPreset.MUTE_VISUAL)
    assertEquals(AudioTransformMode.MUTE_AUDIO, config.audioMode)
    assertEquals(RenderSpeedProfile.FAST_720P, config.renderProfile)
    assertTrue(config.summaryString().contains("Muted"))
  }

  @Test
  fun reelsPresetUsesVerticalAspectRatio() {
    val config = AutoEditConfig.forPreset(AutoEditPreset.REELS_VERTICAL)
    assertEquals(AspectRatioOption.VERTICAL_9_16, config.aspectRatio)
    assertFalse(config.mirrorHorizontal)
    assertTrue(config.summaryString().contains("9:16"))
  }
}
