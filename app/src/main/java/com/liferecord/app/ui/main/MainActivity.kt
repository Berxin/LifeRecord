package com.liferecord.app.ui.main

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.liferecord.app.R
import com.liferecord.app.data.model.AccessRequest
import com.liferecord.app.data.model.AccessStatus
import com.liferecord.app.data.model.LifeRecord
import com.liferecord.app.data.model.NetworkUser
import com.liferecord.app.databinding.ActivityMainBinding
import com.liferecord.app.databinding.DialogAccessRequestBinding
import com.liferecord.app.databinding.DialogUserNameBinding
import com.liferecord.app.ui.network.NetworkActivity
import com.liferecord.app.ui.record.AddRecordActivity
import com.liferecord.app.ui.record.RecordDetailActivity
import com.liferecord.app.ui.share.SharedRecordsActivity
import com.liferecord.app.utils.SharedPrefsHelper

class MainActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()
    private lateinit var recordAdapter: RecordAdapter
    
    private var pendingAccessRequests: MutableList<AccessRequest> = mutableListOf()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupToolbar()
        setupRecyclerView()
        setupFab()
        observeViewModel()
        
        // Check for user name
        val userName = SharedPrefsHelper.getUserName(this)
        if (userName == android.os.Build.MODEL) {
            showUserNameDialog()
        }
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = getString(R.string.app_name)
    }
    
    private fun setupRecyclerView() {
        recordAdapter = RecordAdapter(
            onItemClick = { record ->
                openRecordDetail(record)
            },
            onItemLongClick = { record ->
                showDeleteDialog(record)
                true
            }
        )
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = recordAdapter
            setHasFixedSize(true)
        }
        
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadRecords()
        }
    }
    
    private fun setupFab() {
        binding.fabAdd.setOnClickListener {
            checkPermissionsAndAddRecord()
        }
        
        binding.fabNetwork.setOnClickListener {
            startActivity(Intent(this, NetworkActivity::class.java))
        }
    }
    
    private fun observeViewModel() {
        viewModel.records.observe(this) { records ->
            binding.swipeRefresh.isRefreshing = false
            if (records.isEmpty()) {
                binding.emptyView.visibility = View.VISIBLE
                binding.recyclerView.visibility = View.GONE
            } else {
                binding.emptyView.visibility = View.GONE
                binding.recyclerView.visibility = View.VISIBLE
                recordAdapter.submitList(records)
            }
        }
        
        viewModel.accessRequest.observe(this) { request ->
            showAccessRequestDialog(request)
        }
        
        viewModel.isLoading.observe(this) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        }
    }
    
    private fun checkPermissionsAndAddRecord() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        } else {
            openAddRecord()
        }
    }
    
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            openAddRecord()
        } else {
            Snackbar.make(binding.root, R.string.permission_denied, Snackbar.LENGTH_SHORT).show()
        }
    }
    
    private val addRecordLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            viewModel.loadRecords()
        }
    }
    
    private fun openAddRecord() {
        val intent = Intent(this, AddRecordActivity::class.java)
        addRecordLauncher.launch(intent)
    }
    
    private fun openRecordDetail(record: LifeRecord) {
        val intent = Intent(this, RecordDetailActivity::class.java).apply {
            putExtra(RecordDetailActivity.EXTRA_RECORD_ID, record.id)
        }
        startActivity(intent)
    }
    
    private fun showDeleteDialog(record: LifeRecord) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_record)
            .setMessage(R.string.delete_record_message)
            .setPositiveButton(R.string.delete) { _, _ ->
                viewModel.deleteRecord(record)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
    
    private fun showAccessRequestDialog(request: AccessRequest) {
        val dialogBinding = DialogAccessRequestBinding.inflate(layoutInflater)
        dialogBinding.textUserName.text = request.fromUserName
        dialogBinding.textIpAddress.text = request.fromIpAddress
        
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.access_request_title)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.approve) { _, _ ->
                viewModel.approveRequest(request)
                Snackbar.make(binding.root, R.string.access_approved, Snackbar.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.reject) { _, _ ->
                viewModel.rejectRequest(request)
                Snackbar.make(binding.root, R.string.access_rejected, Snackbar.LENGTH_SHORT).show()
            }
            .setNeutralButton(android.R.string.cancel, null)
            .setCancelable(false)
            .show()
    }
    
    private fun showUserNameDialog() {
        val dialogBinding = DialogUserNameBinding.inflate(layoutInflater)
        dialogBinding.editUserName.setText(SharedPrefsHelper.getUserName(this))
        
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.set_your_name)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save) { _, _ ->
                val name = dialogBinding.editUserName.text.toString().trim()
                if (name.isNotEmpty()) {
                    SharedPrefsHelper.setUserName(this, name)
                }
            }
            .setCancelable(false)
            .show()
    }
    
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_network -> {
                startActivity(Intent(this, NetworkActivity::class.java))
                true
            }
            R.id.action_shared -> {
                startActivity(Intent(this, SharedRecordsActivity::class.java))
                true
            }
            R.id.action_settings -> {
                showUserNameDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    override fun onResume() {
        super.onResume()
        viewModel.loadRecords()
        viewModel.checkPendingRequests()
    }
}
