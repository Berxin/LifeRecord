package com.liferecord.app.ui.network

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.liferecord.app.data.model.NetworkUser
import com.liferecord.app.databinding.ItemNetworkUserBinding

class NetworkUserAdapter(
    private val onItemClick: (NetworkUser) -> Unit,
    private val onRequestAccess: (NetworkUser) -> Unit
) : ListAdapter<NetworkUser, NetworkUserAdapter.UserViewHolder>(UserDiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val binding = ItemNetworkUserBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return UserViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    inner class UserViewHolder(
        private val binding: ItemNetworkUserBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        init {
            binding.root.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onItemClick(getItem(position))
                }
            }
            
            binding.buttonRequest.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onRequestAccess(getItem(position))
                }
            }
        }
        
        fun bind(user: NetworkUser) {
            binding.textName.text = user.name
            binding.textIpAddress.text = user.ipAddress
        }
    }
    
    class UserDiffCallback : DiffUtil.ItemCallback<NetworkUser>() {
        override fun areItemsTheSame(oldItem: NetworkUser, newItem: NetworkUser): Boolean {
            return oldItem.id == newItem.id
        }
        
        override fun areContentsTheSame(oldItem: NetworkUser, newItem: NetworkUser): Boolean {
            return oldItem == newItem
        }
    }
}
