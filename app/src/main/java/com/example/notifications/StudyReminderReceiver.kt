package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class StudyReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val settings = ReminderPrefs.read(context)
        if (settings.enabled || intent?.getBooleanExtra(EXTRA_IS_TEST, false) == true) {
          val nowMs = System.currentTimeMillis()
          val dueCards = settings.dueCardsAt(nowMs)
          val effectiveDue = settings.effectiveDueCount(nowMs)
          showStudyNotification(
            context = context,
            dueCount = effectiveDue,
            sampleWords = dueCards.take(3).map { it.word },
            totalReviewCount = settings.scheduledReviewCards.size.coerceAtLeast(effectiveDue),
          )
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    const val CHANNEL_ID = "yds_vocab_reminders"
    const val EXTRA_OPEN_TAB = "open_tab"
    const val EXTRA_IS_TEST = "is_test_notification"
    private const val NOTIFICATION_ID = 4201

    fun ensureChannel(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
          val channel = NotificationChannel(
            CHANNEL_ID,
            "YDS Kelime Tekrar Hatırlatıcıları",
            NotificationManager.IMPORTANCE_DEFAULT,
          ).apply {
            description = "Aralıklı tekrar vakti gelen YDS kelime kartları için günlük çalışma bildirimleri."
          }
          manager.createNotificationChannel(channel)
        }
      }
    }

    internal fun buildNotificationCopy(
      dueCount: Int,
      sampleWords: List<String> = emptyList(),
      totalReviewCount: Int = dueCount,
    ): Pair<String, String> {
      val cleanSamples = sampleWords.map { it.trim() }.filter { it.isNotEmpty() }.take(3)
      return when {
        dueCount > 0 && cleanSamples.isNotEmpty() -> {
          val moreSuffix = if (dueCount > cleanSamples.size) {
            " ve ${dueCount - cleanSamples.size} kart daha"
          } else {
            ""
          }
          val title = "YDS Kampı • $dueCount Kart Tekrar Bekliyor"
          val body = "Aralıklı tekrar zamanı: ${cleanSamples.joinToString(", ")}$moreSuffix. " +
            "5 dakikalık kart çalışmasıyla kalıcılığı pekiştirin!"
          title to body
        }
        dueCount > 0 -> {
          val title = "YDS Kampı • $dueCount Kart Tekrar Bekliyor"
          val body = "$dueCount adet YDS kelimesi tekrar sıranızı bekliyor. " +
            "5 dakikalık aralıklı tekrar ile kalıcılığı artırın."
          title to body
        }
        totalReviewCount > 0 -> {
          val title = "YDS Kampı • Günlük Kelime Tekrarı"
          val body = "Tekrar listenizde $totalReviewCount YDS kartı bulunuyor. " +
            "Kısa bir günlük tekrarla kelime bilginizi taze tutun."
          title to body
        }
        else -> {
          val title = "YDS Kampı • Kelime Tekrar Zamanı"
          val body = "Günün en çok çıkan YDS kelimelerini, phrasal verb ve bağlaçlarını tekrar etme zamanı!"
          title to body
        }
      }
    }

    fun showStudyNotification(
      context: Context,
      dueCount: Int,
      sampleWords: List<String> = emptyList(),
      totalReviewCount: Int = dueCount,
    ) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted = ContextCompat.checkSelfPermission(
          context,
          Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return
      }

      ensureChannel(context)
      val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_OPEN_TAB, "vocab")
      }
      val contentIntent = PendingIntent.getActivity(
        context,
        101,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val (title, message) = buildNotificationCopy(
        dueCount = dueCount,
        sampleWords = sampleWords,
        totalReviewCount = totalReviewCount,
      )

      val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(title)
        .setContentText(message)
        .setStyle(NotificationCompat.BigTextStyle().bigText(message))
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .setContentIntent(contentIntent)
        .addAction(0, "Kartları Aç", contentIntent)
        .build()

      NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private const val DAILY_PLAN_NOTIFICATION_ID = 4202

    fun showDailyPlanNotification(
      context: Context,
      summaryLine: String = "",
    ) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted = ContextCompat.checkSelfPermission(
          context,
          Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return
      }

      ensureChannel(context)
      val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_OPEN_TAB, "dashboard")
      }
      val contentIntent = PendingIntent.getActivity(
        context,
        102,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val title = "YDS Kampı • Bugünün Görevleri Hazır"
      val message = summaryLine.takeIf { it.isNotBlank() }
        ?: "Hedef YDS puanına ulaşmak için bugünkü günlük görevlerini tamamla!"

      val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(title)
        .setContentText(message)
        .setStyle(NotificationCompat.BigTextStyle().bigText(message))
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .setContentIntent(contentIntent)
        .addAction(0, "Ana Sayfayı Aç", contentIntent)
        .build()

      NotificationManagerCompat.from(context).notify(DAILY_PLAN_NOTIFICATION_ID, notification)
    }
  }
}
