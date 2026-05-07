package com.sentineldroid.ui.phishing

import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.sentineldroid.R
import com.sentineldroid.scanner.PhishingChecker
import com.sentineldroid.scanner.UrlRisk
import kotlinx.coroutines.launch

class PhishingFragment : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_phishing, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val etUrl: EditText = view.findViewById(R.id.et_url)
        val btnCheck: Button = view.findViewById(R.id.btn_check_url)
        val tvRiskLabel: TextView = view.findViewById(R.id.tv_url_risk)
        val tvRecommendation: TextView = view.findViewById(R.id.tv_url_recommendation)
        val reasonsContainer: LinearLayout = view.findViewById(R.id.ll_url_reasons)
        val tvStatus: TextView = view.findViewById(R.id.tv_url_status)
        val historyContainer: LinearLayout = view.findViewById(R.id.ll_url_history)

        val checker = PhishingChecker()
        val history = mutableListOf<Pair<String, UrlRisk>>()

        btnCheck.setOnClickListener {
            val url = etUrl.text.toString().trim()
            if (url.isEmpty()) {
                tvStatus.text = "Enter a URL to check"
                return@setOnClickListener
            }

            btnCheck.isEnabled = false
            tvStatus.text = "Analyzing URL..."
            reasonsContainer.removeAllViews()
            tvRiskLabel.text = "..."

            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val result = checker.checkUrl(url)

                    val (riskText, riskColor) = when (result.risk) {
                        UrlRisk.SAFE -> Pair("✅ SAFE", R.color.threat_safe)
                        UrlRisk.SUSPICIOUS -> Pair("⚠️ SUSPICIOUS", R.color.threat_medium)
                        UrlRisk.DANGEROUS -> Pair("🚫 DANGEROUS", R.color.threat_critical)
                        UrlRisk.ERROR -> Pair("❓ UNKNOWN", R.color.text_secondary)
                    }

                    tvRiskLabel.text = riskText
                    tvRiskLabel.setTextColor(ContextCompat.getColor(requireContext(), riskColor))
                    tvRecommendation.text = result.recommendation
                    tvStatus.text = "Analysis complete"

                    for (reason in result.reasons) {
                        val tv = TextView(requireContext()).apply {
                            text = reason
                            textSize = 13f
                            setPadding(0, 6, 0, 6)
                            setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
                        }
                        reasonsContainer.addView(tv)
                        val div = View(requireContext()).apply {
                            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1)
                            setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.divider))
                        }
                        reasonsContainer.addView(div)
                    }

                    // Add to history
                    history.add(0, Pair(url.take(40) + if (url.length > 40) "…" else "", result.risk))
                    updateHistory(historyContainer, history)

                } catch (e: Exception) {
                    tvStatus.text = "Scan failed — please try again"
                } finally {
                    btnCheck.isEnabled = true
                }
            }
        }
    }

    private fun updateHistory(container: LinearLayout, history: List<Pair<String, UrlRisk>>) {
        container.removeAllViews()
        if (history.isEmpty()) return

        val titleTv = TextView(requireContext()).apply {
            text = "Recent checks"
            textSize = 12f
            setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
            setPadding(0, 8, 0, 4)
        }
        container.addView(titleTv)

        for ((url, risk) in history.take(5)) {
            val emoji = when (risk) {
                UrlRisk.SAFE -> "✅"
                UrlRisk.SUSPICIOUS -> "⚠️"
                UrlRisk.DANGEROUS -> "🚫"
                UrlRisk.ERROR -> "❓"
            }
            val tv = TextView(requireContext()).apply {
                text = "$emoji $url"
                textSize = 12f
                setPadding(0, 4, 0, 4)
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
            }
            container.addView(tv)
        }
    }
}
