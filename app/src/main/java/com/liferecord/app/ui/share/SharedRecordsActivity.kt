package com.liferecord.app.ui.share

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.google.android.material.snackbar.Snackbar
import com.liferecord.app.R
import com.liferecord.app.data.model.LifeRecord
import com.liferecord.app.databinding.ActivitySharedRecordsBinding
import java.text.SimpleDateFormat
import java.util.Locale

class SharedRecordsActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivitySharedRecordsBinding
    private val viewModel: SharedRecordsViewModel by viewModels()
    private lateinit var sharedRecordAdapter: SharedRecordAdapter
    
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySharedRecordsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupToolbar()
        setupRecyclerView()
        observeViewModel()
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.shared_records)
    }
    
    private fun setupRecyclerView() {
        sharedRecordAdapter = SharedRecordAdapter(
            onItemClick = { record ->
                showRecordDetail(record)
            }
        )
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@SharedRecordsActivity)
            adapter = sharedRecordAdapter
        }
    }
    
    private fun observeViewModel() {
        viewModel.sharedRecords.observe(this) { records ->
            binding.progressBar.visibility = View.GONE
            
            if (records.isEmpty()) {
                binding.recyclerView.visibility = View.GONE
                binding.textEmpty.visibility = View.VISIBLE
            } else {
                binding.recyclerView.visibility = View.VISIBLE
                binding.textEmpty.visibility = View.GONE
                sharedRecordAdapter.submitList(records)
            }
        }
        
        viewModel.isLoading.observe(this) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        }
    }
    
    private fun showRecordDetail(record: LifeRecord) {
        // Show full screen image dialog
        Snackbar.make(binding.root, record.description, Snackbar.LENGTH_LONG).show()
    }
    
    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
