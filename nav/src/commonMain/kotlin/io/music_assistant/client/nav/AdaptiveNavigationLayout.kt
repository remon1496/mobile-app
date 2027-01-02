package io.music_assistant.client.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.navigation3.runtime.NavKey
import androidx.window.core.layout.WindowSizeClass
import compose.icons.TablerIcons
import compose.icons.tablericons.GripVertical
import io.music_assistant.client.ui.utils.LocalDeviceChrome
import io.music_assistant.client.ui.utils.VerticalBarArea
import io.music_assistant.client.ui.utils.WindowClass
import io.music_assistant.client.ui.utils.copy
import io.music_assistant.client.ui.utils.menuHeightBound
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableColumn

/**
 * Shows a navigation bar combined with a navigation drawer based on [sections] on
 * tall, narrow windows and a navigation rail instead on wide ones (see [WindowClass.isWide]).
 *
 * When showing a bar, only the first [Section] items (up to [maxNavigationBarItems]) are used.
 */
@Composable
fun AdaptiveNavigationBarLayout(
    appName: String,
    sections: List<Section>,
    trailingItem: NavigationItem? = null,
    // What the bottom bar shows between Menu and its items, for example the player chip. Null shows
    // [trailingItem] there. The rail and the vertical bar always use [trailingItem].
    bottomBarCenter: (@Composable () -> Unit)? = null,
    playbackItems: List<PlaybackItem> = emptyList(),
    showNavigation: Boolean = true,
    // The drawer of the narrow layout. The wide layout shows the rail and ignores it.
    drawerState: DrawerState = rememberDrawerState(DrawerValue.Closed),
    navigationBarHeight: Dp = 64.dp,
    maxNavigationBarItems: Int = 2,
    menuLabel: String,
    // The overflow button of the vertical bar, which the nav module has no string resources for.
    moreLabel: String,
    onEdited: ((SidebarEdit) -> Unit)? = null,
    // The background of the floating bottom bar. Transparent when the content draws a dock behind the bar
    // (see [LocalBottomBarFrame]). Unspecified uses the see-through background colour.
    barContainerColor: Color = Color.Unspecified,
    content: @Composable BoxScope.(contentPadding: PaddingValues, drawerOpen: Boolean) -> Unit,
) {
    // Keyed on the ids and the flags only: the items get new click lambdas on each recomposition, and a
    // key on the items would end an edit in progress.
    val items = sections.flatMap { it.items }
    val editState = onEdited?.let { onEditedCallback ->
        remember(items.map { it.id to it.enabled }) {
            EditableListState(
                enabledIds = items.filter { it.enabled }.map { it.id }.toSet(),
                orderedIds = items.map { it.id },
                onSubmit = onEditedCallback,
            )
        }
    }

    if (WindowClass.isWide()) {
        RailLayout(
            appName = appName,
            sections = sections,
            trailingItem = trailingItem,
            playbackItems = playbackItems,
            showNavigation = showNavigation,
            editState = editState,
            maxNavigationBarItems = maxNavigationBarItems,
            moreLabel = moreLabel,
            content = content,
        )
    } else {
        BarWithDrawerLayout(
            appName = appName,
            sections = sections,
            trailingItem = trailingItem,
            bottomBarCenter = bottomBarCenter,
            playbackItems = playbackItems,
            showNavigation = showNavigation,
            navigationBarHeight = navigationBarHeight,
            barContainerColor = barContainerColor,
            menuLabel = menuLabel,
            moreLabel = moreLabel,
            maxNavigationBarItems = maxNavigationBarItems,
            drawerState = drawerState,
            editState = editState,
            content = content,
        )
    }
}

@Composable
private fun RailLayout(
    appName: String,
    sections: List<Section>,
    trailingItem: NavigationItem?,
    playbackItems: List<PlaybackItem>,
    showNavigation: Boolean,
    editState: EditableListState?,
    maxNavigationBarItems: Int,
    moreLabel: String,
    content: @Composable (BoxScope.(PaddingValues, Boolean) -> Unit),
) {
    // Across a vertical fold the rail takes the left page and the content the right one.
    val deviceChrome = LocalDeviceChrome.current
    val fold = deviceChrome.foldRegion
    val verticalBarArea = deviceChrome.verticalBarArea
    Box(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth()) {
            if (showNavigation) {
                WideNavigationRail(
                    modifier = Modifier.width(fold?.start ?: 280.dp),
                    state = rememberWideNavigationRailState(initialValue = WideNavigationRailValue.Expanded),
                    header = {
                        SidebarHeader(
                            appName = appName,
                            editState = editState,
                        )
                    },
                    contentPadding = WideNavigationRailDefaults.ContentPadding.copy(bottom = 0.dp),
                ) {
                    SidebarSections(
                        sections = sections,
                        itemOnClick = { it.onClick() },
                        editState = editState,
                    )
                }
                if (fold != null) {
                    Spacer(Modifier.width(fold.end - fold.start))
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    // The content slides while it changes screens. Clip it, so that a screen that leaves
                    // does not draw over the rail.
                    .clipToBounds()
                    // An expanded player keeps its background under the strip and insets its own content.
                    .padding(end = if (showNavigation) verticalBarArea?.trailingInset ?: 0.dp else 0.dp),
            ) {
                content(PaddingValues(), false)
            }
        }
        if (verticalBarArea != null) {
            VerticalNavigationBar(
                area = verticalBarArea,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = verticalBarArea.end, bottom = verticalBarArea.bottom),
                playbackItems = playbackItems,
                items = sections.first().items.take(maxNavigationBarItems) + listOfNotNull(trailingItem),
                moreLabel = moreLabel,
            )
        }
    }
}

@Composable
private fun BarWithDrawerLayout(
    appName: String,
    sections: List<Section>,
    trailingItem: NavigationItem?,
    bottomBarCenter: (@Composable () -> Unit)?,
    playbackItems: List<PlaybackItem>,
    showNavigation: Boolean,
    navigationBarHeight: Dp,
    barContainerColor: Color,
    menuLabel: String,
    moreLabel: String,
    maxNavigationBarItems: Int,
    drawerState: DrawerState,
    editState: EditableListState?,
    content: @Composable (BoxScope.(PaddingValues, Boolean) -> Unit),
) {
    val scope = rememberCoroutineScope()

    val drawerIsOpeningOrOpen = drawerState.targetValue == DrawerValue.Open || drawerState.isOpen
    BackHandler(enabled = drawerIsOpeningOrOpen) {
        scope.launch {
            drawerState.close()
        }
    }

    val verticalBarArea = LocalDeviceChrome.current.verticalBarArea
    val noRoomForBar = verticalBarArea?.let { verticalBarCapacity(it) == 0 } == true
    ModalNavigationDrawer(
        drawerState = drawerState,
        // Without room for the vertical bar there is no menu button, so the edge swipe has to open it.
        gesturesEnabled = drawerIsOpeningOrOpen || noRoomForBar,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.testTag(NavigationDrawerSemantics.TAG),
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                SidebarHeader(
                    appName = appName,
                    editState = editState,
                )

                Spacer(modifier = Modifier.height(16.dp))

                SidebarSections(
                    sections = sections,
                    itemOnClick = {
                        scope.launch {
                            drawerState.close()
                            it.onClick()
                        }
                    },
                    editState = editState,
                )
            }
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Reserve the real system navigation-bar inset so the chrome reflows when it is
            // shown/hidden (edge-to-edge). Zero when hidden or on devices without a bottom bar.
            val bottomInset = WindowInsets.navigationBars
                .only(WindowInsetsSides.Bottom)
                .asPaddingValues()
                .calculateBottomPadding()
                // The icons may sit partly in that inset. iOS keeps about 34 pt for the home indicator,
                // which needs much less, so the full inset made the bar taller there than on Android.
                .minus(BottomInsetOverlap)
                .coerceAtLeast(0.dp)
            // The bar floats: it keeps a margin to the bottom edge, also without a system inset.
            val barBottomMargin = max(bottomInset, BarBottomMinMargin)
            val barFrame = BottomBarFrame(
                height = navigationBarHeight,
                bottomMargin = barBottomMargin,
                sideMargin = BarSideMargin,
            ).takeIf { showNavigation && verticalBarArea == null }

            CompositionLocalProvider(LocalBottomBarFrame provides barFrame) {
                content(
                    when {
                        // An expanded player keeps its background under the strip and insets its content.
                        !showNavigation -> PaddingValues()
                        verticalBarArea != null -> PaddingValues(end = verticalBarArea.trailingInset)
                        else -> PaddingValues(bottom = navigationBarHeight + barBottomMargin)
                    },
                    drawerIsOpeningOrOpen,
                )
            }

            val menuItem = NavigationItem(
                selected = false,
                onClick = {
                    scope.launch { drawerState.open() }
                },
                icon = Icons.Default.Menu,
                label = menuLabel,
            )
            val barItems = buildList {
                add(menuItem)
                addAll(sections.first().items.take(maxNavigationBarItems))
                if (trailingItem != null) {
                    add(trailingItem)
                }
            }
            // The bottom bar: Menu, the player in the middle, then the items that also belong in the bar.
            // Discover stays in the menu only (inBottomBar false).
            val bottomBarNavItems = sections.first().items.take(maxNavigationBarItems).filter { it.inBottomBar }

            if (verticalBarArea != null) {
                VerticalNavigationBar(
                    area = verticalBarArea,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = verticalBarArea.end, bottom = verticalBarArea.bottom),
                    playbackItems = playbackItems,
                    items = barItems,
                    moreLabel = moreLabel,
                )
            } else if (showNavigation) {
                // The bar floats like the web app's: a rounded card at the bottom. Its background is see-through,
                // or transparent when the content draws one dock behind the bar and the player. The items sit in a
                // plain Row instead of an M3 NavigationBar, because that bar puts 8 dp between the items, which the
                // player name needs. The labels keep their own side padding, so two texts never touch.
                val cardColor = barContainerColor.takeOrElse {
                    MaterialTheme.colorScheme.background.copy(alpha = BottomBarAlpha)
                }
                Box(
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = barBottomMargin)
                        .height(navigationBarHeight),
                ) {
                    // The card keeps the dock margin, but the items use the full width: Menu and Search sit
                    // where the collapse and ⋮ buttons of the expanded player sit, centred 24 dp from the edge.
                    Box(
                        Modifier
                            .matchParentSize()
                            .padding(horizontal = BarSideMargin)
                            .background(cardColor, BottomBarDockShape),
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(navigationBarHeight)
                            .selectableGroup()
                            .testTag(NavigationBarSemantics.TAG),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Menu and the items take fixed slots, and the player takes the width between them.
                        BarIconItem(menuItem)
                        Box(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                bottomBarCenter != null -> bottomBarCenter()
                                trailingItem != null -> Row(Modifier.fillMaxSize()) { NavigationBarItem(trailingItem) }
                            }
                        }
                        bottomBarNavItems.forEach { BarIconItem(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarHeader(
    appName: String,
    editState: EditableListState?,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(appName, style = MaterialTheme.typography.titleLarge)

        if (editState != null) {
            IconButton(
                onClick = { editState.toggleEditing() },
            ) {
                Icon(
                    imageVector = if (editState.isEditing) Icons.Default.Done else Icons.Default.Edit,
                    contentDescription = null,
                )
            }
        }
    }
}

@Composable
private fun SidebarSections(
    sections: List<Section>,
    itemOnClick: (NavigationItem) -> Unit,
    editState: EditableListState?,
) {
    // A checkbox of a fixed item lines up with the checkboxes of the reorderable items.
    val reserveHandle = sections.any { it.reorderable }
    Column(
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        sections.forEachIndexed { index, section ->
            if (index != 0) {
                Spacer(modifier = Modifier.height(8.dp))
            }

            SectionTitle(section.title)

            val itemsById = section.items.associateBy { it.id }
            val sectionIds = section.items.map { it.id }
            val orderedIds = editState?.ordered(sectionIds) ?: sectionIds
            if (section.reorderable && editState?.isEditing == true) {
                // The list holds ids, which stay equal across recompositions, so a drag survives them.
                ReorderableColumn(
                    list = orderedIds,
                    onSettle = { from, to -> editState.move(sectionIds, from, to) },
                ) { _, id, _ ->
                    ReorderableItem {
                        itemsById[id]?.let { item ->
                            SidebarItem(item, itemOnClick, editState) {
                                Icon(
                                    imageVector = TablerIcons.GripVertical,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.draggableHandle().size(DragHandleSize),
                                )
                            }
                        }
                    }
                }
            } else {
                orderedIds.mapNotNull { itemsById[it] }.forEach { item ->
                    if (item.enabled || editState?.isEditing == true) {
                        SidebarItem(item, itemOnClick, editState) {
                            if (reserveHandle && item.editable && editState?.isEditing == true) {
                                Spacer(Modifier.size(DragHandleSize))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarItem(
    item: NavigationItem,
    onClick: (NavigationItem) -> Unit,
    editState: EditableListState?,
    dragHandle: @Composable () -> Unit = {},
) {
    NavigationDrawerItem(
        label = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(item.label, modifier = Modifier.weight(1f))
                if (item.editable && editState?.isEditing == true) {
                    Checkbox(
                        checked = editState.isItemEnabled(item.id),
                        onCheckedChange = { checked ->
                            editState.setItemEnabled(item.id, checked)
                        },
                    )
                }
                dragHandle()
            }
        },
        icon = {
            Icon(
                item.icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
        },
        selected = item.selected,
        onClick = { onClick(item) },
    )
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        title,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        style = MaterialTheme.typography.titleMedium,
    )
}

/** How many buttons of the vertical bar fit between the system areas above and below it. */
@Composable
private fun verticalBarCapacity(area: VerticalBarArea): Int {
    val density = LocalDensity.current
    val windowHeight = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    return ((windowHeight - area.top - area.bottom) / VerticalBarWidth).toInt().coerceAtLeast(0)
}

/**
 * The navigation bar for a [VerticalBarArea]: icons only, because the strip is too narrow for labels.
 * The [playbackItems] come first.
 *
 * The strip is shared with the status bar and the Dynamic Island, which grows downwards when a Live
 * Activity arrives. Buttons that no longer fit move into an overflow menu, as Apple's guidelines ask.
 */
@Composable
private fun VerticalNavigationBar(
    playbackItems: List<PlaybackItem>,
    items: List<NavigationItem>,
    moreLabel: String,
    area: VerticalBarArea,
    modifier: Modifier = Modifier,
) {
    // Never more buttons than the area the system left for the bar; with room for one, only "more".
    val capacity = verticalBarCapacity(area)
    if (capacity == 0) return
    val entries = playbackItems.map { it.toBarEntry() } + items.map { it.toBarEntry() }
    val visible = if (capacity >= 2 && entries.size <= capacity) entries else entries.take(capacity - 1)
    val overflow = entries.drop(visible.size)
    var overflowOpen by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .width(VerticalBarWidth)
            .testTag(NavigationBarSemantics.TAG),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
        shadowElevation = 3.dp,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            visible.forEach { entry ->
                VerticalBarButton(entry)
            }
            if (overflow.isNotEmpty()) {
                Box {
                    VerticalBarButton(
                        VerticalBarEntry(
                            icon = Icons.Default.MoreVert,
                            contentDescription = moreLabel,
                            label = moreLabel,
                            selected = overflow.any { it.selected },
                            enabled = true,
                            onClick = { overflowOpen = true },
                        ),
                    )
                    DropdownMenu(
                        modifier = Modifier.menuHeightBound(),
                        expanded = overflowOpen,
                        onDismissRequest = { overflowOpen = false },
                    ) {
                        overflow.forEach { entry ->
                            DropdownMenuItem(
                                text = { Text(entry.label) },
                                enabled = entry.enabled,
                                leadingIcon = { Icon(entry.icon, contentDescription = null) },
                                onClick = {
                                    overflowOpen = false
                                    entry.onClick()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalBarButton(entry: VerticalBarEntry) {
    IconButton(
        modifier = Modifier.size(VerticalBarWidth),
        onClick = entry.onClick,
        enabled = entry.enabled,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(
                    color = if (entry.selected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        Color.Transparent
                    },
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = entry.icon,
                contentDescription = entry.contentDescription,
            )
        }
    }
}

/** One button of the vertical bar, from a [PlaybackItem] or a [NavigationItem]. */
private class VerticalBarEntry(
    val icon: ImageVector,
    val label: String,
    val contentDescription: String,
    val selected: Boolean,
    val enabled: Boolean,
    val onClick: () -> Unit,
)

private fun PlaybackItem.toBarEntry() = VerticalBarEntry(
    icon = icon,
    label = label,
    contentDescription = label,
    selected = false,
    enabled = enabled,
    onClick = onClick,
)

private fun NavigationItem.toBarEntry() = VerticalBarEntry(
    icon = icon,
    label = overflowLabel ?: label,
    contentDescription = contentDescription ?: label,
    selected = selected,
    enabled = true,
    onClick = onClick,
)

private val VerticalBarWidth = 56.dp

private val DragHandleSize = 20.dp

@Composable
private fun RowScope.NavigationBarItem(item: NavigationItem) {
    NavigationBarItem(
        modifier = Modifier.clearAndSetSemantics {
            role = Role.Tab
            selected = item.selected
            contentDescription = item.contentDescription ?: item.label
        },
        selected = item.selected,
        onClick = item.onClick,
        icon = {
            Box {
                Icon(item.icon, contentDescription = null)
                item.badgeColor?.let { StatusBadge(it) }
            }
        },
        label = { BarLabel(item) },
    )
}

/**
 * An icon-only item of the bottom bar (Menu, Search): a 48 dp icon button like the collapse and ⋮ buttons of
 * the expanded player. A selected item shows in the primary colour, without the M3 pill, which would stick out
 * past the player card at this position.
 */
@Composable
private fun BarIconItem(item: NavigationItem) {
    Box(
        modifier = Modifier
            .size(BarIconItemSize)
            .clip(CircleShape)
            .selectable(selected = item.selected, onClick = item.onClick, role = Role.Tab)
            .semantics { contentDescription = item.contentDescription ?: item.label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            item.icon,
            contentDescription = null,
            tint = if (item.selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        item.badgeColor?.let { StatusBadge(it) }
    }
}

@Composable
private fun BarLabel(item: NavigationItem) {
    when {
        item.marqueeLabel -> ScrollingBarLabel(item.label, modifier = Modifier.padding(horizontal = LabelSidePadding))
        else -> Text(
            item.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = LabelSidePadding),
        )
    }
}

private val BarIconItemSize = 48.dp

private val BottomInsetOverlap = 12.dp

// The collapsed player card keeps 8 dp to the sides, so the bar (and the dock behind the player) sits one
// 4 dp rim outside it, like the web frontend.
private val BarSideMargin = 4.dp
private val BarBottomMinMargin = 8.dp


// Each label keeps this space to its slot edges, so two labels are always at least twice this apart.
private val LabelSidePadding = 4.dp

/** The tint of the web frontend's bar (`BottomNavigation.vue`): the background colour at 70%, over the wash. */
private const val BottomBarAlpha = 0.7f

/** A dot on the bottom-end corner of the icon, ringed in the bar colour so it reads over the glyph. */
@Composable
private fun BoxScope.StatusBadge(color: Color) {
    Box(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .offset(x = 2.dp, y = 2.dp)
            .size(10.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
            .padding(1.dp)
            .background(color, CircleShape),
    )
}

data class Section(
    val title: String,
    val items: List<NavigationItem>,
    /** In edit mode, the items get drag handles and move within this section only. */
    val reorderable: Boolean = false,
)

data class NavigationItem(
    val selected: Boolean,
    val onClick: () -> Unit,
    val icon: ImageVector,
    val label: String,
    val contentDescription: String? = null,
    /** Colour of the status dot on the icon, or null for no dot. Shown in the bottom bar only. */
    val badgeColor: Color? = null,
    val marqueeLabel: Boolean = false,
    /** False leaves the item out of the bottom bar. It stays in the menu, the rail and the vertical bar. */
    val inBottomBar: Boolean = true,
    val enabled: Boolean = true,
    val editable: Boolean = false,
    val id: String = label,
    /** Text for the vertical overflow menu. Null uses [label]. */
    val overflowLabel: String? = null,
)

/**
 * A playback button of the vertical bar, for example Play or Next. Only the vertical bar shows it.
 * While [enabled] is false, the button shows dimmed and ignores taps.
 */
data class PlaybackItem(
    val icon: ImageVector,
    val label: String,
    val enabled: Boolean,
    val onClick: () -> Unit,
)

fun <T : NavKey> MultiBackStack<T>.createNavigationItem(
    backStack: Int,
    icon: ImageVector,
    label: String,
    screenState: ScreenState? = null,
): NavigationItem {
    return NavigationItem(
        selected = currentBackStack == backStack,
        onClick = {
            if (this.currentBackStack == backStack) {
                resetCurrentBackStack(screenState)
            } else {
                currentBackStack = backStack
            }
        },
        icon = icon,
        label = label,
    )
}

object NavigationBarSemantics {
    const val TAG = "NavBar"
}

object NavigationDrawerSemantics {
    const val TAG = "NavDrawer"
}

@Preview
@Composable
fun PreviewAdaptiveNavigationBarLayout(drawerOpen: Boolean = false) {
    AdaptiveNavigationBarLayout(
        appName = "Drawer Title",
        sections = listOf(
            Section(
                title = "Section 1",
                items = listOf(
                    NavigationItem(
                        selected = true,
                        onClick = {},
                        icon = Icons.Default.Home,
                        label = "Home",
                    ),
                ),
            ),
            Section(
                title = "Section 2",
                items = listOf(
                    NavigationItem(
                        selected = false,
                        onClick = {},
                        icon = Icons.Default.Settings,
                        label = "Settings",
                    ),
                ),
            ),
        ),
        drawerState = rememberDrawerState(if (drawerOpen) DrawerValue.Open else DrawerValue.Closed),
        menuLabel = "Menu",
        moreLabel = "More",
    ) { contentPadding, _ ->
        Text(
            modifier = Modifier.padding(contentPadding),
            text = "Content",
        )
    }
}

@Preview
@Composable
fun PreviewAdaptiveNavigationBarLayoutDrawerOpen() {
    PreviewAdaptiveNavigationBarLayout(drawerOpen = true)
}

@Preview(
    widthDp = WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND,
    heightDp = WindowSizeClass.HEIGHT_DP_EXPANDED_LOWER_BOUND,
)
@Composable
fun PreviewAdaptiveNavigationBarLayoutExpanded() {
    PreviewAdaptiveNavigationBarLayout()
}
