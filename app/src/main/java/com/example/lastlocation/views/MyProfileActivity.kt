package com.example.lastlocation.views

import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.lastlocation.viewmodel.MainViewModel
import com.example.lastlocation.databinding.ActivityMyProfileBinding

class MyProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMyProfileBinding
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMyProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val currentUid = viewModel.getCurrentUserId()

        viewModel.fetchUsers()
        viewModel.userList.observe(this) { users ->
            val me = users.find { it.userId == currentUid }
            if (me != null) {
                binding.etProfileName.setText(me.displayName ?: "")
                binding.tvProfileEmail.text = "Email: ${me.userEmail}"
                binding.tvProfileLocation.text = "Lat: ${me.latitude}, Long: ${me.longitude}"
            }
        }

        binding.btnUpdateProfile.setOnClickListener {
            val newName = binding.etProfileName.text.toString().trim()
            if (currentUid != null && newName.isNotEmpty()) {
                viewModel.updateName(currentUid, newName)
            }
        }

        viewModel.operationStatus.observe(this) { success ->
            if (success) {
                Toast.makeText(this, "Profile Updated", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}