package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.components.ArticleReaderSheet
import com.example.ui.components.liquidglass.LiquidBottomTab
import com.example.ui.components.liquidglass.LiquidBottomTabs
import com.example.ui.components.liquidglass.LiquidOptionItem
import com.example.ui.components.liquidglass.LiquidOptionMenuOverlay
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LocalZendexColors
import com.example.ui.theme.ZendexTheme
import com.example.ui.viewmodel.ZendexViewModel
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.launch

private object ZendexRoutes {
  const val LATEST = "latest"
  const val SEARCH = "search"
  const val SETTINGS = "settings"
}

private data class NavDestinationItem(
  val route: String,
  val label: String,
  @DrawableRes val selectedIconRes: Int,
  @DrawableRes val unselectedIconRes: Int,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ZendexApp(
  viewModel: ZendexViewModel = viewModel(),
  notificationArticleId: String? = null,
  onNotificationArticleHandled: () -> Unit = {},
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: ZendexRoutes.LATEST
  val context = LocalContext.current

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
      if (granted) {
        viewModel.onNotificationPermissionGranted()
      }
    }

  LaunchedEffect(Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (granted) {
        viewModel.onNotificationPermissionGranted()
      } else if (!viewModel.wasNotificationPermissionRequested()) {
        viewModel.markNotificationPermissionRequested()
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    } else {
      viewModel.onNotificationPermissionGranted()
    }
  }

  LaunchedEffect(notificationArticleId, uiState.articles, uiState.savedArticles) {
    val targetId = notificationArticleId ?: return@LaunchedEffect
    if (viewModel.openArticleById(targetId)) {
      onNotificationArticleHandled()
    }
  }

  val feedCacheWindow = remember { LazyLayoutCacheWindow(ahead = 900.dp, behind = 700.dp) }
  val latestListState = rememberLazyListState(cacheWindow = feedCacheWindow)
  val scope = rememberCoroutineScope()
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current
  var showSourceFilterMenu by remember { mutableStateOf(false) }
  var sourceFilterAnchor by remember { mutableStateOf<Rect?>(null) }

  LaunchedEffect(currentRoute, uiState.activeArticle) {
    if (currentRoute != ZendexRoutes.SETTINGS || uiState.activeArticle != null) {
      showSourceFilterMenu = false
    }
  }

  val destinations = remember {
    listOf(
      NavDestinationItem(
        route = ZendexRoutes.LATEST,
        label = "Home",
        selectedIconRes = R.drawable.ic_solar_home_2_bold,
        unselectedIconRes = R.drawable.ic_solar_home_2_linear,
      ),
      NavDestinationItem(
        route = ZendexRoutes.SEARCH,
        label = "Search",
        selectedIconRes = R.drawable.ic_solar_magnifier_bold,
        unselectedIconRes = R.drawable.ic_solar_magnifier_linear,
      ),
      NavDestinationItem(
        route = ZendexRoutes.SETTINGS,
        label = "Profile",
        selectedIconRes = R.drawable.ic_solar_user_bold,
        unselectedIconRes = R.drawable.ic_solar_user_linear,
      ),
    )
  }

  val onNavSelected: (String) -> Unit = { route ->
    val activeRoute = navController.currentBackStackEntry?.destination?.route ?: ZendexRoutes.LATEST
    if (route == activeRoute) {
      if (route == ZendexRoutes.LATEST) {
        scope.launch { latestListState.animateScrollToItem(0) }
      }
    } else {
      focusManager.clearFocus()
      keyboardController?.hide()
      if (route == ZendexRoutes.SETTINGS) {
        viewModel.resetFeedFeedback()
      }
      if (route == ZendexRoutes.LATEST) {
        val popped = navController.popBackStack(ZendexRoutes.LATEST, inclusive = false)
        if (!popped) {
          navController.navigate(ZendexRoutes.LATEST) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
          }
        }
      } else {
        navController.navigate(route) {
          popUpTo(ZendexRoutes.LATEST) { inclusive = false }
          launchSingleTop = true
        }
      }
    }
  }

  ZendexTheme {
    val zColors = LocalZendexColors.current
    val savedCount = uiState.savedArticles.size
    val navBarInsetBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val backdrop = rememberLayerBackdrop()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavRail = maxWidth >= 600.dp
      val listBottomPadding = if (useNavRail) 16.dp + navBarInsetBottom else 92.dp + navBarInsetBottom

      Scaffold(
        modifier = Modifier.fillMaxSize().layerBackdrop(backdrop),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars,
      ) { innerPadding ->
        Row(
          modifier =
            Modifier
              .fillMaxSize()
              .padding(innerPadding)
              .then(if (useNavRail) Modifier.navigationBarsPadding() else Modifier)
        ) {
          if (useNavRail) {
            NavigationRail(
              containerColor = MaterialTheme.colorScheme.background,
              modifier = Modifier.fillMaxHeight(),
            ) {
              Spacer(modifier = Modifier.weight(0.1f))
              destinations.forEach { dest ->
                val selected = currentRoute == dest.route
                NavigationRailItem(
                  selected = selected,
                  onClick = { onNavSelected(dest.route) },
                  icon = {
                    NavTabIcon(
                      dest = dest,
                      selected = selected,
                      savedCount = savedCount,
                    )
                  },
                  label = { Text(dest.label, fontWeight = FontWeight.Medium) },
                  colors =
                    NavigationRailItemDefaults.colors(
                      selectedIconColor = MaterialTheme.colorScheme.primary,
                      selectedTextColor = MaterialTheme.colorScheme.primary,
                      indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                      unselectedIconColor = zColors.mutedText,
                      unselectedTextColor = zColors.mutedText,
                    ),
                  modifier = Modifier.testTag("nav_${dest.route}"),
                )
              }
              Spacer(modifier = Modifier.weight(1f))
            }
            VerticalDivider(thickness = 0.5.dp, color = zColors.cardBorder)
          }

          NavHost(
            navController = navController,
            startDestination = ZendexRoutes.LATEST,
            modifier = Modifier.weight(1f).fillMaxHeight(),
          ) {
            composable(ZendexRoutes.LATEST) {
              FeedScreen(
                isSavedTab = false,
                uiState = uiState,
                listState = latestListState,
                onOpenArticle = viewModel::openArticle,
                onToggleSave = viewModel::toggleSave,
                onClearFilter = { viewModel.setSourceFilter("all") },
                onShowMore = viewModel::showMoreLatest,
                onRefresh = { viewModel.refreshFeeds(manual = true) },
                onApplyPending = viewModel::applyPendingArticles,
                onScrolledDownChanged = viewModel::updateFeedScrolledDown,
                bottomContentPadding = listBottomPadding,
              )
            }
            composable(ZendexRoutes.SEARCH) {
              SearchScreen(
                query = uiState.searchQuery,
                recentSearches = uiState.preferences.recentSearches,
                trendingTopics = uiState.trendingTopics,
                results = uiState.searchResults,
                totalMatches = uiState.totalSearchMatches,
                onQueryChange = viewModel::updateSearchQuery,
                onSubmitSearch = viewModel::submitSearchQuery,
                onSelectChip = viewModel::selectSearchChip,
                onClearRecent = viewModel::clearRecentSearches,
                onOpenArticle = viewModel::openArticle,
                bottomContentPadding = listBottomPadding,
              )
            }
            composable(ZendexRoutes.SETTINGS) {
              SettingsScreen(
                uiState = uiState,
                onOpenArticle = viewModel::openArticle,
                onToggleSave = viewModel::toggleSave,
                onShowMoreSaved = viewModel::showMoreSaved,
                onSelectFilter = viewModel::setSourceFilter,
                onToggleFeed = viewModel::toggleFeedEnabled,
                onAddFeed = viewModel::addCustomFeed,
                onRemoveFeed = viewModel::removeCustomFeed,
                bottomContentPadding = listBottomPadding,
                isFilterMenuOpen = showSourceFilterMenu,
                onOpenFilterMenu = { bounds ->
                  focusManager.clearFocus()
                  keyboardController?.hide()
                  sourceFilterAnchor = bounds
                  showSourceFilterMenu = true
                },
              )
            }
          }
        }
      }

      if (!useNavRail) {
        val selectedIndex =
          destinations.indexOfFirst { it.route == currentRoute }.let { if (it >= 0) it else 0 }
        LiquidBottomTabs(
          selectedTabIndex = { selectedIndex },
          onTabSelected = { index -> onNavSelected(destinations[index].route) },
          backdrop = backdrop,
          tabsCount = destinations.size,
          isLightTheme = !zColors.isDark,
          baseContentColor = zColors.mutedText,
          accentColor = MaterialTheme.colorScheme.primary,
          onCurrentTabTapped = {
            if (currentRoute == ZendexRoutes.LATEST) {
              scope.launch { latestListState.animateScrollToItem(0) }
            }
          },
          modifier =
            Modifier
              .align(Alignment.BottomCenter)
              .navigationBarsPadding()
              .padding(horizontal = 24.dp, vertical = 12.dp)
              .widthIn(max = 360.dp)
              .fillMaxWidth(),
        ) {
          destinations.forEach { dest ->
            val selected = currentRoute == dest.route
            LiquidBottomTab(
              onClick = { onNavSelected(dest.route) },
              modifier = Modifier.testTag("nav_${dest.route}"),
            ) {
              val tint = LocalContentColor.current
              NavTabIcon(
                dest = dest,
                selected = selected,
                savedCount = savedCount,
                tint = tint,
              )
              Text(
                text = dest.label,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = tint,
                maxLines = 1,
              )
            }
          }
        }
      }

      val filterMenuOptions =
        remember(uiState.articles.size, uiState.sourceFilterOptions) {
          listOf(LiquidOptionItem(id = "all", label = "All sources", count = uiState.articles.size)) +
            uiState.sourceFilterOptions.map { option ->
              LiquidOptionItem(id = option.id, label = option.name, count = option.count)
            }
        }

      LiquidOptionMenuOverlay(
        visible = showSourceFilterMenu,
        title = "SHOW STORIES FROM",
        options = filterMenuOptions,
        selectedId = uiState.preferences.sourceFilter,
        anchorBounds = sourceFilterAnchor,
        backdrop = backdrop,
        isLightTheme = !zColors.isDark,
        accentColor = MaterialTheme.colorScheme.primary,
        mutedTextColor = zColors.mutedText,
        onSelect = { selectedId ->
          showSourceFilterMenu = false
          viewModel.setSourceFilter(selectedId)
        },
        onDismiss = { showSourceFilterMenu = false },
      )

      val activeArticle = uiState.activeArticle
      if (activeArticle != null) {
        ArticleReaderSheet(
          article = activeArticle,
          nextArticle = uiState.nextArticle,
          isSaved = uiState.savedIds.contains(activeArticle.id),
          readerMode = uiState.preferences.readerMode,
          textSizeStep = uiState.preferences.textSizeStep,
          onClose = viewModel::closeArticle,
          onToggleSave = { viewModel.toggleSave(activeArticle) },
          onStepTextSize = viewModel::stepTextSize,
          onToggleReaderMode = viewModel::setReaderMode,
          onTagClick = { tag ->
            viewModel.closeArticle()
            viewModel.setSearchQueryForTag(tag)
            onNavSelected(ZendexRoutes.SEARCH)
          },
          onOpenNext = viewModel::openNextArticle,
        )
      }
    }
  }
}

@Composable
private fun NavTabIcon(
  dest: NavDestinationItem,
  selected: Boolean,
  savedCount: Int,
  tint: Color = Color.Unspecified,
) {
  val iconRes = if (selected) dest.selectedIconRes else dest.unselectedIconRes
  val iconTint =
    if (tint != Color.Unspecified) {
      tint
    } else if (selected) {
      MaterialTheme.colorScheme.primary
    } else {
      LocalZendexColors.current.mutedText
    }
  Box(
    modifier = Modifier.widthIn(min = 38.dp).height(24.dp),
  ) {
    Icon(
      painter = painterResource(iconRes),
      contentDescription = null,
      tint = iconTint,
      modifier = Modifier.size(20.dp).align(Alignment.BottomCenter),
    )
    if (dest.route == ZendexRoutes.SETTINGS && savedCount > 0) {
      val badgeText = if (savedCount > 99) "99+" else savedCount.toString()
      Box(
        modifier =
          Modifier
            .align(Alignment.TopEnd)
            .defaultMinSize(minWidth = 16.dp, minHeight = 15.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = badgeText,
          color = MaterialTheme.colorScheme.onPrimary,
          fontSize = 10.sp,
          lineHeight = 12.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          softWrap = false,
          modifier = Modifier.testTag("nav_saved_badge"),
        )
      }
    }
  }
}
