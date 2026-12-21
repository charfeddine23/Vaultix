package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalPowerSavingMode
import com.example.ui.theme.LocalReduceMotionEnabled
import com.example.viewmodel.SavedAuthAccount

@Composable
internal fun WelcomeHeroStage(
    isArabic: Boolean,
    isDarkTheme: Boolean,
    font: FontFamily,
    palette: AuraAuthPalette,
    savedAccount: SavedAuthAccount?,
    errorMessage: String?,
    onToggleLanguage: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onGetStarted: () -> Unit,
    onContinueSignedInGoogle: () -> Unit,
    onGoogleSignOut: () -> Unit
) {
    val driftPhase: Float = if (LocalReduceMotionEnabled.current || LocalPowerSavingMode.current) {
        0.5f
    } else {
        val infinite = rememberInfiniteTransition(label = "hero_glow")
        val phase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(5200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hero_glow_phase"
        )
        phase
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.heroTop, palette.heroMid, palette.heroBottom)
                )
            )
    ) {
        // High-definition studio-restored Hero Portrait Layer with seamless top/bottom feathering
        val heroRes = LocalContext.current.resources
        val heroBitmap = remember(heroRes) {
            ImageBitmap.imageResource(heroRes, R.drawable.img_auth_hero_hd_1796748959815)
        }
        val heroPainter = remember(heroBitmap) {
            BitmapPainter(heroBitmap, filterQuality = FilterQuality.High)
        }
        Image(
            painter = heroPainter,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 96.dp, bottom = 52.dp)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.14f to Color.Black,
                            0.84f to Color.Black,
                            1.0f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
        )

        // Seamless indigo atmospheric gradient blending top headline & bottom CTA
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to palette.heroTop,
                    0.24f to palette.heroTop.copy(alpha = 0.85f),
                    0.40f to palette.heroMid.copy(alpha = 0.14f),
                    0.76f to Color.Transparent,
                    0.90f to palette.heroBottom.copy(alpha = 0.68f),
                    1.0f to palette.heroBottom.copy(alpha = 0.96f)
                )
            )
            // Soft luminous violet spotlight
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF7B5CFF).copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * (0.4f + driftPhase * 0.2f), size.height * 0.18f),
                    radius = size.maxDimension * 0.55f
                ),
                center = Offset(size.width * (0.4f + driftPhase * 0.2f), size.height * 0.18f),
                radius = size.maxDimension * 0.55f
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
        val heroAvailableHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = heroAvailableHeight)
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            // Top Utility Bar (Theme toggle + Centered Brand + Language toggle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .clickable(onClick = onToggleTheme)
                        .testTag("auth_theme_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Rounded.WbSunny else Icons.Rounded.DarkMode,
                        contentDescription = if (isDarkTheme) {
                            if (isArabic) "التبديل إلى الوضع الفاتح" else "Switch to Light Mode"
                        } else {
                            if (isArabic) "التبديل إلى الوضع الداكن" else "Switch to Dark Mode"
                        },
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }

                AuraBrandWordmark(font = font, iconSize = 26.dp, textSizeSp = 22f)

                Row(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .clickable { onToggleLanguage(if (isArabic) "en" else "ar") }
                        .padding(horizontal = 13.dp, vertical = 8.dp)
                        .testTag("auth_lang_toggle"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isArabic) "EN" else "عربي",
                        color = Color.White,
                        fontFamily = font,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (heroAvailableHeight < 520.dp) 18.dp else 28.dp))

            Text(
                text = if (isArabic) {
                    "أدوات حديثة\nلماليتك الذكية"
                } else {
                    "Modern Tools\nfor Modern Finance"
                },
                color = Color.White,
                fontFamily = font,
                fontSize = if (isArabic) 31.sp else 34.sp,
                lineHeight = if (isArabic) 40.sp else 40.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                letterSpacing = if (isArabic) 0.sp else (-0.6).sp,
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .padding(horizontal = 8.dp)
            )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

            if (savedAccount != null) {
                SignedInQuickBannerHero(
                    isArabic = isArabic,
                    font = font,
                    savedAccount = savedAccount,
                    onContinue = onContinueSignedInGoogle,
                    onSignOut = onGoogleSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .padding(bottom = 14.dp)
                )
            }

            AuthInlineBanner(
                message = errorMessage,
                isError = true,
                font = font,
                palette = palette,
                testTag = "auth_welcome_error",
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .padding(bottom = 12.dp)
            )

            // Bottom CTA Row: Wide white "Get Started" pill + Circular frosted Arrow button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onGetStarted,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF0E101A)
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("auth_welcome_login_button")
                ) {
                    Text(
                        text = if (isArabic) "ابدأ الآن" else "Get Started",
                        color = Color(0xFF0E101A),
                        fontFamily = font,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .clickable(onClick = onGetStarted)
                        .testTag("auth_welcome_register_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = if (isArabic) "متابعة" else "Continue",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            }
        }
        }
    }
}

@Composable
internal fun SheetAuthStage(
    pageMode: AuthPageMode,
    isArabic: Boolean,
    isDarkTheme: Boolean,
    font: FontFamily,
    palette: AuraAuthPalette,
    isLoading: Boolean,
    reduceMotion: Boolean,
    onBackToWelcome: () -> Unit,
    onToggleLanguage: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onNavigate: (AuthPageMode) -> Unit,
    content: @Composable (AuthPageMode) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val totalHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(palette.heroTop, palette.heroMid)
                    )
                )
        ) {
            // Top Indigo Header Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .clickable(enabled = !isLoading) {
                                if (pageMode == AuthPageMode.LOGIN) {
                                    onBackToWelcome()
                                } else {
                                    onNavigate(AuthPageMode.LOGIN)
                                }
                            }
                            .testTag("auth_back_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isArabic) "رجوع" else "Back",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                .clickable(onClick = onToggleTheme)
                                .testTag("auth_theme_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Rounded.WbSunny else Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                .clickable { onToggleLanguage(if (isArabic) "en" else "ar") }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("auth_lang_toggle"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isArabic) "EN" else "عربي",
                                color = Color.White,
                                fontFamily = font,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                AuraBrandWordmark(font = font, iconSize = 28.dp, textSizeSp = 24f)
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Large Rounded White Sheet Container filling the rest of the viewport
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = palette.sheetBg,
                shadowElevation = 24.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .imePadding(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 500.dp)
                            .heightIn(min = (totalHeight - 160.dp).coerceAtLeast(360.dp))
                            .padding(horizontal = 24.dp, vertical = 28.dp)
                    ) {
                        AnimatedContent(
                            targetState = pageMode,
                            transitionSpec = {
                                if (reduceMotion) {
                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                } else {
                                    val forward = targetState.ordinal >= initialState.ordinal
                                    (fadeIn(tween(160, delayMillis = 80, easing = FastOutSlowInEasing)) +
                                        slideInHorizontally(tween(180, delayMillis = 80, easing = FastOutSlowInEasing)) { w ->
                                            if (forward) w / 12 else -w / 12
                                        }).togetherWith(
                                        fadeOut(tween(80, easing = FastOutSlowInEasing))
                                    )
                                }
                            },
                            label = "auth_sheet_mode"
                        ) { mode ->
                            content(mode)
                        }
                    }
                }
            }
        }
    }
}
