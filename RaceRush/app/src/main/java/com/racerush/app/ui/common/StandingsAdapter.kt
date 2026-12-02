package com.racerush.app.ui.common

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.racerush.app.R
import com.racerush.app.databinding.ItemStandingBinding

/** Fila genérica de clasificación (campeonato, orden de llegada y tabla de tiempos). */
data class RankRow(
    val position: Int,
    val name: String,
    val detail: String,
    val value: String,
    val highlight: Boolean
)

class RankAdapter : ListAdapter<RankRow, RankAdapter.VH>(DIFF) {

    class VH(val b: ItemStandingBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemStandingBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val r = getItem(position)
        with(holder.b) {
            tvRank.text = r.position.toString()
            tvRank.setBackgroundResource(
                when (r.position) {
                    1 -> R.drawable.bg_rank_1
                    2 -> R.drawable.bg_rank_2
                    3 -> R.drawable.bg_rank_3
                    else -> R.drawable.bg_rank
                }
            )
            tvRank.setTextColor(if (r.position <= 3) 0xFF0B0B12.toInt() else 0xFFFFFFFF.toInt())
            tvName.text = r.name
            tvDetail.text = r.detail
            tvValue.text = r.value
            root.setBackgroundResource(if (r.highlight) R.drawable.bg_row_player else R.drawable.bg_row)
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<RankRow>() {
            override fun areItemsTheSame(a: RankRow, b: RankRow) = a.position == b.position && a.name == b.name
            override fun areContentsTheSame(a: RankRow, b: RankRow) = a == b
        }
    }
}
