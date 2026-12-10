package com.example.system

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppRepository(private val context: Context) {

    suspend fun loadLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                mainIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val seenPackages = HashSet<String>()
        val apps = ArrayList<InstalledAppInfo>(resolveInfos.size)

        for (info in resolveInfos) {
            val pkgName = info.activityInfo?.packageName ?: continue
            if (pkgName == context.packageName || !seenPackages.add(pkgName)) continue

            val appInfo = info.activityInfo.applicationInfo
            val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkgName }
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0

            val isGameByCategory = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                appInfo.category == ApplicationInfo.CATEGORY_GAME
            } else {
                false
            }
            @Suppress("DEPRECATION")
            val isGameByFlag = (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
            val isGame = isGameByCategory || isGameByFlag

            val iconBitmap = runCatching {
                drawableToImageBitmap(info.loadIcon(pm), targetSizePx = 96)
            }.getOrNull()

            apps.add(
                InstalledAppInfo(
                    packageName = pkgName,
                    label = label,
                    icon = iconBitmap,
                    isSystemApp = isSystem,
                    isGameApp = isGame
                )
            )
        }

        apps.sortedBy { it.label.lowercase() }
    }

    fun pickDefaultPinnedPackages(installedApps: List<InstalledAppInfo>): List<String> {
        val preferredKeywords = listOf(
            "calculator",
            "chrome",
            "browser",
            "messaging",
            "mms",
            "messages",
            "camera",
            "dialer",
            "phone",
            "calendar",
            "deskclock",
            "clock",
            "files",
            "documentsui",
            "settings"
        )

        val selected = LinkedHashSet<String>()
        for (keyword in preferredKeywords) {
            val match = installedApps.firstOrNull { app ->
                app.packageName.lowercase().contains(keyword) ||
                    app.label.lowercase().contains(keyword)
            }
            if (match != null) {
                selected.add(match.packageName)
            }
            if (selected.size >= 8) break
        }

        if (selected.size < 8) {
            for (app in installedApps) {
                selected.add(app.packageName)
                if (selected.size >= 8) break
            }
        }
        return selected.toList()
    }

    fun pickDefaultGamePackages(installedApps: List<InstalledAppInfo>): List<String> {
        val knownGameKeywords = listOf(
            "pubg", "tencent.ig", "freefire", "callofduty", "mihoyo", "genshin",
            "mobile.legends", "supercell", "clash", "brawlstars", "minecraft",
            "roblox", "asphalt", "ea.gp", "gameloft", "arena", "valorant", "bgmi"
        )
        return installedApps
            .filter { app ->
                app.isGameApp || knownGameKeywords.any { kw -> app.packageName.lowercase().contains(kw) }
            }
            .map { it.packageName }
    }

    private fun drawableToImageBitmap(drawable: Drawable, targetSizePx: Int): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width <= targetSizePx && src.height <= targetSizePx) {
                return src.asImageBitmap()
            }
            val scaled = Bitmap.createScaledBitmap(src, targetSizePx, targetSizePx, true)
            return scaled.asImageBitmap()
        }

        val bitmap = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }
}
