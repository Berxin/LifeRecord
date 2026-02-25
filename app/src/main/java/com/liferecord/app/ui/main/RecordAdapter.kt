package com.liferecord.app.ui.main

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.liferecord.app.R
import com.liferecord.app.data.model.LifeRecord
import com.liferecord.app.databinding.ItemRecordBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RecordAdapter(
    private val onItemClick: (LifeRecord) -> Unit,
    private val onItemLongClick: (LifeRecord) -> Boolean
) : ListAdapter<LifeRecord, RecordAdapter.RecordViewHolder>(RecordDiffCallback()) {
    
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecordViewHolder {
        val binding = ItemRecordBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RecordViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: RecordViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    inner class RecordViewHolder(
        private val binding: ItemRecordBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        init {
            binding.root.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onItemClick(getItem(position))
                }
            }
            
            binding.root.setOnLongClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onItemLongClick(getItem(position))
                } else {
                    false
                }
            }
        }
        
        fun bind(record: LifeRecord) {
            binding.textDescription.text = record.description.ifEmpty {
                binding.root.context.getString(R.string.no_description)
            }
            binding.textDate.text = formatDate(record.createdAt)
            
            Glide.with(binding.imageThumbnail)
                .load(record.imagePath)
                .centerCrop()
                .placeholder(R.drawable.placeholder_image)
                .error(R.drawable.placeholder_image)
                .into(binding.imageThumbnail)
        }
        
        private fun formatDate(date: Date): String {
            return dateFormat.format(date)
        }
    }
    
    class RecordDiffCallback : DiffUtil.ItemCallback<LifeRecord>() {
        override fun areItemsTheSame(oldItem: LifeRecord, newItem: LifeRecord): Boolean {
            return oldItem.id == newItem.id
        }
        
        override fun areContentsTheSame(oldItem: LifeRecord, newItem: LifeRecord): Boolean {
            return oldItem == newItem
        }
    }
}
