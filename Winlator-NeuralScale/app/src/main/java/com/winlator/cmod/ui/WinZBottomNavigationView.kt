package com.winlator.cmod.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.Menu
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.navigation.NavigationBarView
import com.google.android.material.navigationrail.NavigationRailView
import com.winlator.cmod.ContainersFragment
import com.winlator.cmod.FileManagerFragment
import com.winlator.cmod.InputControlsFragment
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import com.winlator.cmod.SettingsFragment
import com.winlator.cmod.ShortcutsFragment
import com.winlator.cmod.stores.StoresHubFragment

class WinZBottomNavigationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private var navigation: NavigationBarView
    private var sideLayout = isLandscape()
    private var selectedItemId = R.id.bottom_nav_library
    private var itemSelectedListener: NavigationBarView.OnItemSelectedListener? = null
    private var iconTintList: ColorStateList? = null
    private var textColor: ColorStateList? = null
    private var rippleColor: ColorStateList? = null
    private var backgroundTint: ColorStateList? = null
    private var syncingSelection = false
    private var bottomInset = 0

    private val sideWidth: Int get() = dp(88)
    private val cornerMargin: Int get() = dp(16)
    private val barHeight: Int get() = dp(72)

    init {
        setPadding(0, 0, 0, 0)
        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            bottomInset = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            applyInsets(insets)
            insets
        }
        navigation = createNavigationView(sideLayout)
        configureNavigation(navigation, sideLayout)
        addView(navigation, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        updateBackground()
        updateLayoutParams()
        setInitialSelection()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        ViewCompat.requestApplyInsets(this)
        post {
            updatePresentation()
            restoreForCurrentOrientation()
            updateContentInset()
        }
    }

    override fun onWindowVisibilityChanged(windowVisibility: Int) {
        super.onWindowVisibilityChanged(windowVisibility)
        if (windowVisibility == View.VISIBLE) {
            post {
                updatePresentation()
                restoreForCurrentOrientation()
                updateContentInset()
            }
        }
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (hasWindowFocus) {
            post {
                updatePresentation()
                restoreForCurrentOrientation()
                updateContentInset()
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        post {
            updatePresentation()
            restoreForCurrentOrientation()
            updateContentInset()
        }
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (changedView === this) post { updateContentInset() }
    }

    override fun setVisibility(visibility: Int) {
        super.setVisibility(visibility)
        updateContentInset()
    }

    fun getMenu(): Menu = navigation.menu

    fun getSelectedItemId(): Int = navigation.selectedItemId

    fun setSelectedItemId(itemId: Int) {
        selectedItemId = itemId
        syncingSelection = true
        navigation.setSelectedItemId(itemId)
        syncingSelection = false
    }

    fun setOnItemSelectedListener(listener: NavigationBarView.OnItemSelectedListener?) {
        itemSelectedListener = listener
    }

    fun setItemIconTintList(tintList: ColorStateList?) {
        iconTintList = tintList
        navigation.itemIconTintList = tintList
    }

    fun setItemTextColor(color: ColorStateList?) {
        textColor = color
        navigation.itemTextColor = color
    }

    fun setItemRippleColor(color: ColorStateList?) {
        rippleColor = color
        navigation.itemRippleColor = color
    }

    fun setNavigationBackgroundTint(tintList: ColorStateList?) {
        backgroundTint = tintList
        ViewCompat.setBackgroundTintList(this, tintList)
    }

    fun refreshForOrientation() {
        updatePresentation()
        updateContentInset()
        ViewCompat.requestApplyInsets(this)
    }

    private fun updatePresentation() {
        val desiredSideLayout = isLandscape()
        if (desiredSideLayout == sideLayout) {
            updateLayoutParams()
            return
        }
        val previous = navigation
        val replacement = createNavigationView(desiredSideLayout)
        configureNavigation(replacement, desiredSideLayout)
        copyMenuState(previous, replacement)
        removeView(previous)
        sideLayout = desiredSideLayout
        navigation = replacement
        addView(replacement, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        updateBackground()
        updateLayoutParams()
        ViewCompat.requestApplyInsets(this)
    }

    private fun createNavigationView(side: Boolean): NavigationBarView =
        if (side) NavigationRailView(context)
        else BottomNavigationView(context, null, com.google.android.material.R.attr.bottomNavigationStyle)

    private fun configureNavigation(view: NavigationBarView, side: Boolean) {
        view.inflateMenu(R.menu.enhanced_bottom_navigation)
        view.itemIconSize = dp(24)
        view.itemIconTintList = iconTintList
            ?: ContextCompat.getColorStateList(context, R.color.ui_bottom_navigation_item)
        view.itemTextColor = textColor
            ?: ContextCompat.getColorStateList(context, R.color.ui_bottom_navigation_item)
        view.itemRippleColor = rippleColor ?: ColorStateList.valueOf(0x33FFFFFF)
        view.itemBackground = ColorDrawable(Color.TRANSPARENT)
        view.setBackgroundColor(Color.TRANSPARENT)
        view.setItemTextAppearanceInactive(R.style.BottomNavTextInactive)
        view.setItemTextAppearanceActive(R.style.BottomNavTextActive)
        view.labelVisibilityMode = NavigationBarView.LABEL_VISIBILITY_LABELED
        view.fitsSystemWindows = false
        if (view is NavigationRailView) {
            view.menuGravity = Gravity.CENTER
            view.minimumWidth = sideWidth
        }
        ViewCompat.setOnApplyWindowInsetsListener(view) { target, insets ->
            if (side) target.setPadding(dp(4), dp(8), dp(4), dp(8))
            else target.setPadding(0, 0, 0, 0)
            insets
        }
        view.setOnItemSelectedListener { item ->
            selectedItemId = item.itemId
            if (syncingSelection) true
            else itemSelectedListener?.onNavigationItemSelected(item) ?: false
        }
    }

    private fun copyMenuState(from: NavigationBarView, to: NavigationBarView) {
        for (index in 0 until from.menu.size()) {
            val oldItem = from.menu.getItem(index)
            val newItem = to.menu.findItem(oldItem.itemId) ?: continue
            newItem.icon = oldItem.icon
            newItem.title = oldItem.title
            newItem.isCheckable = oldItem.isCheckable
        }
        selectedItemId = from.selectedItemId.takeIf { it != 0 } ?: selectedItemId
        syncingSelection = true
        to.setSelectedItemId(selectedItemId)
        syncingSelection = false
    }

    private fun setInitialSelection() {
        syncingSelection = true
        navigation.setSelectedItemId(selectedItemId)
        syncingSelection = false
    }

    private fun updateLayoutParams() {
        val params = layoutParams as? LayoutParams ?: return
        if (sideLayout) {
            params.width = sideWidth
            params.height = LayoutParams.MATCH_PARENT
            params.gravity = Gravity.END or Gravity.TOP
            params.marginStart = 0
            params.marginEnd = 0
            params.topMargin = 0
            params.bottomMargin = 0
        } else {
            params.width = LayoutParams.MATCH_PARENT
            params.height = barHeight
            params.gravity = Gravity.BOTTOM
            params.marginStart = cornerMargin
            params.marginEnd = cornerMargin
            params.topMargin = 0
            params.bottomMargin = cornerMargin + bottomInset
        }
        layoutParams = params
    }

    private fun applyInsets(insets: WindowInsetsCompat) {
        val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        if (sideLayout) setPadding(0, systemBars.top, 0, systemBars.bottom)
        else setPadding(0, 0, 0, 0)
        updateLayoutParams()
        updateContentInset()
    }

    private fun updateBackground() {
        setBackgroundResource(if (sideLayout) R.drawable.ui_side_nav_shell else R.drawable.ui_bottom_nav_shell)
        clipToOutline = true
        elevation = dp(12).toFloat()
        ViewCompat.setBackgroundTintList(this, backgroundTint)
    }

    private fun updateContentInset() {
        val activity = context.findMainActivity() ?: return
        val content = activity.findViewById<View>(R.id.FLFragmentContainer) ?: return
        val params = content.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        val reserved = if (sideLayout && visibility == View.VISIBLE) sideWidth else 0
        if (params.marginEnd != reserved) {
            params.marginEnd = reserved
            content.layoutParams = params
        }
    }

    private fun restoreForCurrentOrientation() {
        val activity = context.findMainActivity() ?: return
        val current = activity.supportFragmentManager.findFragmentById(R.id.FLFragmentContainer)
        val topLevel = current is ShortcutsFragment ||
            current is ContainersFragment ||
            current is InputControlsFragment ||
            current is SettingsFragment ||
            current is FileManagerFragment ||
            current is StoresHubFragment
        if (topLevel && visibility != View.VISIBLE) visibility = View.VISIBLE
    }

    private fun isLandscape(): Boolean =
        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}

private tailrec fun Context.findMainActivity(): MainActivity? = when (this) {
    is MainActivity -> this
    is ContextWrapper -> baseContext.findMainActivity()
    else -> null
}
