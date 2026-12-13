package com.brbeamah.mynotes.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.brbeamah.mynotes.MainActivity
import com.brbeamah.mynotes.data.local.AppDatabase
import com.brbeamah.mynotes.data.local.TaskEntity
import com.brbeamah.mynotes.data.model.DueStatus
import com.brbeamah.mynotes.data.model.ScheduleCalculator

class UpcomingTasksWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val upcomingTasks = runCatching {
            AppDatabase.getInstance(context).myNotesDao().getUpcomingTasksSnapshot(limit = 5)
        }.getOrDefault(emptyList())

        provideContent {
            GlanceTheme {
                WidgetContent(context = context, tasks = upcomingTasks)
            }
        }
    }

    @Composable
    private fun WidgetContent(context: Context, tasks: List<TaskEntity>) {
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.widgetBackground)
                .cornerRadius(20.dp)
                .padding(14.dp)
                .clickable(actionStartActivity(openAppIntent))
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Upcoming Maintenance",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            if (tasks.isEmpty()) {
                Text(
                    text = "All caught up! Tap to open MyNotes.",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                )
            } else {
                tasks.forEach { task ->
                    val status = ScheduleCalculator.dueStatus(task.nextDueDate)
                    val dueLabel = ScheduleCalculator.formatRelativeDue(task.nextDueDate)
                    val taskIntent = Intent(context, MainActivity::class.java).apply {
                        putExtra(MainActivity.EXTRA_TASK_ID, task.id)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }

                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable(actionStartActivity(taskIntent)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = task.title,
                                maxLines = 1,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurface,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            Text(
                                text = dueLabel,
                                maxLines = 1,
                                style = TextStyle(
                                    color = if (status == DueStatus.OVERDUE) {
                                        GlanceTheme.colors.error
                                    } else {
                                        GlanceTheme.colors.primary
                                    },
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

class UpcomingTasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UpcomingTasksWidget()
}

object UpcomingTasksWidgetUpdater {
    suspend fun refresh(context: Context) {
        runCatching {
            UpcomingTasksWidget().updateAll(context)
        }
    }
}
