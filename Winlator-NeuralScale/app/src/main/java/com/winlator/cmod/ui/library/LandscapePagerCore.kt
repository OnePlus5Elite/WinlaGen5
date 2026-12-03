package com.winlator.cmod.ui.library

import com.winlator.cmod.ui.uiStr
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.drawerlayout.widget.DrawerLayout
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import com.winlator.cmod.stores.LudashiStore
import com.winlator.cmod.ui.KeepLandscapeChromeHidden
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LandscapePagerCore(
    items: List<LibraryItem>,
    selectedShortcutPath: MutableState<String?>,
    callbacks: LibraryCallbacks,
    header: @Composable () -> Unit,
    footerActions: @Composable (LibraryItem) -> Unit,
    bottomActions: @Composable () -> Unit,
    sideNavigationInset: Dp = 0.dp
) {
    val selected = items.firstOrNull { it.shortcutPath == selectedShortcutPath.value } ?: items.first()
    val environmentLabel = libraryEnvironmentLabel(selected)
    val activity = LocalContext.current as? MainActivity
    val context = LocalContext.current.applicationContext

    KeepLandscapeChromeHidden(activity)

    DisposableEffect(activity) {
        val drawer = activity?.findViewById<DrawerLayout>(R.id.DrawerLayout)
        drawer?.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)
        onDispose {
            if (activity?.resources?.configuration?.orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
                drawer?.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED)
            }
        }
    }

    LaunchedEffect(items.map { it.id }, selectedShortcutPath.value) {
        val current = items.firstOrNull { it.shortcutPath == selectedShortcutPath.value } ?: items.first()
        if (selectedShortcutPath.value != current.shortcutPath) {
            selectedShortcutPath.value = current.shortcutPath
            context.getSharedPreferences("library_compose_state", android.content.Context.MODE_PRIVATE)
                .edit().putString("selected_shortcut_path", current.shortcutPath).apply()
        }
    }

    RequestArtworkCompat(selected, callbacks)

    Box(Modifier.fillMaxSize().clipToBounds().background(MaterialTheme.colorScheme.background)) {
        PagerImage(
            userArtworkPath(selected) ?: selected.bannerPath ?: selected.coverPath,
            selected.fallbackIcon,
            Modifier.fillMaxSize().blur(38.dp)
        )
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = .65f)))
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.scrim.copy(alpha = .22f),
                        Color.Transparent,
                        MaterialTheme.colorScheme.scrim.copy(alpha = .62f)
                    )
                )
            )
        )
        Column(
            Modifier.fillMaxSize().padding(
                start = 26.dp,
                top = 12.dp,
                end = 22.dp + sideNavigationInset,
                bottom = 14.dp
            )
        ) {
            header()
            Spacer(Modifier.height(9.dp))
            Row(
                Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(228.dp),
                    modifier = Modifier.weight(1.08f).fillMaxHeight(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp, end = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items, key = { it.id }) { candidate ->
                        val isSelected = candidate.shortcutPath == selected.shortcutPath
                        Surface(
                            onClick = {
                                selectedShortcutPath.value = candidate.shortcutPath
                                context.getSharedPreferences("library_compose_state", android.content.Context.MODE_PRIVATE)
                                    .edit().putString("selected_shortcut_path", candidate.shortcutPath).apply()
                            },
                            modifier = Modifier.fillMaxWidth().aspectRatio(252f / 224f).semantics { contentDescription = candidate.name },
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.scrim.copy(alpha = .28f),
                            border = BorderStroke(
                                if (isSelected) 2.dp else 1.dp,
                                Color.White.copy(alpha = if (isSelected) .86f else .22f)
                            )
                        ) {
                            Box(Modifier.fillMaxSize().clipToBounds()) {
                                PagerImage(
                                    userArtworkPath(candidate) ?: candidate.coverPath ?: candidate.bannerPath ?: candidate.iconPath,
                                    candidate.fallbackIcon,
                                    Modifier.fillMaxSize()
                                )
                                LandscapeStoreBadge(candidate, Modifier.align(Alignment.TopEnd).padding(10.dp))
                            }
                        }
                    }
                }
                Column(
                    Modifier.weight(.92f).fillMaxHeight().padding(bottom = 18.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        selected.name,
                        color = Color.White,
                        fontSize = 42.sp,
                        lineHeight = 46.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        environmentLabel.ifBlank { selected.containerName },
                        color = Color.White.copy(alpha = .72f),
                        fontSize = 20.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { callbacks.onOpen(selected.shortcutPath) },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = .18f),
                            contentColor = Color.White,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = .24f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    uiStr(R.string.ui_view_details),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            onClick = { callbacks.onRun(selected.shortcutPath) },
                            modifier = Modifier.size(54.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.PlayArrow,
                                    uiStr(R.string.play),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                            footerActions(selected)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        bottomActions()
                    }
                }
            }
        }
    }
}

@Composable
private fun LandscapeStoreBadge(item: LibraryItem, modifier: Modifier) {
    val (label, logo) = when {
        item.steamAppId != null || item.shortcutPath.startsWith("steam://") -> "Steam" to R.drawable.ic_steam
        item.shortcutPath.startsWith("gog://") -> "GOG" to R.drawable.ic_gog
        else -> LudashiStore.fromPath(item.shortcutPath)?.let { it.title to it.icon } ?: return
    }
    Surface(modifier = modifier, shape = CircleShape, color = Color(0xFF171820).copy(alpha = .9f)) {
        Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
            Icon(
                painterResource(logo),
                label,
                Modifier.size(26.dp),
                tint = if (logo == R.drawable.ic_steam) Color.White else Color.Unspecified
            )
        }
    }
}

private fun userArtworkPath(item: LibraryItem): String? =
    item.iconPath?.takeIf { it.endsWith(".user.png", ignoreCase = true) }

@Composable
private fun PagerImage(path: String?, fallback: Bitmap?, modifier: Modifier) {
    val artworkRevision = LibraryImageCache.revision
    val cacheKey = remember(path, artworkRevision) { LibraryImageCache.keyFor(path) }
    val image by produceState<Bitmap?>(LibraryImageCache.peek(cacheKey) ?: fallback, cacheKey, fallback) {
        value = withContext(Dispatchers.IO) {
            path?.takeIf { File(it).isFile }?.let { LibraryImageCache.load(it) } ?: fallback
        }
    }
    if (image != null) Image(image!!.asImageBitmap(), null, modifier, contentScale = ContentScale.Crop)
    else Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant))
}
