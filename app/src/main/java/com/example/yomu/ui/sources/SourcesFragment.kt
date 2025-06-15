package com.example.yomu.ui.sources

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.yomu.R

class SourcesFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate a simple one-line list item that is just a TextView.
        val root = inflater.inflate(android.R.layout.simple_list_item_1, container, false)

        (root.findViewById<View>(android.R.id.text1) as? android.widget.TextView)?.apply {
            text = "🌐 Browse and add novel sources here.\n\n(Placeholder screen is working.)"
            textSize = 18f
            gravity = android.view.Gravity.CENTER
            setPadding(32, 64, 32, 32)
        }

        return root
    }
} 