package com.example.lastlocation.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.lastlocation.data.AppUser
import com.example.lastlocation.databinding.ItemUserBinding

class UserAdapter(
    private var userList: List<AppUser>,
    private val onItemClick: (AppUser) -> Unit
) : RecyclerView.Adapter<UserAdapter.UserViewHolder>() {

    inner class UserViewHolder(val binding: ItemUserBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val binding = ItemUserBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return UserViewHolder(binding)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = userList[position]
        holder.binding.tvItemName.text = if (!user.displayName.isNullOrEmpty()) user.displayName else "Default User"
        holder.binding.tvItemEmail.text = user.userEmail
        holder.binding.tvItemLatLong.text = "Lat: ${user.latitude} | Long: ${user.longitude}"

        holder.itemView.setOnClickListener {
            onItemClick(user)
        }
    }

    override fun getItemCount(): Int = userList.size

    fun updateList(newList: List<AppUser>) {
        userList = newList
        notifyDataSetChanged()
    }
}