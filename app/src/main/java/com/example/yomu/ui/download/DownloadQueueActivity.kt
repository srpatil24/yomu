package com.example.yomu.ui.download

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import android.view.Menu
import android.view.MenuItem
import com.example.yomu.R
import com.example.yomu.databinding.ActivityDownloadQueueBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class DownloadQueueActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDownloadQueueBinding
    private val viewModel: DownloadQueueViewModel by viewModels()
    private lateinit var adapter: DownloadQueueAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDownloadQueueBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        binding.toolbar.setNavigationOnClickListener { finish() }

        adapter = DownloadQueueAdapter()
        binding.queueRecycler.layoutManager = LinearLayoutManager(this)
        binding.queueRecycler.adapter = adapter

        binding.pauseFab.setOnClickListener {
            if (viewModel.isPaused.value) {
                viewModel.resumeDownloads()
            } else {
                viewModel.pauseDownloads()
            }
        }

        lifecycleScope.launch {
            viewModel.tasks.collectLatest { list ->
                adapter.submitList(list)
            }
        }

        lifecycleScope.launch {
            viewModel.isPaused.collectLatest { paused ->
                if (paused) {
                    binding.pauseFab.setIconResource(R.drawable.ic_play_arrow_24)
                    binding.pauseFab.text = getString(R.string.resume_downloads)
                } else {
                    binding.pauseFab.setIconResource(R.drawable.ic_pause_24)
                    binding.pauseFab.text = getString(R.string.pause_downloads)
                }
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_download_queue, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_clear_queue -> {
                viewModel.clearQueue()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
} 