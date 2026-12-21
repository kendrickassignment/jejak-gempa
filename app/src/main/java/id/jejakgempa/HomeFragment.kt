package id.jejakgempa

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import id.jejakgempa.core.domain.CollectionType
import id.jejakgempa.core.domain.MagnitudeFilter
import id.jejakgempa.databinding.FragmentFeedBinding
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

class HomeFragment : Fragment(R.layout.fragment_feed) {
    private val model: FeedViewModel by viewModel { parametersOf(CollectionType.RECENT) }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentFeedBinding.bind(view)
        val adapter = ReportAdapter { id ->
            ReportRoute.open(findNavController(), id)
        }
        adapter.stateRestorationPolicy = RecyclerView.Adapter.StateRestorationPolicy.PREVENT_WHEN_EMPTY
        binding.reports.layoutManager = LinearLayoutManager(requireContext())
        binding.reports.adapter = adapter
        binding.refresh.setOnClickListener { model.reload() }
        bindSearch(binding)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.state.collect { state ->
                    binding.render(state)
                    adapter.submitList(state.rows)
                }
            }
        }
    }

    private fun bindSearch(binding: FragmentFeedBinding) = with(binding) {
        search.setText(model.query.value)
        search.doAfterTextChanged { model.setQuery(it?.toString().orEmpty()) }
        search.setOnEditorActionListener { input, action, _ ->
            if (action != EditorInfo.IME_ACTION_SEARCH) return@setOnEditorActionListener false
            WindowInsetsControllerCompat(requireActivity().window, input)
                .hide(WindowInsetsCompat.Type.ime())
            input.clearFocus()
            true
        }
        val options = MagnitudeFilter.entries.associateBy { filter ->
            when (filter) {
                MagnitudeFilter.ALL -> R.id.all
                MagnitudeFilter.FOUR -> R.id.four
                MagnitudeFilter.FIVE -> R.id.five
            }
        }
        filters.check(options.entries.firstOrNull { it.value == model.filter.value }?.key ?: R.id.all)
        filters.setOnCheckedStateChangeListener { _, ids ->
            options[ids.firstOrNull()]?.let(model::setFilter)
        }
    }

    private fun FragmentFeedBinding.render(state: FeedState) {
        count.text = resources.getQuantityString(R.plurals.count, state.rows.size, state.rows.size)
        sync.isVisible = state.lastSync != null
        sync.text = getString(R.string.updated, state.lastSync.orEmpty())
        refresh.isEnabled = !state.busy
        progress.isVisible = state.busy
        val message = when {
            state.readFailed -> R.string.db_error
            state.syncFailed && state.total == 0 -> R.string.failed
            state.rows.isEmpty() && state.total > 0 -> R.string.no_matches
            state.syncFailed -> R.string.cached
            !state.busy && state.total == 0 -> R.string.failed
            else -> null
        }
        warning.isVisible = message != null
        warning.setTextColor(
            requireContext().getColor(
                if (state.readFailed || state.syncFailed) R.color.error else R.color.muted
            )
        )
        message?.let(warning::setText)
    }
}
