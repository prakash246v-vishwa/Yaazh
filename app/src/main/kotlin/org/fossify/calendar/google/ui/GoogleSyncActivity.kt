package org.fossify.calendar.google.ui

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.SwitchCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fossify.calendar.R
import org.fossify.calendar.activities.SimpleActivity
import org.fossify.calendar.databinding.ActivityGoogleSyncBinding
import org.fossify.calendar.databinding.ItemGoogleAccountBinding
import org.fossify.calendar.dialogs.ManageSyncedCalendarsDialog
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.refreshCalDAVCalendars
import org.fossify.calendar.google.GoogleAuthManager
import org.fossify.calendar.google.GoogleSyncManager
import org.fossify.calendar.google.GoogleSyncWorker
import org.fossify.calendar.tamil.data.GoogleAccountEntity
import org.fossify.calendar.tamil.data.GoogleCalendarEntity
import org.fossify.calendar.tamil.data.YaazhDatabase
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.viewBinding
import org.joda.time.DateTime
import org.joda.time.format.DateTimeFormat

class GoogleSyncActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityGoogleSyncBinding::inflate)
    private var pendingProfile: GoogleAuthManager.IdentityProfile? = null

    private val authResolutionLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val authResult = GoogleAuthManager.extractAuthorizationFromIntent(this, result.data)
            val token = authResult?.accessToken
            val profile = pendingProfile ?: authResult?.let { GoogleAuthManager.extractProfileFromResult(it) }
            if (!token.isNullOrBlank()) {
                connectWithToken(token, profile)
            } else {
                setSyncing(false)
                toast("Google OAuth failed to return a Calendar access token")
            }
        } else {
            setSyncing(false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        supportActionBar?.hide()

        val palette = YaazhThemeHelper.getPalette(this)
        binding.googleSyncRoot.setBackgroundColor(palette.backgroundColor)
        if (!GoogleAuthManager.isWebClientIdConfigured()) {
            binding.googleSyncConfigBanner.beVisible()
        }

        binding.googleSyncBack.setOnClickListener { finish() }
        binding.googleSyncAddAccountBtn.setOnClickListener { startAddAccountFlow() }
        binding.googleSyncNowBtn.setOnClickListener { syncAllConnected() }
        binding.googleSyncCaldavBtn.setOnClickListener {
            ManageSyncedCalendarsDialog(this) {
                if (config.caldavSyncedCalendarIds.isNotEmpty()) {
                    config.caldavSync = true
                    refreshCalDAVCalendars(true)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadConnectedAccounts()
    }

    private fun startAddAccountFlow() {
        setSyncing(true)
        lifecycleScope.launch {
            when (val outcome = GoogleAuthManager.startConnectFlow(this@GoogleSyncActivity)) {
                is GoogleAuthManager.AuthFlowOutcome.Authorized -> {
                    connectWithToken(outcome.accessToken, outcome.profile)
                }

                is GoogleAuthManager.AuthFlowOutcome.NeedsUserConsent -> {
                    pendingProfile = outcome.pendingProfile
                    authResolutionLauncher.launch(
                        IntentSenderRequest.Builder(outcome.intentSender).build()
                    )
                }

                is GoogleAuthManager.AuthFlowOutcome.Failed -> {
                    setSyncing(false)
                    toast(outcome.message)
                }
            }
        }
    }

    private fun connectWithToken(
        token: String,
        profile: GoogleAuthManager.IdentityProfile?,
    ) {
        lifecycleScope.launch {
            val summary = withContext(Dispatchers.IO) {
                GoogleSyncManager.registerAndSyncAccount(this@GoogleSyncActivity, token, profile)
            }
            setSyncing(false)
            if (summary.success) {
                GoogleSyncWorker.ensurePeriodicScheduled(applicationContext)
                toast(
                    "Synced ${summary.calendarsSynced} calendars (${summary.pulledCount} pulled, " +
                        "${summary.pushedCount} pushed)"
                )
            } else {
                toast(summary.errorMessage.ifBlank { "Sync failed" })
            }
            loadConnectedAccounts()
        }
    }

    private fun syncAllConnected() {
        setSyncing(true)
        lifecycleScope.launch {
            val resultMessage = withContext(Dispatchers.IO) {
                val db = YaazhDatabase.getInstance(this@GoogleSyncActivity)
                val accounts = db.googleAccountDao().getConnected()
                if (accounts.isEmpty()) {
                    getString(R.string.yaazh_google_no_accounts)
                } else {
                    var totalPulled = 0
                    var totalPushed = 0
                    for (acc in accounts) {
                        val token = GoogleAuthManager.getCachedAccessToken(acc.email)
                            ?: GoogleAuthManager.requestSilentAccessToken(this@GoogleSyncActivity)
                        if (token.isNullOrBlank()) {
                            db.googleAccountDao().upsert(
                                acc.copy(consentGranted = false, lastError = "Re-consent required")
                            )
                            continue
                        }
                        val summary = GoogleSyncManager.syncAccountWithToken(
                            this@GoogleSyncActivity,
                            acc.email,
                            token
                        )
                        totalPulled += summary.pulledCount
                        totalPushed += summary.pushedCount
                    }
                    "Sync complete: $totalPulled pulled, $totalPushed pushed"
                }
            }
            setSyncing(false)
            toast(resultMessage)
            loadConnectedAccounts()
        }
    }

    private fun loadConnectedAccounts() {
        lifecycleScope.launch {
            val pairs = withContext(Dispatchers.IO) {
                val db = YaazhDatabase.getInstance(this@GoogleSyncActivity)
                val accounts = db.googleAccountDao().getConnected()
                accounts.map { acc -> acc to db.googleCalendarDao().getByAccount(acc.email) }
            }
            renderAccounts(pairs)
        }
    }

    private fun renderAccounts(pairs: List<Pair<GoogleAccountEntity, List<GoogleCalendarEntity>>>) {
        val container = binding.googleAccountsContainer
        container.removeAllViews()
        if (pairs.isEmpty()) {
            binding.googleSyncStatusSummary.text = getString(R.string.yaazh_google_no_accounts)
            binding.googleSyncNowBtn.isEnabled = false
            return
        }
        binding.googleSyncNowBtn.isEnabled = true
        binding.googleSyncStatusSummary.text =
            "${pairs.size} Google account(s) connected • Last sync: ${formatTimestamp(config.lastGoogleSyncTs)}"

        val inflater = LayoutInflater.from(this)
        val palette = YaazhThemeHelper.getPalette(this)
        for ((account, calendars) in pairs) {
            val item = ItemGoogleAccountBinding.inflate(inflater, container, false)
            YaazhThemeHelper.styleCard(item.root, palette)
            item.accountDisplayName.text = account.displayName
            item.accountEmail.text = account.email
            item.accountLastSynced.text = getString(
                R.string.yaazh_google_last_synced,
                formatTimestamp(account.lastSyncedAt)
            )
            if (account.lastError.isNotBlank() || !account.consentGranted) {
                item.accountErrorBanner.text = account.lastError.ifBlank { "Consent required — tap Connect" }
                item.accountErrorBanner.beVisible()
            } else {
                item.accountErrorBanner.beGone()
            }
            item.accountDisconnectBtn.setOnClickListener {
                confirmDisconnect(account.email)
            }
            renderCalendarRows(item.accountCalendarsList, calendars)
            container.addView(item.root)
        }
    }

    private fun renderCalendarRows(
        holder: LinearLayout,
        calendars: List<GoogleCalendarEntity>,
    ) {
        val density = resources.displayMetrics.density
        for (cal in calendars) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(0, (6 * density).toInt(), 0, (6 * density).toInt())
            }
            val dot = View(this).apply {
                layoutParams = LinearLayout.LayoutParams((12 * density).toInt(), (12 * density).toInt())
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(runCatching { Color.parseColor(cal.colorHex) }.getOrDefault(Color.GREEN))
                }
            }
            val switchView = SwitchCompat(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = (10 * density).toInt()
                }
                text = if (cal.isPrimary) "${cal.summary} (Primary)" else cal.summary
                isChecked = cal.isEnabled
                textSize = TEXT_SIZE_ROW
                setOnCheckedChangeListener { _, checked ->
                    lifecycleScope.launch(Dispatchers.IO) {
                        GoogleSyncManager.setCalendarSyncEnabled(
                            this@GoogleSyncActivity,
                            cal.compositeId,
                            checked
                        )
                    }
                }
            }
            row.addView(dot)
            row.addView(switchView)
            holder.addView(row)
        }
    }

    private fun confirmDisconnect(email: String) {
        ConfirmationDialog(
            activity = this,
            message = "Disconnect $email and revoke Google Calendar OAuth token? Local calendars are preserved.",
            positive = org.fossify.commons.R.string.ok,
            negative = org.fossify.commons.R.string.cancel
        ) {
            setSyncing(true)
            lifecycleScope.launch {
                withContext(Dispatchers.IO) {
                    GoogleSyncManager.disconnectAccount(
                        this@GoogleSyncActivity,
                        email,
                        removeSyncedLocalEvents = true
                    )
                }
                setSyncing(false)
                toast("Disconnected $email")
                loadConnectedAccounts()
            }
        }
    }

    private fun formatTimestamp(epochSeconds: Long): String {
        if (epochSeconds <= 0L) return getString(R.string.yaazh_google_never_synced)
        val dt = DateTime(epochSeconds * MILLIS_PER_SEC)
        return DateTimeFormat.forPattern("dd MMM, hh:mm a").print(dt)
    }

    private fun setSyncing(syncing: Boolean) {
        binding.googleSyncAddAccountBtn.isEnabled = !syncing
        binding.googleSyncNowBtn.isEnabled = !syncing
        if (syncing) binding.googleSyncProgress.beVisible() else binding.googleSyncProgress.beGone()
    }

    companion object {
        private const val MILLIS_PER_SEC = 1000L
        private const val TEXT_SIZE_ROW = 13f
    }
}
