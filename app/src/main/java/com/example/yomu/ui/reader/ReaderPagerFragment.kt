package com.example.yomu.ui.reader

import android.os.Bundle
import android.view.GestureDetector
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.core.view.GestureDetectorCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.yomu.R
import com.example.yomu.data.entities.Chapter
import com.example.yomu.utils.ReaderThemeUtil
import kotlinx.coroutines.launch

class ReaderPagerFragment : Fragment() {
    companion object {
        private const val ARG_CHAPTER_ID = "chapter_id"
        private const val ARG_CHAPTER_TITLE = "chapter_title"
        private const val ARG_CHAPTER_CONTENT = "chapter_content"
        private const val ARG_SCROLL_POSITION = "scroll_position"

        fun newInstance(chapter: Chapter): ReaderPagerFragment {
            val fragment = ReaderPagerFragment()
            val args = Bundle().apply {
                putString(ARG_CHAPTER_ID, chapter.id)
                putString(ARG_CHAPTER_TITLE, chapter.title)
                putString(ARG_CHAPTER_CONTENT, chapter.content)
                putInt(ARG_SCROLL_POSITION, chapter.scrollPosition)
            }
            fragment.arguments = args
            return fragment
        }
    }

    private var chapterId: String? = null
    private var chapterTitle: String? = null
    private var chapterContent: String? = null
    private var scrollPosition: Int = 0
    private var contentView: WebView? = null
    private val viewModel: ReaderViewModel by activityViewModels()
    private lateinit var gestureDetector: GestureDetectorCompat

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            chapterId = it.getString(ARG_CHAPTER_ID)
            chapterTitle = it.getString(ARG_CHAPTER_TITLE)
            chapterContent = it.getString(ARG_CHAPTER_CONTENT)
            scrollPosition = it.getInt(ARG_SCROLL_POSITION, 0)
        }

        // Initialize gesture detector
        gestureDetector = GestureDetectorCompat(requireContext(), object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                (activity as? ReaderActivity)?.toggleImmersiveMode()
                return true
            }
        })
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_reader_pager, container, false)
        contentView = view.findViewById(R.id.chapterContent)

        // Prepare initial HTML with chapter title embedded
        fun buildHtmlWithTitle(bodyHtml: String): String {
            val safeTitle = chapterTitle ?: ""
            return "<h2>" + safeTitle + "</h2>" + bodyHtml
        }

        // Configure WebView
        contentView?.settings?.apply {
            javaScriptEnabled = true
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = false
            loadWithOverviewMode = true
            setSupportZoom(true)
            textZoom = viewModel.fontZoom.value
        }

        // Setup touch listener for immersive mode toggle
        contentView?.setOnTouchListener { v, event ->
            gestureDetector.onTouchEvent(event) || v.onTouchEvent(event)
        }

        // Helper to split plain text into sentences (same logic as TTSManager)
        fun splitIntoSentences(text: String): List<String> {
            val it = java.text.BreakIterator.getSentenceInstance(java.util.Locale.getDefault())
            it.setText(text)
            val list = mutableListOf<String>()
            var start = it.first()
            var end = it.next()
            while (end != java.text.BreakIterator.DONE) {
                val sentence = text.substring(start, end).trim()
                if (sentence.isNotEmpty()) list.add(sentence)
                start = end
                end = it.next()
            }
            return list
        }

        // Wrap each sentence in <span data-idx="n"> ... </span>
        fun wrapSentencesInHtml(html: String): String {
            val plainText = androidx.core.text.HtmlCompat.fromHtml(html, androidx.core.text.HtmlCompat.FROM_HTML_MODE_LEGACY).toString()
            val sentences = splitIntoSentences(plainText)
            var processed = html
            sentences.forEachIndexed { idx, sentence ->
                val escaped = java.util.regex.Pattern.quote(sentence)
                val regex = Regex(escaped)
                processed = processed.replaceFirst(regex, "<span class=\"ttsSentence\" data-idx=\"$idx\">$sentence</span>")
            }
            return processed
        }

        fun prepareHtml(content: String): Pair<String, String> {
            val bodyWithSpans = wrapSentencesInHtml(content)
            val highlightCss = ".ttsSentence.ttsCurrent{background-color:rgba(255,215,0,0.25);transition:background-color 0.2s ease;}"

            // Base theme CSS + dynamic paragraph style variables
            val baseCss = ReaderThemeUtil.getEffectiveCss(requireContext())
            val dynamicCss = """:root{--para-spacing:${viewModel.paragraphSpacing.value};--para-indent:${viewModel.paragraphIndent.value}px;} p{line-height:calc(var(--para-spacing)*1%);text-indent:var(--para-indent);}"""
            val css = baseCss + "\n" + highlightCss + "\n" + dynamicCss

            val highlightScript = """
                <script>
                    function highlightTtsSentence(i){
                        var prev=document.querySelector('.ttsCurrent');
                        if(prev) prev.classList.remove('ttsCurrent');
                        if(i<0) return;
                        var el=document.querySelector('span[data-idx="'+i+'"]');
                        if(el) el.classList.add('ttsCurrent');
                    }
                </script>
            """.trimIndent()

            val htmlWithTitle = buildHtmlWithTitle(bodyWithSpans) + highlightScript
            return Pair(htmlWithTitle, css)
        }

        // Apply initial content if available
        chapterContent?.let { content ->
            if (content.isNotEmpty()) {
                contentView?.let { webView ->
                    val (htmlStr, cssStr) = prepareHtml(content)
                    ReaderThemeUtil.applyStyledHtml(webView, htmlStr, cssStr)
                }
            }
        }

        // Observe current chapter content changes
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.currentChapter.collect { chapter ->
                if (chapter != null && chapter.id == chapterId && chapter.content.isNotEmpty()) {
                    contentView?.let { webView ->
                        val (htmlStr, cssStr) = prepareHtml(chapter.content)
                        ReaderThemeUtil.applyStyledHtml(webView, htmlStr, cssStr)

                        // Ensure we return to the previous scroll position after reloading content.
                        webView.post {
                            val y = chapter.scrollPosition
                            if (y > 0) webView.scrollTo(0, y)
                        }
                    }
                }
            }
        }

        // Observe font zoom changes
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.fontZoom.collect { zoom ->
                contentView?.settings?.textZoom = zoom
            }
        }

        // Observe TTS sentence index for auto-scroll
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.ttsSentenceIndex.collect { idx ->
                if (idx < 0) return@collect

                if (viewModel.autoScrollSentence.value) {
                    contentView?.let { webView ->
                        // Compute approximate Y based on percentage through chapter
                        val total = viewModel.totalSentencesInChapter.value
                        if (total > 0) {
                            val progress = idx.toFloat() / total.toFloat()
                            val contentHeight = (webView.contentHeight * webView.scale).toInt()
                            val viewHeight = webView.height
                            val maxScroll = (contentHeight - viewHeight).coerceAtLeast(1)
                            val y = (progress * maxScroll).toInt()
                            webView.evaluateJavascript("window.scrollTo({top:$y,behavior:'smooth'});", null)
                        }
                    }
                }

                if (viewModel.highlightSentence.value) {
                    contentView?.evaluateJavascript("highlightTtsSentence($idx)", null)
                } else {
                    contentView?.evaluateJavascript("highlightTtsSentence(-1)", null)
                }
            }
        }

        // Observe highlight toggle to apply/clear highlight immediately
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.highlightSentence.collect { enabled ->
                val idx = viewModel.ttsSentenceIndex.value
                if (enabled) {
                    contentView?.evaluateJavascript("highlightTtsSentence($idx)", null)
                } else {
                    contentView?.evaluateJavascript("highlightTtsSentence(-1)", null)
                }
            }
        }

        // Observe paragraph spacing changes -> update CSS variable
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.paragraphSpacing.collect { spacing ->
                contentView?.evaluateJavascript("document.documentElement.style.setProperty('--para-spacing', '$spacing');", null)
            }
        }

        // Observe paragraph indent changes -> update CSS variable
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.paragraphIndent.collect { indent ->
                contentView?.evaluateJavascript("document.documentElement.style.setProperty('--para-indent', '${indent}px');", null)
            }
        }

        // Restore scroll position after layout
        contentView?.post {
            contentView?.scrollTo(0, scrollPosition)
        }

        // Track scrolling to update progress
        contentView?.setOnScrollChangeListener { v, _, scrollY, _, _ ->
            val webView = v as? android.webkit.WebView ?: return@setOnScrollChangeListener
            val contentHeight = (webView.contentHeight * webView.scale).toInt()
            val viewHeight = webView.height
            val maxScroll = (contentHeight - viewHeight).coerceAtLeast(1)
            val percent = ((scrollY.toFloat() / maxScroll.toFloat()) * 100).toInt().coerceIn(0, 100)
            viewModel.updateScrollPosition(scrollY, percent)
        }

        return view
    }

    override fun onDestroyView() {
        super.onDestroyView()
        contentView = null
    }

    override fun onResume() {
        super.onResume()
        // When returning from background, WebView sometimes resets to the top. Force-restore
        // the last known scroll Y for this chapter.
        val y = viewModel.currentChapter.value?.scrollPosition ?: scrollPosition
        if (y > 0) {
            contentView?.post { contentView?.scrollTo(0, y) }
        }
    }
} 