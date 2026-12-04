package com.example

import android.content.pm.ServiceInfo
import android.os.Build
import com.example.data.model.AspectRatioOption
import com.example.data.model.AudioTransformMode
import com.example.data.model.AutoBgRemoveMode
import com.example.data.model.AutoEditConfig
import com.example.data.model.AutoEditPreset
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
import com.example.data.model.SpeedCurvePreset
import com.example.data.model.StickerOverlayItem
import com.example.data.model.TextAnimationType
import com.example.data.model.TextOverlayItem
import com.example.data.model.TransitionType
import com.example.data.model.VisualStylePreset
import com.example.data.model.WatermarkBlurConfig
import com.example.engine.PipVideoGlEffect
import com.example.engine.VideoRenderService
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
  fun renderServiceResolvesExplicitForegroundTypeForApi36AndOlder() {
    assertEquals(
      ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING,
      VideoRenderService.resolveForegroundServiceType(36)
    )
    assertEquals(
      ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING,
      VideoRenderService.resolveForegroundServiceType(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    )
    assertEquals(
      ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
      VideoRenderService.resolveForegroundServiceType(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    )
    assertEquals(0, VideoRenderService.resolveForegroundServiceType(Build.VERSION_CODES.P))
  }

  @Test
  fun pipUvRectPreservesOverlayAspectAcrossOrientations() {
    // 16:9 overlay on 16:9 main at scale=0.36
    val landscapeRect = PipVideoGlEffect.computePipUvRect(
      mainWidth = 1280,
      mainHeight = 720,
      ovDisplayWidth = 1920,
      ovDisplayHeight = 1080,
      scale = 0.36f,
      anchorX = 0.52f,
      anchorY = 0.52f
    )
    val lW = landscapeRect[2] - landscapeRect[0]
    val lH = landscapeRect[3] - landscapeRect[1]
    assertEquals(0.36f, lW, 0.01f)
    assertEquals(0.36f, lH, 0.01f)

    // Portrait 9:16 overlay inside 16:9 landscape main must not stretch or overflow vertically
    val portraitInLandscape = PipVideoGlEffect.computePipUvRect(
      mainWidth = 1280,
      mainHeight = 720,
      ovDisplayWidth = 720,
      ovDisplayHeight = 1280,
      scale = 0.40f,
      anchorX = 0.52f,
      anchorY = 0.52f
    )
    val pW = portraitInLandscape[2] - portraitInLandscape[0]
    val pH = portraitInLandscape[3] - portraitInLandscape[1]
    val renderedAspect = (pW * 1280f) / (pH * 720f)
    assertEquals(720f / 1280f, renderedAspect, 0.02f)
    assertTrue(portraitInLandscape[0] >= 0f && portraitInLandscape[2] <= 1f)
    assertTrue(portraitInLandscape[1] >= 0f && portraitInLandscape[3] <= 1f)
  }

  @Test
  fun proToolbarAndBackProtectionStringsArePopulatedInBothLanguages() {
    val bn = com.example.ui.strings.stringsFor(com.example.ui.strings.AppLanguage.BENGALI)
    val en = com.example.ui.strings.stringsFor(com.example.ui.strings.AppLanguage.ENGLISH)
    assertTrue(bn.pressBackAgainToExit.isNotBlank())
    assertTrue(en.pressBackAgainToExit.isNotBlank())
    assertTrue(bn.closeProjectConfirmTitle.isNotBlank())
    assertTrue(en.closeProjectConfirmTitle.isNotBlank())
    assertEquals("Audio", en.proToolAudio)
    assertEquals("Volume", en.proToolVolume)
    assertEquals("Ducking", en.proToolFadeDuck)
    assertEquals("Opacity", en.proToolOpacity)
    assertEquals("Replace", en.proToolReplace)
    assertEquals("Flip", en.proToolFlip)
    assertTrue(bn.overlayDuckingLabel.isNotBlank())
    assertTrue(en.overlayDuckingLabel.isNotBlank())
    assertTrue(bn.overlayTrimLabel.isNotBlank())
    assertTrue(en.overlayTrimLabel.isNotBlank())
    assertEquals("Next", en.nextButton)
  }
}
