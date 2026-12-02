package com.winlator.cmod.stores

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import com.winlator.cmod.gog.GogActivity
import com.winlator.cmod.gog.GogSettings
import com.winlator.cmod.gog.GogSettingsActivity
import com.winlator.cmod.steam.SteamActivity
import com.winlator.cmod.steam.SteamSettings
import com.winlator.cmod.steam.StoreSettingsActivity
import com.winlator.cmod.ui.LandscapeMainNavigation
import com.winlator.cmod.ui.navigationBottomPadding
import com.winlator.cmod.ui.theme.WinZTheme
import com.winlator.cmod.ui.uiStr

class StoresHubFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, parent: ViewGroup?, state: Bundle?): View {
        val activity = requireActivity() as MainActivity
        activity.supportActionBar?.setTitle(R.string.steam_ui_stores)
        return ComposeView(requireContext()).apply {
            setContent {
                WinZTheme {
                    StoresHubScreen(activity)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val activity = requireActivity() as MainActivity
        activity.supportActionBar?.setTitle(R.string.steam_ui_stores)
        activity.setBottomNavigationVisible(true)
        activity.setMainToolbarVisible(true)
    }

    @Composable
    private fun StoresHubScreen(activity: MainActivity) {
        val context = LocalContext.current
        val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        val stores = listOf(
            HubStore(
                title = uiStr(R.string.store_name_steam),
                icon = R.drawable.ic_steam,
                tint = MaterialTheme.colorScheme.onPrimary,
                featured = true,
                onClick = {
                    context.startActivity(
                        if (SteamSettings.enabled(context)) Intent(context, SteamActivity::class.java)
                        else Intent(context, StoreSettingsActivity::class.java)
                    )
                }
            ),
            HubStore(
                title = uiStr(R.string.store_name_itch),
                icon = R.drawable.ic_itch,
                tint = Color.Unspecified,
                featured = false,
                onClick = {
                    val store = LudashiStore.ITCH
                    context.startActivity(
                        Intent(
                            context,
                            if (store.enabled(context)) StoreActivity::class.java else StoreSettingsScreen::class.java
                        ).putExtra("store", store.id)
                    )
                }
            ),
            HubStore(
                title = uiStr(R.string.store_name_gog),
                icon = R.drawable.ic_gog,
                tint = Color.Unspecified,
                featured = false,
                onClick = {
                    context.startActivity(
                        if (GogSettings.enabled(context)) Intent(context, GogActivity::class.java)
                        else Intent(context, GogSettingsActivity::class.java)
                    )
                }
            )
        )

        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        ) {
            if (landscape) {
                LandscapeMainNavigation(
                    activity = activity,
                    selected = R.id.bottom_nav_stores,
                    title = uiStr(R.string.steam_ui_stores)
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 12.dp,
                    bottom = navigationBottomPadding(true)
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "description") {
                    Text(
                        uiStr(R.string.stores_hub_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                items(stores, key = { it.title }) { store ->
                    StoreHubCard(store)
                }
            }
        }
    }

    @Composable
    private fun StoreHubCard(store: HubStore) {
        val contentDescription = uiStr(R.string.store_open, store.title)
        val containerColor = if (store.featured) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainer
        val contentColor = if (store.featured) MaterialTheme.colorScheme.onPrimaryContainer
        else MaterialTheme.colorScheme.onSurface
        val supportingColor = if (store.featured) contentColor.copy(alpha = .76f)
        else MaterialTheme.colorScheme.onSurfaceVariant

        Surface(
            onClick = store.onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
                .semantics { this.contentDescription = contentDescription },
            shape = RoundedCornerShape(24.dp),
            color = containerColor,
            contentColor = contentColor
        ) {
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    modifier = Modifier.size(64.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = .92f)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            painterResource(store.icon),
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = store.tint
                        )
                    }
                }
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        store.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        uiStr(R.string.store_hub_subtitle),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = supportingColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    private data class HubStore(
        val title: String,
        val icon: Int,
        val tint: Color,
        val featured: Boolean,
        val onClick: () -> Unit
    )
}
