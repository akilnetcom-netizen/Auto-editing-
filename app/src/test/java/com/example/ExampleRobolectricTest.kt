package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AudioTransformMode
import com.example.data.model.AutoEditConfig
import com.example.data.model.AutoEditPreset
import com.example.engine.VideoEffectsBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("ClipShift", appName)
  }

  @Test
  fun `auto remix preset builds both audio and video effects`() {
    val config = AutoEditConfig.forPreset(AutoEditPreset.AUTO_REMIX)
    val exportEffects = VideoEffectsBuilder.buildExportEffects(config)
    assertTrue(exportEffects.audioProcessors.isNotEmpty())
    assertTrue(exportEffects.videoEffects.isNotEmpty())
  }

  @Test
  fun `mute visual preset removes audio processors`() {
    val config = AutoEditConfig.forPreset(AutoEditPreset.MUTE_VISUAL)
    assertEquals(AudioTransformMode.MUTE_AUDIO, config.audioMode)
    val exportEffects = VideoEffectsBuilder.buildExportEffects(config)
    assertTrue(exportEffects.audioProcessors.isEmpty())
    assertTrue(exportEffects.videoEffects.isNotEmpty())
  }

  @Test
  fun `custom overlay text creates preview overlay effect`() {
    val config = AutoEditConfig.forPreset(AutoEditPreset.AUTO_REMIX).copy(overlayText = "@Creator")
    val previewEffects = VideoEffectsBuilder.buildPreviewVideoEffects(config)
    assertTrue(previewEffects.isNotEmpty())
  }
}
