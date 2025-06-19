package com.example.yomu.ui.settings.appearance

import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.yomu.R
import com.example.yomu.databinding.ActivityAppearanceBinding
import com.example.yomu.utils.ReaderThemeUtil

class AppearanceActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAppearanceBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAppearanceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.appearance)

        // Load existing CSS
        val existingCss = ReaderThemeUtil.getCustomCss(this)
        binding.editCustomCss.setText(existingCss)

        binding.saveCssButton.setOnClickListener {
            val css = binding.editCustomCss.text?.toString() ?: ""
            ReaderThemeUtil.saveCustomCss(this, css)
            Toast.makeText(this, R.string.settings_save, Toast.LENGTH_SHORT).show()
        }

        binding.resetCssButton.setOnClickListener {
            ReaderThemeUtil.saveCustomCss(this, "")
            binding.editCustomCss.setText("")
            Toast.makeText(this, R.string.settings_reset_default_css, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
} 