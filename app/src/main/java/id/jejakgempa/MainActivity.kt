package id.jejakgempa

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.dynamicfeatures.fragment.DynamicNavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import id.jejakgempa.core.domain.StorageIssue
import id.jejakgempa.databinding.ActivityMainBinding
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : AppCompatActivity() {
    private var confirmation: androidx.appcompat.app.AlertDialog? = null
    private val storage: StorageViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or
                    WindowInsetsCompat.Type.ime()
            )
            view.updatePadding(left = bars.left, top = bars.top, right = bars.right, bottom = bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
        val host = supportFragmentManager.findFragmentById(R.id.navHost) as DynamicNavHostFragment
        val controller = host.navController
        binding.navigation.setupWithNavController(controller)
        controller.addOnDestinationChangedListener { _, destination, _ ->
            binding.navigation.isVisible = storage.issue.value == null && destination.id != R.id.detail
        }
        binding.recovery.retry.setOnClickListener { storage.retry() }
        binding.recovery.reset.setOnClickListener { storage.issue.value?.let(::confirmReset) }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(storage.issue, storage.busy, ::Pair).collect { (issue, busy) ->
                    binding.navHost.isVisible = issue == null
                    binding.navigation.isVisible = issue == null && controller.currentDestination?.id != R.id.detail
                    binding.recovery.root.isVisible = issue != null
                    if (issue != null) binding.renderRecovery(issue, busy)
                }
            }
        }
    }

    private fun ActivityMainBinding.renderRecovery(issue: StorageIssue, busy: Boolean) = with(recovery) {
        retry.isEnabled = !busy
        reset.isEnabled = !busy
        reset.isVisible = issue != StorageIssue.TEMPORARY
        reset.setText(if (issue == StorageIssue.KEY_LOST) R.string.new_vault else R.string.skip_import)
        reason.setText(
            when (issue) {
                StorageIssue.KEY_LOST -> R.string.storage_key
                StorageIssue.LEGACY_IMPORT -> R.string.storage_legacy
                StorageIssue.TEMPORARY -> R.string.storage_temporary
            }
        )
    }

    override fun onDestroy() {
        confirmation?.dismiss()
        confirmation = null
        super.onDestroy()
    }

    private fun confirmReset(issue: StorageIssue) {
        if (issue == StorageIssue.TEMPORARY) return
        confirmation?.dismiss()
        confirmation = MaterialAlertDialogBuilder(this)
            .setMessage(if (issue == StorageIssue.KEY_LOST) R.string.confirm_vault else R.string.confirm_legacy)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.erase) { _, _ -> storage.confirmReset(issue) }
            .show()
    }
}
