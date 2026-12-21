package id.jejakgempa

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.net.toUri
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import id.jejakgempa.databinding.FragmentDetailBinding
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

class DetailFragment : Fragment(R.layout.fragment_detail) {
    private val model: DetailViewModel by viewModel()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentDetailBinding.bind(view)
        binding.hero.clipToOutline = true
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.save.setOnClickListener { model.toggle() }
        binding.map.setOnClickListener {
            val uri = model.state.value.quake?.mapUri ?: return@setOnClickListener
            openExternal(Intent(Intent.ACTION_VIEW, uri.toUri()))
        }
        binding.share.setOnClickListener {
            val item = model.state.value.quake ?: return@setOnClickListener
            val report = getString(R.string.share_report, item.title, item.date, item.magnitude, item.depth, item.mapUri)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, report)
            }
            openExternal(Intent.createChooser(send, getString(R.string.share)))
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.state.collect { binding.render(it) }
            }
        }
    }

    private fun FragmentDetailBinding.render(state: DetailState) {
        share.isVisible = state.quake != null
        scroll.isVisible = state.quake != null
        missing.isVisible = !state.loading && state.quake == null
        missing.setText(if (state.readFailed) R.string.db_error else R.string.missing)
        val item = state.quake ?: return
        magnitude.text = getString(R.string.mag, item.magnitude)
        magnitude.contentDescription = getString(R.string.mag_a11y, item.magnitude)
        title.text = item.title
        date.text = item.date
        depth.text = item.depth
        felt.text = item.felt
        coordinates.text = item.coordinates
        save.isEnabled = !state.writing
        save.setText(if (item.saved) R.string.unsave else R.string.save)
        save.setIconResource(if (item.saved) R.drawable.ic_saved else R.drawable.ic_bookmark)
        error.isVisible = state.writeFailed
    }

    private fun openExternal(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(requireContext(), R.string.no_browser, Toast.LENGTH_SHORT).show()
        }
    }
}
