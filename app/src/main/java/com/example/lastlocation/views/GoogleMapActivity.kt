package com.example.lastlocation.views

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.lastlocation.R
import com.example.lastlocation.viewmodel.MainViewModel
import com.example.lastlocation.databinding.ActivityGoogleMapBinding
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

class GoogleMapActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private lateinit var binding: ActivityGoogleMapBinding
    private val viewModel: MainViewModel by viewModels()

    private var singleUserId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGoogleMapBinding.inflate(layoutInflater)
        setContentView(binding.root)

        singleUserId = intent.getStringExtra("SINGLE_USER_ID")

        val mapFragment = supportFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap

        viewModel.fetchUsers()
        viewModel.userList.observe(this) { users ->
            mMap.clear()

            val displayList = if (singleUserId != null) {
                users.filter { it.userId == singleUserId }
            } else {
                users
            }

            for (user in displayList) {
                val pos = LatLng(user.latitude, user.longitude)
                val titleName = user.displayName ?: "User: ${user.userEmail}"

                mMap.addMarker(
                    MarkerOptions()
                        .position(pos)
                        .title(titleName)
                )

                // Focus camera on marker
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(pos, 12f))
            }
        }
    }
}