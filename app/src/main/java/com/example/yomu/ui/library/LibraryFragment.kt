package com.example.yomu.ui.library

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.yomu.R
import com.example.yomu.databinding.FragmentLibraryBinding

class LibraryFragment : Fragment() {

    private var _binding: FragmentLibraryBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        try {
            // Test if the fragment layout can inflate
            _binding = FragmentLibraryBinding.inflate(inflater, container, false)
            return binding.root
        } catch (e: Exception) {
            e.printStackTrace()
            // Fall back to simple layout if binding fails
            return inflater.inflate(android.R.layout.simple_list_item_1, container, false)
        }
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        try {
            // If we have the binding, add a prominent test message
            if (_binding != null) {
                // Hide the swipe refresh layout completely
                binding.swipeRefresh.visibility = View.GONE
                
                // Create a big, obvious test TextView
                val testTextView = TextView(requireContext())
                testTextView.text = "✅ LAYOUT BINDING WORKS!\n\nStep 1: SUCCESS\n\nThe fragment layout loaded without crashing!"
                testTextView.textSize = 20f
                testTextView.setPadding(50, 100, 50, 50)
                testTextView.gravity = android.view.Gravity.CENTER
                
                // Add it to the root coordinator layout with centered gravity
                val rootLayout = binding.root as androidx.coordinatorlayout.widget.CoordinatorLayout
                val lp = androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    gravity = android.view.Gravity.CENTER
                }
                rootLayout.addView(testTextView, lp)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // If anything fails, the fallback layout is already showing
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 