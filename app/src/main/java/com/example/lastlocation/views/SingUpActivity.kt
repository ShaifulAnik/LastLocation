package com.example.lastlocation.views

import android.Manifest
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.example.lastlocation.data.AppUser
import com.example.lastlocation.databinding.ActivitySignUpBinding
import com.example.lastlocation.viewmodel.MainViewModel
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.*
import com.google.firebase.auth.FirebaseAuth

class SignUpActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignUpBinding
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val viewModel: MainViewModel by viewModels()

    private var userEmail = ""
    private var userName = ""

    private val REQUEST_CHECK_SETTINGS = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignUpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Firestore সেভ রেজাল্ট চেক করা
        viewModel.operationStatus.observe(this) { success ->
            binding.btnSignUp.isEnabled = true
            if (success) {
                Toast.makeText(this, "Registration Successful!", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, FriendListActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            } else {
                Toast.makeText(this, "Failed to save user info to Database.", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnSignUp.setOnClickListener {
            userEmail = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            val inputName = binding.etDisplayName.text.toString().trim()

            if (userEmail.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            userName = inputName.ifEmpty { "Hello ${userEmail.substringBefore("@")}" }

            binding.btnSignUp.isEnabled = false

            // Firebase Authentication Entry
            auth.createUserWithEmailAndPassword(userEmail, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        checkPermissionAndLocation()
                    } else {
                        binding.btnSignUp.isEnabled = true
                        Toast.makeText(this, "Auth Error: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                    }
                }
        }

        binding.tvGoToSignIn.setOnClickListener {
            finish()
        }
    }

    private fun checkPermissionAndLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            enableGPSAndGetLocation()
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            enableGPSAndGetLocation()
        } else {
            Toast.makeText(this, "Permission denied. Saving default location.", Toast.LENGTH_SHORT).show()
            saveUserToFirestore(0.0, 0.0)
        }
    }

    // ডিভাইস GPS অন আছে কিনা তা নিশ্চিত করা
    private fun enableGPSAndGetLocation() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000).build()
        val builder = LocationSettingsRequest.Builder().addLocationRequest(locationRequest)
        val client: SettingsClient = LocationServices.getSettingsClient(this)
        val task = client.checkLocationSettings(builder.build())

        task.addOnSuccessListener {
            // GPS অন থাকলে লোকেশন রিড করবে
            requestFreshLocation()
        }

        task.addOnFailureListener { exception ->
            if (exception is ResolvableApiException) {
                try {
                    // ডিভাইসে GPS অন করার পপআপ ডায়ালগ দেখাবে
                    exception.startResolutionForResult(this, REQUEST_CHECK_SETTINGS)
                } catch (sendEx: IntentSender.SendIntentException) {
                    saveUserToFirestore(0.0, 0.0)
                }
            } else {
                saveUserToFirestore(0.0, 0.0)
            }
        }
    }

    // GPS ডায়ালগ রেসপন্স (সংশোধিত অংশ)
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CHECK_SETTINGS) {
            if (resultCode == RESULT_OK) {
                requestFreshLocation()
            } else {
                Toast.makeText(this, "GPS must be turned on to get location", Toast.LENGTH_SHORT).show()
                saveUserToFirestore(0.0, 0.0)
            }
        }
    }

    // লাইভ তাজা লোকেশন রিকোয়েস্ট করা
    private fun requestFreshLocation() {
        val fusedClient = LocationServices.getFusedLocationProviderClient(this)

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {

            fusedClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    saveUserToFirestore(loc.latitude, loc.longitude)
                } else {
                    val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000)
                        .setMaxUpdates(1)
                        .build()

                    fusedClient.requestLocationUpdates(locationRequest, object : LocationCallback() {
                        override fun onLocationResult(result: LocationResult) {
                            val location = result.lastLocation
                            if (location != null) {
                                saveUserToFirestore(location.latitude, location.longitude)
                            } else {
                                saveUserToFirestore(0.0, 0.0)
                            }
                        }
                    }, mainLooper)
                }
            }.addOnFailureListener {
                saveUserToFirestore(0.0, 0.0)
            }
        }
    }

    private fun saveUserToFirestore(lat: Double, long: Double) {
        val uid = auth.currentUser?.uid ?: return
        val user = AppUser(uid, userEmail, userName, lat, long)
        viewModel.saveUser(user)
    }
}