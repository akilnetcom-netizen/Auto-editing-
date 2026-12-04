package com.example.ui.strings

enum class AppLanguage(val code: String, val badge: String) {
    BENGALI("bn", "বাং"),
    ENGLISH("en", "EN")
}

interface UiStrings {
    val appTitle: String
    val offlineBadge: String
    val navStudio: String
    val navExports: String
    val modeAuto: String
    val modeManual: String
    val heroTitle: String
    val heroSubtitle: String
    val selectVideoButton: String
    val changeVideoButton: String
    val addClipButton: String
    val stepPick: String
    val stepAutoEdit: String
    val stepFastRender: String
    val presetsSectionTitle: String
    val presetNewsDocTitle: String
    val presetNewsDocDesc: String
    val presetAutoRemixTitle: String
    val presetAutoRemixDesc: String
    val presetCartoon2DTitle: String
    val presetCartoon2DDesc: String
    val presetReelsTitle: String
    val presetReelsDesc: String
    val presetTurboTitle: String
    val presetTurboDesc: String
    val presetMuteVisualTitle: String
    val presetMuteVisualDesc: String
    val presetCustomTitle: String
    val presetCustomDesc: String
    val previewWithEffects: String
    val originalPreview: String
    val fineTuneTitle: String
    val visualStyleLabel: String
    val styleNone: String
    val styleCartoon2D: String
    val styleAnimeCel: String
    val styleComicInk: String
    val edgeStrengthLabel: String
    val vignetteLabel: String
    val dynamicMotionLabel: String
    val trimRangeLabel: String
    val zoomLabel: String
    val mirrorLabel: String
    val tiltLabel: String
    val speedLabel: String
    val pitchLabel: String
    val origAudioVolLabel: String
    val aspectLabel: String
    val aspectOriginal: String
    val aspectVertical: String
    val aspectLandscape: String
    val aspectSquare: String
    val colorGradeLabel: String
    val gradeNatural: String
    val gradeWarm: String
    val gradeVivid: String
    val gradeCool: String
    val gradeCrisp: String
    val audioModeLabel: String
    val audioPitchShift: String
    val audioMute: String
    val audioOriginal: String
    val overlayTextLabel: String
    val overlayTextPlaceholder: String
    val renderQualityLabel: String
    val quality480p: String
    val quality720p: String
    val quality1080p: String
    val startAutoRender: String
    val startManualRender: String
    val renderingTitle: String
    val renderingSubtitle: String
    val backgroundRenderHint: String
    val cancelRender: String
    val renderSuccessTitle: String
    val renderTimeLabel: String
    val outputSizeLabel: String
    val playOutput: String
    val saveToGallery: String
    val savedToGalleryToast: String
    val shareOutput: String
    val renderAnother: String
    val renderErrorTitle: String
    val retryRender: String
    val exportsTitle: String
    val exportsEmptyTitle: String
    val exportsEmptyDesc: String
    val exportsCountSuffix: String
    val deleteConfirmTitle: String
    val deleteConfirmBody: String
    val deleteAction: String
    val cancelAction: String
    val playerTitle: String
    val appliedEditsTitle: String
    val metadataStrippedNote: String
    val timelineVideoTrack: String
    val timelineOverlayTrack: String
    val timelineAudioTrack1: String
    val timelineAudioTrack2: String
    val splitAtPlayhead: String
    val deleteClipBtn: String
    val transitionTitle: String
    val transNone: String
    val transFade: String
    val transFlash: String
    val transZoom: String
    val transWipe: String
    val toolCutTrans: String
    val toolAudioMic: String
    val toolFxCartoon: String
    val toolTextAnim: String
    val toolBlurChroma: String
    val toolFormat: String
    val addAudioTrack1: String
    val addAudioTrack2: String
    val recordVoiceBtn: String
    val stopRecordBtn: String
    val dragAudioHint: String
    val switchTrackBtn: String
    val clipVolumeLabel: String
    val addTextBtn: String
    val textInputPlaceholder: String
    val textAnimLabel: String
    val animStatic: String
    val animFade: String
    val animPop: String
    val animSlide: String
    val watermarkBlurTitle: String
    val blurEnableLabel: String
    val blurPosXLabel: String
    val blurPosYLabel: String
    val blurSizeLabel: String
    val blurStrengthLabel: String
    val overlayVideoTitle: String
    val pickOverlayVideoBtn: String
    val removeOverlayBtn: String
    val overlayScaleLabel: String
    val chromaKeyLabel: String
    val chromaColorGreen: String
    val chromaColorBlue: String
    val chromaColorBlack: String
    val chromaSimilarityLabel: String
    val micPermissionDenied: String
    val speedCurveLabel: String
    val curveConstant: String
    val curveHeroSlow: String
    val curveRampIn: String
    val curveRampOut: String
    val curveBeatPulse: String
    val keyframeMotionTitle: String
    val motionNone: String
    val motionZoomIn: String
    val motionZoomOut: String
    val motionPanLR: String
    val motionPanUD: String
    val motionCustom: String
    val motionStartZoom: String
    val motionEndZoom: String
    val audioDuckingLabel: String
    val audioDuckLevelLabel: String
    val noiseReductionLabel: String
    val noiseStrengthLabel: String
    val clipNoiseCleanLabel: String
    val toolStickerPng: String
    val stickerSectionTitle: String
    val pickCustomPngBtn: String
    val builtinStickersLabel: String
    val stickerScaleLabel: String
    val stickerOpacityLabel: String
    val stickerDragHint: String
    val autoCornerCropLabel: String
    val cornerCropMarginLabel: String
    val autoCornerLogoDetectedToast: String
    val autoBgRemoveLabel: String
    val bgModeNone: String
    val bgModeStudioBlur: String
    val bgModeDarkStudio: String
    val bgModeGreenScreen: String
    val overlayAutoBgLabel: String
    val sfxSectionTitle: String
    val openOnlineSfxBtn: String
    val sfxNewsAlert: String
    val sfxWhoosh: String
    val sfxPopClick: String
    val sfxShutter: String
    val sfxBassHit: String
    val sfxRiser: String
    val onlineGifSectionBtn: String
    val onlineGifTitle: String
    val onlineSfxTitle: String
    val searchOnlineHint: String
    val catAll: String
    val catNews: String
    val catReaction: String
    val catArrows: String
    val loadingPack: String
    val emptyOnlineResults: String
    val retryPackLoad: String
    val assetAddedToast: String
    val defaultLogoTitle: String
    val setDefaultLogoBtn: String
    val applyDefaultLogoBtn: String
    val clearDefaultLogoBtn: String
    val autoApplyLogoLabel: String
    val cornerTopRight: String
    val cornerTopLeft: String
    val cornerBottomRight: String
    val cornerBottomLeft: String
    val defaultLogoSavedToast: String
    val motionKenBurns: String
    val motionStartPanX: String
    val motionEndPanX: String
    val overlayMotionLabel: String
    val overlayAnimNone: String
    val overlayAnimPulse: String
    val overlayAnimFloat: String
    val overlayAnimSlide: String
    val overlayAnimBounce: String
    val newProjectDropdown: String
    val nextButton: String
    val toggleEffectPreview: String
    val proToolAudio: String
    val proToolText: String
    val proToolVoice: String
    val proToolOverlay: String
    val proToolCutout: String
    val proToolFilters: String
    val proToolEffects: String
    val proToolAdjust: String
    val proToolSticker: String
    val proToolSfx: String
    val proToolPresets: String
    val proToolBlur: String
    val proToolFormat: String
    val proToolSplit: String
    val proToolVolume: String
    val proToolFadeDuck: String
    val proToolNoiseClean: String
    val proToolTrackSwitch: String
    val proToolCopy: String
    val proToolDelete: String
    val proToolSpeed: String
    val proToolTrim: String
    val proToolTransition: String
    val closeProjectConfirmTitle: String
    val closeProjectConfirmBody: String
    val closeProjectStayBtn: String
    val closeProjectLeaveBtn: String
    val pressBackAgainToExit: String
    val doneBtnLabel: String
    val proToolOpacity: String
    val proToolReplace: String
    val proToolFlip: String
    val overlayVolumeLabel: String
    val overlayMuteLabel: String
    val overlayDuckingLabel: String
    val overlayDuckLevelLabel: String
    val overlayOpacityLabel: String
    val overlaySpeedLabel: String
    val overlayTrimLabel: String
    val overlayDragHint: String
}

object BengaliStrings : UiStrings {
    override val appTitle = "ClipShift"
    override val offlineBadge = "অফলাইন প্রো"
    override val navStudio = "স্টুডিও"
    override val navExports = "আউটপুট"
    override val modeAuto = "অটো এডিট"
    override val modeManual = "ম্যানুয়াল প্রো"
    override val heroTitle = "এক ক্লিকেই অটো এডিট অথবা ফুল ম্যানুয়াল প্রো স্টুডিও"
    override val heroSubtitle = "যেকোনো ভিডিও ইনপুট দিন — অটো রিমিক্স, 2D কার্টুন, মাল্টিপল কাট, ট্রানজিশন, ডুয়াল অডিও ট্র্যাক, ভয়েস রেকর্ড, লোগো ব্লার ও ক্রোমা কি সবকিছুই অফলাইনে চলবে।"
    override val selectVideoButton = "ভিডিও সিলেক্ট করুন"
    override val changeVideoButton = "নতুন প্রজেক্ট"
    override val addClipButton = "+ ক্লিপ যোগ"
    override val stepPick = "১. ভিডিও দিন"
    override val stepAutoEdit = "২. এডিট ও ইফেক্ট"
    override val stepFastRender = "৩. ব্যাকগ্রাউন্ড রেন্ডার"
    override val presetsSectionTitle = "অটো-এডিট প্রিসেট"
    override val presetNewsDocTitle = "নিউজ ও ডকুমেন্টারি অটো"
    override val presetNewsDocDesc = "অটো কর্নার লোগো ক্রপ • নয়েজ ক্লিন • মিরর • +৪% পিচ • ১.০৫x"
    override val presetAutoRemixTitle = "অটো রিমিক্স প্রো"
    override val presetAutoRemixDesc = "১.০৮x জুম • মিরর • ওয়ার্ম টোন • ১.০৫x স্পিড • +৪% পিচ"
    override val presetCartoon2DTitle = "2D কার্টুন স্টুডিও"
    override val presetCartoon2DDesc = "GPU সেল-শেডিং • ইঙ্ক আউটলাইন • ১.০৬x জুম • +৫% পিচ"
    override val presetReelsTitle = "রিলস / শর্টস ৯:১৬"
    override val presetReelsDesc = "৯:১৬ ক্রপ • ১.০৫x জুম • ভিভিড কালার • ১.০৬x স্পিড"
    override val presetTurboTitle = "সুপার ফাস্ট ৪৮০p"
    override val presetTurboDesc = "দ্রুততম হার্ডওয়্যার রেন্ডার • ১.০৬x জুম • মিরর • +২% পিচ"
    override val presetMuteVisualTitle = "মিউট ও ভিজ্যুয়াল"
    override val presetMuteVisualDesc = "অডিও রিমুভ • ১.১০x জুম • মিরর • কুল স্টুডিও"
    override val presetCustomTitle = "কাস্টম এডিট"
    override val presetCustomDesc = "নিজের মতো কার্টুন, ট্রিম, স্পিড ও কালার সেট করুন"
    override val previewWithEffects = "এডিট প্রিভিউ"
    override val originalPreview = "অরিজিনাল"
    override val fineTuneTitle = "বিস্তারিত এডিট কন্ট্রোল"
    override val visualStyleLabel = "ভিজ্যুয়াল স্টাইল (GPU শেডার)"
    override val styleNone = "সাধারণ"
    override val styleCartoon2D = "2D কার্টুন"
    override val styleAnimeCel = "অ্যানিমে"
    override val styleComicInk = "কমিক ইঙ্ক"
    override val edgeStrengthLabel = "কার্টুন আউটলাইন স্ট্রোক"
    override val vignetteLabel = "সিনেমা ভিগনেট"
    override val dynamicMotionLabel = "ডায়নামিক জুম মোশন"
    override val trimRangeLabel = "ক্লিপ ট্রিম (শুরু - শেষ)"
    override val zoomLabel = "স্মার্ট জুম / ক্রপ"
    override val mirrorLabel = "হরিজন্টাল মিরর (Flip)"
    override val tiltLabel = "মাইক্রো টিল্ট (Rotation)"
    override val speedLabel = "ক্লিপ স্পিড"
    override val pitchLabel = "অডিও পিচ শিফট"
    override val origAudioVolLabel = "মূল ভিডিও ভলিউম"
    override val aspectLabel = "ফ্রেম রেশিও"
    override val aspectOriginal = "অরিজিনাল"
    override val aspectVertical = "৯:১৬"
    override val aspectLandscape = "১৬:৯"
    override val aspectSquare = "১:১"
    override val colorGradeLabel = "কালার গ্রেডিং"
    override val gradeNatural = "ন্যাচারাল"
    override val gradeWarm = "ওয়ার্ম"
    override val gradeVivid = "ভিভিড"
    override val gradeCool = "কুল"
    override val gradeCrisp = "ক্রিস্প"
    override val audioModeLabel = "মূল অডিও মোড"
    override val audioPitchShift = "পিচ + স্পিড"
    override val audioMute = "মিউট (নো অডিও)"
    override val audioOriginal = "সাধারণ"
    override val overlayTextLabel = "ক্রিয়েটর ওয়াটারমার্ক (ঐচ্ছিক)"
    override val overlayTextPlaceholder = "যেমন: @MyChannel"
    override val renderQualityLabel = "এক্সপোর্ট ফরম্যাট / রেজোলিউশন"
    override val quality480p = "480p (সুপার ফাস্ট)"
    override val quality720p = "720p HD"
    override val quality1080p = "1080p Full HD"
    override val startAutoRender = "অটো এডিট ও রেন্ডার করুন"
    override val startManualRender = "প্রোজেক্ট এক্সপোর্ট ও রেন্ডার"
    override val renderingTitle = "ব্যাকগ্রাউন্ড রেন্ডারিং চলছে..."
    override val renderingSubtitle = "অন্য অ্যাপ চালালেও রেন্ডার চালু থাকবে"
    override val backgroundRenderHint = "নোটিফিকেশনে লাইভ % দেখা যাবে"
    override val cancelRender = "বাতিল করুন"
    override val renderSuccessTitle = "আউটপুট ভিডিও প্রস্তুত!"
    override val renderTimeLabel = "রেন্ডার সময়"
    override val outputSizeLabel = "ফাইল সাইজ"
    override val playOutput = "চালু করুন"
    override val saveToGallery = "গ্যালারিতে সেভ"
    override val savedToGalleryToast = "গ্যালারির Movies/ClipShift ফোল্ডারে সেভ হয়েছে"
    override val shareOutput = "শেয়ার"
    override val renderAnother = "নতুন রেন্ডার"
    override val renderErrorTitle = "রেন্ডার সম্পন্ন হয়নি"
    override val retryRender = "আবার চেষ্টা করুন"
    override val exportsTitle = "রেন্ডার করা ভিডিওসমূহ"
    override val exportsEmptyTitle = "এখনো কোনো ভিডিও রেন্ডার হয়নি"
    override val exportsEmptyDesc = "স্টুডিও ট্যাব থেকে ভিডিও সিলেক্ট করে অটো বা ম্যানুয়াল প্রো মোডে রেন্ডার করুন।"
    override val exportsCountSuffix = "টি ভিডিও"
    override val deleteConfirmTitle = "ভিডিও মুছে ফেলবেন?"
    override val deleteConfirmBody = "এটি অ্যাপের লোকাল স্টোরেজ থেকে আউটপুট ফাইলটি মুছে ফেলবে।"
    override val deleteAction = "মুছুন"
    override val cancelAction = "না"
    override val playerTitle = "আউটপুট প্লেয়ার"
    override val appliedEditsTitle = "প্রয়োগ করা এডিটসমূহ"
    override val metadataStrippedNote = "ক্লিন MP4 কন্টেইনার • ব্যাকগ্রাউন্ড হার্ডওয়্যার এক্সপোর্ট"
    override val timelineVideoTrack = "ভিডিও ট্র্যাক"
    override val timelineOverlayTrack = "ওভারলে / PiP"
    override val timelineAudioTrack1 = "অডিও ট্র্যাক ১ (মিউজিক)"
    override val timelineAudioTrack2 = "অডিও ট্র্যাক ২ (ভয়েস/লেয়ার)"
    override val splitAtPlayhead = "কাট (Split)"
    override val deleteClipBtn = "মুছুন"
    override val transitionTitle = "ক্লিপ ট্রানজিশন"
    override val transNone = "নেই"
    override val transFade = "ফেড ব্ল্যাক"
    override val transFlash = "হোয়াইট ফ্ল্যাশ"
    override val transZoom = "জুম কাট"
    override val transWipe = "স্লাইড ওয়াইপ"
    override val toolCutTrans = "কাট ও ট্রানজিশন"
    override val toolAudioMic = "অডিও ও মাইক"
    override val toolFxCartoon = "কার্টুন ও ইফেক্ট"
    override val toolTextAnim = "টেক্সট ও অ্যানিমেশন"
    override val toolBlurChroma = "ব্লার ও ক্রোমা"
    override val toolFormat = "রেশিও ও সেভ"
    override val addAudioTrack1 = "+ ট্র্যাক ১ অডিও"
    override val addAudioTrack2 = "+ ট্র্যাক ২ (ওপরের লেয়ার)"
    override val recordVoiceBtn = "ভয়েস রেকর্ড"
    override val stopRecordBtn = "রেকর্ড থামান ও যোগ করুন"
    override val dragAudioHint = "অডিও ব্লক ডানে-বামে ড্র্যাগ করে পজিশন বদলান বা লেয়ার সুইচ করুন"
    override val switchTrackBtn = "ট্র্যাক বদলান"
    override val clipVolumeLabel = "অডিও ভলিউম"
    override val addTextBtn = "টেক্সট যোগ করুন"
    override val textInputPlaceholder = "ভিডিওর টেক্সট লিখুন…"
    override val textAnimLabel = "টেক্সট অ্যানিমেশন"
    override val animStatic = "স্থির"
    override val animFade = "ফেড ইন"
    override val animPop = "পপ জুম"
    override val animSlide = "স্লাইড আপ"
    override val watermarkBlurTitle = "লোগো / ওয়াটারমার্ক ব্লার"
    override val blurEnableLabel = "ব্লার মাস্ক চালু করুন"
    override val blurPosXLabel = "ব্লার আনুভূমিক (X)"
    override val blurPosYLabel = "ব্লার উল্লম্ব (Y)"
    override val blurSizeLabel = "ব্লার বক্স সাইজ"
    override val blurStrengthLabel = "ব্লার গাঢ়তা"
    override val overlayVideoTitle = "ওভারলে ভিডিও ও ক্রোমা কি"
    override val pickOverlayVideoBtn = "+ ওভারলে ভিডিও দিন"
    override val removeOverlayBtn = "ওভারলে সরান"
    override val overlayScaleLabel = "ওভারলে সাইজ"
    override val chromaKeyLabel = "ক্রোমা কি (ব্যাকগ্রাউন্ড রিমুভ)"
    override val chromaColorGreen = "সবুজ (Green)"
    override val chromaColorBlue = "নীল (Blue)"
    override val chromaColorBlack = "কালো (Black)"
    override val chromaSimilarityLabel = "ক্রোমা সেন্সিটিভিটি"
    override val micPermissionDenied = "ভয়েস রেকর্ড করতে মাইক্রোফোন পারমিশন প্রয়োজন"
    override val speedCurveLabel = "স্পিড কার্ভ (স্লো-মো র‍্যাম্প)"
    override val curveConstant = "সাধারণ"
    override val curveHeroSlow = "হিরো স্লো-মো"
    override val curveRampIn = "ফাস্ট → স্লো"
    override val curveRampOut = "স্লো → ফাস্ট"
    override val curveBeatPulse = "বিট পালস"
    override val keyframeMotionTitle = "কী-ফ্রেম মোশন (প্যান / জুম ট্র্যাকিং)"
    override val motionNone = "স্থির"
    override val motionZoomIn = "জুম ইন"
    override val motionZoomOut = "জুম আউট"
    override val motionPanLR = "বাম → ডান"
    override val motionPanUD = "উপর → নিচ"
    override val motionCustom = "কাস্টম"
    override val motionStartZoom = "শুরু জুম"
    override val motionEndZoom = "শেষ জুম"
    override val audioDuckingLabel = "অটো অডিও ডাকিং (ভয়েসে মিউজিক কমবে)"
    override val audioDuckLevelLabel = "ডাকিং লেভেল (মিউজিক)"
    override val noiseReductionLabel = "নয়েজ রিডাকশন (মূল অডিও)"
    override val noiseStrengthLabel = "নয়েজ ফিল্টার মাত্রা"
    override val clipNoiseCleanLabel = "ক্লিপ নয়েজ ক্লিন"
    override val toolStickerPng = "স্টিকার/PNG"
    override val stickerSectionTitle = "কাস্টম PNG ও স্টুডিও স্টিকার"
    override val pickCustomPngBtn = "+ গ্যালারি থেকে PNG / লোগো দিন"
    override val builtinStickersLabel = "কুইক স্টুডিও স্টিকার"
    override val stickerScaleLabel = "স্টিকার সাইজ"
    override val stickerOpacityLabel = "স্বচ্ছতা (Opacity)"
    override val stickerDragHint = "প্রিভিউ স্ক্রিনে DRAG বক্স টেনে স্টিকারের পজিশন ঠিক করুন"
    override val autoCornerCropLabel = "অটো কর্নার লোগো ক্রপ (লোগো কাটবে)"
    override val cornerCropMarginLabel = "কর্নার ক্রপ মার্জিন"
    override val autoCornerLogoDetectedToast = "ভিডিওর কোণায় লোগো শনাক্ত হয়েছে — অটো ক্রপ চালু!"
    override val autoBgRemoveLabel = "অটো ব্যাকগ্রাউন্ড রিমুভ (অফলাইন)"
    override val bgModeNone = "স্বাভাবিক"
    override val bgModeStudioBlur = "স্টুডিও ব্লার"
    override val bgModeDarkStudio = "ডার্ক স্টুডিও"
    override val bgModeGreenScreen = "গ্রিন স্ক্রিন"
    override val overlayAutoBgLabel = "অটো ব্যাকগ্রাউন্ড রিমুভ (PiP কাটআউট)"
    override val sfxSectionTitle = "সাউন্ড ইফেক্টস (SFX & অনলাইন)"
    override val openOnlineSfxBtn = "+ অনলাইন SFX প্যাক"
    override val sfxNewsAlert = "নিউজ অ্যালার্ট"
    override val sfxWhoosh = "হুশ (Whoosh)"
    override val sfxPopClick = "পপ ক্লিক"
    override val sfxShutter = "ক্যামেরা শাটার"
    override val sfxBassHit = "বেস হিট"
    override val sfxRiser = "রাইজার সুইশ"
    override val onlineGifSectionBtn = "+ অনলাইন স্টিকার ও GIF প্যাক"
    override val onlineGifTitle = "অনলাইন স্টিকার ও অ্যানিমেটেড GIF"
    override val onlineSfxTitle = "অনলাইন সাউন্ড ইফেক্টস প্যাক"
    override val searchOnlineHint = "খুঁজুন (যেমন: news, arrow, whoosh)…"
    override val catAll = "সব"
    override val catNews = "নিউজ"
    override val catReaction = "রিঅ্যাকশন"
    override val catArrows = "তীর/চিহ্ন"
    override val loadingPack = "লোড হচ্ছে…"
    override val emptyOnlineResults = "কোনো আইটেম পাওয়া যায়নি"
    override val retryPackLoad = "আবার চেষ্টা করুন"
    override val assetAddedToast = "টাইমলাইনে যোগ হয়েছে"
    override val defaultLogoTitle = "ডিফল্ট চ্যানেল লোগো (স্থায়ী)"
    override val setDefaultLogoBtn = "লোগো সেট / বদলান"
    override val applyDefaultLogoBtn = "এখনই যোগ করুন"
    override val clearDefaultLogoBtn = "লোগো মুছুন"
    override val autoApplyLogoLabel = "প্রতি ভিডিওতে অটো লোগো বসবে"
    override val cornerTopRight = "উপর-ডান"
    override val cornerTopLeft = "উপর-বাম"
    override val cornerBottomRight = "নিচ-ডান"
    override val cornerBottomLeft = "নিচ-বাম"
    override val defaultLogoSavedToast = "ডিফল্ট চ্যানেল লোগো সেভ হয়েছে!"
    override val motionKenBurns = "কেন-বার্নস ডকু"
    override val motionStartPanX = "শুরু প্যান X"
    override val motionEndPanX = "শেষ প্যান X"
    override val overlayMotionLabel = "স্টিকার / লোগো কী-ফ্রেম অ্যানিমেশন"
    override val overlayAnimNone = "স্থির"
    override val overlayAnimPulse = "পালস"
    override val overlayAnimFloat = "ফ্লোট"
    override val overlayAnimSlide = "স্লাইড ইন"
    override val overlayAnimBounce = "পপ বাউন্স"
    override val newProjectDropdown = "নতুন প্রজেক্ট"
    override val nextButton = "Next"
    override val toggleEffectPreview = "ইফেক্ট প্রিভিউ"
    override val proToolAudio = "Audio"
    override val proToolText = "Text"
    override val proToolVoice = "Voice"
    override val proToolOverlay = "Overlay"
    override val proToolCutout = "Cutout"
    override val proToolFilters = "Filters"
    override val proToolEffects = "Effects"
    override val proToolAdjust = "Adjust"
    override val proToolSticker = "Sticker"
    override val proToolSfx = "Sound FX"
    override val proToolPresets = "Presets"
    override val proToolBlur = "Blur"
    override val proToolFormat = "Format"
    override val proToolSplit = "Split"
    override val proToolVolume = "Volume"
    override val proToolFadeDuck = "Ducking"
    override val proToolNoiseClean = "Clean"
    override val proToolTrackSwitch = "Track"
    override val proToolCopy = "Copy"
    override val proToolDelete = "Delete"
    override val proToolSpeed = "Speed"
    override val proToolTrim = "Trim"
    override val proToolTransition = "Trans"
    override val closeProjectConfirmTitle = "প্রজেক্ট থেকে বের হবেন?"
    override val closeProjectConfirmBody = "এডিটিং স্ক্রিন বন্ধ করে হোম স্ক্রিনে ফিরে যাবেন? বর্তমান প্রজেক্ট পরিবর্তন মুছে যাবে।"
    override val closeProjectStayBtn = "এডিটে থাকুন"
    override val closeProjectLeaveBtn = "হোমে যান"
    override val pressBackAgainToExit = "অ্যাপ থেকে বের হতে আবার ব্যাক চাপুন"
    override val doneBtnLabel = "সম্পন্ন"
    override val proToolOpacity = "Opacity"
    override val proToolReplace = "Replace"
    override val proToolFlip = "Flip"
    override val overlayVolumeLabel = "ওভারলে অডিও ভলিউম"
    override val overlayMuteLabel = "ওভারলে মিউট"
    override val overlayDuckingLabel = "ওভারলে অডিও ডাকিং (ব্যাকগ্রাউন্ড ও মিউজিক কমবে)"
    override val overlayDuckLevelLabel = "ব্যাকগ্রাউন্ড ডাকিং মাত্রা"
    override val overlayOpacityLabel = "ওভারলে স্বচ্ছতা (Opacity)"
    override val overlaySpeedLabel = "ওভারলে স্পিড"
    override val overlayTrimLabel = "ওভারলে ট্রিম (শুরু - শেষ)"
    override val overlayDragHint = "প্রিভিউতে হলুদ বক্স টেনে ওভারলে সরান ও রিসাইজ করুন"
}

object EnglishStrings : UiStrings {
    override val appTitle = "ClipShift"
    override val offlineBadge = "OFFLINE PRO"
    override val navStudio = "Studio"
    override val navExports = "Exports"
    override val modeAuto = "Auto Edit"
    override val modeManual = "Manual Pro"
    override val heroTitle = "1-Tap Auto Remix or Full Manual Pro Timeline"
    override val heroSubtitle = "Pick any video — 2D cartoon cel-shading, multi-cut splits, transitions, layered audio tracks, voiceover mic, logo blur & chroma key work 100% offline."
    override val selectVideoButton = "Select Video"
    override val changeVideoButton = "New Project"
    override val addClipButton = "+ Add Clip"
    override val stepPick = "1. Pick Video"
    override val stepAutoEdit = "2. Edit & FX"
    override val stepFastRender = "3. BG Render"
    override val presetsSectionTitle = "Auto-Edit Presets"
    override val presetNewsDocTitle = "News & Documentary Auto"
    override val presetNewsDocDesc = "Auto Corner Crop • Noise Clean • Mirror • +4% Pitch • 1.05x"
    override val presetAutoRemixTitle = "Auto Remix Pro"
    override val presetAutoRemixDesc = "1.08x Zoom • Mirror • Warm Tone • 1.05x Speed • +4% Pitch"
    override val presetCartoon2DTitle = "2D Cartoon Studio"
    override val presetCartoon2DDesc = "GPU Cel-Shading • Ink Outlines • 1.06x Zoom • +5% Pitch"
    override val presetReelsTitle = "Reels / Shorts 9:16"
    override val presetReelsDesc = "9:16 Crop • 1.05x Zoom • Vivid Grade • 1.06x Speed"
    override val presetTurboTitle = "Turbo Fast 480p"
    override val presetTurboDesc = "Fastest HW Encode • 1.06x Zoom • Mirror • +2% Pitch"
    override val presetMuteVisualTitle = "Mute & Visual"
    override val presetMuteVisualDesc = "Strip Audio • 1.10x Zoom • Mirror • Cool Studio"
    override val presetCustomTitle = "Custom Studio"
    override val presetCustomDesc = "Tune cartoon shader, trim, speed, pitch & color"
    override val previewWithEffects = "Effect Preview"
    override val originalPreview = "Original"
    override val fineTuneTitle = "Fine-Tune Controls"
    override val visualStyleLabel = "Visual Style (GPU Shader)"
    override val styleNone = "Normal"
    override val styleCartoon2D = "2D Cartoon"
    override val styleAnimeCel = "Anime Cel"
    override val styleComicInk = "Comic Ink"
    override val edgeStrengthLabel = "Cartoon Ink Outline"
    override val vignetteLabel = "Studio Vignette"
    override val dynamicMotionLabel = "Dynamic Zoom Motion"
    override val trimRangeLabel = "Clip Trim (Start - End)"
    override val zoomLabel = "Smart Zoom / Crop"
    override val mirrorLabel = "Horizontal Mirror"
    override val tiltLabel = "Micro Tilt (Degrees)"
    override val speedLabel = "Clip Speed"
    override val pitchLabel = "Audio Pitch Shift"
    override val origAudioVolLabel = "Original Video Volume"
    override val aspectLabel = "Frame Aspect"
    override val aspectOriginal = "Original"
    override val aspectVertical = "9:16"
    override val aspectLandscape = "16:9"
    override val aspectSquare = "1:1"
    override val colorGradeLabel = "Color Grade"
    override val gradeNatural = "Natural"
    override val gradeWarm = "Warm"
    override val gradeVivid = "Vivid"
    override val gradeCool = "Cool"
    override val gradeCrisp = "Crisp"
    override val audioModeLabel = "Main Audio Mode"
    override val audioPitchShift = "Pitch + Speed"
    override val audioMute = "Mute Audio"
    override val audioOriginal = "Keep Pitch"
    override val overlayTextLabel = "Creator Badge (Optional)"
    override val overlayTextPlaceholder = "e.g. @MyChannel"
    override val renderQualityLabel = "Export Format / Resolution"
    override val quality480p = "480p (Fastest)"
    override val quality720p = "720p HD"
    override val quality1080p = "1080p Full HD"
    override val startAutoRender = "Auto Edit & Render"
    override val startManualRender = "Export & Render Project"
    override val renderingTitle = "Background Rendering..."
    override val renderingSubtitle = "Keeps rendering even while using other apps"
    override val backgroundRenderHint = "Live % shown in status notification"
    override val cancelRender = "Cancel"
    override val renderSuccessTitle = "Render Complete!"
    override val renderTimeLabel = "Render Time"
    override val outputSizeLabel = "Output Size"
    override val playOutput = "Play Output"
    override val saveToGallery = "Save to Gallery"
    override val savedToGalleryToast = "Saved to Movies/ClipShift"
    override val shareOutput = "Share"
    override val renderAnother = "New Render"
    override val renderErrorTitle = "Render Failed"
    override val retryRender = "Retry"
    override val exportsTitle = "Exported Clips"
    override val exportsEmptyTitle = "No rendered clips yet"
    override val exportsEmptyDesc = "Pick any video in Studio to edit in Auto or Manual Pro mode."
    override val exportsCountSuffix = "clips"
    override val deleteConfirmTitle = "Delete exported clip?"
    override val deleteConfirmBody = "This removes the rendered MP4 file from local app storage."
    override val deleteAction = "Delete"
    override val cancelAction = "Cancel"
    override val playerTitle = "Output Player"
    override val appliedEditsTitle = "Applied Edits"
    override val metadataStrippedNote = "Clean MP4 container • Hardware background export"
    override val timelineVideoTrack = "Video Track"
    override val timelineOverlayTrack = "Overlay / PiP"
    override val timelineAudioTrack1 = "Audio Track 1 (Music)"
    override val timelineAudioTrack2 = "Audio Track 2 (Voice/Layer)"
    override val splitAtPlayhead = "Split"
    override val deleteClipBtn = "Delete"
    override val transitionTitle = "Clip Transition"
    override val transNone = "None"
    override val transFade = "Fade Black"
    override val transFlash = "White Flash"
    override val transZoom = "Zoom Cut"
    override val transWipe = "Slide Wipe"
    override val toolCutTrans = "Cut & Trans"
    override val toolAudioMic = "Audio & Mic"
    override val toolFxCartoon = "Cartoon & FX"
    override val toolTextAnim = "Text & Anim"
    override val toolBlurChroma = "Blur & Chroma"
    override val toolFormat = "Ratio & Save"
    override val addAudioTrack1 = "+ Track 1 Audio"
    override val addAudioTrack2 = "+ Track 2 (Layered)"
    override val recordVoiceBtn = "Record Voice"
    override val stopRecordBtn = "Stop & Add Voice"
    override val dragAudioHint = "Drag audio blocks horizontally to position side-by-side or layered"
    override val switchTrackBtn = "Switch Track"
    override val clipVolumeLabel = "Clip Volume"
    override val addTextBtn = "Add Text"
    override val textInputPlaceholder = "Enter overlay text…"
    override val textAnimLabel = "Text Animation"
    override val animStatic = "Static"
    override val animFade = "Fade In"
    override val animPop = "Pop Zoom"
    override val animSlide = "Slide Up"
    override val watermarkBlurTitle = "Logo / Watermark Blur"
    override val blurEnableLabel = "Enable Blur Mask"
    override val blurPosXLabel = "Blur Horizontal (X)"
    override val blurPosYLabel = "Blur Vertical (Y)"
    override val blurSizeLabel = "Blur Box Size"
    override val blurStrengthLabel = "Blur Intensity"
    override val overlayVideoTitle = "Overlay Video & Chroma Key"
    override val pickOverlayVideoBtn = "+ Pick Overlay Video"
    override val removeOverlayBtn = "Remove Overlay"
    override val overlayScaleLabel = "Overlay Size"
    override val chromaKeyLabel = "Chroma Key (Remove Background)"
    override val chromaColorGreen = "Green"
    override val chromaColorBlue = "Blue"
    override val chromaColorBlack = "Black"
    override val chromaSimilarityLabel = "Chroma Sensitivity"
    override val micPermissionDenied = "Microphone permission is required to record voiceover"
    override val speedCurveLabel = "Speed Curve (Slow-Mo Ramp)"
    override val curveConstant = "Constant"
    override val curveHeroSlow = "Hero Slow-Mo"
    override val curveRampIn = "Fast → Slow"
    override val curveRampOut = "Slow → Fast"
    override val curveBeatPulse = "Beat Pulse"
    override val keyframeMotionTitle = "Keyframe Motion (Pan / Zoom)"
    override val motionNone = "Static"
    override val motionZoomIn = "Zoom In"
    override val motionZoomOut = "Zoom Out"
    override val motionPanLR = "Pan L → R"
    override val motionPanUD = "Pan Up → Dn"
    override val motionCustom = "Custom"
    override val motionStartZoom = "Start Zoom"
    override val motionEndZoom = "End Zoom"
    override val audioDuckingLabel = "Auto Audio Ducking (Lower Music on Voice)"
    override val audioDuckLevelLabel = "Music Duck Level"
    override val noiseReductionLabel = "Noise Reduction (Main Audio)"
    override val noiseStrengthLabel = "Noise Filter Strength"
    override val clipNoiseCleanLabel = "Clean Clip Noise"
    override val toolStickerPng = "Sticker/PNG"
    override val stickerSectionTitle = "Custom PNG & Studio Stickers"
    override val pickCustomPngBtn = "+ Pick PNG / Logo"
    override val builtinStickersLabel = "Quick Studio Stickers"
    override val stickerScaleLabel = "Sticker Size"
    override val stickerOpacityLabel = "Opacity"
    override val stickerDragHint = "Drag the green DRAG box on preview to move the sticker"
    override val autoCornerCropLabel = "Auto Corner-Logo Crop"
    override val cornerCropMarginLabel = "Corner Crop Margin"
    override val autoCornerLogoDetectedToast = "Corner logo detected — Auto Crop enabled!"
    override val autoBgRemoveLabel = "Auto Background Remove (Offline)"
    override val bgModeNone = "Off"
    override val bgModeStudioBlur = "Studio Blur"
    override val bgModeDarkStudio = "Dark Studio"
    override val bgModeGreenScreen = "Green BG"
    override val overlayAutoBgLabel = "Auto Background Remove (PiP Cutout)"
    override val sfxSectionTitle = "Sound Effects (SFX & Online)"
    override val openOnlineSfxBtn = "+ Online SFX Pack"
    override val sfxNewsAlert = "News Alert"
    override val sfxWhoosh = "Whoosh"
    override val sfxPopClick = "Pop Click"
    override val sfxShutter = "Shutter"
    override val sfxBassHit = "Bass Hit"
    override val sfxRiser = "Riser Swish"
    override val onlineGifSectionBtn = "+ Online GIF & Sticker Pack"
    override val onlineGifTitle = "Online GIF & Sticker Packs"
    override val onlineSfxTitle = "Online Sound Effects Pack"
    override val searchOnlineHint = "Search (e.g. news, arrow, whoosh)…"
    override val catAll = "All"
    override val catNews = "News"
    override val catReaction = "Reactions"
    override val catArrows = "Pointers"
    override val loadingPack = "Loading pack…"
    override val emptyOnlineResults = "No matching items found"
    override val retryPackLoad = "Retry"
    override val assetAddedToast = "Added to timeline"
    override val defaultLogoTitle = "Default Channel Logo (Saved)"
    override val setDefaultLogoBtn = "Set / Change Logo"
    override val applyDefaultLogoBtn = "Apply to Video"
    override val clearDefaultLogoBtn = "Clear Logo"
    override val autoApplyLogoLabel = "Auto-apply on every new video"
    override val cornerTopRight = "Top-Right"
    override val cornerTopLeft = "Top-Left"
    override val cornerBottomRight = "Bot-Right"
    override val cornerBottomLeft = "Bot-Left"
    override val defaultLogoSavedToast = "Default channel logo saved!"
    override val motionKenBurns = "Ken Burns Doc"
    override val motionStartPanX = "Start Pan X"
    override val motionEndPanX = "End Pan X"
    override val overlayMotionLabel = "Sticker / Logo Keyframe Anim"
    override val overlayAnimNone = "Static"
    override val overlayAnimPulse = "Pulse"
    override val overlayAnimFloat = "Float"
    override val overlayAnimSlide = "Slide In"
    override val overlayAnimBounce = "Bounce"
    override val newProjectDropdown = "New project"
    override val nextButton = "Next"
    override val toggleEffectPreview = "Effect Preview"
    override val proToolAudio = "Audio"
    override val proToolText = "Text"
    override val proToolVoice = "Voice"
    override val proToolOverlay = "Overlay"
    override val proToolCutout = "Cutout"
    override val proToolFilters = "Filters"
    override val proToolEffects = "Effects"
    override val proToolAdjust = "Adjust"
    override val proToolSticker = "Sticker"
    override val proToolSfx = "Sound FX"
    override val proToolPresets = "Presets"
    override val proToolBlur = "Blur"
    override val proToolFormat = "Format"
    override val proToolSplit = "Split"
    override val proToolVolume = "Volume"
    override val proToolFadeDuck = "Ducking"
    override val proToolNoiseClean = "Clean"
    override val proToolTrackSwitch = "Track"
    override val proToolCopy = "Copy"
    override val proToolDelete = "Delete"
    override val proToolSpeed = "Speed"
    override val proToolTrim = "Trim"
    override val proToolTransition = "Trans"
    override val closeProjectConfirmTitle = "Close current project?"
    override val closeProjectConfirmBody = "Return to the Studio Home screen? Unexported timeline edits in this project will be cleared."
    override val closeProjectStayBtn = "Keep Editing"
    override val closeProjectLeaveBtn = "Back to Home"
    override val pressBackAgainToExit = "Press back again to exit"
    override val doneBtnLabel = "Done"
    override val proToolOpacity = "Opacity"
    override val proToolReplace = "Replace"
    override val proToolFlip = "Flip"
    override val overlayVolumeLabel = "Overlay Audio Volume"
    override val overlayMuteLabel = "Mute Overlay"
    override val overlayDuckingLabel = "Overlay Audio Ducking (Lower Main & Music)"
    override val overlayDuckLevelLabel = "Background Duck Level"
    override val overlayOpacityLabel = "Overlay Opacity"
    override val overlaySpeedLabel = "Overlay Speed"
    override val overlayTrimLabel = "Overlay Trim (Start - End)"
    override val overlayDragHint = "Drag yellow box on preview to move & resize overlay"
}

fun stringsFor(language: AppLanguage): UiStrings =
    when (language) {
        AppLanguage.BENGALI -> BengaliStrings
        AppLanguage.ENGLISH -> EnglishStrings
    }
