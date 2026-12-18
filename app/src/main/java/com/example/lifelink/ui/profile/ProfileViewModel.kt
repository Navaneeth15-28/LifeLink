package com.example.lifelink.ui.profile

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifelink.location.GeoUtils
import com.example.lifelink.location.PlaceInfo
import com.example.lifelink.model.User
import com.example.lifelink.repository.FirebaseRepository
import com.example.lifelink.utils.Badge
import com.example.lifelink.utils.BadgeUtils
import com.example.lifelink.utils.ErrorUtils
import kotlinx.coroutines.launch

class ProfileViewModel : ViewModel() {

    private val repository = FirebaseRepository()

    private val _userProfile = MutableLiveData<User?>()
    val userProfile: LiveData<User?> get() = _userProfile

    private val _profileMissing = MutableLiveData<Boolean>()
    val profileMissing: LiveData<Boolean> get() = _profileMissing

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading

    private val _isSavingAvailability = MutableLiveData<Boolean>()
    val isSavingAvailability: LiveData<Boolean> get() = _isSavingAvailability

    private val _updateResult = MutableLiveData<Result<String>?>()
    val updateResult: LiveData<Result<String>?> get() = _updateResult

    private val _donations = MutableLiveData<List<Map<String, Any>>>()
    val donations: LiveData<List<Map<String, Any>>> get() = _donations

    private val _newlyEarnedBadge = MutableLiveData<Badge?>()
    val newlyEarnedBadge: LiveData<Badge?> get() = _newlyEarnedBadge

    private val _isAdmin = MutableLiveData<Boolean>(false)
    val isAdmin: LiveData<Boolean> get() = _isAdmin

    fun effectivelyAvailable(user: User): Boolean = repository.effectivelyAvailable(user)

    fun loadProfile() {
        val uid = repository.currentUserId ?: return
        viewModelScope.launch {
            _isLoading.value = true
            val beforeUser = repository.getUserProfile(uid)
            val previousTotal = beforeUser?.totalDonations ?: 0

            val syncResult = repository.syncConfirmedDonations()
            val user = if ((syncResult.getOrNull() ?: 0) > 0) {
                repository.getUserProfile(uid)
            } else {
                beforeUser
            }

            if (user != null && (syncResult.getOrNull() ?: 0) > 0) {
                val oldCount = BadgeUtils.earnedBadges(previousTotal).size
                val newEarned = BadgeUtils.earnedBadges(user.totalDonations)
                if (newEarned.size > oldCount) {
                    _newlyEarnedBadge.value = newEarned.lastOrNull()
                }
            }

            _userProfile.value = user
            _profileMissing.value = (user == null)
            _isAdmin.value = repository.isCurrentUserAdmin()
            _isLoading.value = false
        }
    }

    fun clearNewlyEarnedBadge() {
        _newlyEarnedBadge.value = null
    }

    fun loadMyDonations() {
        viewModelScope.launch {
            _isLoading.value = true
            repository.syncConfirmedDonations()
            _donations.value = repository.getMyDonations()
            _isLoading.value = false
        }
    }

    fun toggleAvailability(isAvailable: Boolean) {
        viewModelScope.launch {
            _isSavingAvailability.value = true
            val result = repository.updateAvailability(isAvailable)
            if (result.isSuccess) {
                _userProfile.value = _userProfile.value?.copy(isAvailable = isAvailable)
                val msg = if (isAvailable) "You are now available to donate" else "Availability turned off"
                _updateResult.value = Result.success(msg)
            } else {
                val friendly = ErrorUtils.logAndFriendly(
                    "toggleAvailability",
                    result.exceptionOrNull() ?: Exception("Failed to update availability")
                )
                _updateResult.value = Result.failure(Exception(friendly))
            }
            _isSavingAvailability.value = false
        }
    }

    fun updateLocation(place: PlaceInfo, share: Boolean) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.updateLocation(place, share)
            if (result.isSuccess) {
                val approxLat = GeoUtils.approximate(place.latitude)
                val approxLng = GeoUtils.approximate(place.longitude)
                _userProfile.value = _userProfile.value?.copy(
                    city = place.town,
                    district = place.district,
                    state = place.state,
                    latitude = approxLat,
                    longitude = approxLng,
                    geohash = GeoUtils.geohash(approxLat, approxLng),
                    shareLocation = share,
                    locationUpdatedAt = System.currentTimeMillis()
                )
                _updateResult.value = Result.success("Location updated: ${place.displayName()}")
            } else {
                val friendly = ErrorUtils.logAndFriendly(
                    "updateLocation",
                    result.exceptionOrNull() ?: Exception("Failed to update location")
                )
                _updateResult.value = Result.failure(Exception(friendly))
            }
            _isLoading.value = false
        }
    }

    fun updateLastDonationDate(millis: Long) {
        val now = System.currentTimeMillis()
        if (millis > now) {
            _updateResult.value = Result.failure(Exception("Donation date cannot be in the future."))
            return
        }
        val storedDate = _userProfile.value?.lastDonationDate ?: 0L
        if (storedDate > 0L && millis < storedDate) {
            _updateResult.value = Result.failure(
                Exception("Cannot select a date earlier than your recorded last donation.")
            )
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.updateLastDonationDate(millis)
            if (result.isSuccess) {
                _userProfile.value = _userProfile.value?.copy(lastDonationDate = millis)
                _updateResult.value = Result.success("Last donation date updated")
            } else {
                val friendly = ErrorUtils.logAndFriendly(
                    "updateLastDonationDate",
                    result.exceptionOrNull() ?: Exception("Failed to update donation date")
                )
                _updateResult.value = Result.failure(Exception(friendly))
            }
            _isLoading.value = false
        }
    }

    fun updateProfile(updatedUser: User) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.updateProfile(updatedUser)
            if (result.isSuccess) {
                _userProfile.value = updatedUser
                _profileMissing.value = false
                _updateResult.value = Result.success("Profile saved successfully")
            } else {
                val friendly = ErrorUtils.logAndFriendly(
                    "updateProfile",
                    result.exceptionOrNull() ?: Exception("Failed to save profile")
                )
                _updateResult.value = Result.failure(Exception(friendly))
            }
            _isLoading.value = false
        }
    }

    fun clearUpdateResult() {
        _updateResult.value = null
    }

    fun logout() {
        repository.logout()
    }
}
