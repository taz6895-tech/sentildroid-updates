package com.sentineldroid.ui.threats

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.sentineldroid.R
import com.sentineldroid.adapter.ThreatItemAdapter
import com.sentineldroid.scanner.AppScanner
import com.sentineldroid.scanner.ThreatItem
import kotlinx.coroutines.launch

class ThreatsFragment : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_threats, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rvKeylogger: RecyclerView = view.findViewById(R.id.rv_keylogger)
        val rvAdmin: RecyclerView = view.findViewById(R.id.rv_admin)
        val rvLocation: RecyclerView = view.findViewById(R.id.rv_location)
        val tvKeyloggerStatus: TextView = view.findViewById(R.id.tv_keylogger_status)
        val tvAdminStatus: TextView = view.findViewById(R.id.tv_admin_status)
        val tvLocationStatus: TextView = view.findViewById(R.id.tv_location_status)
        val btnScan: Button = view.findViewById(R.id.btn_scan_threats)

        rvKeylogger.layoutManager = LinearLayoutManager(requireContext())
        rvAdmin.layoutManager = LinearLayoutManager(requireContext())
        rvLocation.layoutManager = LinearLayoutManager(requireContext())

        fun scan() {
            btnScan.isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val scanner = AppScanner(requireContext())

                    // Keyloggers (Accessibility Services)
                    val keyloggers = scanner.getAccessibilityThreats()
                    updateSection(rvKeylogger, tvKeyloggerStatus, keyloggers,
                        "✅ No suspicious accessibility services (no keylogger risk)",
                        "accessibility services active — check below")

                    // Device Admins (spyware uses this to persist)
                    val admins = scanner.getDeviceAdminThreats()
                    updateSection(rvAdmin, tvAdminStatus, admins,
                        "✅ No suspicious device administrators",
                        "device admin app(s) — review carefully")

                    // Location Trackers
                    val trackers = scanner.getLocationTrackers()
                    updateSection(rvLocation, tvLocationStatus, trackers,
                        "✅ No background location trackers found",
                        "app(s) tracking your location in background")

                } catch (e: Exception) {
                    tvKeyloggerStatus.text = "Scan failed — please try again"
                } finally {
                    btnScan.isEnabled = true
                }
            }
        }

        btnScan.setOnClickListener { scan() }
        scan()
    }

    private fun updateSection(
        rv: RecyclerView,
        tv: TextView,
        items: List<ThreatItem>,
        emptyMessage: String,
        countSuffix: String
    ) {
        if (items.isEmpty()) {
            tv.text = emptyMessage
            rv.visibility = View.GONE
        } else {
            tv.text = "⚠️ ${items.size} $countSuffix"
            rv.visibility = View.VISIBLE
            rv.adapter = ThreatItemAdapter(items)
        }
    }
}
