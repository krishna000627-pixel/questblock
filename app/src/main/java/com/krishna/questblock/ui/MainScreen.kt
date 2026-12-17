package com.krishna.questblock.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.clickable
import androidx.compose.runtime.*
import kotlinx.coroutines.flow.map
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument

/** Finished quests that can still be taken back (optional 10-second Undo). */
object UndoBus {
    val events = kotlinx.coroutines.flow.MutableSharedFlow<com.krishna.questblock.data.GameRepository.CompletionUndo>(extraBufferCapacity = 4)
}

@dagger.hilt.android.lifecycle.HiltViewModel
class UndoViewModel @javax.inject.Inject constructor(private val repo: com.krishna.questblock.data.GameRepository) : androidx.lifecycle.ViewModel() {
    fun undo(u: com.krishna.questblock.data.GameRepository.CompletionUndo) =
        viewModelScope.launch { repo.undoCompletion(u) }
    val player = repo.player
    val theme = repo.player.map { it.equippedTheme }
}

private data class NavItem(val route: String, val label: String, val icon: ImageVector)

private val NAV_ITEMS = listOf(
    NavItem("home",    "Home",    Icons.Default.Home),
    NavItem("quests",  "Quests",  Icons.Default.Star),
    NavItem("focus",   "Focus",   Icons.Default.Bolt),
    NavItem("vault",   "Vault",   Icons.Default.Lock),
    NavItem("profile", "Profile", Icons.Default.Person),
)

private val HABITICA_NAV_ITEMS = listOf(
    NavItem("home",     "Home",     Icons.Default.Home),
    NavItem("quests",   "Quests",   Icons.Default.CheckBox),
    NavItem("focus",    "Focus",    Icons.Default.Bolt),
    NavItem("vault",    "Vault",    Icons.Default.Lock),
    NavItem("settings", "Settings", Icons.Default.Settings),
)
private val TAB_ROUTES = NAV_ITEMS.map { it.route }

/**
 * One way to switch tabs, used by the bottom bar AND every shortcut.
 * v9 saved and restored each tab's whole stack, so tapping Quests while "Add Quest" had been open
 * brought Add Quest straight back. Now a tab always opens on its main page: sub-pages above the
 * start destination are dropped and nothing is restored.
 */
private fun NavHostController.goTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = false }
    launchSingleTop = true
    restoreState = false
}

private fun NavHostController.openPage(route: String) = navigate(route) { launchSingleTop = true }

@Composable
fun MainScreen(openRoute: String? = null, onRouteHandled: () -> Unit = {}) {
    val navController = rememberNavController()
    // v206: read the strict Focus state at once (not after a delay), so a strict session opens straight on the Focus tab with no Home flash
    val strictSp = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("questblock", android.content.Context.MODE_PRIVATE)
    fun strictNow() = strictSp.getLong("focus_until_cache", 0L) > System.currentTimeMillis()
    val startDest = remember { if (strictNow()) "focus" else "home" }
    // A notification asked for a page: tabs open on their main page, other pages open on top of Home
    LaunchedEffect(openRoute) {
        val r = openRoute ?: return@LaunchedEffect
        if (strictNow()) { onRouteHandled(); return@LaunchedEffect }   // v206: strict Focus ignores notification pages
        if (r in TAB_ROUTES) navController.goTab(r) else { navController.goTab("home"); navController.openPage(r) }
        onRouteHandled()
    }
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route

    // Sub-pages (Add Quest, Shop, Stats, Settings, …) highlight the tab they were opened from.
    var lastTab by rememberSaveable { mutableStateOf("home") }
    LaunchedEffect(route) { if (route != null && route in TAB_ROUTES) lastTab = route }
    val activeTab = if (route != null && route in TAB_ROUTES) route else lastTab

    val undoVm: UndoViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val themeCtx = androidx.compose.ui.platform.LocalContext.current
    val themeId by undoVm.theme.collectAsState(initial = ShopTheme)
    LaunchedEffect(themeId) {
        ShopTheme = themeId
        syncLauncherLcdTheme(themeCtx)
        themeCtx.getSharedPreferences("questblock", android.content.Context.MODE_PRIVATE).edit().putString("shop_theme", themeId).apply()
        AppName.applyAll(themeCtx)     // v250: the launcher icon follows the theme (Ninja, System, Paper, Gothic have their own colours)
    }
    // v205: while a strict Focus session runs QuestBlock only shows the Focus timer
    var strict by remember { mutableStateOf(strictNow()) }
    LaunchedEffect(Unit) {
        while (true) {
            strict = strictNow()
            kotlinx.coroutines.delay(1000L)
        }
    }
    LaunchedEffect(strict, route) { if (strict && route != null && route != "focus") navController.goTab("focus") }
    androidx.activity.compose.BackHandler(enabled = strict) { }
    val snack = remember { SnackbarHostState() }
    val playerNow by undoVm.player.collectAsState(initial = com.krishna.questblock.data.Player())
    val isHabitica = false
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        UndoBus.events.collect { u ->
            val r = snack.showSnackbar(ThemeExtras.word("done", "Quest done"), actionLabel = "Undo", duration = SnackbarDuration.Long)
            if (r == SnackbarResult.ActionPerformed) undoVm.undo(u)
        }
    }

    val mainScaffold: @Composable () -> Unit = {
        val paperMode = !isQuestBlockDefaultLauncher(themeCtx) && com.krishna.questblock.data.Flags.get("ui_redesign_paper")
        Scaffold(
            containerColor = if (paperMode) PaperMomentumColors.Bg else ColorBg,
            topBar = {
                if (!isQuestBlockDefaultLauncher(themeCtx) && !paperMode) {
                    androidx.compose.foundation.layout.Column {
                        if (FxOn) {
                            FxBar()
                            if (SystemOn) SystemHost(strict) { navController.goTab("quests") }
                            if (ThemeExtras.on) ThemeExtrasHost()
                        } else if (isHabitica) {
                            HabiticaTopHud(player = playerNow, onOpenMenu = { drawerScope.launch { drawerState.open() } })
                            Fx2Host()
                        } else if (Fx2X.on) {
                            Fx2Bar()
                            Fx2Host()
                        }
                        ComboHost()
                    }
                }
            },
            snackbarHost = { SnackbarHost(snack) },
            bottomBar = {
                val useLcdBar = isQuestBlockDefaultLauncher(themeCtx)
                if (!strict && paperMode) {
                    PaperMomentumBottomBar(
                        items = NAV_ITEMS.map { PaperNavItem(it.route, it.label, it.icon) },
                        activeRoute = activeTab,
                        onSelect = { r ->
                            if (activeTab != r) com.krishna.questblock.util.Sounds.uiTab()
                            navController.goTab(r)
                        },
                    )
                } else if (!strict && useLcdBar) {
                    val lcd = com.krishna.questblock.data.SmarterPrefs.resolveColors()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(lcd.bg)
                            .navigationBarsPadding(),
                    ) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(lcd.border))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NAV_ITEMS.forEach { item ->
                                val sel = activeTab == item.route
                                val key = when (item.route) {
                                    "home" -> "homeTab"
                                    "quests" -> "questsTab"
                                    "focus" -> "focusTab"
                                    "vault" -> "vaultTab"
                                    else -> "profileTab"
                                }
                                Column(
                                    modifier = Modifier
                                        .clickable {
                                            if (!sel) com.krishna.questblock.util.Sounds.uiTab()
                                            navController.goTab(item.route)
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = if (sel) lcd.ink else lcd.muted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = ThemeCopy.word(key, item.label).uppercase(),
                                        color = if (sel) lcd.ink else lcd.muted,
                                        fontFamily = LcdMono,
                                        fontSize = 11.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                        letterSpacing = 0.8.sp,
                                        maxLines = 1,
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Box(
                                        Modifier
                                            .width(34.dp)
                                            .height(3.dp)
                                            .background(if (sel) lcd.ink else androidx.compose.ui.graphics.Color.Transparent),
                                    )
                                }
                            }
                        }
                    }
                } else if (!strict) NavigationBar(
                    containerColor = if (com.krishna.questblock.data.Flags.get("theme_ux_v2") && !isHabitica) ColorCard else ColorSurface,
                    tonalElevation = if (com.krishna.questblock.data.Flags.get("theme_ux_v2")) 4.dp else 0.dp,
                    modifier = if (com.krishna.questblock.data.Flags.get("theme_ux_v2") && (FxOn || Fx2X.on)) {
                        Modifier.glowLine().padding(horizontal = 4.dp)
                    } else Modifier.glowLine(),
                ) {
                    val items = if (isHabitica) HABITICA_NAV_ITEMS else NAV_ITEMS
                    items.forEach { item ->
                        val sel = if (isHabitica && item.route == "settings") route == "settings" else activeTab == item.route
                        NavigationBarItem(
                            selected = sel,
                            onClick  = {
                                if (!sel) com.krishna.questblock.util.Sounds.uiTab()
                                if (item.route == "settings") navController.openPage("settings") else navController.goTab(item.route)
                            },
                            icon  = { Icon(item.icon, contentDescription = item.label) },
                            label = {
                            val key = when (item.route) {
                                "home" -> "homeTab"
                                "quests" -> "questsTab"
                                "focus" -> "focusTab"
                                "vault" -> "vaultTab"
                                "settings" -> "settingsTab"
                                else -> "profileTab"
                            }
                            Text(ThemeCopy.word(key, item.label), maxLines = 1)
                        },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor   = ColorPrimary, selectedTextColor   = ColorPrimary,
                                indicatorColor      = ColorPrimary.copy(0.15f),
                                unselectedIconColor = ColorMuted,  unselectedTextColor = ColorMuted,
                            ),
                        )
                    }
                }
            }
        ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDest,
            enterTransition = {
                if (AnimConfig.transitions) fadeIn(tween(220)) + slideInHorizontally(tween(240)) { it / 14 } + scaleIn(tween(240), initialScale = 0.98f)
                else EnterTransition.None
            },
            exitTransition = {
                if (AnimConfig.transitions) fadeOut(tween(170)) + slideOutHorizontally(tween(200)) { -it / 18 }
                else ExitTransition.None
            },
            popEnterTransition = {
                if (AnimConfig.transitions) fadeIn(tween(220)) + slideInHorizontally(tween(240)) { -it / 14 }
                else EnterTransition.None
            },
            popExitTransition = {
                if (AnimConfig.transitions) fadeOut(tween(170)) + slideOutHorizontally(tween(200)) { it / 14 }
                else ExitTransition.None
            },
            modifier = Modifier.fillMaxSize().padding(innerPadding).fxBackground(),
        ) {
            composable("home") {
                HomeScreen(
                    onAddQuest = { navController.openPage("quest_types") },
                    onGoFocus  = { navController.goTab("focus") },
                    onOpenShop = { navController.openPage("shop") },
                    onOpenStats = { navController.openPage("stats") },
                    onOpenHub = { navController.openPage("hub") },
                    onOpenChapters = { navController.openPage("chapters") },
                    onOpenAttendance = { navController.openPage("attendance") },
                    onOpenHomework = { navController.openPage("homework") },
                    onOpenAdopt = { navController.openPage("adopt") },
                    onOpenPowerSuite = { navController.openPage("power_suite") },
                )
            }
            composable("quests") {
                QuestsScreen(
                    onAddQuest = { navController.openPage("quest_types") },
                    onEditQuest = { id -> navController.openPage("create_quest?taskId=$id") },
                    onOpenFocus = { navController.goTab("focus") },
                )
            }
            composable("focus")   { FocusModeScreen() }
            composable("vault")   { VaultScreen() }
            composable("profile") {
                ProfileScreen(
                    onOpenShop = { navController.openPage("shop") },
                    onOpenStats = { navController.openPage("stats") },
                    onOpenSettings = { navController.openPage("settings") },
                    onOpenCoins = { navController.openPage("coins") },
                    onOpenAbout = { navController.openPage("about") },
                    onOpenStreak = { navController.openPage("streak") },
                    onOpenAdopt = { navController.openPage("adopt") },
                )
            }
            composable("quest_types") {
                QuestTypesScreen(
                    onBack = { navController.popBackStack() },
                    // v267: the picker stays under the form, so Back from the form returns to the picker (Save leaves both)
                    onPick = { type -> navController.openPage("create_quest?taskId=-1&type=$type") },
                )
            }
            composable(
                route = "create_quest?taskId={taskId}&type={type}",
                arguments = listOf(
                    navArgument("taskId") { type = NavType.LongType; defaultValue = -1L },
                    navArgument("type") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { QuestCreatorScreen(onBack = { navController.popBackStack() },
                onSaved = { if (!navController.popBackStack("quest_types", true)) navController.popBackStack() }) }
            composable("stats")    { StatsScreen(onBack = { navController.popBackStack() }, onOpenUsage = { navController.openPage("usage") }) }
            composable("settings") {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenReliability = { navController.openPage("reliability") },
                    onOpenCategories = { navController.openPage("categories") },
                    onOpenUsage = { navController.openPage("usage") },
                    onOpenDebug = { navController.openPage("debuglog") },
                    onOpenVersions = { navController.openPage("versions") },
                    onOpenWeekly = { navController.openPage("weekly") },
                    onOpenSelfTest = { navController.openPage("selftest") },
                    onOpenAbout = { navController.openPage("about") },
                    onOpenThemePreview = { navController.openPage("theme_preview") },
                    onOpenSyncHub = { navController.openPage("sync_hub") },
                    onOpenSmarterSettings = { navController.openPage("smarter_settings") },
                    onOpenLockScreens = { navController.openPage("lock_screens") },
                    onOpenExtras = { navController.openPage("extras_hub") },
                )
            }
            composable("sync_hub") { SyncHubScreen(onBack = { navController.popBackStack() }) }
            composable("smarter_settings") {
                SmarterSettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenLockScreens = { navController.openPage("lock_screens") },
                    onOpenQuestBlockApp = { navController.goTab("home") },
                )
            }
            composable("lock_screens") { LockScreenStudioScreen(onBack = { navController.popBackStack() }) }
            composable("extras_hub") {
                SmarterExtrasScreen(
                    onBack = { navController.popBackStack() },
                    onOpenLockScreens = { navController.openPage("lock_screens") },
                    onOpenThemes = { navController.openPage("smarter_settings") },
                    onOpenGame = { gid -> navController.openPage("smarter_game/$gid") },
                )
            }
            composable(
                route = "smarter_game/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { e ->
                SmarterGameHostScreen(
                    gameId = e.arguments?.getString("id") ?: "snake",
                    onBack = { navController.popBackStack() },
                )
            }
            composable("theme_preview") { ThemeFxFlagsPage(onBack = { navController.popBackStack() }) }
            composable("versions") { VersionScreen(onBack = { navController.popBackStack() }) }
            composable("selftest") { SelfTestScreen(onBack = { navController.popBackStack() }) }
            composable("attendance") { AttendanceScreen(onBack = { navController.popBackStack() }) }
            if (com.krishna.questblock.data.Flags.HOMEWORK_ENABLED) {
                composable("homework") { HomeworkScreen(onBack = { navController.popBackStack() }, onGoFocus = { navController.goTab("focus") }) }
                composable("homework_add") { HomeworkScreen(onBack = { navController.popBackStack() }, onGoFocus = { navController.goTab("focus") }) }
            }
            composable("chapters") { ChaptersScreen(onBack = { navController.popBackStack() },
                onOpenSubject = { id, school -> navController.openPage("chapter_subject/$id/$school") },
                onOpenMarks = { navController.openPage("marks") }) }
            composable(
                route = "chapter_subject/{id}/{school}",
                arguments = listOf(
                    navArgument("id") { type = NavType.StringType },
                    navArgument("school") { type = NavType.BoolType; defaultValue = false },
                ),
            ) { e ->
                ChapterSubjectScreen(
                    subjectId = e.arguments?.getString("id") ?: "",
                    startSchool = e.arguments?.getBoolean("school") ?: false,
                    onBack = { navController.popBackStack() },
                )
            }
            composable("marks") { MarksScreen(onBack = { navController.popBackStack() }) }
            composable("weekly") { WeeklyReviewScreen(onBack = { navController.popBackStack() }) }
            composable("debuglog") { DebugLogScreen(onBack = { navController.popBackStack() }) }
            composable("unlock_timers") { UnlockTimersScreen(onBack = { navController.popBackStack() }) }
            composable("usage") { UsageScreen(onBack = { navController.popBackStack() }, onOpenCategories = { navController.openPage("categories") }) }
            composable("categories") { CategoriesScreen(onBack = { navController.popBackStack() }) }
            composable("reliability") { ReliabilityScreen(onBack = { navController.popBackStack() }) }
            composable("coins")        { CoinLogScreen(onBack = { navController.popBackStack() }) }
            composable("streak")       { StreakScreen(onBack = { navController.popBackStack() }) }
            composable("about")        { AboutMeScreen(onBack = { navController.popBackStack() },
                onOpenVersions = { navController.openPage("versions") }, onOpenFeatures = { navController.openPage("features") }) }
            composable("features")     { FeaturesScreen(onBack = { navController.popBackStack() }) }
            composable("shop")         { InventoryScreen(onBack = { navController.popBackStack() }) }
            composable("adopt")        { AdoptScreen(onBack = { navController.popBackStack() }) }
            composable("power_suite")  { PowerSuiteScreen(onBack = { navController.popBackStack() }) }
            composable("hub")          { PlayerHubScreen(
                onBack = { navController.popBackStack() },
                onOpenGoals = { navController.openPage("hub_goals") },
                onOpenReports = { navController.openPage("weekly") },
                onOpenBadges = { navController.openPage("hub_badges") },
                onOpenRules = { navController.openPage("hub_rules") },
                onOpenExperiments = { navController.openPage("hub_experiments") },
            ) }
            composable("hub_goals")    { GoalsScreen(onBack = { navController.popBackStack() }) }
            composable("hub_badges")   { BadgesScreen(onBack = { navController.popBackStack() }) }
            composable("hub_rules")    { RulesScreen(onBack = { navController.popBackStack() }, onOpenSites = { navController.openPage("hub_sites") }) }
            composable("hub_experiments") { ExperimentsScreen(onBack = { navController.popBackStack() }) }
            composable("hub_sites")    { SitesScreen(onBack = { navController.popBackStack() }) }
        }
    }
    }
    if (isHabitica && !strict) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                HabiticaDrawerSheet(
                    player = playerNow,
                    activeRoute = route,
                    onNavigate = { target ->
                        if (target in TAB_ROUTES) navController.goTab(target) else navController.openPage(target)
                    },
                    onClose = { drawerScope.launch { drawerState.close() } },
                )
            },
            content = mainScaffold,
        )
    } else {
        mainScaffold()
    }
}

/** A thin glowing line along the top edge of the bottom bar (concept style). */
private fun Modifier.glowLine(): Modifier = this.then(
    Modifier.drawBehind {
        drawLine(
            color = ColorPrimary.copy(alpha = 0.35f),
            start = androidx.compose.ui.geometry.Offset(0f, 0f),
            end = androidx.compose.ui.geometry.Offset(size.width, 0f),
            strokeWidth = 1.dp.toPx(),
        )
    }
)
