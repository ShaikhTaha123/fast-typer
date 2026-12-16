package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.game.UiStrings
import com.example.ui.components.AnimatedIconButton
import com.example.ui.components.interactiveBounceClickable
import com.example.ui.theme.CardShadow
import com.example.ui.theme.CardWhite
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.PrimaryYellow
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextOnBlue
import kotlinx.coroutines.launch

object DeveloperIdentity {
    const val NAME = "Shaikh Taha"
    const val HANDLE = "@imtaha.0"
    const val PHOTO_URL = "https://liberal-red-6j6lswjm.edgeone.dev/"
    const val GITHUB_URL = "https://github.com/ShaikhTaha123"
    const val INSTAGRAM_URL = "https://www.instagram.com/imtaha.0/"
    const val LINKEDIN_URL = "https://www.linkedin.com/in/imshaikhtaha/"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeveloperProfileScreen(
    strings: UiStrings,
    onButtonTap: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    // Spread reveal animation expanding cleanly from the top-right 'Dev' pill position
    val spreadScale = remember { Animatable(0.84f) }
    val spreadAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch {
            spreadScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            spreadAlpha.animateTo(1f, animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing))
        }
    }

    val haloTransition = rememberInfiniteTransition(label = "dev_avatar_halo")
    val haloAngle by haloTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo_rotation"
    )

    fun openExternalUrl(url: String) {
        onButtonTap()
        runCatching {
            uriHandler.openUri(url)
        }.onFailure {
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    fun shareDeveloperProfile() {
        onButtonTap()
        val shareText = buildString {
            appendLine("${DeveloperIdentity.NAME} (${DeveloperIdentity.HANDLE})")
            appendLine(strings.devRoleSubtitle)
            appendLine()
            appendLine("GitHub: ${DeveloperIdentity.GITHUB_URL}")
            appendLine("Instagram: ${DeveloperIdentity.INSTAGRAM_URL}")
            appendLine("LinkedIn: ${DeveloperIdentity.LINKEDIN_URL}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${DeveloperIdentity.NAME} · Linktree")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, strings.devShareBioDesc))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = spreadScale.value
                scaleY = spreadScale.value
                alpha = spreadAlpha.value
                transformOrigin = TransformOrigin(0.92f, 0.06f)
            }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("developer_profile_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Navigation Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            AnimatedIconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("dev_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = strings.backDesc,
                    tint = TextOnBlue,
                    modifier = Modifier.size(26.dp)
                )
            }

            AnimatedIconButton(
                onClick = ::shareDeveloperProfile,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("dev_share_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = strings.devShareBioDesc,
                    tint = TextOnBlue,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Linktree Hero Avatar with Animated Neon Gradient Ring
        Box(
            modifier = Modifier.size(124.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = haloAngle }
            ) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            PrimaryYellow,
                            Color(0xFFF64F59),
                            Color(0xFFC471ED),
                            Color(0xFF12C2E9),
                            PrimaryYellow
                        )
                    ),
                    radius = size.minDimension / 2f - 2.dp.toPx(),
                    style = Stroke(width = 4.dp.toPx())
                )
            }

            Box(
                modifier = Modifier
                    .size(110.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF111B33))
                    .border(2.5.dp, Color.White.copy(alpha = 0.90f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(DeveloperIdentity.PHOTO_URL)
                        .crossfade(true)
                        .build(),
                    contentDescription = DeveloperIdentity.NAME,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    loading = {
                        Image(
                            painter = painterResource(id = R.drawable.dev_profile_photo),
                            contentDescription = DeveloperIdentity.NAME,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    },
                    error = {
                        Image(
                            painter = painterResource(id = R.drawable.dev_profile_photo),
                            contentDescription = DeveloperIdentity.NAME,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 6.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(PrimaryYellow)
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = TextDark,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = DeveloperIdentity.NAME,
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            color = TextOnBlue,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = strings.devRoleSubtitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryYellow,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Vibe Coding Tags Row
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VibeBadgePill(icon = Icons.Rounded.AutoAwesome, text = "Vibe Coding")
            VibeBadgePill(icon = Icons.Rounded.Bolt, text = "AI-First Speed")
            VibeBadgePill(icon = Icons.Rounded.Code, text = "Kotlin & Compose")
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Linktree Bio Card
        val bioShape = RoundedCornerShape(20.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(bioShape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.20f),
                            Color(0xFF0A162E).copy(alpha = 0.28f)
                        )
                    )
                )
                .border(1.2.dp, Color.White.copy(alpha = 0.30f), bioShape)
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Text(
                text = strings.devBioText,
                style = MaterialTheme.typography.bodyMedium,
                color = TextOnBlue.copy(alpha = 0.96f),
                textAlign = TextAlign.Center,
                lineHeight = 21.sp
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Linktree-Style Full-Width Platform Link Stack
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LinktreePlatformCard(
                title = "GitHub",
                subtitle = strings.devGithubSubtitle,
                accentColor = Color(0xFF181717),
                iconContent = {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = "GitHub",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                },
                onClick = { openExternalUrl(DeveloperIdentity.GITHUB_URL) },
                modifier = Modifier.testTag("dev_link_github")
            )

            LinktreePlatformCard(
                title = "Instagram",
                subtitle = strings.devInstagramSubtitle,
                accentBrush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFF58529),
                        Color(0xFFDD2A7B),
                        Color(0xFF8134AF),
                        Color(0xFF515BD4)
                    )
                ),
                iconContent = {
                    InstagramGlyph(modifier = Modifier.size(24.dp))
                },
                onClick = { openExternalUrl(DeveloperIdentity.INSTAGRAM_URL) },
                modifier = Modifier.testTag("dev_link_instagram")
            )

            LinktreePlatformCard(
                title = "LinkedIn",
                subtitle = strings.devLinkedinSubtitle,
                accentColor = Color(0xFF0A66C2),
                iconContent = {
                    Text(
                        text = "in",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        color = Color.White
                    )
                },
                onClick = { openExternalUrl(DeveloperIdentity.LINKEDIN_URL) },
                modifier = Modifier.testTag("dev_link_linkedin")
            )
        }

        Spacer(modifier = Modifier.height(26.dp))

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.22f)
        ) {
            Text(
                text = strings.devVibeFooter,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun VibeBadgePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xFF0F172A).copy(alpha = 0.36f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PrimaryYellow,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun LinktreePlatformCard(
    title: String,
    subtitle: String,
    accentColor: Color = Color.Unspecified,
    accentBrush: Brush? = null,
    iconContent: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .interactiveBounceClickable(
                hoverScale = 1.028f,
                pressScale = 0.95f,
                hoverLiftDp = -2.5f,
                onClick = onClick
            )
    ) {
        // Depth shadow beneath the Linktree pill card
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { translationY = 5.dp.toPx() }
                .clip(cardShape)
                .background(CardShadow)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(CardWhite)
                .border(1.5.dp, Color.White.copy(alpha = 0.85f), cardShape)
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .then(
                        if (accentBrush != null) {
                            Modifier.background(accentBrush)
                        } else {
                            Modifier.background(accentColor)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                iconContent()
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = TextDark.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF1F5F9)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = title,
                    tint = TextDark.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun InstagramGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 2.1.dp.toPx()
        val inset = stroke
        val corner = size.minDimension * 0.28f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2f, size.height - inset * 2f),
            cornerRadius = CornerRadius(corner, corner),
            style = Stroke(width = stroke)
        )
        drawCircle(
            color = Color.White,
            radius = size.minDimension * 0.22f,
            center = Offset(size.width / 2f, size.height / 2f),
            style = Stroke(width = stroke)
        )
        drawCircle(
            color = Color.White,
            radius = size.minDimension * 0.065f,
            center = Offset(size.width * 0.73f, size.height * 0.27f)
        )
    }
}
