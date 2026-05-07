package com.sentineldroid.ui.password

import android.os.Bundle
import android.text.InputType
import android.view.*
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import com.sentineldroid.R
import com.sentineldroid.scanner.PasswordGrade
import com.sentineldroid.scanner.PasswordStrengthChecker

class PasswordFragment : Fragment() {
    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?) =
        i.inflate(R.layout.fragment_password, c, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val etPassword: EditText   = view.findViewById(R.id.et_pw_input)
        val tvGrade: TextView      = view.findViewById(R.id.tv_pw_grade)
        val tvScore: TextView      = view.findViewById(R.id.tv_pw_score)
        val tvCrackTime: TextView  = view.findViewById(R.id.tv_pw_crack_time)
        val tvEntropy: TextView    = view.findViewById(R.id.tv_pw_entropy)
        val progressBar: ProgressBar = view.findViewById(R.id.pb_pw_strength)
        val issuesContainer: LinearLayout   = view.findViewById(R.id.ll_pw_issues)
        val suggestContainer: LinearLayout  = view.findViewById(R.id.ll_pw_suggestions)
        val cbShow: CheckBox       = view.findViewById(R.id.cb_pw_show)
        val btnClear: Button       = view.findViewById(R.id.btn_pw_clear)

        cbShow.setOnCheckedChangeListener { _, checked ->
            etPassword.inputType = if (checked)
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            else
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            etPassword.setSelection(etPassword.text.length)
        }

        btnClear.setOnClickListener { etPassword.text.clear() }

        etPassword.addTextChangedListener { editable ->
            val pw = editable?.toString() ?: ""
            if (pw.isEmpty()) {
                tvGrade.text = "Enter a password above"
                tvScore.text = ""; tvCrackTime.text = ""; tvEntropy.text = ""
                progressBar.progress = 0
                issuesContainer.removeAllViews(); suggestContainer.removeAllViews()
                return@addTextChangedListener
            }

            val result = PasswordStrengthChecker.analyze(pw)

            val (gradeText, gradeColor, progressColor) = when (result.grade) {
                PasswordGrade.VERY_WEAK   -> Triple("Very Weak 💀",  R.color.threat_critical, R.color.threat_critical)
                PasswordGrade.WEAK        -> Triple("Weak 🔴",        R.color.threat_high,     R.color.threat_high)
                PasswordGrade.FAIR        -> Triple("Fair 🟠",        R.color.threat_medium,   R.color.threat_medium)
                PasswordGrade.STRONG      -> Triple("Strong 🟡",      R.color.threat_low,      R.color.threat_low)
                PasswordGrade.VERY_STRONG -> Triple("Very Strong ✅", R.color.threat_safe,     R.color.threat_safe)
            }

            tvGrade.text = gradeText
            tvGrade.setTextColor(ContextCompat.getColor(requireContext(), gradeColor))
            tvScore.text = "Score: ${result.score}/100"
            tvCrackTime.text = "Est. crack time: ${result.crackTimeDisplay}"
            tvEntropy.text   = "Entropy: ${"%.1f".format(result.entropy)} bits"
            progressBar.progress = result.score
            progressBar.progressTintList = android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(requireContext(), progressColor))

            issuesContainer.removeAllViews()
            for (issue in result.issues) {
                issuesContainer.addView(TextView(requireContext()).apply {
                    text = "⚠️ $issue"; textSize = 13f; setPadding(0, 4, 0, 4)
                    setTextColor(ContextCompat.getColor(requireContext(), R.color.threat_high))
                })
            }

            suggestContainer.removeAllViews()
            for (sug in result.suggestions) {
                suggestContainer.addView(TextView(requireContext()).apply {
                    text = sug; textSize = 13f; setPadding(0, 4, 0, 4)
                    setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
                })
            }
        }
    }
}
