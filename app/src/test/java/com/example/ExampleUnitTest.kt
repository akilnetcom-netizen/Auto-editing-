package com.example

import com.example.data.model.AspectRatioOption
import com.example.data.model.AudioTransformMode
import com.example.data.model.AutoBgRemoveMode
import com.example.data.model.AutoEditConfig
import com.example.data.model.AutoEditPreset
import com.example.data.model.AutoPublishSettings
import com.example.data.model.BuiltInStickerType
import com.example.data.model.ChromaKeyColor
import com.example.data.model.DefaultLogoConfig
import com.example.data.model.EditorMode
import com.example.data.model.KeyframeMotionConfig
import com.example.data.model.KeyframeMotionPreset
import com.example.data.model.LogoCornerPreset
import com.example.data.model.OverlayMotionPreset
import com.example.data.model.ProjectState
import com.example.data.model.RenderSpeedProfile
import com.example.data.model.SocialPlatform
import com.example.data.model.SocialUploadJobStatus
import com.example.data.model.SocialUploadStatusBus
import com.example.data.model.SpeedCurvePreset
import com.example.data.model.StickerOverlayItem
import com.example.data.model.TextAnimationType
import com.example.data.model.TextOverlayItem
import com.example.data.model.TransitionType
import com.example.data.model.UploadJobState
import com.example.data.model.VisualStylePreset
import com.example.data.model.WatermarkBlurConfig
import com.example.data.model.YouTubePrivacy
import com.example.engine.SocialAuthManager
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
    assertEquals(RenderSpeedProfile.BALANCED_720P, config.renderProfile)
    assertTrue(config.summaryString().contains("Muted"))
  }

  @Test
  fun reelsPresetUsesVerticalAspectRatio() {
    val config = AutoEditConfig.forPreset(AutoEditPreset.REELS_VERTICAL)
    assertEquals(AspectRatioOption.VERTICAL_9_16, config.aspectRatio)
    assertEquals(RenderSpeedProfile.HIGH_1080P, config.renderProfile)
    assertFalse(config.mirrorHorizontal)
    assertTrue(config.summaryString().contains("9:16"))
  }

  @Test
  fun renderProfilesMatch480p720p1080pTargets() {
    assertEquals(480, RenderSpeedProfile.FAST_480P.targetShortSide)
    assertEquals(720, RenderSpeedProfile.BALANCED_720P.targetShortSide)
    assertEquals(1080, RenderSpeedProfile.HIGH_1080P.targetShortSide)
    assertTrue(RenderSpeedProfile.FAST_480P.videoBitrate < RenderSpeedProfile.BALANCED_720P.videoBitrate)
    assertTrue(RenderSpeedProfile.BALANCED_720P.videoBitrate < RenderSpeedProfile.HIGH_1080P.videoBitrate)
  }

  @Test
  fun projectStateSummaryIncludesBlurMaskAndTextLayers() {
    val textLayer = TextOverlayItem(
      text = "Subscribe",
      colorInt = -1,
      animation = TextAnimationType.POP_ZOOM,
      startMs = 0L,
      endMs = 4000L
    )
    val state = ProjectState(
      mode = EditorMode.MANUAL,
      watermarkBlur = WatermarkBlurConfig(enabled = true),
      textOverlays = listOf(textLayer),
      editConfig = AutoEditConfig.forPreset(AutoEditPreset.CARTOON_2D)
    )
    val summary = state.buildSummary()
    assertTrue(summary.contains("Blur Mask"))
    assertTrue(summary.contains("1 Text"))
    assertTrue(summary.contains("2D Cartoon"))
  }

  @Test
  fun chromaKeyAndTransitionEnumsContainExpectedPresets() {
    assertEquals(1.0f, ChromaKeyColor.GREEN.g, 0.001f)
    assertTrue(TransitionType.entries.contains(TransitionType.FADE_BLACK))
    assertTrue(TransitionType.entries.contains(TransitionType.SLIDE_WIPE))
  }

  @Test
  fun speedCurveAndKeyframeMotionProduceExpectedValues() {
    val slowAvg = SpeedCurvePreset.HERO_SLOW_MO.averageSpeed(1.0f)
    assertTrue(slowAvg in 0.7f..1.1f)
    val pan = KeyframeMotionConfig.fromPreset(KeyframeMotionPreset.PAN_LEFT_RIGHT)
    assertTrue(pan.startZoom > 1.0f)
    assertTrue(pan.startPanX < 0f && pan.endPanX > 0f)
  }

  @Test
  fun projectSummaryIncludesMotionStickersAndNoiseReduction() {
    val sticker = StickerOverlayItem(
      displayName = "SUBSCRIBE",
      builtInType = BuiltInStickerType.SUBSCRIBE
    )
    val state = ProjectState(
      mode = EditorMode.MANUAL,
      keyframeMotion = KeyframeMotionConfig.fromPreset(KeyframeMotionPreset.ZOOM_IN),
      stickerOverlays = listOf(sticker),
      editConfig = AutoEditConfig.forPreset(AutoEditPreset.AUTO_REMIX).copy(noiseReductionEnabled = true)
    )
    val summary = state.buildSummary()
    assertTrue(summary.contains("Keyframe Motion"))
    assertTrue(summary.contains("1 Stickers"))
    assertTrue(summary.contains("Noise Clean"))
  }

  @Test
  fun newsDocPresetEnablesAutoCornerCropAndNoiseClean() {
    val config = AutoEditConfig.forPreset(AutoEditPreset.NEWS_DOC)
    assertTrue(config.autoCornerCrop)
    assertTrue(config.noiseReductionEnabled)
    assertTrue(config.cornerCropPercent >= 0.12f)
    val summary = config.summaryString()
    assertTrue(summary.contains("Logo Crop"))
    assertTrue(summary.contains("Noise Clean"))
  }

  @Test
  fun autoBgRemoveSummaryAndDefaultLogoDefaults() {
    val cfg = AutoEditConfig.forPreset(AutoEditPreset.NEWS_DOC)
      .copy(autoBgRemoveMode = AutoBgRemoveMode.STUDIO_BLUR)
    assertTrue(cfg.summaryString().contains("BG Blur"))

    val logo = DefaultLogoConfig()
    assertTrue(logo.autoApply)
    assertEquals(LogoCornerPreset.TOP_RIGHT.anchorX, logo.anchorX, 0.001f)
    assertEquals(OverlayMotionPreset.NONE, logo.motionPreset)

    val kenBurns = KeyframeMotionConfig.fromPreset(KeyframeMotionPreset.KEN_BURNS_DOC)
    assertTrue(kenBurns.endZoom > kenBurns.startZoom)
    assertTrue(kenBurns.startPanX < kenBurns.endPanX)
  }

  @Test
  fun autoPublishSettingsSkipGalleryOnlyWhenTargetActive() {
    val disconnected = AutoPublishSettings(
      youTubeConnected = false,
      autoPublishYouTube = true,
      skipGallerySave = true
    )
    assertFalse(disconnected.hasAnyAutoPublishTarget)
    assertFalse(disconnected.shouldSkipGallerySave)

    val connectedAndEnabled = AutoPublishSettings(
      youTubeConnected = true,
      youTubeChannelId = "UC123",
      youTubeChannelName = "News Channel",
      autoPublishYouTube = true,
      skipGallerySave = true
    )
    assertTrue(connectedAndEnabled.hasAnyAutoPublishTarget)
    assertTrue(connectedAndEnabled.shouldSkipGallerySave)

    val zeroSetupQuickSend = AutoPublishSettings(
      quickSendYouTubeApp = true,
      skipGallerySave = true
    )
    assertTrue(zeroSetupQuickSend.hasAnyQuickSendTarget)
    assertTrue(zeroSetupQuickSend.shouldSkipGallerySave)

    assertEquals("unlisted", YouTubePrivacy.UNLISTED.apiValue)
    assertTrue(SocialAuthManager.youTubeRedirectUri().endsWith(":/oauth2/youtube"))
    assertTrue(
      SocialAuthManager.facebookRedirectUri().endsWith("://oauth2/facebook") ||
        SocialAuthManager.facebookRedirectUri().endsWith("://authorize")
    )
  }

  @Test
  fun socialUploadStatusBusTracksProgressAndDismissesCompleted() {
    val activeJob = SocialUploadJobStatus(
      jobId = "test_active",
      platform = SocialPlatform.YOUTUBE,
      clipTitle = "Test Clip",
      progressPercent = 42,
      state = UploadJobState.UPLOADING
    )
    val doneJob = SocialUploadJobStatus(
      jobId = "test_done",
      platform = SocialPlatform.FACEBOOK,
      clipTitle = "Finished Clip",
      progressPercent = 100,
      state = UploadJobState.PUBLISHED
    )
    SocialUploadStatusBus.upsertJob(activeJob)
    SocialUploadStatusBus.upsertJob(doneJob)
    assertTrue(SocialUploadStatusBus.jobs.value.any { it.jobId == "test_active" && it.progressPercent == 42 })
    assertTrue(SocialUploadStatusBus.jobs.value.any { it.jobId == "test_done" })

    SocialUploadStatusBus.dismissCompleted()
    assertTrue(SocialUploadStatusBus.jobs.value.any { it.jobId == "test_active" })
    assertFalse(SocialUploadStatusBus.jobs.value.any { it.jobId == "test_done" })
  }
}
