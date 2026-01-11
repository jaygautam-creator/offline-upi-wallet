package com.example.digitalcash.ledger

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.digitalcash.database.LedgerEntry
import com.example.digitalcash.databinding.ItemLedgerEntryBinding
import java.text.SimpleDateFormat
import java.util.*

class LedgerAdapter : RecyclerView.Adapter<LedgerAdapter.LedgerViewHolder>() {

    private val items = mutableListOf<LedgerEntry>()

    fun submitList(newItems: List<LedgerEntry>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LedgerViewHolder {
        val binding = ItemLedgerEntryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return LedgerViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LedgerViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class LedgerViewHolder(
        private val binding: ItemLedgerEntryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(entry: LedgerEntry) {
            binding.tvAmount.text = "₹ ${entry.amount}"
            binding.tvFromTo.text =
                "${entry.fromWallet.take(8)} → ${entry.toWallet.take(8)}"

            binding.tvStatus.text = entry.status

            val formatter = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
            binding.tvTime.text = formatter.format(Date(entry.timestamp))
        }
    }
}
