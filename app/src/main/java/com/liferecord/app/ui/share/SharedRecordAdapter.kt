package com.liferecord.app.ui.share

import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.liferecord.app.R
import com.liferecord.app.data.model.LifeRecord
import com.liferecord.app.databinding.ItemSharedRecordBinding
import java.text.SimpleDateFormat
import java.util.Locale

class SharedRecordAdapter(
    private val onItemClick: (LifeRecord) -> Unit
) : ListAdapter<LifeRecord, SharedRecordAdapter.SharedRecordViewHolder>(SharedRecordDiffCallback()) {
    
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SharedRecordViewHolder {
        val binding = ItemSharedRecordBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SharedRecordViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: SharedRecordViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    inner class SharedRecordViewHolder(
        private val binding: ItemSharedRecordBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        init {
            binding.root.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onItemClick(getItem(position))
                }
            }
        }
        
        fun bind(record: LifeRecord) {
            binding.textDescription.text = record.description.ifEmpty {
                binding.root.context.getString(R.string.no_description)
            }
            binding.textDate.text = dateFormat.format(record.createdAt)
            
            // For shared records, imagePath might be a URL or local path
            if (record.imagePath.startsWith("http")) {
                Glide.with(binding.imageThumbnail)
                    .load(record.imagePath)
                    .centerCrop()
                    .placeholder(R.drawable.placeholder_image)
                    .error(R.drawable.placeholder_image)
                    .into(binding.imageThumbnail)
            } else {
                Glide.with(binding.imageThumbnail)
                    .load(record.imagePath)
                    .centerCrop()
                    .placeholder(R.drawable.placeholder_image)
                    .error(R.drawable.placeholder_image)
                    .into(binding.imageThumbnail)
            }
        }
    }
    
    class SharedRecordDiffCallback : DiffUtil.ItemCallback<LifeRecord>() {
        override fun areItemsTheSame(oldItem: LifeRecord, newItem: LifeRecord): Boolean {
            return oldItem.id == newItem.id
        }
        
        override fun areContentsTheSame(oldItem: LifeRecord, newItem: LifeRecord): Boolean {
            return oldItem == newItem
        }
    }
}
