package com.example.lastlocation.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lastlocation.data.AppUser
import com.example.lastlocation.repository.UserRepository
import kotlinx.coroutines.launch

class MainViewModel : ViewModel() {

    private val repository = UserRepository()

    private val _userList = MutableLiveData<List<AppUser>>()
    val userList: LiveData<List<AppUser>> get() = _userList

    private val _operationStatus = MutableLiveData<Boolean>()
    val operationStatus: LiveData<Boolean> get() = _operationStatus

    fun saveUser(user: AppUser) {
        viewModelScope.launch {
            val success = repository.saveUserData(user)
            _operationStatus.postValue(success)
        }
    }

    fun fetchUsers() {
        viewModelScope.launch {
            val users = repository.getAllUsers()
            _userList.postValue(users)
        }
    }

    fun updateName(userId: String, name: String) {
        viewModelScope.launch {
            val success = repository.updateDisplayName(userId, name)
            _operationStatus.postValue(success)
        }
    }

    fun getCurrentUserId(): String? = repository.getCurrentUserId()
}