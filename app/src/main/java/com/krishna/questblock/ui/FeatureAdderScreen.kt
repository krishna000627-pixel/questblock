package com.krishna.questblock.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishna.questblock.data.OfflineFeature
import com.krishna.questblock.data.OfflineFeatureStore
import com.krishna.questblock.data.OfflineFeatureType
import com.krishna.questblock.data.SmarterLcdColors
import com.krishna.questblock.data.SmarterPrefs

@Composable
fun FeatureAdderScreen(
    colors: SmarterLcdColors = SmarterPrefs.resolveColors(),
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    OfflineFeatureStore.ensureLoaded(ctx)
    val items = OfflineFeatureStore.features

    var showImport by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(false) }

    var newTitle by remember { mutableStateOf("") }
    var newType by remember { mutableStateOf(OfflineFeatureType.SECURE_SETTING) }
    var newNs by remember { mutableStateOf("secure") }
    var newKey by remember { mutableStateOf("") }
    var newVal by remember { mutableStateOf("") }
    var newPkg by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LcdBackHeader(title = "Feature Adder", colors = colors, onBack = onBack)
        LcdInvertedPill("OFFLINE STUDIO", colors)

        // Direct silent Copy AI Prompt (copies detailed prompt without cluttering UI)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .border(1.5.dp, colors.ink)
                    .background(colors.ink)
                    .clickable {
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("questblock_ai_prompt", OfflineFeatureStore.AI_BUILDER_PROMPT))
                        Toast.makeText(ctx, "Copied detailed AI prompt to clipboard", Toast.LENGTH_SHORT).show()
                    }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("COPY AI PROMPT", color = colors.bg, fontFamily = LcdMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, colors.ink)
                    .clickable { showImport = !showImport; showCreate = false }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("IMPORT JSON", color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LcdToggleBadge("+ NEW FEATURE", showCreate, colors, { showCreate = !showCreate; showImport = false }, Modifier.weight(1f))
            LcdToggleBadge("EXPORT (${items.size})", false, colors, {
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("questblock_features", OfflineFeatureStore.exportJson()))
                Toast.makeText(ctx, "Exported ${items.size} features to clipboard", Toast.LENGTH_SHORT).show()
            }, Modifier.weight(1f))
        }

        if (showImport) {
            LcdFrameBox(colors) {
                Text("PASTE AI JSON PACK", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.sp)
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .border(1.dp, colors.border)
                        .padding(8.dp),
                ) {
                    if (importText.isEmpty()) Text("Paste JSON from AI here...", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
                    BasicTextField(
                        value = importText,
                        onValueChange = { importText = it },
                        textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp),
                        cursorBrush = SolidColor(colors.ink),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LcdToggleBadge("IMPORT NOW", true, colors, {
                        val n = OfflineFeatureStore.importJson(ctx, importText)
                        if (n > 0) {
                            Toast.makeText(ctx, "Added $n offline features", Toast.LENGTH_SHORT).show()
                            importText = ""
                            showImport = false
                        } else {
                            Toast.makeText(ctx, "Invalid JSON format", Toast.LENGTH_SHORT).show()
                        }
                    }, Modifier.weight(1f))
                    LcdToggleBadge("PASTE", false, colors, {
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString().orEmpty()
                        if (clip.isNotBlank()) importText = clip
                    }, Modifier.weight(1f))
                }
            }
        }

        if (showCreate) {
            LcdFrameBox(colors) {
                Text("ADD OFFLINE FEATURE", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.sp)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        OfflineFeatureType.SECURE_SETTING to "SETTING",
                        OfflineFeatureType.COUNTER to "COUNTER",
                        OfflineFeatureType.ACTION to "ACTION",
                    ).forEach { (t, lbl) ->
                        LcdToggleBadge(lbl, newType == t, colors, { newType = t }, Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth().border(1.dp, colors.border).padding(8.dp)) {
                    if (newTitle.isEmpty()) Text("Feature title...", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
                    BasicTextField(value = newTitle, onValueChange = { newTitle = it }, singleLine = true, textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp), cursorBrush = SolidColor(colors.ink), modifier = Modifier.fillMaxWidth())
                }
                if (newType == OfflineFeatureType.SECURE_SETTING) {
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("secure", "system", "global").forEach { ns ->
                            LcdToggleBadge(ns.uppercase(), newNs == ns, colors, { newNs = ns }, Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(modifier = Modifier.fillMaxWidth().border(1.dp, colors.border).padding(8.dp)) {
                        if (newKey.isEmpty()) Text("Setting key (e.g. animator_duration_scale)", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
                        BasicTextField(value = newKey, onValueChange = { newKey = it }, singleLine = true, textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp), cursorBrush = SolidColor(colors.ink), modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(modifier = Modifier.fillMaxWidth().border(1.dp, colors.border).padding(8.dp)) {
                        if (newVal.isEmpty()) Text("Setting value (e.g. 0.5)", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
                        BasicTextField(value = newVal, onValueChange = { newVal = it }, singleLine = true, textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp), cursorBrush = SolidColor(colors.ink), modifier = Modifier.fillMaxWidth())
                    }
                } else if (newType == OfflineFeatureType.ACTION) {
                    Spacer(Modifier.height(6.dp))
                    Box(modifier = Modifier.fillMaxWidth().border(1.dp, colors.border).padding(8.dp)) {
                        if (newPkg.isEmpty()) Text("Package name or URL...", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
                        BasicTextField(value = newPkg, onValueChange = { newPkg = it }, singleLine = true, textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp), cursorBrush = SolidColor(colors.ink), modifier = Modifier.fillMaxWidth())
                    }
                }
                Spacer(Modifier.height(8.dp))
                LcdToggleBadge("SAVE FEATURE", true, colors, {
                    if (newTitle.isNotBlank()) {
                        OfflineFeatureStore.addOrUpdate(
                            ctx,
                            OfflineFeature(
                                id = "feat_${System.currentTimeMillis()}",
                                title = newTitle.trim(),
                                subtitle = when (newType) {
                                    OfflineFeatureType.SECURE_SETTING -> "$newNs:${newKey.trim()}=$newVal"
                                    OfflineFeatureType.COUNTER -> "Offline tally counter"
                                    else -> newPkg.trim()
                                },
                                type = newType,
                                pkg = if (newType == OfflineFeatureType.ACTION && !newPkg.contains("://")) newPkg.trim() else "",
                                uriOrAction = if (newType == OfflineFeatureType.ACTION && newPkg.contains("://")) newPkg.trim() else "",
                                settingNamespace = newNs,
                                settingKey = newKey.trim(),
                                settingValue = newVal.trim(),
                            ),
                        )
                        newTitle = ""; newKey = ""; newVal = ""; newPkg = ""; showCreate = false
                    }
                }, Modifier.fillMaxWidth())
            }
        }

        if (items.isEmpty()) {
            LcdFrameBox(colors) {
                Text("No offline features added yet.", color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Tap COPY AI PROMPT, ask any AI for icons, WRITE_SECURE_SETTINGS commands, or counters, then tap IMPORT JSON.", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
            }
        } else {
            LcdFrameBox(colors) {
                items.forEachIndexed { idx, f ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(f.title, color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = f.subtitle.ifBlank { f.type.name },
                                color = colors.muted,
                                fontFamily = LcdMono,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            when (f.type) {
                                OfflineFeatureType.SECURE_SETTING -> {
                                    LcdToggleBadge("APPLY", true, colors, {
                                        val (_, msg) = OfflineFeatureStore.executeSetting(ctx, f)
                                        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                                    })
                                }
                                OfflineFeatureType.COUNTER -> {
                                    LcdToggleBadge("-", false, colors, { OfflineFeatureStore.stepCounter(ctx, f.id, -1) })
                                    Text("${f.counterValue}", color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    LcdToggleBadge("+", true, colors, { OfflineFeatureStore.stepCounter(ctx, f.id, 1) })
                                }
                                OfflineFeatureType.ICON_OVERRIDE -> {
                                    LcdToggleBadge(if (f.enabled) "ON" else "OFF", f.enabled, colors, { OfflineFeatureStore.toggleEnabled(ctx, f.id) })
                                }
                                OfflineFeatureType.ACTION -> {
                                    LcdToggleBadge("RUN", true, colors, {
                                        val intent = when {
                                            f.uriOrAction.isNotBlank() -> Intent(Intent.ACTION_VIEW, Uri.parse(f.uriOrAction))
                                            f.pkg.isNotBlank() -> ctx.packageManager.getLaunchIntentForPackage(f.pkg)
                                            else -> null
                                        }
                                        if (intent != null) runCatching { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                    })
                                }
                            }
                            Text("X", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp, modifier = Modifier.clickable { OfflineFeatureStore.remove(ctx, f.id) }.padding(4.dp))
                        }
                    }
                    if (idx < items.lastIndex) LcdDottedDivider(colors)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}
