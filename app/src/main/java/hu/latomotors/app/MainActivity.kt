package hu.latomotors.app

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private const val PREFS = "lato_data"
private const val DATA_KEY = "garage_json"
private const val CHANNEL_ID = "lato_service_reminders"

class MainActivity : Activity() {
    private val gold = Color.rgb(231, 184, 79)
    private val dark = Color.rgb(16, 25, 35)
    private val panel = Color.rgb(31, 44, 58)
    private val muted = Color.rgb(177, 190, 202)
    private lateinit var root: LinearLayout
    private var data = JSONObject()
    private var selectedCar = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = dark
        window.navigationBarColor = dark
        loadData()
        createNotificationChannel()
        requestNotificationPermission()
        scheduleReminder()
        showHome()
    }

    private fun loadData() {
        val raw = getSharedPreferences(PREFS, MODE_PRIVATE).getString(DATA_KEY, null)
        data = try { if (raw != null) JSONObject(raw) else starterData() } catch (_: Exception) { starterData() }
        if (!data.has("cars")) data = starterData()
        saveData()
    }

    private fun starterData(): JSONObject {
        val cars = JSONArray()
        cars.put(JSONObject().put("name", "Lazac").put("make", "Ford Mondeo MK4").put("year", "2011").put("engine", "2.2 TDCi, 200 LE, Aisin automata").put("km", 327000).put("services", defaultServices(true)).put("history", JSONArray()))
        cars.put(JSONObject().put("name", "Tompi").put("make", "Ford Fusion").put("year", "").put("engine", "").put("km", 0).put("services", defaultServices(false)).put("history", JSONArray()))
        return JSONObject().put("cars", cars)
    }

    private fun defaultServices(mondeo: Boolean): JSONArray {
        val a = JSONArray()
        val names = listOf("Motorolaj", "Olajszűrő", "Levegőszűrő", "Pollenszűrő", "Üzemanyagszűrő", "Váltóolaj")
        names.forEach { n ->
            val oil = n == "Motorolaj" || n == "Olajszűrő"
            a.put(JSONObject().put("name", n).put("intervalKm", if (mondeo && oil) 10000 else 0).put("intervalMonths", if (mondeo && oil) 12 else 0).put("lastKm", if (mondeo && oil) 317000 else 0).put("lastDate", "").put("enabled", mondeo && oil))
        }
        return a
    }

    private fun saveData() { getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(DATA_KEY, data.toString()).apply() }
    private fun cars() = data.optJSONArray("cars") ?: JSONArray()
    private fun car(index: Int) = cars().optJSONObject(index) ?: JSONObject()
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun baseScreen(title: String) {
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(dark); setPadding(dp(16), dp(10), dp(16), dp(16)) }
        val header = TextView(this).apply { text = "🍴  LaTo Motors"; textSize = 25f; setTextColor(gold); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(8), 0, dp(2)) }
        root.addView(header)
        val sub = TextView(this).apply { text = title; textSize = 13f; setTextColor(muted); setPadding(0, 0, 0, dp(10)) }
        root.addView(sub)
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        content.tag = "content"
    }

    private fun content(): LinearLayout = (root.getChildAt(2) as ScrollView).getChildAt(0) as LinearLayout

    private fun text(parent: LinearLayout, value: String, size: Float = 15f, color: Int = Color.WHITE, bold: Boolean = false) {
        parent.addView(TextView(this).apply { text = value; textSize = size; setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD; setPadding(0, dp(5), 0, dp(5)) })
    }

    private fun button(parent: LinearLayout, label: String, action: () -> Unit) {
        val b = Button(this).apply { text = label; setTextColor(Color.BLACK); setBackgroundTintList(android.content.res.ColorStateList.valueOf(gold)); isAllCaps = false; textSize = 14f; setOnClickListener { action() } }
        val lp = LinearLayout.LayoutParams(-1, dp(48)); lp.setMargins(0, dp(4), 0, dp(4)); parent.addView(b, lp)
    }

    private fun card(parent: LinearLayout): LinearLayout {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(10), dp(14), dp(10)); setBackgroundColor(panel) }
        val lp = LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, dp(5), 0, dp(8)); parent.addView(box, lp); return box
    }

    private fun showHome() {
        baseScreen("A mi autóink. A mi garázsunk.")
        val c = content()
        val banner = ImageView(this).apply { setImageResource(R.drawable.lato_brand); scaleType = ImageView.ScaleType.CENTER_CROP; adjustViewBounds = true; maxHeight = dp(230) }
        c.addView(banner, LinearLayout.LayoutParams(-1, dp(190)))
        text(c, "SAJÁT GARÁZS", 13f, gold, true)
        for (i in 0 until cars().length()) {
            val v = car(i); val box = card(c)
            text(box, "🚘  ${v.optString("name")}", 20f, Color.WHITE, true)
            text(box, "${v.optString("make")}  ${v.optString("year")}", 14f, muted)
            text(box, "${v.optInt("km")} km", 18f, gold, true)
            button(box, "Autó megnyitása") { selectedCar = i; showCar() }
        }
        button(c, "+ Új autó hozzáadása") { addCarDialog() }
        button(c, "📦  Biztonsági mentés készítése") { exportBackup() }
        button(c, "↩  Biztonsági mentés visszaállítása") { importBackup() }
        text(c, "A közelgő szervizek ellenőrzése a megadott kilométeróra-állás és csereperiódus alapján történik.", 12f, muted)
    }

    private fun showCar() {
        val v = car(selectedCar)
        baseScreen("Garázs / ${v.optString("name")}")
        val c = content()
        val info = card(c)
        text(info, "${v.optString("name")} – ${v.optString("make")}", 19f, Color.WHITE, true)
        text(info, "${v.optString("engine")} ${v.optString("year")}", 13f, muted)
        text(info, "Aktuális óraállás: ${v.optInt("km")} km", 17f, gold, true)
        button(info, "Kilométeróra frissítése") { mileageDialog() }
        button(c, "+ Karbantartási tétel hozzáadása") { addServiceDialog() }
        text(c, "KARBANTARTÁSI TERV", 13f, gold, true)
        val services = v.optJSONArray("services") ?: JSONArray()
        for (i in 0 until services.length()) {
            val s = services.optJSONObject(i) ?: continue
            val box = card(c)
            val interval = s.optInt("intervalKm")
            val last = s.optInt("lastKm")
            val current = v.optInt("km")
            val kmLeft = if (interval > 0 && last > 0) last + interval - current else -1
            val months = s.optInt("intervalMonths")
            val lastDate = s.optString("lastDate")
            val daysLeft = try { if (months > 0 && lastDate.isNotBlank()) ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(lastDate).plusMonths(months.toLong())).toInt() else Int.MAX_VALUE } catch (_: Exception) { Int.MAX_VALUE }
            text(box, s.optString("name"), 17f, Color.WHITE, true)
            text(box, "Periódus: ${if (interval > 0) "$interval km" else "nincs km beállítva"} • ${if (months > 0) "$months hónap" else "nincs idő beállítva"}", 12f, muted)
            text(box, "Utolsó csere: ${if (last > 0) "$last km" else "nincs rögzítve"}${if (lastDate.isNotBlank()) " • $lastDate" else ""}", 12f, muted)
            if (kmLeft in 0..500 || daysLeft in 0..14) text(box, "⚠ Közeleg a csere${if (kmLeft in 0..500) " – $kmLeft km" else ""}${if (daysLeft in 0..14) " – $daysLeft nap" else ""}", 13f, gold, true)
            else if (interval > 0 && last == 0) text(box, "Az első csere időpontját és km-állását rögzíteni kell.", 12f, muted)
            else if (kmLeft < 0 && interval > 0 && last > 0) text(box, "⚠ Kilométer alapján esedékes vagy túllépett", 13f, gold, true)
            else if (daysLeft < 0) text(box, "⚠ Idő alapján esedékes vagy túllépett", 13f, gold, true)
            else if (kmLeft >= 0) text(box, "Következő csere: ${last + interval} km (kb. ${kmLeft} km múlva)", 13f, Color.WHITE, true)
            if (daysLeft != Int.MAX_VALUE && daysLeft > 14) text(box, "Következő időalapú csere: ${daysLeft} nap múlva", 12f, muted)
            button(box, "Csere rögzítése") { recordService(i) }
            button(box, "Periódus beállítása") { editServiceDialog(i) }
        }
        text(c, "SZERVIZTÖRTÉNET", 13f, gold, true)
        val history = v.optJSONArray("history") ?: JSONArray()
        if (history.length() == 0) text(c, "Még nincs rögzített szervizesemény.", 13f, muted)
        for (i in history.length() - 1 downTo 0) {
            val h = history.optJSONObject(i) ?: continue
            val box = card(c); text(box, "${h.optString("service")} • ${h.optString("date")}", 14f, Color.WHITE, true)
            text(box, "${h.optInt("km")} km${if (h.optString("note").isNotBlank()) " • ${h.optString("note")}" else ""}", 12f, muted)
        }
        button(c, "← Vissza a garázsba") { showHome() }
    }

    private fun addCarDialog() {
        val fields = listOf("Autó beceneve", "Márka és típus", "Évjárat", "Motor / kivitel", "Aktuális kilométeróra")
        val inputs = fields.map { EditText(this).apply { hint = it; setSingleLine(true); setTextColor(Color.WHITE); setHintTextColor(muted) } }
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), 0, dp(20), 0) }; inputs.forEach { layout.addView(it) }
        AlertDialog.Builder(this).setTitle("Új autó felvétele").setView(layout).setNegativeButton("Mégse", null).setPositiveButton("Mentés") { _, _ ->
            if (inputs[0].text.isNotBlank()) { val v = JSONObject().put("name", inputs[0].text.toString()).put("make", inputs[1].text.toString()).put("year", inputs[2].text.toString()).put("engine", inputs[3].text.toString()).put("km", inputs[4].text.toString().toIntOrNull() ?: 0).put("services", defaultServices(false)).put("history", JSONArray()); cars().put(v); saveData(); showHome() }
        }.show()
    }

    private fun mileageDialog() {
        val input = EditText(this).apply { inputType = 2; setText(car(selectedCar).optInt("km").toString()) }
        AlertDialog.Builder(this).setTitle("Kilométeróra-állás frissítése").setView(input).setNegativeButton("Mégse", null).setPositiveButton("Mentés") { _, _ -> input.text.toString().toIntOrNull()?.let { car(selectedCar).put("km", it); saveData(); showCar() } }.show()
    }

    private fun addServiceDialog() {
        val input = EditText(this).apply { hint = "Például: Fékfolyadék" }
        AlertDialog.Builder(this).setTitle("Új karbantartási tétel").setView(input).setNegativeButton("Mégse", null).setPositiveButton("Hozzáadás") { _, _ -> if (input.text.isNotBlank()) { car(selectedCar).optJSONArray("services")?.put(JSONObject().put("name", input.text.toString()).put("intervalKm", 0).put("intervalMonths", 0).put("lastKm", 0).put("lastDate", "").put("enabled", false)); saveData(); showCar() } }.show()
    }

    private fun editServiceDialog(index: Int) {
        val s = car(selectedCar).optJSONArray("services")!!.optJSONObject(index)!!
        val km = EditText(this).apply { hint = "Csereperiódus kilométerben (pl. 10000)"; inputType = 2; setText(if (s.optInt("intervalKm") > 0) s.optInt("intervalKm").toString() else "") }
        val months = EditText(this).apply { hint = "Csereperiódus hónapban (pl. 12)"; inputType = 2; setText(if (s.optInt("intervalMonths") > 0) s.optInt("intervalMonths").toString() else "") }
        val ll = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), 0, dp(20), 0); addView(km); addView(months) }
        AlertDialog.Builder(this).setTitle("${s.optString("name")} – periódus").setView(ll).setNegativeButton("Mégse", null).setPositiveButton("Mentés") { _, _ -> s.put("intervalKm", km.text.toString().toIntOrNull() ?: 0).put("intervalMonths", months.text.toString().toIntOrNull() ?: 0); saveData(); showCar() }.show()
    }

    private fun recordService(index: Int) {
        val v = car(selectedCar); val s = v.optJSONArray("services")!!.optJSONObject(index)!!
        val input = EditText(this).apply { hint = "Megjegyzés / költség (nem kötelező)" }
        AlertDialog.Builder(this).setTitle("${s.optString("name")} cseréjének rögzítése").setMessage("A jelenlegi ${v.optInt("km")} km-es óraállással rögzítjük.").setView(input).setNegativeButton("Mégse", null).setPositiveButton("Rögzítés") { _, _ ->
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            s.put("lastKm", v.optInt("km")).put("lastDate", today)
            v.optJSONArray("history")!!.put(JSONObject().put("service", s.optString("name")).put("date", today).put("km", v.optInt("km")).put("note", input.text.toString()))
            saveData(); showCar()
        }.show()
    }

    private fun exportBackup() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "application/json"; putExtra(Intent.EXTRA_TITLE, "LaToMotors_backup.json") }
        startActivityForResult(intent, 101)
    }
    private fun importBackup() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "application/json" }
        startActivityForResult(intent, 102)
    }
    @Deprecated("Activity result API kept simple for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, result: Intent?) {
        super.onActivityResult(requestCode, resultCode, result)
        if (resultCode != RESULT_OK || result?.data == null) return
        val uri = result.data!!
        try {
            if (requestCode == 101) contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(data.toString(2)) }
            if (requestCode == 102) {
                val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: return
                val restored = JSONObject(raw)
                require(restored.optJSONArray("cars") != null) { "Nem érvényes LaTo Motors mentés." }
                data = restored; saveData(); showHome(); Toast.makeText(this, "Biztonsági mentés visszaállítva.", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) { Toast.makeText(this, "Hiba: ${e.message}", Toast.LENGTH_LONG).show() }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 77)
    }
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) { val channel = NotificationChannel(CHANNEL_ID, "Karbantartási emlékeztetők", NotificationManager.IMPORTANCE_DEFAULT); getSystemService(NotificationManager::class.java).createNotificationChannel(channel) }
    }
    private fun scheduleReminder() {
        val alarm = getSystemService(ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(this, 5, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val first = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); if (timeInMillis < System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis
        alarm.setInexactRepeating(AlarmManager.RTC_WAKEUP, first, AlarmManager.INTERVAL_DAY, pi)
    }
}

class ReminderReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(DATA_KEY, null) ?: return
        try {
            val cars = JSONObject(raw).optJSONArray("cars") ?: return
            val due = mutableListOf<String>()
            for (i in 0 until cars.length()) {
                val car = cars.optJSONObject(i) ?: continue
                val services = car.optJSONArray("services") ?: continue
                for (j in 0 until services.length()) {
                    val s = services.optJSONObject(j) ?: continue
                    val interval = s.optInt("intervalKm"); val last = s.optInt("lastKm"); val current = car.optInt("km")
                    val months = s.optInt("intervalMonths")
                    val lastDate = s.optString("lastDate")
                    val timeDue = try { months > 0 && lastDate.isNotBlank() && !LocalDate.now().isBefore(LocalDate.parse(lastDate).plusMonths(months.toLong()).minusDays(14)) } catch (_: Exception) { false }
                    if ((interval > 0 && last > 0 && current >= last + interval - 500) || timeDue) due.add("${car.optString("name")}: ${s.optString("name")}")
                }
            }
            if (due.isNotEmpty()) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val notification = if (Build.VERSION.SDK_INT >= 26) android.app.Notification.Builder(context, CHANNEL_ID) else android.app.Notification.Builder(context)
                notification.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("LaTo Motors – közelgő karbantartás").setContentText(due.take(3).joinToString(" • ")).setStyle(android.app.Notification.BigTextStyle().bigText(due.joinToString("\n"))).setAutoCancel(true)
                manager.notify(20, notification.build())
            }
        } catch (_: Exception) { }
    }
}


class BootReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val reminderIntent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(context, 5, reminderIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val first = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        alarm.setInexactRepeating(AlarmManager.RTC_WAKEUP, first, AlarmManager.INTERVAL_DAY, pi)
    }
}
