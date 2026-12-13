package com.ionxtech.push.sample

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.*
import androidx.work.WorkManager
import com.ionxtech.push.IonXPush
import com.ionxtech.push.PushRenderer

class MainActivity : Activity() {
    private lateinit var page: LinearLayout
    private lateinit var status: TextView
    private var screen = "open_app"
    private val app get() = application as SampleApp

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        screen = state?.getString("screen") ?: IonXPush.consumeOpen(this, intent) ?: "open_app"
        show()
    }
    override fun onNewIntent(newIntent: Intent) {
        super.onNewIntent(newIntent)
        setIntent(newIntent)
        IonXPush.consumeOpen(this, newIntent)?.let { screen = it }
        show()
    }
    override fun onSaveInstanceState(state: Bundle) {
        super.onSaveInstanceState(state)
        state.putString("screen",screen)
    }
    override fun onResume() { super.onResume(); if (screen == "open_app") refresh() }

    private fun button(label: String, action: () -> Unit): Button = Button(this).also {
        it.text = label
        it.setOnClickListener { action() }
        page.addView(it)
    }

    private fun show() {
        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (16 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }
        setContentView(ScrollView(this).apply { fitsSystemWindows = true; addView(page) })
        if (screen == "sample://inbox" || screen == "sample://history") {
            val inbox = screen == "sample://inbox"
            title = if (inbox) "Inbox" else "History"
            page.addView(TextView(this).apply {
                text = if (inbox) "Inbox · Messages received by this sample" else "History · Previously opened messages"
            })
            button("Back to push setup") { screen = "open_app"; show() }
            return
        }
        title = "ionXpush sample"
        status = TextView(this)
        page.addView(status)
        button("Enable push on this device") { withPermission(1) }.isEnabled = app.configured
        button("Refresh status") { refresh() }
        if (BuildConfig.DEBUG) button("Post local fixture (no analytics)") { withPermission(2) }
        refresh()
    }

    private fun refresh() {
        val allowed = Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        val channel = if (PushRenderer.enabled(this)) "enabled" else "unavailable or blocked"
        val info = WorkManager.getInstance(this).getWorkInfosForUniqueWork(IonXPush.ENROLLMENT_WORK_NAME)
        val view = status
        info.addListener({
            val jobs = info.get()
            val enrollment = when {
                !app.configured -> "Missing sample registration"
                jobs.any { !it.state.isFinished } -> "Queued or running"
                jobs.any { it.outputData.getString("subscriberId") != null } -> "Previously acknowledged"
                else -> jobs.firstNotNullOfOrNull { it.outputData.getString("enrollmentError") } ?: "Ready to enroll"
            }
            view.text = listOf("Permission: " + if (allowed) "allowed" else "denied",
                "Channel: $channel", "Enrollment: $enrollment", "Selected renderer: SDK",
                "Last event: ${IonXPush.lastEvent(this) ?: "none"}", "Queue depth: ${IonXPush.pendingEvents(this)}").joinToString("\n")
        }, { command -> runOnUiThread(command) })
    }

    private fun withPermission(request: Int) {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), request)
        else perform(request)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (results.firstOrNull() == PackageManager.PERMISSION_GRANTED) perform(requestCode) else refresh()
    }

    private fun perform(request: Int) {
        if (request == 2 && BuildConfig.DEBUG) {
            PushRenderer.preview(this, mapOf("title" to "Local fixture", "body" to "Open Inbox or History",
                "deepLink" to "sample://inbox", "badgeCount" to "2", "actionButtons" to
                """[{"id":"inbox","label":"Inbox","action":"sample://inbox"},{"id":"history","label":"History","action":"sample://history"},{"id":"close","label":"Dismiss","action":"dismiss"}]"""))
        } else if (request == 1 && !app.enroll()) {
            Toast.makeText(this,"Check the sample registration values",Toast.LENGTH_LONG).show()
        }
        refresh()
    }
}
