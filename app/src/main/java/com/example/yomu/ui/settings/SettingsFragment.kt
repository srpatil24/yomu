package com.example.yomu.ui.settings

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.yomu.R
import com.example.yomu.databinding.FragmentSettingsBinding
import com.example.yomu.utils.ReaderThemeUtil

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Load existing CSS if any
        val existingCss = ReaderThemeUtil.getCustomCss(requireContext())
        binding.editCustomCss.setText(existingCss)

        binding.saveCssButton.setOnClickListener {
            val css = binding.editCustomCss.text?.toString() ?: ""
            ReaderThemeUtil.saveCustomCss(requireContext(), css)
            Toast.makeText(requireContext(), "Custom CSS saved", Toast.LENGTH_SHORT).show()
        }

        binding.resetCssButton.setOnClickListener {
            ReaderThemeUtil.saveCustomCss(requireContext(), "")
            binding.editCustomCss.setText("")
            Toast.makeText(requireContext(), "Reverted to default CSS", Toast.LENGTH_SHORT).show()
        }

        // Open Repositories screen
        binding.root.findViewById<androidx.appcompat.widget.AppCompatButton?>(R.id.openRepositoriesButton)?.setOnClickListener {
            startActivity(Intent(requireContext(), com.example.yomu.ui.repositories.RepositoriesActivity::class.java))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 