package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.HunterProfileEntity
import com.example.data.local.SoloFitDatabase
import com.example.data.quest.QuestGenerator
import com.example.ui.components.evolutionStageName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class HunterCharacterWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun requestUpdate(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, HunterCharacterWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return

            CoroutineScope(Dispatchers.IO).launch {
                updateWidgets(appContext, manager, ids)
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val dao = SoloFitDatabase.getInstance(context).soloFitDao()
            val profile = dao.getProfileOnce() ?: HunterProfileEntity()
            val todayQuests = dao.getQuestsForDateOnce(QuestGenerator.todayDateKey())
            val completedQuests = todayQuests.count { it.isCompleted }
            val totalQuests = todayQuests.size.coerceAtLeast(3)
            val rank = QuestGenerator.rankForLevel(profile.level)
            val requiredXp = QuestGenerator.xpRequiredForLevel(profile.level).coerceAtLeast(1)
            val xpPercent = ((profile.currentXp.toFloat() / requiredXp.toFloat()) * 100f)
                .toInt()
                .coerceIn(0, 100)
            val stageName = evolutionStageName(profile.level)
            val characterBitmap = HunterWidgetBitmapRenderer.renderCharacterBitmap(context, profile)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_hunter_character).apply {
                    setImageViewBitmap(R.id.widget_character_image, characterBitmap)
                    setTextViewText(R.id.widget_hunter_name, profile.hunterName)
                    setTextViewText(R.id.widget_rank_badge, "RANK $rank")
                    setTextViewText(R.id.widget_level_stage, "LV.${profile.level} • $stageName")
                    setProgressBar(R.id.widget_xp_bar, 100, xpPercent, false)
                    setTextViewText(
                        R.id.widget_stats_line,
                        "${profile.todaySteps} steps • $completedQuests/$totalQuests Quests • ${profile.streakDays}d streak"
                    )
                    setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
