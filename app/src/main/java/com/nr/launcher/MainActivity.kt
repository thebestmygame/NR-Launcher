package com.nr.launcher

import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    enum class LauncherStyle(val label: String) {
        IPHONE("iPhone Style"),
        WINDOWS("Windows Phone Style"),
        HUAWEI("Huawei Style"),
        SAMSUNG("Samsung Style")
    }

    data class AppInfo(
        val label: String,
        val packageName: String,
        val icon: Drawable
    )

    private lateinit var rootContainer: FrameLayout
    private lateinit var contentContainer: LinearLayout
    private val prefs by lazy { getSharedPreferences("nr_launcher_prefs", MODE_PRIVATE) }
    private var installedApps: List<AppInfo> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installedApps = loadInstalledApps()
        buildBaseLayout()
        renderLauncher(getSavedStyle())
    }

    private fun getSavedStyle(): LauncherStyle {
        val saved = prefs.getString("launcher_style", LauncherStyle.SAMSUNG.name)
        return try {
            LauncherStyle.valueOf(saved ?: LauncherStyle.SAMSUNG.name)
        } catch (_: Exception) {
            LauncherStyle.SAMSUNG
        }
    }

    private fun saveStyle(style: LauncherStyle) {
        prefs.edit().putString("launcher_style", style.name).apply()
    }

    private fun loadInstalledApps(): List<AppInfo> {
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val pm: PackageManager = packageManager
        val resolveInfos = pm.queryIntentActivities(intent, 0)
        return resolveInfos
            .filter { it.activityInfo.packageName != packageName }
            .map { info ->
                AppInfo(
                    label = info.loadLabel(pm).toString(),
                    packageName = info.activityInfo.packageName,
                    icon = info.loadIcon(pm)
                )
            }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    private fun buildBaseLayout() {
        rootContainer = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val scrollView = ScrollView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            isFillViewport = true
        }

        contentContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setPadding(dp(14), dp(42), dp(14), dp(96))
        }

        scrollView.addView(contentContainer)
        rootContainer.addView(scrollView)

        // Floating Bubble Menu di pojok kanan bawah
        val bubble = TextView(this).apply {
            text = "NR"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E61E293B"))
                setStroke(dp(2), Color.parseColor("#38BDF8"))
            }
            elevation = dp(8).toFloat()
            layoutParams = FrameLayout.LayoutParams(dp(56), dp(56)).apply {
                gravity = Gravity.BOTTOM or Gravity.END
                marginEnd = dp(20)
                bottomMargin = dp(28)
            }
            setOnClickListener { showBubbleMenu() }
        }

        rootContainer.addView(bubble)
        setContentView(rootContainer)
    }

    private fun showBubbleMenu() {
        val styles = LauncherStyle.values()
        val options = styles.map { it.label }.toTypedArray() + arrayOf("Refresh Daftar Aplikasi")
        AlertDialog.Builder(this)
            .setTitle("Menu NR Launcher")
            .setItems(options) { _, which ->
                if (which < styles.size) {
                    val chosen = styles[which]
                    saveStyle(chosen)
                    renderLauncher(chosen)
                    Toast.makeText(this, "Tema: ${chosen.label}", Toast.LENGTH_SHORT).show()
                } else {
                    installedApps = loadInstalledApps()
                    renderLauncher(getSavedStyle())
                    Toast.makeText(this, "Aplikasi diperbarui", Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    private fun renderLauncher(style: LauncherStyle) {
        contentContainer.removeAllViews()

        when (style) {
            LauncherStyle.IPHONE -> renderGridTheme(
                bgColor = Color.parseColor("#660F172A"),
                headerText = currentTimeString() + "  •  iOS",
                columns = 4,
                iconRadiusDp = 16,
                cardColor = Color.TRANSPARENT,
                textColor = Color.WHITE
            )
            LauncherStyle.WINDOWS -> renderWindowsTiles()
            LauncherStyle.HUAWEI -> renderGridTheme(
                bgColor = Color.parseColor("#880B132B"),
                headerText = currentTimeString() + "  •  Harmony",
                columns = 4,
                iconRadiusDp = 14,
                cardColor = Color.parseColor("#33FFFFFF"),
                textColor = Color.WHITE
            )
            LauncherStyle.SAMSUNG -> renderGridTheme(
                bgColor = Color.parseColor("#66111827"),
                headerText = currentTimeString() + "  •  One UI",
                columns = 4,
                iconRadiusDp = 20,
                cardColor = Color.TRANSPARENT,
                textColor = Color.WHITE
            )
        }
    }

    private fun renderGridTheme(
        bgColor: Int,
        headerText: String,
        columns: Int,
        iconRadiusDp: Int,
        cardColor: Int,
        textColor: Int
    ) {
        rootContainer.setBackgroundColor(bgColor)

        val header = TextView(this).apply {
            text = headerText
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(20))
        }
        contentContainer.addView(header)

        val grid = GridLayout(this).apply {
            columnCount = columns
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        installedApps.forEach { app ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(6), dp(10), dp(6), dp(10))
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                }
                if (cardColor != Color.TRANSPARENT) {
                    background = GradientDrawable().apply {
                        cornerRadius = dp(iconRadiusDp).toFloat()
                        setColor(cardColor)
                    }
                    setMargins(dp(4))
                }
                setOnClickListener { launchApp(app.packageName) }
            }

            val iconView = ImageView(this).apply {
                setImageDrawable(app.icon)
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = LinearLayout.LayoutParams(dp(50), dp(50))
            }

            val labelView = TextView(this).apply {
                text = app.label
                textSize = 11f
                setTextColor(textColor)
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, dp(6), 0, 0)
            }

            item.addView(iconView)
            item.addView(labelView)
            grid.addView(item)
        }

        contentContainer.addView(grid)
    }

    private fun renderWindowsTiles() {
        rootContainer.setBackgroundColor(Color.parseColor("#FF000000"))

        val header = TextView(this).apply {
            text = currentTimeString() + "  •  Windows"
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(dp(4), 0, 0, dp(16))
        }
        contentContainer.addView(header)

        val tileColors = listOf(
            "#FF0078D7", "#FF008272", "#FF5C2D91",
            "#FFD83B01", "#FF107C10", "#FF0099BC"
        )

        val grid = GridLayout(this).apply {
            columnCount = 2
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        installedApps.forEachIndexed { index, app ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(12), dp(12), dp(12))
                setBackgroundColor(Color.parseColor(tileColors[index % tileColors.size]))
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = dp(76)
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(dp(4), dp(4), dp(4), dp(4))
                }
                setOnClickListener { launchApp(app.packageName) }
            }

            val iconView = ImageView(this).apply {
                setImageDrawable(app.icon)
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
            }

            val labelView = TextView(this).apply {
                text = app.label
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setPadding(dp(10), 0, 0, 0)
            }

            tile.addView(iconView)
            tile.addView(labelView)
            grid.addView(tile)
        }

        contentContainer.addView(grid)
    }

    private fun launchApp(pkg: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            Toast.makeText(this, "Tidak bisa membuka aplikasi", Toast.LENGTH_SHORT).show()
        }
    }

    private fun currentTimeString(): String {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    private fun View.setMargins(px: Int) {
        val params = layoutParams as? ViewGroup.MarginLayoutParams ?: return
        params.setMargins(px, px, px, px)
        layoutParams = params
    }
}
