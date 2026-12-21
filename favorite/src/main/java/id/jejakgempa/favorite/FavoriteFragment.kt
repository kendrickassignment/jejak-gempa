package id.jejakgempa.favorite

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import id.jejakgempa.FeedState
import id.jejakgempa.FeedViewModel
import id.jejakgempa.R as AppR
import id.jejakgempa.ReportAdapter
import id.jejakgempa.ReportRoute
import id.jejakgempa.core.domain.CollectionType
import id.jejakgempa.favorite.databinding.FragmentFavoriteBinding
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

class FavoriteFragment : Fragment(R.layout.fragment_favorite) {
    private val model: FeedViewModel by viewModel { parametersOf(CollectionType.FAVORITE) }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentFavoriteBinding.bind(view)
        val adapter = ReportAdapter { id ->
            ReportRoute.open(findNavController(), id)
        }
        adapter.stateRestorationPolicy = RecyclerView.Adapter.StateRestorationPolicy.PREVENT_WHEN_EMPTY
        binding.savedReports.layoutManager = LinearLayoutManager(requireContext())
        binding.savedReports.adapter = adapter
        binding.search.setText(model.query.value)
        binding.search.doAfterTextChanged { model.setQuery(it?.toString().orEmpty()) }
        binding.browse.setOnClickListener { findNavController().popBackStack(AppR.id.home, false) }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.state.collect { state ->
                    binding.render(state)
                    adapter.submitList(state.rows)
                }
            }
        }
    }

    private fun FragmentFavoriteBinding.render(state: FeedState) {
        browse.isVisible = !state.busy && !state.readFailed && state.total == 0
        searchBox.isVisible = state.total > 0
        status.text = when {
            state.busy -> ""
            state.readFailed -> getString(AppR.string.db_error)
            state.total == 0 -> getString(R.string.empty_favorites)
            state.rows.isEmpty() -> getString(AppR.string.no_matches)
            else -> resources.getQuantityString(AppR.plurals.count, state.rows.size, state.rows.size)
        }
    }
}
