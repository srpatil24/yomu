package com.example.yomu.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.yomu.R

class SettingsFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate a simple TextView-based layout.
        val root = inflater.inflate(android.R.layout.simple_list_item_1, container, false)

        (root.findViewById<View>(android.R.id.text1) as? android.widget.TextView)?.apply {
            text = "⚙️ App settings will live here.\n\n(Placeholder screen is working.)"
            textSize = 18f
            gravity = android.view.Gravity.CENTER
            setPadding(32, 64, 32, 32)
        }

        return root
    }
} 