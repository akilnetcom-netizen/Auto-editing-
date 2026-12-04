package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AudioTransformMode
import com.example.data.model.AutoEditConfig
import com.example.data.model.AutoEditPreset
import com.example.data.model.EditorMode
import com.example.data.model.OverlayVideoConfig
import com.example.data.model.ProjectState
import com.example.data.model.TimelineAudioClip
import com.example.data.model.TimelineVideoClip
import com.example.engine.CompositionBuilder
import com.example.engine.PipVideoGlEffect
import com.example.engine.VideoEffectsBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

  @Test
  fun `overlay trim speed and active interval clip cleanly to project duration`() {
    val ov = OverlayVideoConfig(
      uri = Uri.parse("file:///tmp/overlay.mp4"),
      displayName = "overlay.mp4",
      sourceDurationMs = 10_000L,
      trimStartMs = 1_000L,
      trimEndMs = 7_000L,
      timelineStartMs = 4_000L,
      speedFactor = 2.0f
    )
    assertEquals(6_000L, ov.trimmedSourceDurationMs)
    assertEquals(3_000L, ov.effectiveDurationMs)
    assertEquals(4_000L to 7_000L, ov.activeTimelineInterval(totalMainDurationMs = 12_000L))
    assertEquals(4_000L to 5_500L, ov.activeTimelineInterval(totalMainDurationMs = 5_500L))
    assertNull(ov.copy(timelineStartMs = 6_000L).activeTimelineInterval(totalMainDurationMs = 6_000L))
  }

  @Test
  fun `pip target source timestamp respects timeline offset trim start and speed`() {
    val ov = OverlayVideoConfig(
      uri = Uri.parse("file:///tmp/overlay.mp4"),
      displayName = "overlay.mp4",
      sourceDurationMs = 12_000L,
      trimStartMs = 1_500L,
      trimEndMs = 9_500L,
      timelineStartMs = 2_000L,
      speedFactor = 1.5f
    )
    // Before overlay starts -> clamps at trimStartMs (1500ms)
    assertEquals(1_500_000L, PipVideoGlEffect.computeTargetSourceUs(1_000_000L, ov))
    // 2000ms after overlay starts at 1.5x -> 1500ms + 3000ms = 4500ms
    assertEquals(4_500_000L, PipVideoGlEffect.computeTargetSourceUs(4_000_000L, ov))
  }

  @Test
  fun `composition builder collects overlay and voiceover ducking intervals`() {
    val mainClip = TimelineVideoClip(
      uri = Uri.parse("file:///tmp/main.mp4"),
      displayName = "main.mp4",
      sourceDurationMs = 15_000L
    )
    val musicClip = TimelineAudioClip(
      trackIndex = 0,
      uri = Uri.parse("file:///tmp/music.mp3"),
      displayName = "music.mp3",
      sourceDurationMs = 15_000L,
      timelineStartMs = 0L
    )
    val voiceClip = TimelineAudioClip(
      trackIndex = 1,
      uri = Uri.parse("file:///tmp/voice.m4a"),
      displayName = "voice.m4a",
      sourceDurationMs = 4_000L,
      timelineStartMs = 9_000L,
      isVoiceover = true
    )
    val overlay = OverlayVideoConfig(
      uri = Uri.parse("file:///tmp/pip.mp4"),
      displayName = "pip.mp4",
      sourceDurationMs = 5_000L,
      timelineStartMs = 2_000L,
      muted = false,
      hasAudio = true,
      duckBackgroundAudio = true
    )

    val project = ProjectState(
      mode = EditorMode.MANUAL,
      videoClips = listOf(mainClip),
      audioClips = listOf(musicClip, voiceClip),
      overlayVideo = overlay,
      editConfig = AutoEditConfig.forPreset(AutoEditPreset.NEWS_DOC).copy(audioDuckingEnabled = true)
    )

    val mainDucks = CompositionBuilder.collectDuckIntervalsForMainAudio(project)
    val musicDucks = CompositionBuilder.collectDuckIntervalsForMusic(project)
    assertTrue(mainDucks.contains(2_000L to 7_000L))
    assertTrue(mainDucks.contains(9_000L to 13_000L))
    assertTrue(musicDucks.contains(2_000L to 7_000L))
    assertTrue(musicDucks.contains(9_000L to 13_000L))

    val mutedProject = project.copy(overlayVideo = overlay.copy(muted = true))
    val mutedMainDucks = CompositionBuilder.collectDuckIntervalsForMainAudio(mutedProject)
    assertEquals(listOf(9_000L to 13_000L), mutedMainDucks)
  }
}
