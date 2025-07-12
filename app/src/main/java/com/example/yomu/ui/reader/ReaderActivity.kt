package com.example.yomu.ui.reader

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.WindowManager
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.yomu.R
import com.example.yomu.data.entities.Chapter
import com.example.yomu.databinding.ActivityReaderBinding
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import androidx.viewpager2.widget.ViewPager2
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import android.util.Log
import androidx.recyclerview.widget.RecyclerView
import android.view.MotionEvent
import com.google.android.material.bottomsheet.BottomSheetBehavior
import android.content.pm.ActivityInfo
import android.content.res.Configuration

@AndroidEntryPoint
class ReaderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReaderBinding
    private lateinit var pagerAdapter: ChapterPagerAdapter
    private var chapters: List<Chapter> = emptyList()
    private var initialChapterId: String? = null
    private var isImmersiveMode = false
    private var isOrientationLocked = false
    private lateinit var windowInsetsController: WindowInsetsControllerCompat
    private var hasSetInitialPage = false

    private val viewModel: ReaderViewModel by viewModels()

    companion object {
        const val EXTRA_NOVEL_ID = "extra_novel_id"
        const val EXTRA_CHAPTER_ID = "extra_chapter_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReaderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Get initial chapter ID
        initialChapterId = intent.getStringExtra(EXTRA_CHAPTER_ID)

        // Setup window insets controller
        WindowCompat.setDecorFitsSystemWindows(window, true)
        windowInsetsController = WindowInsetsControllerCompat(window, binding.root)

        setupUI()
        setupClickListeners()
        observeViewModel()
    }

    private fun setupUI() {
        // Hide system UI for immersive reading
        supportActionBar?.hide()
        
        // Setup ViewPager2
        pagerAdapter = ChapterPagerAdapter(this)
        binding.chapterViewPager.adapter = pagerAdapter
        binding.chapterViewPager.offscreenPageLimit = 1

        // Make ViewPager2 less sensitive to horizontal swipes
        try {
            val recyclerViewField = ViewPager2::class.java.getDeclaredField("mRecyclerView")
            recyclerViewField.isAccessible = true
            val recyclerView = recyclerViewField.get(binding.chapterViewPager) as RecyclerView

            val touchSlopField = RecyclerView::class.java.getDeclaredField("mTouchSlop")
            touchSlopField.isAccessible = true
            val touchSlop = touchSlopField.get(recyclerView) as Int
            touchSlopField.set(recyclerView, touchSlop * 3) // Make it 3 times less sensitive
        } catch (e: Exception) {
            Log.e("ReaderActivity", "Failed to adjust ViewPager2 sensitivity", e)
        }

        binding.chapterViewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                viewModel.onPageSelected(position)
            }
        })
    }

    private fun setupClickListeners() {
        binding.decreaseFontButton.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                viewModel.decreaseFontSize()
            }
            true
        }

        binding.increaseFontButton.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                viewModel.increaseFontSize()
            }
            true
        }

        // New paragraph spacing controls
        binding.decreaseParagraphSpacingButton.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                viewModel.decreaseParagraphSpacing()
            }
            true
        }

        binding.increaseParagraphSpacingButton.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                viewModel.increaseParagraphSpacing()
            }
            true
        }

        // New paragraph indent controls
        binding.decreaseParagraphIndentButton.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                viewModel.decreaseParagraphIndent()
            }
            true
        }

        binding.increaseParagraphIndentButton.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                viewModel.increaseParagraphIndent()
            }
            true
        }

        // Quick bar buttons
        binding.backButton.setOnClickListener { finish() }

        // New toggle buttons
        binding.translateButton.setOnClickListener {
            viewModel.toggleTranslation()
        }

        binding.ttsButton.setOnClickListener {
            viewModel.toggleTTS()
        }

        binding.fullscreenButton.setOnClickListener {
            toggleImmersiveMode()
        }

        binding.rotationLockButton.setOnClickListener {
            toggleOrientationLock()
            updateRotationIcon()
        }

        // TTS sliders
        binding.ttsSpeedSlider.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                viewModel.setTTSSpeed(value)
            }
        }

        binding.ttsPitchSlider.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                viewModel.setTTSPitch(value)
            }
        }

        // Auto next chapter switch
        binding.autoNextChapterSwitch.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setAutoNextChapter(isChecked)
        }

        // Reset TTS Progress
        binding.resetTTSProgressButton.setOnClickListener {
            viewModel.resetTTSProgress()
        }

        // Highlight sentence switch
        binding.highlightSentenceSwitch.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setHighlightSentence(isChecked)
        }

        // Auto scroll to sentence switch
        binding.autoScrollSentenceSwitch.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setAutoScrollSentence(isChecked)
        }

        val sheetBehavior = BottomSheetBehavior.from(binding.bottomSheet)

        binding.expandButton.setOnClickListener {
            if (sheetBehavior.state == BottomSheetBehavior.STATE_EXPANDED) {
                sheetBehavior.state = BottomSheetBehavior.STATE_COLLAPSED
            } else {
                sheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
            }
        }

        // Change expand arrow icon by listening to state
        sheetBehavior.addBottomSheetCallback(object : BottomSheetBehavior.BottomSheetCallback() {
            override fun onStateChanged(bottomSheet: View, newState: Int) {
                val icon = if (newState == BottomSheetBehavior.STATE_EXPANDED) R.drawable.ic_expand_less_24 else R.drawable.ic_expand_less_24
                binding.expandButton.setImageResource(icon)
            }
            override fun onSlide(bottomSheet: View, slideOffset: Float) { }
        })

        // initial icon
        updateRotationIcon()
    }

    fun toggleImmersiveMode() {
        isImmersiveMode = !isImmersiveMode
        
        if (isImmersiveMode) {
            // Hide system bars and UI controls
            windowInsetsController.apply {
                hide(WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }

            // Allow content into display cutout area for full-screen reading
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                window.attributes.layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            // Top bar stays hidden permanently
            // Hide bottom sheet for distraction-free reading
            BottomSheetBehavior.from(binding.bottomSheet).state = BottomSheetBehavior.STATE_HIDDEN
        } else {
            // Show system bars and UI controls
            windowInsetsController.show(WindowInsetsCompat.Type.systemBars())

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                window.attributes.layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
            }
            // Keep top bar hidden to avoid gap; only show bottom controls
            BottomSheetBehavior.from(binding.bottomSheet).state = BottomSheetBehavior.STATE_COLLAPSED
        }
    }

    private fun toggleOrientationLock() {
        isOrientationLocked = !isOrientationLocked
        if (isOrientationLocked) {
            val orientation = resources.configuration.orientation
            requestedOrientation = if (orientation == Configuration.ORIENTATION_PORTRAIT) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        } else {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR
        }
    }

    private fun updateRotationIcon() {
        val iconRes = if (isOrientationLocked) R.drawable.ic_screen_lock_rotation_24 else R.drawable.ic_screen_rotation_24
        binding.rotationLockButton.setImageResource(iconRes)
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.chapterList.collect { chapterList ->
                        chapters = chapterList
                        pagerAdapter.setChapters(chapters)
                        // Set initial page only once
                        if (!hasSetInitialPage && chapters.isNotEmpty()) {
                            val initialIndex = chapters.indexOfFirst { it.id == initialChapterId }
                            if (initialIndex != -1) {
                                binding.chapterViewPager.setCurrentItem(initialIndex, false)
                                hasSetInitialPage = true
                            }
                        }
                    }
                }
                
                launch {
                    viewModel.isLoading.collect { isLoading ->
                        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
                    }
                }
                
                launch {
                    viewModel.error.collect { error ->
                        error?.let {
                            showError(it)
                            viewModel.clearError()
                        }
                    }
                }

                // Observe new UI states
                launch {
                    viewModel.isTranslationEnabled.collect { isEnabled ->
                        updateTranslateButtonState(isEnabled)
                    }
                }

                launch {
                    viewModel.isTTSEnabled.collect { isEnabled ->
                        updateTTSButtonState(isEnabled)
                    }
                }

                launch {
                    viewModel.ttsSpeed.collect { speed ->
                        if (binding.ttsSpeedSlider.value != speed) {
                            binding.ttsSpeedSlider.value = speed
                        }
                    }
                }

                launch {
                    viewModel.ttsPitch.collect { pitch ->
                        if (binding.ttsPitchSlider.value != pitch) {
                            binding.ttsPitchSlider.value = pitch
                        }
                    }
                }

                launch {
                    viewModel.autoNextChapter.collect { enabled ->
                        if (binding.autoNextChapterSwitch.isChecked != enabled) {
                            binding.autoNextChapterSwitch.isChecked = enabled
                        }
                    }
                }

                // Observe highlight toggle
                launch {
                    viewModel.highlightSentence.collect { enabled ->
                        if (binding.highlightSentenceSwitch.isChecked != enabled) {
                            binding.highlightSentenceSwitch.isChecked = enabled
                        }
                    }
                }

                // Observe auto scroll toggle
                launch {
                    viewModel.autoScrollSentence.collect { enabled ->
                        if (binding.autoScrollSentenceSwitch.isChecked != enabled) {
                            binding.autoScrollSentenceSwitch.isChecked = enabled
                        }
                    }
                }
            }
        }
    }

    private fun updateTranslateButtonState(isEnabled: Boolean) {
        // Add visual indication for translation toggle state
        val alpha = if (isEnabled) 1.0f else 0.5f
        binding.translateButton.alpha = alpha
        binding.translateButton.isSelected = isEnabled
    }

    private fun updateTTSButtonState(isEnabled: Boolean) {
        // Switch between the two TTS icons based on state
        val iconRes = if (isEnabled) R.drawable.ic_text_to_speech_on_24 else R.drawable.ic_text_to_speech_24
        binding.ttsButton.setImageResource(iconRes)
        binding.ttsButton.isSelected = isEnabled
    }

    private fun showError(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }

    override fun onPause() {
        super.onPause()
        // Save reading progress when leaving the activity
        viewModel.saveReadingProgress()

        // Ensure TTS stops when leaving reader
        viewModel.handleActivityPaused()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.reader_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_settings -> {
                // TODO: Open reading settings
                true
            }
            R.id.action_share -> {
                shareChapter()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun shareChapter() {
        val idx = binding.chapterViewPager.currentItem
        val chapter = chapters.getOrNull(idx) ?: return
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${chapter.title}\n\n${chapter.content}")
        }
        startActivity(Intent.createChooser(shareIntent, "Share Chapter"))
    }

    inner class ChapterPagerAdapter(fa: FragmentActivity) : FragmentStateAdapter(fa) {
        private var chapters: List<Chapter> = emptyList()
        override fun getItemCount(): Int = chapters.size
        override fun createFragment(position: Int): Fragment =
            ReaderPagerFragment.newInstance(chapters[position])
        fun setChapters(newChapters: List<Chapter>) {
            chapters = newChapters
            notifyDataSetChanged()
        }
    }
} 