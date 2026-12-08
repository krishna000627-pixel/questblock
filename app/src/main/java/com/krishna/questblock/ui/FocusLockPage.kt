package com.krishna.questblock.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishna.questblock.data.MAX_FOCUS_SUITCASE_APPS
import com.krishna.questblock.data.Prefs
import com.krishna.questblock.util.Haptics
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * v307: Blockit-style hard slapback screen when any app outside the 3-app Suitcase + 1 Phone
 * is opened during an active Focus session. No home escape; auto-returns to Focus screen.
 */
@Composable
fun FocusLockPage(pkg: String, onHome: () -> Unit, onQuests: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val suitcase = remember { prefs.focusSuitcaseList() }
    val label = remember(pkg) {
        runCatching {
            ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString()
        }.getOrDefault(pkg)
    }
    fun appLabel(p: String): String = runCatching {
        ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(p, 0)).toString()
    }.getOrDefault(p)

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(500L)
        }
    }
    val leftMs = (prefs.focusUntilCache - now).coerceAtLeast(0L)

    // Auto-snap back to the Focus monolith screen after 4 seconds (just like Blockit pulls you back)
    LaunchedEffect(pkg) {
        delay(4_000L)
        onQuests()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(BlockitBg)
            .systemBarsPadding()
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top badge
        Box(
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(BlockitOrangeDim)
                .border(1.dp, BlockitOrange.copy(0.65f), RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Text(
                "BLOCKED BY STUDY LOCK",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 11.sp,
                letterSpacing = 1.4.sp,
                color = BlockitOrange,
            )
        }

        // Center lock monolith
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(BlockitSurface)
                    .border(1.dp, BlockitOrange, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = "Locked",
                    tint = BlockitOrange,
                    modifier = Modifier.size(34.dp),
                )
            }

            Text(
                label.uppercase(Locale.ROOT),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 22.sp,
                letterSpacing = 1.2.sp,
                color = BlockitText,
                textAlign = TextAlign.Center,
            )

            Text(
                "NOT IN YOUR 3-APP SUITCASE.\nONLY STUDY APPS AND PHONE WORK UNTIL THE TIMER ENDS.",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 17.sp,
                color = BlockitMuted,
                textAlign = TextAlign.Center,
            )

            if (leftMs > 0L) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(BlockitSurface)
                        .border(1.dp, BlockitBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text(
                        "${formatBlockCountdown(leftMs)} REMAINING",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        letterSpacing = 1.4.sp,
                        color = BlockitOrange,
                    )
                }
            }
        }

        // Bottom: Quick Suitcase Dock + Return to Focus Button (NO Home button)
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(BlockitSurface)
                    .border(1.dp, BlockitBorder, RoundedCornerShape(16.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (slot in 0 until MAX_FOCUS_SUITCASE_APPS) {
                    val p = suitcase.getOrNull(slot)
                    SuitcaseDockTile(
                        slotCode = "0${slot + 1}",
                        pkg = p,
                        label = if (p != null) appLabel(p) else "EMPTY",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (p != null) {
                                Haptics.tick()
                                launchSuitcaseApp(ctx, p)
                            }
                        },
                    )
                }
                Box(Modifier.width(1.dp).height(48.dp).background(BlockitBorder))
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(BlockitOrangeDim)
                        .border(1.dp, BlockitOrange.copy(0.7f), RoundedCornerShape(14.dp))
                        .clickable {
                            Haptics.tick()
                            launchPhoneApp(ctx)
                        }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(BlockitOrange),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Call, contentDescription = "Phone", tint = BlockitBg, modifier = Modifier.size(18.dp))
                    }
                    Text("PHONE", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp, color = BlockitOrange)
                }
            }

            Button(
                onClick = {
                    Haptics.tick()
                    onQuests()
                },
                colors = ButtonDefaults.buttonColors(containerColor = BlockitOrange, contentColor = BlockitBg),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
                Text(
                    "RETURN TO FOCUS SESSION",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    letterSpacing = 1.2.sp,
                )
            }
        }
    }
}
