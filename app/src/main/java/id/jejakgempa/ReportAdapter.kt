package id.jejakgempa

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import id.jejakgempa.databinding.ItemQuakeBinding

private object QuakeDiff : DiffUtil.ItemCallback<QuakeUi>() {
    override fun areItemsTheSame(oldItem: QuakeUi, newItem: QuakeUi) = oldItem.id == newItem.id
    override fun areContentsTheSame(oldItem: QuakeUi, newItem: QuakeUi) = oldItem == newItem
}

class ReportAdapter(private val onOpen: (String) -> Unit) : ListAdapter<QuakeUi, ReportAdapter.Holder>(QuakeDiff) {

    override fun getItemViewType(position: Int) = if (position == 0) FEATURED else STANDARD

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemQuakeBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding, viewType == FEATURED)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val binding: ItemQuakeBinding, featured: Boolean) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.root.clipToOutline = true
            binding.root.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) onOpen(getItem(position).id)
            }
            if (featured) {
                with(binding) {
                    root.setBackgroundResource(R.drawable.bg_feature)
                    rings.isVisible = true
                    magnitude.setBackgroundResource(R.drawable.bg_bright)
                    title.setTextColor(root.context.getColor(R.color.on_feature))
                    date.setTextColor(root.context.getColor(R.color.mint))
                    depth.setTextColor(root.context.getColor(R.color.mint))
                    bookmark.setColorFilter(root.context.getColor(R.color.sun))
                }
            }
        }

        fun bind(item: QuakeUi) = with(binding) {
            val context = root.context
            title.text = item.title
            date.text = item.date
            magnitude.text = context.getString(R.string.mag, item.magnitude)
            magnitude.contentDescription = context.getString(R.string.mag_a11y, item.magnitude)
            depth.text = context.getString(R.string.depth_value, item.depth)
            bookmark.isVisible = item.saved
        }
    }

    private companion object {
        const val STANDARD = 0
        const val FEATURED = 1
    }
}
