package com.liferecord.app.ui.record

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.liferecord.app.R
import com.liferecord.app.data.model.LifeRecord
import com.liferecord.app.databinding.ActivityRecordDetailBinding
import java.text.SimpleDateFormat
import java.util.Locale

class RecordDetailActivity : AppCompatActivity() {
    
    companion object {
        const val EXTRA_RECORD_ID = "record_id"
    }
    
    private lateinit var binding: ActivityRecordDetailBinding
    private val viewModel: RecordDetailViewModel by viewModels()
    
    private val dateFormat = SimpleDateFormat("yyyy年MM月dd日 HH:mm", Locale.getDefault())
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRecordDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupToolbar()
        observeViewModel()
        
        val recordId = intent.getStringExtra(EXTRA_RECORD_ID)
        if (recordId != null) {
            viewModel.loadRecord(recordId)
        } else {
            finish()
        }
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.record_detail)
    }
    
    private fun observeViewModel() {
        viewModel.record.observe(this) { record ->
            record?.let { displayRecord(it) }
        }
    }
    
    private fun displayRecord(record: LifeRecord) {
        binding.textDescription.text = record.description.ifEmpty {
            getString(R.string.no_description)
        }
        binding.textDate.text = dateFormat.format(record.createdAt)
        
        Glide.with(this)
            .load(record.imagePath)
            .centerCrop()
            .placeholder(R.drawable.placeholder_image)
            .error(R.drawable.placeholder_image)
            .into(binding.imageFull)
    }
    
    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
