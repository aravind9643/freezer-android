package io.aravind9643.freezer.util

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.util.Log
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import io.aravind9643.freezer.R
import io.aravind9643.freezer.ShortcutActivity
import io.aravind9643.freezer.data.model.AppInfo

/** Home screen shortcuts, and the ones shown when Freezer's own icon is held. Ids match the first builds'. */
class Shortcuts(private val context: Context) {
    private val manager = context.getSystemService(ShortcutManager::class.java)

    private fun intent() = Intent(context, ShortcutActivity::class.java)
        .setAction(Intent.ACTION_MAIN)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    /** Asks the launcher to add [app]. False when the launcher can't. */
    fun pin(app: AppInfo, icon: Drawable?): Boolean = safely {
        manager.isRequestPinShortcutSupported && manager.requestPinShortcut(
            ShortcutInfo.Builder(context, pinnedId(app.packageName))
                .setShortLabel(app.label)
                .setIcon(badged(icon, app.isFrozen))
                .setIntent(intent().putExtra(ShortcutActivity.PACKAGE, app.packageName))
                .build(),
            null,
        )
    }

    fun pinAction(action: String): Boolean = safely {
        val freeze = action == ShortcutActivity.FREEZE_ALL
        manager.isRequestPinShortcutSupported && manager.requestPinShortcut(
            action("action_$action", action, freeze), null,
        )
    }

    private fun action(id: String, action: String, freeze: Boolean) = ShortcutInfo.Builder(context, id)
        .setShortLabel(if (freeze) "Freeze all" else "Defrost all")
        .setIcon(Icon.createWithResource(context, if (freeze) R.mipmap.ic_shortcut_freeze else R.mipmap.ic_shortcut_defrost))
        .setIntent(intent().putExtra(ShortcutActivity.ACTION, action))
        .build()

    fun updateDynamic(apps: List<AppInfo>, icon: (String) -> Drawable?) {
        safely {
            val room = (manager.maxShortcutCountPerActivity - 1).coerceIn(0, 4)
            manager.dynamicShortcuts = listOf(action("dynamic_freeze_all", ShortcutActivity.FREEZE_ALL, true)) +
                apps.take(room).mapIndexed { index, app ->
                    ShortcutInfo.Builder(context, dynamicId(app.packageName))
                        .setShortLabel(app.label)
                        .setIcon(badged(icon(app.packageName), app.isFrozen))
                        .setIntent(intent().putExtra(ShortcutActivity.PACKAGE, app.packageName).putExtra(ShortcutActivity.FORCE_LAUNCH, true))
                        .setRank(index + 1)
                        .build()
                }
            true
        }
    }

    /** Redraws [app]'s shortcuts so the snowflake matches its state. */
    fun refresh(app: AppInfo, icon: Drawable?) {
        safely {
            val ids = (manager.pinnedShortcuts + manager.dynamicShortcuts).map { it.id }.toSet()
            val mine = listOf(pinnedId(app.packageName), dynamicId(app.packageName)).filter { it in ids }
            mine.isEmpty() || manager.updateShortcuts(
                mine.map { ShortcutInfo.Builder(context, it).setIcon(badged(icon, app.isFrozen)).build() },
            )
        }
    }

    private fun badged(drawable: Drawable?, frozen: Boolean): Icon {
        val source = drawable ?: context.packageManager.defaultActivityIcon
        val bitmap: Bitmap = createBitmap(SIZE, SIZE)
        val canvas = Canvas(bitmap)
        canvas.drawBitmap(source.toBitmap(SIZE, SIZE), 0f, 0f, null)
        if (frozen) context.getDrawable(R.drawable.ic_badge_frozen)?.run {
            setBounds(SIZE - BADGE, SIZE - BADGE, SIZE, SIZE)
            draw(canvas)
        }
        return Icon.createWithBitmap(bitmap)
    }

    private fun safely(block: () -> Boolean): Boolean = try {
        block()
    } catch (e: Exception) {
        Log.w("Freezer", "Shortcut update failed", e)
        false
    }

    private fun pinnedId(packageName: String) = packageName + "_trampoline"
    private fun dynamicId(packageName: String) = "dynamic_app_$packageName"

    private companion object {
        const val SIZE = 192
        const val BADGE = 80
    }
}
