@file:Suppress("MagicNumber")

package org.fossify.calendar.tamil.ui

import android.app.AlertDialog
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.fossify.calendar.R

/**
 * UI helpers for YaazhCustomizationActivity: 12-theme visual gallery, custom user image slots,
 * and per-category icon picker (built-in vector/artwork + custom gallery image).
 */
internal object YaazhCustomAssetsUiHelper {
    private const val CARD_W_DP = 104
    private const val CARD_H_DP = 76
    private const val CARD_MARGIN_DP = 8
    private const val CARD_CORNER_DP = 12f
    private const val SWATCH_DOT_DP = 14
    private const val ICON_CELL_DP = 44
    private const val ICON_CELL_PAD_DP = 6
    private const val GRID_COLS = 4
    private const val DIALOG_PAD_DP = 16

    fun buildCuratedThemeStrip(
        context: Context,
        selectedThemeId: Int,
        palette: YaazhThemeHelper.HeritagePalette,
        onSelectTheme: (YaazhThemesCatalog.ThemeSpec) -> Unit,
    ): HorizontalScrollView {
        val density = context.resources.displayMetrics.density
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, (6 * density).toInt(), 0, (6 * density).toInt())
        }
        val useDark = YaazhThemeHelper.isDarkActive(context, selectedThemeId)
        YaazhThemesCatalog.themes.forEach { spec ->
            row.addView(buildThemePreviewCard(context, spec, selectedThemeId, useDark, palette, onSelectTheme))
        }
        return HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        }
    }

    private fun buildThemePreviewCard(
        context: Context,
        spec: YaazhThemesCatalog.ThemeSpec,
        selectedThemeId: Int,
        useDark: Boolean,
        palette: YaazhThemeHelper.HeritagePalette,
        onSelectTheme: (YaazhThemesCatalog.ThemeSpec) -> Unit,
    ): LinearLayout {
        val density = context.resources.displayMetrics.density
        val preview = if (useDark || spec.isDarkFirst) spec.dark else spec.light
        val isSel = spec.id == selectedThemeId
        val strokeW = ((if (isSel) 2.5f else 1f) * density).toInt().coerceAtLeast(1)
        val strokeColor = if (isSel) preview.accentColor else palette.borderColor
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                (CARD_W_DP * density).toInt(),
                (CARD_H_DP * density).toInt()
            ).apply { marginEnd = (CARD_MARGIN_DP * density).toInt() }
            val pad = (6 * density).toInt()
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                setColor(preview.cardColor)
                cornerRadius = CARD_CORNER_DP * density
                setStroke(strokeW, strokeColor)
            }
            setOnClickListener { onSelectTheme(spec) }
            addView(buildSwatchDotsRow(context, preview))
            addView(TextView(context).apply {
                text = YaazhLabels.pickCompact(context, spec.nameTa, spec.nameEn)
                textSize = 11f
                maxLines = 2
                gravity = Gravity.CENTER
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(preview.textColor)
                setPadding(0, (5 * density).toInt(), 0, 0)
            })
        }
    }

    private fun buildSwatchDotsRow(
        context: Context,
        preview: YaazhThemeHelper.HeritagePalette,
    ): LinearLayout {
        val density = context.resources.displayMetrics.density
        val dotSize = (SWATCH_DOT_DP * density).toInt()
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            listOf(preview.backgroundColor, preview.headingColor, preview.accentColor).forEach { dotColor ->
                addView(View(context).apply {
                    layoutParams = LinearLayout.LayoutParams(dotSize, dotSize).apply {
                        marginEnd = (4 * density).toInt()
                    }
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(dotColor)
                        setStroke(1, preview.borderColor)
                    }
                })
            }
        }
    }

    fun showCategoryIconsDialog(
        context: Context,
        onPickImageForCategory: (typeId: String) -> Unit,
        onChanged: () -> Unit,
    ) {
        val categories = YaazhEventCategoryIcons.allCategoryTypes()
        val labels = categories.map { (typeId, defaultRes) ->
            val name = YaazhEventCategoryIcons.contentDescriptionForType(context, typeId)
            val tag = when {
                YaazhCustomAssets.hasCustomAsset(context, YaazhCustomAssets.categorySlot(typeId)) ->
                    " [" + YaazhLabels.pickCompact(context, "சொந்த படம்", "Custom Photo") + "]"
                YaazhEventIconPrefs.iconForCategory(context, typeId) != 0 ->
                    " [" + YaazhLabels.pickCompact(context, "மாற்றப்பட்டது", "Custom Icon") + "]"
                defaultRes != 0 -> ""
                else -> ""
            }
            "$name$tag"
        }.toTypedArray()

        AlertDialog.Builder(context)
            .setTitle(YaazhLabels.pickCompact(context, "நிகழ்வு ஐகான்களை மாற்று", "Customize Category Icons"))
            .setItems(labels) { _, which ->
                val (typeId, defaultRes) = categories[which]
                showSingleCategoryIconPicker(
                    context = context,
                    typeId = typeId,
                    defaultRes = defaultRes,
                    onPickImage = { onPickImageForCategory(typeId) },
                    onChanged = onChanged
                )
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showSingleCategoryIconPicker(
        context: Context,
        typeId: String,
        defaultRes: Int,
        onPickImage: () -> Unit,
        onChanged: () -> Unit,
    ) {
        val density = context.resources.displayMetrics.density
        val padPx = (DIALOG_PAD_DP * density).toInt()
        val title = YaazhEventCategoryIcons.contentDescriptionForType(context, typeId)
        val grid = GridLayout(context).apply {
            columnCount = GRID_COLS
            setPadding(padPx, padPx, padPx, padPx)
        }
        val icons = YaazhEventCategoryIcons.allAvailableIcons()
        var dialog: AlertDialog? = null
        val cellSize = (ICON_CELL_DP * density).toInt()
        val cellPad = (ICON_CELL_PAD_DP * density).toInt()
        icons.forEach { resId ->
            val img = ImageView(context).apply {
                layoutParams = GridLayout.LayoutParams().apply {
                    width = cellSize
                    height = cellSize
                    setMargins(cellPad, cellPad, cellPad, cellPad)
                }
                setPadding(cellPad, cellPad, cellPad, cellPad)
                YaazhArtworkHelper.applyOccasionArtwork(this, resId)
                setOnClickListener {
                    YaazhCustomAssets.clearAsset(context, YaazhCustomAssets.categorySlot(typeId))
                    YaazhEventIconPrefs.saveIconForCategory(
                        context,
                        typeId,
                        if (resId == defaultRes) 0 else resId
                    )
                    dialog?.dismiss()
                    onChanged()
                }
            }
            grid.addView(img)
        }
        val scroll = ScrollView(context).apply { addView(grid) }
        dialog = AlertDialog.Builder(context)
            .setTitle(title)
            .setView(scroll)
            .setPositiveButton(YaazhLabels.pickCompact(context, "சொந்த படம் தேர்வு", "Pick Own Image")) { _, _ ->
                onPickImage()
            }
            .setNeutralButton(YaazhLabels.pickCompact(context, "இயல்புநிலை", "Reset")) { _, _ ->
                YaazhCustomAssets.clearAsset(context, YaazhCustomAssets.categorySlot(typeId))
                YaazhEventIconPrefs.saveIconForCategory(context, typeId, 0)
                onChanged()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
