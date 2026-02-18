package com.example.myfriend

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EditFriendViewModel(application: Application) : AndroidViewModel(application) {
    private val db: AppDatabase = Room.databaseBuilder(
        application,
        AppDatabase::class.java, "friends-db"
    ).build()

    private val _friend = MutableStateFlow<Friend?>(null)
    val friend = _friend.asStateFlow()

    private val _navigationEvent = MutableSharedFlow<Unit>()
    val navigationEvent = _navigationEvent.asSharedFlow()

    private var currentPhotoUri: String? = null

    fun loadFriend(friendId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val loadedFriend = db.friendDao().getAll().find { it.id == friendId }
            withContext(Dispatchers.Main) {
                _friend.value = loadedFriend
                currentPhotoUri = loadedFriend?.photoUri
            }
        }
    }



    fun updatePhotoUri(photoUri: String?) {
        currentPhotoUri = photoUri
    }

    fun saveFriend(friendId: String, name: String, school: String, bio: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val friend = db.friendDao().getAll().find { it.id == friendId }
            friend?.let {
                db.friendDao().update(it.copy(name = name, school = school, bio = bio, photoUri = currentPhotoUri))
                withContext(Dispatchers.Main) {
                    _navigationEvent.emit(Unit)
                }
            }
        }
    }
}