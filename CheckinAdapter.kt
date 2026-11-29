package com.geostamp.checkin

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.geostamp.checkin.data.CheckinEntry
import com.geostamp.checkin.databinding.ItemCheckinBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CheckinAdapter : RecyclerView.Adapter<CheckinAdapter.VH>() {

    private var items: List<CheckinEntry> = emptyList()
    private val fmt = SimpleDateFormat("HH:mm:ss, dd MMM yyyy", Locale("in", "ID"))

    fun submit(list: List<CheckinEntry>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemCheckinBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size

    inner class VH(private val binding: ItemCheckinBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(e: CheckinEntry) {
            binding.time.text = fmt.format(Date(e.timestampMillis))
            binding.loc.text = if (e.latitude != null)
                "%.5f, %.5f (±%.0f m)".format(e.latitude, e.longitude, e.accuracyMeters ?: 0f)
            else
                "Lokasi tidak tersedia"
        }
    }
}
