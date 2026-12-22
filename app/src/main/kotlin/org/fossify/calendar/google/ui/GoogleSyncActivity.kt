package org.fossify.calendar.google.ui

import android.app.Activity
import android.app.AlertDialog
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
import org.fossify.calendar.BuildConfig
import org.fossify.calendar.R
import org.fossify.calendar.activities.SimpleActivity
import org.fossify.calendar.databinding.ActivityGoogleSyncBinding
import org.fossify.calendar.databinding.ItemGoogleAccountBinding
import org.fossify.calendar.dialogs.ManageSyncedCalendarsDialog
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.refreshCalDAVCalendars
import org.fossify.calendar.google.GoogleAuthManager
import org.fossify.calendar.google.GoogleAuthOutcome
import org.fossify.calendar.google.GoogleIdentityProfile
import org.fossify.calendar.google.GoogleSyncManager
import org.fossify.calendar.google.GoogleProviderSync
import org.fossify.calendar.google.GoogleSyncWorker
import org.fossify.calendar.tamil.ui.YaazhLabels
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
    private var pendingProfile: GoogleIdentityProfile? = null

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
                toast(R.string.yaazh_google_no_token)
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
        YaazhThemeHelper.styleCard(binding.googleSyncMainCard, palette)
        binding.googleSyncStatusSummary.setTextColor(palette.textColor)
        binding.googleSyncCaldavBtn.text = YaazhLabels.pickCompact(
            this,
            "CalDAV / சிஸ்டம் காலண்டர்கள் (DAVx5 / Nextcloud) →",
            "CalDAV / Non-Google System Calendars (DAVx5 / Nextcloud) →"
        )
        binding.googleSyncCaldavBtn.setTextColor(palette.primaryColor)
        YaazhThemeHelper.styleCard(binding.googleSyncCaldavBtn, palette)
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) {
            binding.googleSyncConfigBanner.beVisible()
        }

        binding.googleSyncBack.setOnClickListener { finish() }
        binding.googleSyncAddAccountBtn.setOnClickListener { startAddAccountFlow() }
        binding.googleSyncNowBtn.setOnClickListener { syncAllConnected() }
        binding.googleSyncCaldavBtn.setOnClickListener {
            ManageSyncedCalendarsDialog(this) {
                if (config.caldavSyncedCalendarIds.isNotEmpty()) {
                    config.caldavSync = true
                    refreshCalDAVCalendars(config.caldavSyncedCalendarIds, true)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadConnectedAccounts()
    }

    private fun startAddAccountFlow(accountHintEmail: String? = null) {
        setSyncing(true)
        lifecycleScope.launch {
            when (val outcome = GoogleAuthManager.startConnectFlow(this@GoogleSyncActivity, accountHintEmail)) {
                is GoogleAuthOutcome.Authorized -> connectWithToken(outcome.accessToken, outcome.profile)
                is GoogleAuthOutcome.NeedsUserConsent -> {
                    pendingProfile = outcome.pendingProfile
                    authResolutionLauncher.launch(IntentSenderRequest.Builder(outcome.intentSender).build())
                }

                is GoogleAuthOutcome.Failed -> {
                    tryProviderFallback(outcome)
                }
            }
        }
    }

    private fun tryProviderFallback(outcome: GoogleAuthOutcome.Failed) {
        lifecycleScope.launch {
            val accounts = withContext(Dispatchers.IO) {
                GoogleProviderSync.listProviderAccounts(this@GoogleSyncActivity)
            }
            setSyncing(false)
            if (accounts.isEmpty()) {
                toast(R.string.yaazh_google_no_provider_account)
                return@launch
            }
            val emails = accounts.map { it.email }.toTypedArray()
            AlertDialog.Builder(this@GoogleSyncActivity)
                .setTitle(R.string.yaazh_google_choose_account)
                .setItems(emails) { _, which ->
                    connectProvider(emails[which])
                }
                .setNegativeButton(org.fossify.commons.R.string.cancel, null)
                .show()
        }
    }

    private fun connectProvider(email: String) {
        setSyncing(true)
        lifecycleScope.launch {
            val summary = withContext(Dispatchers.IO) {
                GoogleProviderSync.connectProviderAccount(this@GoogleSyncActivity, email)
            }
            setSyncing(false)
            if (summary.success) {
                toast(R.string.yaazh_google_provider_connected)
            } else {
                toast(summary.errorMessage.ifBlank { getString(R.string.yaazh_google_connect_failed) })
            }
            loadConnectedAccounts()
        }
    }

    private fun connectWithToken(
        token: String,
        profile: GoogleIdentityProfile?,
    ) {
        lifecycleScope.launch {
            val summary = withContext(Dispatchers.IO) {
                GoogleSyncManager.registerAndSyncAccount(this@GoogleSyncActivity, token, profile)
            }
            setSyncing(false)
            if (summary.success) {
                GoogleSyncWorker.ensurePeriodicScheduled(applicationContext)
                toast(getString(R.string.yaazh_google_sync_summary, summary.pulledCount, summary.pushedCount))
            } else {
                toast(summary.errorMessage.ifBlank { getString(R.string.yaazh_google_connect_failed) })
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
                    accounts.forEach { acc ->
                        val summary = GoogleSyncManager.syncAccountWithAutoRefresh(
                            this@GoogleSyncActivity,
                            acc.email
                        )
                        totalPulled += summary.pulledCount
                        totalPushed += summary.pushedCount
                    }
                    getString(R.string.yaazh_google_sync_summary, totalPulled, totalPushed)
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
                db.googleAccountDao().getConnected().map { acc ->
                    acc to db.googleCalendarDao().getByAccount(acc.email)
                }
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
        val latestLabel = formatSyncTs(config.lastGoogleSyncTs)
        binding.googleSyncStatusSummary.text = YaazhLabels.pickCompact(
            this,
            "${pairs.size} Google கணக்கு இணைக்கப்பட்டது • கடைசி ஒத்திசைவு: $latestLabel",
            "${pairs.size} Google account(s) connected • Last sync: $latestLabel"
        )

        val inflater = LayoutInflater.from(this)
        val palette = YaazhThemeHelper.getPalette(this)
        for ((account, calendars) in pairs) {
            val item = ItemGoogleAccountBinding.inflate(inflater, container, false)
            YaazhThemeHelper.styleCard(item.root, palette)
            item.accountDisplayName.text = account.displayName
            item.accountEmail.text = account.email
            item.accountLastSynced.text = getString(
                R.string.yaazh_google_last_synced,
                formatSyncTs(account.lastSyncedAt)
            )
            if (account.lastError.isNotBlank() || !account.consentGranted) {
                item.accountErrorBanner.text =
                    account.lastError.ifBlank { getString(R.string.yaazh_google_consent_required) }
                item.accountErrorBanner.beVisible()
                item.accountErrorBanner.setOnClickListener { startAddAccountFlow(account.email) }
            } else {
                item.accountErrorBanner.beGone()
                item.accountErrorBanner.setOnClickListener(null)
            }
            item.accountDisconnectBtn.setOnClickListener {
                ConfirmationDialog(
                    activity = this,
                    message = YaazhLabels.pickCompact(
                        this,
                        "${account.email} துண்டிக்கவா? உள்ளூர் காலண்டர் பாதுகாப்பாக இருக்கும்.",
                        "Disconnect ${account.email}? Local calendars stay intact."
                    ),
                    positive = org.fossify.commons.R.string.ok,
                    negative = org.fossify.commons.R.string.cancel
                ) {
                    setSyncing(true)
                    lifecycleScope.launch {
                        withContext(Dispatchers.IO) {
                            GoogleSyncManager.disconnectAccount(this@GoogleSyncActivity, account.email, true)
                        }
                        setSyncing(false)
                        toast(getString(R.string.yaazh_google_disconnected_msg, account.email))
                        loadConnectedAccounts()
                    }
                }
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
                val vPad = (ROW_V_PAD_DP * density).toInt()
                setPadding(0, vPad, 0, vPad)
            }
            val dot = View(this).apply {
                val dotSize = (DOT_SIZE_DP * density).toInt()
                layoutParams = LinearLayout.LayoutParams(dotSize, dotSize)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(runCatching { Color.parseColor(cal.colorHex) }.getOrDefault(Color.GREEN))
                }
            }
            val switchView = SwitchCompat(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = (SWITCH_MARGIN_DP * density).toInt()
                }
                text = if (cal.isPrimary) "${cal.summary} (Primary)" else cal.summary
                isChecked = cal.isEnabled
                textSize = TEXT_SIZE_ROW
                setTextColor(YaazhThemeHelper.getPalette(this@GoogleSyncActivity).textColor)
                setOnCheckedChangeListener { _, checked ->
                    lifecycleScope.launch(Dispatchers.IO) {
                        GoogleSyncManager.setCalendarSyncEnabled(this@GoogleSyncActivity, cal.compositeId, checked)
                    }
                }
            }
            row.addView(dot)
            row.addView(switchView)
            holder.addView(row)
        }
    }

    private fun formatSyncTs(epochSeconds: Long): String {
        if (epochSeconds <= 0L) return getString(R.string.yaazh_google_never_synced)
        return DateTimeFormat.forPattern("dd MMM, hh:mm a").print(DateTime(epochSeconds * MILLIS_PER_SEC))
    }

    private fun setSyncing(syncing: Boolean) {
        binding.googleSyncAddAccountBtn.isEnabled = !syncing
        binding.googleSyncNowBtn.isEnabled = !syncing
        if (syncing) binding.googleSyncProgress.beVisible() else binding.googleSyncProgress.beGone()
    }

    companion object {
        private const val MILLIS_PER_SEC = 1000L
        private const val TEXT_SIZE_ROW = 13f
        private const val ROW_V_PAD_DP = 6
        private const val DOT_SIZE_DP = 12
        private const val SWITCH_MARGIN_DP = 10
    }
}
