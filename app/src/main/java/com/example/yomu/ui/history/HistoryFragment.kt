package com.example.yomu.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.yomu.R

class HistoryFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate a built-in simple layout that contains a single TextView.
        val root = inflater.inflate(android.R.layout.simple_list_item_1, container, false)

        // The layout resource "simple_list_item_1" is just a TextView with the id
        // "android.R.id.text1". Configure it so the user can actually see something.
        (root.findViewById<View>(android.R.id.text1) as? android.widget.TextView)?.apply {
            text = "📜 Your reading history will appear here.\n\n(Placeholder screen is working.)"
            textSize = 18f
            gravity = android.view.Gravity.CENTER
            setPadding(32, 64, 32, 32)
        }

        return root
    }
} 