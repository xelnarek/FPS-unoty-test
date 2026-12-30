package com.example.ember.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ember.model.HudSnapshot
import com.example.ui.theme.AbyssVoid
import com.example.ui.theme.BellAmethystBright
import com.example.ui.theme.BoneText
import com.example.ui.theme.EmberCopper
import com.example.ui.theme.EmberGold
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ThreatCrimson
import kotlin.math.sin

import com.example.ember.model.PlayerClass

object EmberArt {
    val introEclipse: Int = R.drawable.img_intro_eclipse_1798644534917
    val arenaCathedral: Int = R.drawable.img_arena_cathedral_1798644535282
    val bossLeviathan: Int = R.drawable.img_boss_leviathan_1798644536231
    val menuAltar: Int = R.drawable.img_menu_altar_1798644534977

    val classWanderer: Int = R.drawable.img_class_wanderer_1798660729275
    val classLancer: Int = R.drawable.img_class_lancer_1798660729352
    val classReaper: Int = R.drawable.img_class_reaper_1798660729667
    val classCantor: Int = R.drawable.img_class_cantor_1798660729629
    val classPenitent: Int = R.drawable.img_class_penitent_1798660729723

    fun classPortrait(pc: PlayerClass): Int = when (pc) {
        PlayerClass.WANDERER -> classWanderer
        PlayerClass.LANCER -> classLancer
        PlayerClass.REAPER -> classReaper
        PlayerClass.CANTOR -> classCantor
        PlayerClass.ORACLE_HUNTER -> introEclipse
        PlayerClass.PENITENT -> classPenitent
        PlayerClass.WARDEN -> arenaCathedral
    }
}

@Composable
fun EmberArtImage(
    resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    scale: Float = 1f
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        alpha = alpha,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    )
}

@Composable
fun IntroCutsceneOverlay(
    snap: HudSnapshot,
    onSkip: () -> Unit
) {
    val inf = rememberInfiniteTransition(label = "introEmbers")
    val drift by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing)),
        label = "drift"
    )
    val zoom = 1.04f + (snap.cutsceneProgress * 0.14f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onSkip)
    ) {
        // Crossfaded cinematic art acts — Act 2 dissolves into the live 3D arena!
        Crossfade(targetState = snap.cutsceneAct, animationSpec = tween(700), label = "introAct") { act ->
            when (act) {
                0 -> EmberArtImage(
                    resId = EmberArt.introEclipse,
                    contentDescription = "Zaćmienie nad Katedrą",
                    modifier = Modifier.fillMaxSize(),
                    alpha = 0.94f,
                    scale = zoom
                )
                1 -> EmberArtImage(
                    resId = EmberArt.arenaCathedral,
                    contentDescription = "Zatopiona Katedra Dzwonu",
                    modifier = Modifier.fillMaxSize(),
                    alpha = 0.92f,
                    scale = zoom + 0.03f
                )
                else -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(Color.Transparent, AbyssVoid.copy(alpha = 0.72f))
                            )
                        )
                )
            }
        }

        // Floating golden/amethyst ash embers overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (i in 0 until 26) {
                val seed = i * 37.3f
                val px = ((seed * 19.7f + drift * 90f) % size.width)
                val py = size.height - ((seed * 29.1f + drift * size.height * 1.15f) % size.height)
                val r = (1.5f + (i % 3) * 1.1f).dp.toPx()
                val twinkle = 0.35f + 0.45f * sin(drift * 12f + i).toFloat().coerceAtLeast(0f)
                val col = if (i % 3 == 0) BellAmethystBright else EmberGold
                drawCircle(col.copy(alpha = twinkle), radius = r, center = Offset(px, py))
            }
        }

        // Widescreen 2.39:1 cinematic letterbox bars
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.14f)
                .align(Alignment.TopCenter)
                .background(Color.Black)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.18f)
                .align(Alignment.BottomCenter)
                .background(Color.Black)
        )

        // Subtle vignette for razor-sharp subtitle legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.35f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.52f)
                        )
                    )
                )
        )

        // Dramatic skip control
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BadgeChip("AKT ${snap.cutsceneAct + 1} / 3", BellAmethystBright)
            Surface(
                onClick = onSkip,
                color = ObsidianGlass,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, EmberGold.copy(alpha = 0.7f)),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("skip_cutscene_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = "POMIŃ ▶",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmberGold
                    )
                }
            }
        }

        // Dramatic cinematic title + Polish subtitle inside bottom bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = snap.cutsceneTitle,
                style = MaterialTheme.typography.displayMedium.copy(
                    letterSpacing = 4.sp,
                    fontSize = 24.sp
                ),
                color = EmberGold,
                textAlign = TextAlign.Center
            )
            GothicDivider(color = BellAmethystBright)
            Text(
                text = snap.cutsceneSubtitle,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                color = BoneText.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(3.dp)
                    .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(2.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(snap.cutsceneProgress.coerceIn(0f, 1f))
                        .background(
                            Brush.horizontalGradient(listOf(BellAmethystBright, EmberGold)),
                            RoundedCornerShape(2.dp)
                        )
                )
            }
        }
    }
}

@Composable
fun BossCutsceneOverlay(
    snap: HudSnapshot,
    onSkip: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onSkip)
    ) {
        // Dramatic translucent boss artwork splash fading over the live 3D Archon camera!
        val artAlpha = (1f - (snap.cutsceneProgress - 0.35f).coerceAtLeast(0f) * 1.4f).coerceIn(0.12f, 0.72f)
        EmberArtImage(
            resId = EmberArt.bossLeviathan,
            contentDescription = "Archon Zaćmienia",
            modifier = Modifier.fillMaxSize(),
            alpha = artAlpha,
            scale = 1.06f + snap.cutsceneProgress * 0.12f
        )

        // Crimson lightning flash border
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(Color.Transparent, ThreatCrimson.copy(alpha = 0.34f * (1f - snap.cutsceneProgress)))
                    )
                )
        )

        // Sharp widescreen letterbox bars
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.16f)
                .align(Alignment.TopCenter)
                .background(Color.Black)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.18f)
                .align(Alignment.BottomCenter)
                .background(Color.Black)
        )

        AnimatedVisibility(
            visible = true,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 18.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BadgeChip("NOWY BOSS  ·  FALA ${snap.wave}", ThreatCrimson)
                Text(
                    text = snap.cutsceneTitle,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 4.5.sp
                    ),
                    color = EmberGold,
                    textAlign = TextAlign.Center
                )
                GothicDivider(color = ThreatCrimson)
                Text(
                    text = snap.cutsceneSubtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = BoneText.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
