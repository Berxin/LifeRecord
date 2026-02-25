package com.liferecord.app.ui.record

import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.android.material.snackbar.Snackbar
import com.liferecord.app.R
import com.liferecord.app.data.model.LifeRecord
import com.liferecord.app.databinding.ActivityAddRecordBinding
import com.liferecord.app.utils.ImageUtils
import java.io.File
import java.util.Date

class AddRecordActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityAddRecordBinding
    private val viewModel: AddRecordViewModel by viewModels()
    
    private var currentPhotoPath: String? = null
    private var currentImageBitmap: Bitmap? = null
    
    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && currentPhotoPath != null) {
            loadImageFromPath(currentPhotoPath!!)
        }
    }
    
    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { loadImageFromUri(it) }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddRecordBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupToolbar()
        setupViews()
        observeViewModel()
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.add_record)
    }
    
    private fun setupViews() {
        binding.buttonTakePhoto.setOnClickListener {
            checkCameraPermissionAndTakePhoto()
        }
        
        binding.buttonPickImage.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }
        
        binding.buttonSave.setOnClickListener {
            saveRecord()
        }
    }
    
    private fun observeViewModel() {
        viewModel.saveResult.observe(this) { success ->
            if (success) {
                setResult(RESULT_OK)
                finish()
            } else {
                Snackbar.make(binding.root, R.string.save_failed, Snackbar.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun checkCameraPermissionAndTakePhoto() {
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissionLauncher.launch(android.Manifest.permission.CAMERA)
        } else {
            takePhoto()
        }
    }
    
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            takePhoto()
        } else {
            Snackbar.make(binding.root, R.string.permission_denied, Snackbar.LENGTH_SHORT).show()
        }
    }
    
    private fun takePhoto() {
        val photoFile = File.createTempFile(
            "photo_${System.currentTimeMillis()}",
            ".jpg",
            cacheDir
        )
        currentPhotoPath = photoFile.absolutePath
        
        val photoUri = FileProvider.getUriForFile(
            this,
            "${packageName}.fileprovider",
            photoFile
        )
        
        takePictureLauncher.launch(photoUri)
    }
    
    private fun loadImageFromPath(path: String) {
        val bitmap = BitmapFactory.decodeFile(path)
        if (bitmap != null) {
            currentImageBitmap = bitmap
            binding.imagePreview.setImageBitmap(bitmap)
            binding.imagePreview.visibility = android.view.View.VISIBLE
            binding.textAddPhoto.visibility = android.view.View.GONE
        }
    }
    
    private fun loadImageFromUri(uri: Uri) {
        val bitmap = ImageUtils.compressImage(this, uri)
        if (bitmap != null) {
            val rotatedBitmap = ImageUtils.rotateImageIfRequired(this, bitmap, uri)
            currentImageBitmap = rotatedBitmap
            binding.imagePreview.setImageBitmap(rotatedBitmap)
            binding.imagePreview.visibility = android.view.View.VISIBLE
            binding.textAddPhoto.visibility = android.view.View.GONE
        }
    }
    
    private fun saveRecord() {
        val description = binding.editDescription.text.toString().trim()
        
        if (currentImageBitmap == null) {
            Snackbar.make(binding.root, R.string.please_add_photo, Snackbar.LENGTH_SHORT).show()
            return
        }
        
        binding.buttonSave.isEnabled = false
        
        val recordId = LifeRecord.generateId()
        val imagePath = viewModel.saveImage(currentImageBitmap!!, recordId)
        
        val record = LifeRecord(
            id = recordId,
            imagePath = imagePath,
            description = description,
            createdAt = Date()
        )
        
        viewModel.saveRecord(record)
    }
    
    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
