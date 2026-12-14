package com.example.progr3ssapp

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.progr3ssapp.network.ProfileRepository
import com.example.progr3ssapp.utils.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

data class EditProfileUiState(
    val isLoading: Boolean = true,
    val username: String = "",
    val email: String = "",
    val photoBase64: String? = null,
    val isSaving: Boolean = false,
    val isUploadingPhoto: Boolean = false,
    val error: String? = null,
    val message: String? = null,       // short feedback, e.g. "Photo updated"
    val isSaved: Boolean = false
)

class EditProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ProfileRepository()
    private val sessionManager = SessionManager.getInstance(application)

    private val _uiState = MutableStateFlow(
        EditProfileUiState(
            username = sessionManager.username.orEmpty(),
            email = sessionManager.email.orEmpty()
        )
    )
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

    private var loaded = false

    // Load the current profile once (rotating the phone keeps what you typed)
    fun load() {
        if (loaded) return
        loaded = true
        viewModelScope.launch {
            repository.getMyProfile()
                .onSuccess { profile ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            username = profile.username ?: it.username,
                            email = profile.email ?: it.email,
                            photoBase64 = profile.profileImageBase64
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(isLoading = false, error = throwable.message ?: "Could not load your profile")
                    }
                }
        }
    }

    fun onUsernameChange(value: String) {
        _uiState.update { it.copy(username = value, error = null) }
    }

    // The photo is uploaded right after picking it
    fun onPhotoPicked(uri: Uri) {
        if (_uiState.value.isUploadingPhoto) return
        _uiState.update { it.copy(isUploadingPhoto = true, error = null) }

        viewModelScope.launch {
            // Shrinking the photo can take a moment, so do it off the main thread
            val jpeg = withContext(Dispatchers.IO) { loadScaledJpeg(uri) }
            if (jpeg == null) {
                _uiState.update { it.copy(isUploadingPhoto = false, error = "Could not read that photo") }
                return@launch
            }

            repository.uploadProfileImage(jpeg)
                .onSuccess { profile ->
                    _uiState.update {
                        it.copy(
                            isUploadingPhoto = false,
                            photoBase64 = profile.profileImageBase64 ?: it.photoBase64,
                            message = "Photo updated"
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(isUploadingPhoto = false, error = throwable.message ?: "Could not upload the photo")
                    }
                }
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isUploadingPhoto) return

        val username = state.username.trim()
        if (username.isEmpty()) {
            _uiState.update { it.copy(error = "Username can't be empty") }
            return
        }

        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            repository.updateUsername(username)
                .onSuccess {
                    sessionManager.saveUsername(username) // so the new name shows everywhere
                    _uiState.update { it.copy(isSaving = false, isSaved = true) }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(isSaving = false, error = throwable.message ?: "Could not save your username")
                    }
                }
        }
    }

    fun messageShown() {
        _uiState.update { it.copy(message = null) }
    }

    // Phone photos are often several MB. Shrink to about 512 px and save as JPEG,
    // so the upload is quick and the profile loads fast.
    private fun loadScaledJpeg(uri: Uri, maxSize: Int = 512): ByteArray? = runCatching {
        val resolver = getApplication<Application>().contentResolver

        // 1. Read only the picture's size
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

        // 2. Decode a smaller version (every step halves the size)
        var sampleSize = 1
        while (bounds.outWidth / (sampleSize * 2) >= maxSize && bounds.outHeight / (sampleSize * 2) >= maxSize) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: return@runCatching null

        // 3. Compress to JPEG
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, output)
        output.toByteArray()
    }.getOrNull()
}
