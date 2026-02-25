package com.liferecord.app.ui.network

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.liferecord.app.R
import com.liferecord.app.data.model.NetworkUser
import com.liferecord.app.databinding.ActivityNetworkBinding
import com.liferecord.app.utils.SharedPrefsHelper

class NetworkActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityNetworkBinding
    private val viewModel: NetworkViewModel by viewModels()
    private lateinit var userAdapter: NetworkUserAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNetworkBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupToolbar()
        setupRecyclerView()
        setupViews()
        observeViewModel()
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.network_sharing)
    }
    
    private fun setupRecyclerView() {
        userAdapter = NetworkUserAdapter(
            onItemClick = { user ->
                showUserOptionsDialog(user)
            },
            onRequestAccess = { user ->
                requestAccess(user)
            }
        )
        binding.recyclerViewUsers.apply {
            layoutManager = LinearLayoutManager(this@NetworkActivity)
            adapter = userAdapter
        }
    }
    
    private fun setupViews() {
        binding.buttonDiscover.setOnClickListener {
            viewModel.discoverUsers()
        }
        
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.discoverUsers()
        }
    }
    
    private fun observeViewModel() {
        viewModel.discoveredUsers.observe(this) { users ->
            binding.swipeRefresh.isRefreshing = false
            binding.progressBar.visibility = View.GONE
            
            if (users.isEmpty()) {
                binding.recyclerViewUsers.visibility = View.GONE
                binding.textEmpty.visibility = View.VISIBLE
            } else {
                binding.recyclerViewUsers.visibility = View.VISIBLE
                binding.textEmpty.visibility = View.GONE
                userAdapter.submitList(users)
            }
        }
        
        viewModel.isLoading.observe(this) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        }
        
        viewModel.localIpAddress.observe(this) { ip ->
            binding.textLocalIp.text = getString(R.string.local_ip, ip)
        }
        
        viewModel.accessRequestResult.observe(this) { success ->
            if (success) {
                Snackbar.make(binding.root, R.string.access_request_sent, Snackbar.LENGTH_SHORT).show()
            } else {
                Snackbar.make(binding.root, R.string.access_request_failed, Snackbar.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun requestAccess(user: NetworkUser) {
        val myName = SharedPrefsHelper.getUserName(this)
        viewModel.requestAccess(user, myName)
    }
    
    private fun showUserOptionsDialog(user: NetworkUser) {
        val options = arrayOf(
            getString(R.string.request_access),
            getString(R.string.view_shared_records)
        )
        
        MaterialAlertDialogBuilder(this)
            .setTitle(user.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> requestAccess(user)
                    1 -> viewModel.viewSharedRecords(user)
                }
            }
            .show()
    }
    
    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
