package com.limittracker

import android.app.*
import android.content.*
import org.json.JSONArray
import org.json.JSONObject

const val LIMIT_MS = 5 * 60 * 60 * 1000L

data class Account(val id: String, val name: String, val endAt: Long)

object Store {
    private fun p(c: Context) = c.getSharedPreferences("lt", Context.MODE_PRIVATE)
    fun load(c: Context): List<Account> {
        val a = JSONArray(p(c).getString("a", "[]"))
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Account(o.getString("id"), o.getString("name"), o.optLong("end", 0L))
        }
    }
    fun save(c: Context, l: List<Account>) {
        val a = JSONArray()
        l.forEach { a.put(JSONObject().put("id", it.id).put("name", it.name).put("end", it.endAt)) }
        p(c).edit().putString("a", a.toString()).apply()
    }
}

object Notifier {
    private fun pi(c: Context, a: Account) = PendingIntent.getBroadcast(
        c, a.id.hashCode(),
        Intent(c, AlarmReceiver::class.java).putExtra("name", a.name),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    fun schedule(c: Context, a: Account) {
        val am = c.getSystemService(AlarmManager::class.java)
        am.cancel(pi(c, a))
        if (a.endAt > System.currentTimeMillis())
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, a.endAt, pi(c, a))
    }
    fun cancel(c: Context, a: Account) = c.getSystemService(AlarmManager::class.java).cancel(pi(c, a))
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("limits", "Limit reset", NotificationManager.IMPORTANCE_HIGH))
        val name = i.getStringExtra("name") ?: "Account"
        val tap = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        nm.notify(name.hashCode(), Notification.Builder(c, "limits")
            .setSmallIcon(R.drawable.ic_stat).setContentTitle("Limit reset")
            .setContentText("$name is ready to use again").setContentIntent(tap).setAutoCancel(true).build())
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { Store.load(c).forEach { Notifier.schedule(c, it) } }
}
