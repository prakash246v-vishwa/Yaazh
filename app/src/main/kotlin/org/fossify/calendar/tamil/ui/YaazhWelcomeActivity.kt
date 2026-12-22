package org.fossify.calendar.tamil.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fossify.calendar.activities.MainActivity
import org.fossify.calendar.activities.SimpleActivity
import org.fossify.calendar.R
import org.fossify.calendar.databinding.ActivityYaazhWelcomeBinding
import org.fossify.calendar.extensions.config
import org.fossify.calendar.google.GoogleAuthManager
import org.fossify.calendar.google.GoogleAuthOutcome
import org.fossify.calendar.google.GoogleIdentityProfile
import org.fossify.calendar.google.GoogleProviderSync
import org.fossify.calendar.google.GoogleSyncManager
import org.fossify.calendar.google.GoogleSyncWorker
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.viewBinding

class YaazhWelcomeActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityYaazhWelcomeBinding::inflate)
    private var pendingProfile: GoogleIdentityProfile? = null

    private val authResolutionLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val authResult = GoogleAuthManager.extractAuthorizationFromIntent(this, result.data)
            val token = authResult?.accessToken
            val profile = pendingProfile ?: authResult?.let { GoogleAuthManager.extractProfileFromResult(it) }
            if (!token.isNullOrBlank()) {
                completeGoogleSync(token, profile)
            } else {
                showStatus(getString(R.string.yaazh_google_no_token))
            }
        } else {
            setBusy(false)
            showStatus(getString(R.string.yaazh_google_signin_cancelled))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        supportActionBar?.hide()
        setupEdgeToEdge(
            padTopSystem = listOf(binding.welcomeScroll),
            padBottomImeAndSystem = listOf(binding.welcomeScroll),
        )

        val palette = YaazhThemeHelper.getPalette(this)
        binding.welcomeScroll.setBackgroundColor(palette.backgroundColor)
        YaazhThemeHelper.styleCard(binding.welcomeFeaturesCard, palette)

        binding.welcomeGoogleBtn.setOnClickListener { beginGoogleSignIn() }
        binding.welcomeOfflineBtn.setOnClickListener {
            config.onboardingCompleted = true
            launchMainAndFinish()
        }
    }

    private fun beginGoogleSignIn() {
        setBusy(true)
        binding.welcomeStatusText.beGone()
        lifecycleScope.launch {
            when (val outcome = GoogleAuthManager.startConnectFlow(this@YaazhWelcomeActivity)) {
                is GoogleAuthOutcome.Authorized -> completeGoogleSync(outcome.accessToken, outcome.profile)
                is GoogleAuthOutcome.NeedsUserConsent -> {
                    pendingProfile = outcome.pendingProfile
                    authResolutionLauncher.launch(IntentSenderRequest.Builder(outcome.intentSender).build())
                }

                is GoogleAuthOutcome.Failed -> {
                    tryProviderFallback()
                }
            }
        }
    }

    private fun tryProviderFallback() {
        lifecycleScope.launch {
            val accounts = withContext(Dispatchers.IO) {
                GoogleProviderSync.listProviderAccounts(this@YaazhWelcomeActivity)
            }
            if (accounts.isEmpty()) {
                setBusy(false)
                showStatus(getString(R.string.yaazh_google_no_provider_account))
                return@launch
            }
            val emails = accounts.map { it.email }.toTypedArray()
            AlertDialog.Builder(this@YaazhWelcomeActivity)
                .setTitle(R.string.yaazh_google_choose_account)
                .setItems(emails) { _, which ->
                    connectProvider(emails[which])
                }
                .setNegativeButton(org.fossify.commons.R.string.cancel) { _, _ -> setBusy(false) }
                .show()
        }
    }

    private fun connectProvider(email: String) {
        lifecycleScope.launch {
            val summary = withContext(Dispatchers.IO) {
                GoogleProviderSync.connectProviderAccount(this@YaazhWelcomeActivity, email)
            }
            setBusy(false)
            if (summary.success) {
                config.onboardingCompleted = true
                launchMainAndFinish()
            } else {
                showStatus(summary.errorMessage.ifBlank { getString(R.string.yaazh_google_connect_failed) })
            }
        }
    }

    private fun completeGoogleSync(
        accessToken: String,
        profile: GoogleIdentityProfile?,
    ) {
        lifecycleScope.launch {
            val summary = withContext(Dispatchers.IO) {
                GoogleSyncManager.registerAndSyncAccount(this@YaazhWelcomeActivity, accessToken, profile)
            }
            setBusy(false)
            if (summary.success) {
                GoogleSyncWorker.ensurePeriodicScheduled(applicationContext)
                config.onboardingCompleted = true
                launchMainAndFinish()
            } else {
                showStatus(summary.errorMessage.ifBlank { getString(R.string.yaazh_google_connect_failed) })
            }
        }
    }

    private fun setBusy(busy: Boolean) {
        binding.welcomeGoogleBtn.isEnabled = !busy
        binding.welcomeOfflineBtn.isEnabled = !busy
        if (busy) binding.welcomeProgress.beVisible() else binding.welcomeProgress.beGone()
    }

    private fun showStatus(message: String) {
        binding.welcomeStatusText.text = message
        binding.welcomeStatusText.beVisible()
    }

    private fun launchMainAndFinish() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
