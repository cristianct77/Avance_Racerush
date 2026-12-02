package com.racerush.app.ui.track

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.racerush.app.R
import com.racerush.app.databinding.ItemTrackBinding
import com.racerush.app.domain.usecase.GameRules
import com.racerush.app.ui.common.TrackStyle

/** Tarjetas de pistas con su tema de color, dificultad y récord personal. */
class TrackAdapter(private val onClick: (Int) -> Unit) :
    ListAdapter<TrackItem, TrackAdapter.VH>(DIFF) {

    var selectedId: Int = -1
        set(value) {
            if (field != value) { field = value; notifyItemRangeChanged(0, itemCount) }
        }

    class VH(val b: ItemTrackBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemTrackBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val ctx = holder.itemView.context
        val t = item.track
        with(holder.b) {
            cardBg.setBackgroundResource(TrackStyle.of(t.theme).cardBackground)
            tvName.text = t.name
            tvInfo.text = ctx.getString(R.string.track_info, t.laps, t.lapLengthMeters.toInt())
            tvDifficulty.setText(TrackStyle.difficulty(t))
            tvRecord.text = item.bestTimeMs?.let { ctx.getString(R.string.track_record, GameRules.formatTime(it)) }
                ?: ctx.getString(R.string.track_no_record)
            val selected = t.id == selectedId
            root.strokeWidth = if (selected) 6 else 0
            root.scaleX = if (selected) 1f else 0.97f
            root.scaleY = if (selected) 1f else 0.97f
            ivCheck.alpha = if (selected) 1f else 0f
            root.setOnClickListener { onClick(t.id) }
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<TrackItem>() {
            override fun areItemsTheSame(a: TrackItem, b: TrackItem) = a.track.id == b.track.id
            override fun areContentsTheSame(a: TrackItem, b: TrackItem) = a == b
        }
    }
}
