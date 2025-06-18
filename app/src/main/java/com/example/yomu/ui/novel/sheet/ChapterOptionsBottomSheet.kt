package com.example.yomu.ui.novel.sheet

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.example.yomu.databinding.BottomSheetChapterOptionsBinding
import com.example.yomu.ui.novel.NovelDetailViewModel
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.FragmentStatePagerAdapter
import androidx.fragment.app.FragmentStatePagerAdapter.BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.google.android.material.button.MaterialButton

class ChapterOptionsBottomSheet(private val viewModel: NovelDetailViewModel) : BottomSheetDialogFragment() {

    private var _binding: BottomSheetChapterOptionsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetChapterOptionsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val pagerAdapter = object : FragmentStateAdapter(this) {
            override fun getItemCount(): Int = 2
            override fun createFragment(position: Int): Fragment = when (position) {
                0 -> FilterPlaceholderFragment()
                else -> SortFragment(viewModel)
            }
        }
        binding.optionsViewPager.adapter = pagerAdapter
        TabLayoutMediator(binding.optionsTabLayout, binding.optionsViewPager) { tab, pos ->
            tab.text = if (pos == 0) "Filter" else "Sort"
        }.attach()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

class FilterPlaceholderFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // simple empty layout
        return View.inflate(context, android.R.layout.simple_list_item_1, null).apply {
            // could add placeholder text here if desired
        }
    }
}

class SortFragment(private val viewModel: NovelDetailViewModel) : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val btn = MaterialButton(requireContext()).apply {
            text = "Descending"
            setOnClickListener {
                viewModel.toggleSortOrder()
                // update text accordingly
                text = if (text == "Descending") "Ascending" else "Descending"
            }
        }
        return btn
    }
} 