package com.winlator.cmod.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.Menu
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.TextViewCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.navigation.NavigationBarView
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

    private val navigation: BottomNavigationView
    private val sideNavigation: LinearLayout
    private val sideItems = LinkedHashMap<Int, TextView>()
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

        navigation = BottomNavigationView(
            context,
            null,
            com.google.android.material.R.attr.bottomNavigationStyle
        )
        configureBottomNavigation()
        addView(navigation, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        sideNavigation = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, dp(8), 0, dp(8))
        }
        addView(sideNavigation, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        buildSideItems()

        updatePresentation()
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
        refreshSideItems()
    }

    fun setOnItemSelectedListener(listener: NavigationBarView.OnItemSelectedListener?) {
        itemSelectedListener = listener
    }

    fun setItemIconTintList(tintList: ColorStateList?) {
        iconTintList = tintList
        navigation.itemIconTintList = tintList
        refreshSideItems()
    }

    fun setItemTextColor(color: ColorStateList?) {
        textColor = color
        navigation.itemTextColor = color
        refreshSideItems()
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

    fun refreshSideItems() {
        val menu = navigation.menu
        val iconTint = iconTintList
            ?: ContextCompat.getColorStateList(context, R.color.ui_bottom_navigation_item)
            ?: ColorStateList.valueOf(Color.WHITE)
        val labelColor = textColor
            ?: ContextCompat.getColorStateList(context, R.color.ui_bottom_navigation_item)
            ?: ColorStateList.valueOf(Color.WHITE)
        for ((itemId, itemView) in sideItems) {
            val item = menu.findItem(itemId) ?: continue
            val selected = itemId == selectedItemId
            val state = if (selected) intArrayOf(android.R.attr.state_checked) else intArrayOf()
            itemView.text = item.title
            itemView.setCompoundDrawablesWithIntrinsicBounds(null, item.icon, null, null)
            TextViewCompat.setCompoundDrawableTintList(
                itemView,
                ColorStateList.valueOf(iconTint.getColorForState(state, iconTint.defaultColor))
            )
            itemView.setTextColor(labelColor.getColorForState(state, labelColor.defaultColor))
            itemView.setBackgroundResource(
                if (selected) R.drawable.ui_bottom_nav_selected else android.R.color.transparent
            )
            itemView.isSelected = selected
        }
    }

    private fun configureBottomNavigation() {
        navigation.inflateMenu(R.menu.enhanced_bottom_navigation)
        navigation.itemIconSize = dp(24)
        navigation.itemIconTintList = iconTintList
            ?: ContextCompat.getColorStateList(context, R.color.ui_bottom_navigation_item)
        navigation.itemTextColor = textColor
            ?: ContextCompat.getColorStateList(context, R.color.ui_bottom_navigation_item)
        navigation.itemRippleColor = rippleColor ?: ColorStateList.valueOf(0x33FFFFFF)
        navigation.itemBackground = ColorDrawable(Color.TRANSPARENT)
        navigation.setBackgroundColor(Color.TRANSPARENT)
        navigation.setItemTextAppearanceInactive(R.style.BottomNavTextInactive)
        navigation.setItemTextAppearanceActive(R.style.BottomNavTextActive)
        navigation.labelVisibilityMode = NavigationBarView.LABEL_VISIBILITY_LABELED
        navigation.fitsSystemWindows = false
        ViewCompat.setOnApplyWindowInsetsListener(navigation) { target, insets ->
            target.setPadding(0, 0, 0, 0)
            insets
        }
        navigation.setOnItemSelectedListener { item ->
            selectedItemId = item.itemId
            refreshSideItems()
            if (syncingSelection) true
            else itemSelectedListener?.onNavigationItemSelected(item) ?: false
        }
    }

    private fun buildSideItems() {
        sideNavigation.removeAllViews()
        sideItems.clear()
        val menu = navigation.menu
        for (index in 0 until menu.size()) {
            val item = menu.getItem(index)
            if (!item.isVisible) continue
            val itemView = TextView(context).apply {
                id = item.itemId
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                includeFontPadding = false
                setPadding(dp(4), dp(4), dp(4), dp(4))
                isClickable = true
                isFocusable = true
                text = item.title
                setOnClickListener { navigation.setSelectedItemId(item.itemId) }
            }
            itemView.setCompoundDrawablePadding(dp(4))
            sideNavigation.addView(itemView, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(64)))
            sideItems[item.itemId] = itemView
        }
        refreshSideItems()
    }

    private fun updatePresentation() {
        sideLayout = isLandscape()
        navigation.visibility = if (sideLayout) View.GONE else View.VISIBLE
        sideNavigation.visibility = if (sideLayout) View.VISIBLE else View.GONE
        updateBackground()
        updateLayoutParams()
        refreshSideItems()
        ViewCompat.requestApplyInsets(this)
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

    private fun setInitialSelection() {
        syncingSelection = true
        navigation.setSelectedItemId(selectedItemId)
        syncingSelection = false
        refreshSideItems()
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
