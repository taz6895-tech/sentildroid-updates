package com.sentineldroid.ui.settings

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.sentineldroid.R
import com.sentineldroid.scanner.BreachChecker
import com.sentineldroid.update.UpdateChecker

class SettingsFragment : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, c: ViewGroup?, s: Bundle?) =
        inflater.inflate(R.layout.fragment_settings, c, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val etHibpKey: EditText   = view.findViewById(R.id.et_hibp_key)
        val btnSaveKey: Button    = view.findViewById(R.id.btn_save_hibp_key)
        val btnGetKey: Button     = view.findViewById(R.id.btn_get_hibp_key)
        val tvKeyStatus: TextView = view.findViewById(R.id.tv_hibp_key_status)
        val tvVersion: TextView   = view.findViewById(R.id.tv_settings_version)
        val etUpdateUrl: EditText = view.findViewById(R.id.et_update_url)
        val btnSaveUrl: Button    = view.findViewById(R.id.btn_save_update_url)
        val tvUrlStatus: TextView = view.findViewById(R.id.tv_url_status)

        val prefs = buildEncryptedPrefs(requireContext())

        tvVersion.text = "SentinelDroid v${UpdateChecker.CURRENT_VERSION}"

        // ── HIBP API Key ──────────────────────────────────────────────────────
        val savedKey = prefs.getString("hibp_api_key", "") ?: ""
        BreachChecker.HIBP_API_KEY = savedKey

        if (savedKey.isNotBlank()) {
            etHibpKey.setText("●".repeat(8) + "…")
            tvKeyStatus.text     = "✅ API key is set — full breach checking enabled"
            tvKeyStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.threat_safe))
        } else {
            tvKeyStatus.text     = "⚠️ No API key — breach check shows guidance only"
            tvKeyStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.threat_medium))
        }

        btnSaveKey.setOnClickListener {
            val key = etHibpKey.text.toString().trim()
            if (key.startsWith("●")) {
                tvKeyStatus.text = "Key unchanged"
                return@setOnClickListener
            }
            when {
                key.isBlank() -> {
                    prefs.edit().remove("hibp_api_key").apply()
                    BreachChecker.HIBP_API_KEY = ""
                    tvKeyStatus.text = "⚠️ API key cleared"
                    tvKeyStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.threat_medium))
                }
                key.length < 20 -> {
                    tvKeyStatus.text = "❌ Key too short — paste the full key from HIBP"
                    tvKeyStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.threat_high))
                }
                else -> {
                    prefs.edit().putString("hibp_api_key", key).apply()
                    BreachChecker.HIBP_API_KEY = key
                    // Clear the field so the key isn't visible in plaintext
                    etHibpKey.setText("●".repeat(8) + "…")
                    tvKeyStatus.text = "✅ API key saved securely"
                    tvKeyStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.threat_safe))
                }
            }
        }

        btnGetKey.setOnClickListener { openUrl("https://haveibeenpwned.com/API/Key") }

        // ── Update URL ────────────────────────────────────────────────────────
        val savedUrl = prefs.getString("update_url", UpdateChecker.VERSION_URL) ?: UpdateChecker.VERSION_URL
        etUpdateUrl.setText(savedUrl)

        btnSaveUrl.setOnClickListener {
            val url = etUpdateUrl.text.toString().trim()
            if (!url.startsWith("https://raw.githubusercontent.com/")) {
                tvUrlStatus.text = "❌ Must start with https://raw.githubusercontent.com/"
                tvUrlStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.threat_high))
                return@setOnClickListener
            }
            prefs.edit().putString("update_url", url).apply()
            tvUrlStatus.text = "✅ Update URL saved"
            tvUrlStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.threat_safe))
        }

        view.findViewById<Button>(R.id.btn_setup_guide).setOnClickListener {
            openUrl("https://github.com/sentineldroid-app/updates")
        }
    }

    private fun openUrl(url: String) {
        // Validate before opening
        if (!url.startsWith("https://")) return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (e: Exception) { /* no browser installed */ }
    }

    companion object {
        fun buildEncryptedPrefs(context: Context): SharedPreferences {
            return try {
                val masterKey = MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()
                EncryptedSharedPreferences.create(
                    context,
                    "sentineldroid_settings_enc",
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            } catch (e: Exception) {
                context.getSharedPreferences("sentineldroid_settings", Context.MODE_PRIVATE)
            }
        }

        /** Call on app start to restore saved settings into memory */
        fun loadSavedSettings(context: Context) {
            try {
                val prefs = buildEncryptedPrefs(context)
                val key   = prefs.getString("hibp_api_key", "") ?: ""
                if (key.isNotBlank()) BreachChecker.HIBP_API_KEY = key
            } catch (e: Exception) { /* ignore — settings will use defaults */ }
        }
    }
}
