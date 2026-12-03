package com.winlator.cmod.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Build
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
import androidx.core.graphics.ColorUtils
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
    private val glassBackdrop: View
    private val sideItems = LinkedHashMap<Int, TextView>()
    private var sideLayout = isLandscape()
    private var selectedItemId = R.id.bottom_nav_library
    private var itemSelectedListener: NavigationBarView.OnItemSelectedListener? = null
    private var iconTintList: ColorStateList? = null
    private var textColor: ColorStateList? = null
    private var rippleColor: ColorStateList? = null
    private var backgroundTint: ColorStateList? = null
    private var navigationOutlineColor = 0x33000000
    private var activeIndicatorColor = 0x1F000000
    private var syncingSelection = false
    private var bottomInset = 0
    private var topInset = 0
    private var rightInset = 0
    private var contentUnderSideBar = false

    private val sideWidthPref: Int get() = prefs().getInt("side_nav_width_dp", 92)
    private val sideHeightPref: Int get() = prefs().getInt("side_nav_height_dp", 0)
    private val sideScalePref: Int get() = prefs().getInt("side_nav_scale_pct", 100)
    private val cornerMargin: Int get() = dp(15)
    private val sideEndMargin: Int get() = dp(8)
    private val barHeight: Int get() = dp(78)

    private fun prefs() = android.preference.PreferenceManager.getDefaultSharedPreferences(context)

    private fun sideScale(): Float = (sideScalePref.coerceIn(85, 130) / 100f)

    private fun effectiveSideScale(): Float {
        val requested = sideScale()
        val w = effectiveSideWidth().toFloat()
        val maxLabel = sideItems.values.maxOfOrNull { it.paint.measureText(it.text?.toString().orEmpty()) + dp(12) } ?: dp(52).toFloat()
        val fitByWidth = if (maxLabel <= 0f) requested else (w / maxLabel).coerceAtMost(requested)
        return fitByWidth.coerceAtLeast(0.5f)
    }

    private fun effectiveSideWidth(): Int {
        val screenW = resources.displayMetrics.widthPixels
        val requestedScale = sideScale()
        val minByLabel = ((sideItems.values.maxOfOrNull { it.paint.measureText(it.text?.toString().orEmpty()) } ?: dp(40).toFloat()) * requestedScale + dp(20)).toInt()
        val minW = maxOf(dp(72), minByLabel)
        val maxW = minOf(dp(140), (screenW * 0.25f).toInt())
        val safeMax = maxOf(minW, maxW)
        return sideWidthPref.coerceIn(minW, safeMax)
    }

    private fun effectiveSideHeightMargins(): Pair<Int, Int> {
        val itemMin = (dp(48) * effectiveSideScale()).toInt()
        val contentMin = itemMin * 4 + dp(32)
        val available = height.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
        val maxMargin = maxOf(dp(12), (available - contentMin - topInset - bottomInset) / 2)
        val defaultMargin = dp(19)
        val requested = if (sideHeightPref <= 0) defaultMargin else ((available - dp(sideHeightPref) - topInset - bottomInset) / 2).coerceAtLeast(dp(12))
        val margin = requested.coerceIn(dp(12), maxMargin)
        return margin to margin
    }

    init {
        setPadding(0, 0, 0, 0)
        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val cutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
            bottomInset = maxOf(bars.bottom, cutout.bottom)
            topInset = maxOf(bars.top, cutout.top)
            rightInset = maxOf(bars.right, cutout.right)
            applyInsets(insets)
            insets
        }

        glassBackdrop = View(context).apply {
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            visibility = View.GONE
        }
        addView(glassBackdrop, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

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
            setPadding(dp(6), dp(12), dp(6), dp(12))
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
        updateBackground()
    }

    fun setNavigationPalette(outlineColor: Int, indicatorColor: Int) {
        navigationOutlineColor = outlineColor
        activeIndicatorColor = indicatorColor
        navigation.itemBackground = navigationItemBackground()
        updateBackground()
        refreshSideItems()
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
            val icon = item.icon?.mutate()
            val iconSize = (dp(24) * effectiveSideScale()).toInt()
            icon?.setBounds(0, 0, iconSize, iconSize)
            itemView.setCompoundDrawables(null, icon, null, null)
            TextViewCompat.setCompoundDrawableTintList(
                itemView,
                ColorStateList.valueOf(iconTint.getColorForState(state, iconTint.defaultColor))
            )
            itemView.setTextColor(labelColor.getColorForState(state, labelColor.defaultColor))
            itemView.setTypeface(null, if (selected) Typeface.BOLD else Typeface.NORMAL)
            itemView.background = if (selected) sideActiveIndicator() else null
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
        navigation.itemRippleColor = rippleColor ?: ColorStateList.valueOf(0x14000000)
        navigation.itemBackground = navigationItemBackground()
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
            sideNavigation.addView(
                itemView,
                LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
            )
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
        updateContentInset()
        ViewCompat.requestApplyInsets(this)
    }

    private fun updateLayoutParams() {
        val params = layoutParams as? LayoutParams ?: return
        if (sideLayout) {
            val (topM, bottomM) = effectiveSideHeightMargins()
            params.width = effectiveSideWidth()
            params.height = LayoutParams.MATCH_PARENT
            params.gravity = Gravity.END
            params.marginStart = 0
            params.marginEnd = sideEndMargin + rightInset
            params.topMargin = topM + topInset
            params.bottomMargin = bottomM + bottomInset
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
        setPadding(0, 0, 0, 0)
        updateLayoutParams()
        updateContentInset()
    }

    private fun updateBackground() {
        val base = backgroundTint?.defaultColor ?: Color.BLACK
        val fill = if (sideLayout) glassFill(base) else base
        val stroke = ColorUtils.setAlphaComponent(navigationOutlineColor, if (sideLayout) 96 else 150)
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(if (sideLayout) 28 else 32).toFloat()
            setColor(fill)
            setStroke(dp(if (sideLayout) 1 else 2), stroke)
        }
        clipToOutline = true
        elevation = dp(if (sideLayout) 0 else 12).toFloat()
        updateGlassBackdrop(base)
    }

    private fun navigationItemBackground(): StateListDrawable =
        StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_checked), activeIndicatorLayer(dp(5)))
            addState(intArrayOf(android.R.attr.state_selected), activeIndicatorLayer(dp(5)))
            addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
        }

    private fun activeIndicatorLayer(topInset: Int): LayerDrawable {
        val pill = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(18).toFloat()
            setColor(activeIndicatorColor)
        }
        return LayerDrawable(arrayOf(pill)).apply {
            setLayerWidth(0, dp(64))
            setLayerHeight(0, dp(36))
            setLayerGravity(0, Gravity.TOP or Gravity.CENTER_HORIZONTAL)
            setLayerInsetTop(0, topInset)
        }
    }

    private fun sideActiveIndicator(): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(18).toFloat()
            setColor(activeIndicatorColor)
        }

    private fun updateGlassBackdrop(base: Int) {
        if (!sideLayout) {
            glassBackdrop.visibility = View.GONE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                glassBackdrop.setRenderEffect(null)
            }
            return
        }
        glassBackdrop.visibility = View.VISIBLE
        val gradient = if (isLightSurface(base)) {
            intArrayOf(Color.argb(72, 255, 255, 255), Color.argb(8, 255, 255, 255))
        } else {
            intArrayOf(Color.argb(92, 0, 0, 0), Color.argb(18, 0, 0, 0))
        }
        glassBackdrop.background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, gradient)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            glassBackdrop.setRenderEffect(
                RenderEffect.createBlurEffect(
                    dp(18).toFloat(),
                    dp(18).toFloat(),
                    Shader.TileMode.CLAMP
                )
            )
        }
    }

    private fun glassFill(base: Int): Int =
        if (isLightSurface(base)) Color.argb(56, 255, 255, 255)
        else Color.argb(140, 0, 0, 0)

    private fun isLightSurface(color: Int): Boolean =
        ColorUtils.calculateLuminance(color) > 0.5

    fun setContentUnderSideBar(enabled: Boolean) {
        if (contentUnderSideBar == enabled) return
        contentUnderSideBar = enabled
        updateContentInset()
    }

    fun sideNavigationInsetPx(): Int =
        if (sideLayout) effectiveSideWidth() + sideEndMargin + rightInset else 0

    private fun updateContentInset() {
        val activity = context.findMainActivity() ?: return
        val content = activity.findViewById<View>(R.id.FLFragmentContainer) ?: return
        val params = content.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        val targetEnd = if (!contentUnderSideBar && sideLayout && visibility == View.VISIBLE) {
            effectiveSideWidth() + sideEndMargin + rightInset
        } else {
            0
        }
        if (params.marginEnd != targetEnd) {
            params.marginEnd = targetEnd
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
