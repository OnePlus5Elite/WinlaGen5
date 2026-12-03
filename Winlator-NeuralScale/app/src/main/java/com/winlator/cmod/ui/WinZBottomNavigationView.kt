package com.winlator.cmod.ui

import android.animation.ValueAnimator
import android.content.Context
import android.content.ContextWrapper
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.Menu
import android.view.View
import android.view.ViewGroup
import android.view.animation.PathInterpolator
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
import kotlin.math.abs
import kotlin.math.min

class WinZBottomNavigationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val navigation: BottomNavigationView
    private val capsuleOverlay: View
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
    private val capsulePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val capsuleBounds = RectF()
    private val capsuleFrom = RectF()
    private val capsuleTarget = RectF()
    private val capsuleTemp = RectF()
    private var capsuleAnimator: ValueAnimator? = null
    private var capsuleSnap = true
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

        capsuleOverlay = object : View(context) {
            init {
                isClickable = false
                isFocusable = false
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }

            override fun onDraw(canvas: Canvas) {
                updateCapsuleTarget()
                drawCapsule(canvas)
            }
        }
        addView(capsuleOverlay, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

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

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        capsuleOverlay.invalidate()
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
        capsuleOverlay.invalidate()
    }

    fun setNavigationPalette(outlineColor: Int) {
        navigationOutlineColor = outlineColor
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
            itemView.background = null
            itemView.isSelected = selected
        }
        capsuleOverlay.invalidate()
    }

    private fun configureBottomNavigation() {
        navigation.inflateMenu(R.menu.enhanced_bottom_navigation)
        navigation.itemIconSize = dp(24)
        navigation.itemIconTintList = iconTintList
            ?: ContextCompat.getColorStateList(context, R.color.ui_bottom_navigation_item)
        navigation.itemTextColor = textColor
            ?: ContextCompat.getColorStateList(context, R.color.ui_bottom_navigation_item)
        navigation.itemRippleColor = rippleColor ?: ColorStateList.valueOf(0x14000000)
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
        capsuleSnap = true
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

    private fun updateCapsuleTarget() {
        val target = calculateCapsuleTarget() ?: return
        if (capsuleSnap || capsuleTarget.isEmpty) {
            capsuleAnimator?.cancel()
            capsuleAnimator = null
            capsuleBounds.set(target)
            capsuleTarget.set(target)
            capsuleSnap = false
            return
        }
        if (sameRect(capsuleTarget, target)) return
        capsuleFrom.set(capsuleBounds)
        capsuleTarget.set(target)
        startCapsuleAnimation()
    }

    private fun startCapsuleAnimation() {
        capsuleAnimator?.cancel()
        capsuleAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 270L
            interpolator = PathInterpolator(0.2f, 0f, 0.2f, 1f)
            addUpdateListener { animator ->
                val fraction = animator.animatedFraction
                capsuleBounds.set(
                    lerp(capsuleFrom.left, capsuleTarget.left, fraction),
                    lerp(capsuleFrom.top, capsuleTarget.top, fraction),
                    lerp(capsuleFrom.right, capsuleTarget.right, fraction),
                    lerp(capsuleFrom.bottom, capsuleTarget.bottom, fraction)
                )
                capsuleOverlay.invalidate()
            }
            start()
        }
    }

    private fun calculateCapsuleTarget(): RectF? {
        if (width == 0) return null
        val itemView = if (sideLayout) {
            sideItems[selectedItemId]
        } else {
            findDescendant(navigation, selectedItemId)
        }
        if (itemView == null || itemView.width == 0 || itemView.height == 0) return null
        val bounds = boundsInHost(itemView)
        return if (sideLayout) {
            RectF(
                bounds.left + dp(4),
                bounds.top + dp(3),
                bounds.right - dp(4),
                bounds.bottom - dp(3)
            )
        } else {
            val capsuleWidth = min(dp(64).toFloat(), (bounds.width() - dp(8)).coerceAtLeast(dp(40).toFloat()))
            val capsuleHeight = min(dp(36).toFloat(), (bounds.height() - dp(10)).coerceAtLeast(dp(28).toFloat()))
            val left = bounds.centerX() - capsuleWidth / 2f
            val top = bounds.top + dp(5)
            RectF(left, top, left + capsuleWidth, top + capsuleHeight)
        }
    }

    private fun boundsInHost(view: View): RectF {
        var x = 0f
        var y = 0f
        var current: View = view
        while (current !== this) {
            x += current.left + current.translationX
            y += current.top + current.translationY
            current = current.parent as? View ?: break
        }
        return RectF(x, y, x + view.width, y + view.height)
    }

    private fun findDescendant(root: ViewGroup, id: Int): View? {
        for (index in 0 until root.childCount) {
            val child = root.getChildAt(index)
            if (child.id == id) return child
            if (child is ViewGroup) findDescendant(child, id)?.let { return it }
        }
        return null
    }

    private fun drawCapsule(canvas: Canvas) {
        if (capsuleBounds.isEmpty) return
        val base = backgroundTint?.defaultColor ?: Color.BLACK
        val light = isLightSurface(base)
        val fill = convexFill(base, light)
        val top = ColorUtils.blendARGB(fill, Color.WHITE, if (light) 0.14f else 0.04f)
        val bottom = ColorUtils.blendARGB(fill, Color.BLACK, if (light) 0.06f else 0.22f)
        val radius = min(capsuleBounds.height() / 2f, dp(18).toFloat())
        val offset = dp(2).toFloat()

        capsulePaint.style = Paint.Style.FILL
        capsulePaint.shader = null
        capsulePaint.color = Color.argb(if (light) 36 else 170, 0, 0, 0)
        capsuleTemp.set(capsuleBounds)
        capsuleTemp.offset(offset, offset)
        canvas.drawRoundRect(capsuleTemp, radius, radius, capsulePaint)

        capsulePaint.color = Color.argb(if (light) 190 else 26, 255, 255, 255)
        capsuleTemp.set(capsuleBounds)
        capsuleTemp.offset(-offset * 0.5f, -offset * 0.5f)
        canvas.drawRoundRect(capsuleTemp, radius, radius, capsulePaint)

        capsulePaint.shader = LinearGradient(
            capsuleBounds.left,
            capsuleBounds.top,
            capsuleBounds.right,
            capsuleBounds.bottom,
            intArrayOf(top, fill, bottom),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(capsuleBounds, radius, radius, capsulePaint)

        capsulePaint.style = Paint.Style.STROKE
        capsulePaint.strokeWidth = dp(1).toFloat()
        capsulePaint.shader = LinearGradient(
            capsuleBounds.left,
            capsuleBounds.top,
            capsuleBounds.right,
            capsuleBounds.bottom,
            intArrayOf(
                Color.argb(if (light) 150 else 30, 255, 255, 255),
                Color.TRANSPARENT,
                Color.argb(if (light) 28 else 90, 0, 0, 0)
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(capsuleBounds, radius, radius, capsulePaint)

        capsulePaint.shader = null
        capsulePaint.style = Paint.Style.FILL
    }

    private fun convexFill(base: Int, light: Boolean): Int {
        val fill = ColorUtils.blendARGB(
            base,
            if (light) Color.WHITE else Color.BLACK,
            if (light) 0.08f else 0.10f
        )
        return if (!light && ColorUtils.calculateLuminance(fill) < 0.006f) {
            ColorUtils.blendARGB(base, Color.WHITE, 0.035f)
        } else {
            fill
        }
    }

    private fun sameRect(first: RectF, second: RectF): Boolean =
        abs(first.left - second.left) < 0.5f &&
            abs(first.top - second.top) < 0.5f &&
            abs(first.right - second.right) < 0.5f &&
            abs(first.bottom - second.bottom) < 0.5f

    private fun lerp(start: Float, end: Float, fraction: Float): Float =
        start + (end - start) * fraction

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
