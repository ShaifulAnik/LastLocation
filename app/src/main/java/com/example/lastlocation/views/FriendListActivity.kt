package com.example.lastlocation.views

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.lastlocation.R
import com.example.lastlocation.adapter.UserAdapter
import com.example.lastlocation.data.AppUser
import com.example.lastlocation.databinding.ActivityFriendListBinding
import com.example.lastlocation.databinding.NavHeaderBinding
import com.example.lastlocation.viewmodel.MainViewModel
import com.google.android.gms.location.LocationServices
import com.google.firebase.auth.FirebaseAuth

class FriendListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFriendListBinding
    private val viewModel: MainViewModel by viewModels()
    private lateinit var adapter: UserAdapter
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFriendListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Setup Toolbar & Navigation Drawer
        setSupportActionBar(binding.toolbar)
        val toggle = ActionBarDrawerToggle(
            this, binding.drawerLayout, binding.toolbar,
            R.string.navigation_drawer_open, R.string.navigation_drawer_close
        )
        binding.drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        // Setup RecyclerView
        adapter = UserAdapter(emptyList()) { selectedUser ->
            // Click item -> show only selected user on Map
            val intent = Intent(this, GoogleMapActivity::class.java).apply {
                putExtra("SINGLE_USER_ID", selectedUser.userId)
            }
            startActivity(intent)
        }
        binding.rvUsers.layoutManager = LinearLayoutManager(this)
        binding.rvUsers.adapter = adapter

        // Fetch user data
        viewModel.fetchUsers()
        viewModel.userList.observe(this) { users ->
            adapter.updateList(users)
            updateNavHeader(users)
        }

        // Current User-এর Location আপডেট আপডেট করুন
        updateCurrentLocation()

        // Drawer Menu Click Actions
        binding.navigationView.setNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.menu_profile -> startActivity(Intent(this, MyProfileActivity::class.java))
                R.id.menu_show_my_location -> {
                    val uid = viewModel.getCurrentUserId()
                    val intent = Intent(this, GoogleMapActivity::class.java).apply {
                        putExtra("SINGLE_USER_ID", uid)
                    }
                    startActivity(intent)
                }
                R.id.menu_logout -> {
                    auth.signOut()
                    startActivity(Intent(this, SignInActivity::class.java))
                    finishAffinity()
                }
            }
            binding.drawerLayout.closeDrawers()
            true
        }

        // Show All Users On Map Button Click
        binding.btnShowAllOnMap.setOnClickListener {
            startActivity(Intent(this, GoogleMapActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        // স্ক্রিনে ফিরে আসলে ডেটা রিফ্রেশ হবে
        viewModel.fetchUsers()
    }

    private fun updateCurrentLocation() {
        val fusedClient = LocationServices.getFusedLocationProviderClient(this)
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    val uid = auth.currentUser?.uid ?: return@addOnSuccessListener
                    val email = auth.currentUser?.email ?: ""

                    // বর্তমান ইউজারের ডেটা Firestore এ আপডেট করা
                    val currentUser = viewModel.userList.value?.find { it.userId == uid }
                    val name = currentUser?.displayName ?: "Hello ${email.substringBefore("@")}"

                    val updatedUser = AppUser(uid, email, name, loc.latitude, loc.longitude)
                    viewModel.saveUser(updatedUser)
                }
            }
        }
    }

    private fun updateNavHeader(users: List<AppUser>) {
        val currentUid = viewModel.getCurrentUserId()
        val me = users.find { it.userId == currentUid }

        val headerView = binding.navigationView.getHeaderView(0)
        val headerBinding = NavHeaderBinding.bind(headerView)

        if (me != null) {
            headerBinding.tvNavName.text = if (!me.displayName.isNullOrEmpty()) me.displayName else "Hello User"
            headerBinding.tvNavEmail.text = me.userEmail
            headerBinding.tvNavLatLong.text = "Lat: ${me.latitude} | Long: ${me.longitude}"
        }
    }
}