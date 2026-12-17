package com.example.lifelink.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifelink.model.User
import com.example.lifelink.repository.FirebaseRepository
import com.example.lifelink.utils.Badge
import com.example.lifelink.utils.BadgeUtils
import com.example.lifelink.utils.CooldownUtils
import com.example.lifelink.utils.ErrorUtils
import kotlinx.coroutines.launch

class HomeViewModel : ViewModel() {

    private val repository = FirebaseRepository()

    val summaryRadiusKm: Int = 25

    private val _userProfile = MutableLiveData<User?>()
    val userProfile: LiveData<User?> get() = _userProfile

    private val _profileMissing = MutableLiveData<Boolean>()
    val profileMissing: LiveData<Boolean> get() = _profileMissing

    private val _isEligible = MutableLiveData<Boolean>()
    val isEligible: LiveData<Boolean> get() = _isEligible

    private val _remainingCooldownDays = MutableLiveData<Int>()
    val remainingCooldownDays: LiveData<Int> get() = _remainingCooldownDays

    private val _matchingRequestsCount = MutableLiveData<Int>(0)
    val matchingRequestsCount: LiveData<Int> get() = _matchingRequestsCount

    private val _newlyEarnedBadge = MutableLiveData<Badge?>()
    val newlyEarnedBadge: LiveData<Badge?> get() = _newlyEarnedBadge

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading

    private val _isSavingAvailability = MutableLiveData<Boolean>()
    val isSavingAvailability: LiveData<Boolean> get() = _isSavingAvailability

    private val _statusMessage = MutableLiveData<Result<String>?>()
    val statusMessage: LiveData<Result<String>?> get() = _statusMessage

    fun loadDashboardData() {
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

            if (user != null) {
                _isEligible.value = CooldownUtils.isEligible(user.lastDonationDate, user.gender)
                _remainingCooldownDays.value = CooldownUtils.daysRemaining(user.lastDonationDate, user.gender)

                if (user.latitude != 0.0 || user.longitude != 0.0) {
                    val feed = repository.getRequestsNearDonor(user, summaryRadiusKm)
                    _matchingRequestsCount.value = if (feed.isFallbackAll) 0 else feed.items.size
                } else {
                    _matchingRequestsCount.value = 0
                }
            } else {
                _matchingRequestsCount.value = 0
            }
            _isLoading.value = false
        }
    }

    fun clearNewlyEarnedBadge() {
        _newlyEarnedBadge.value = null
    }

    fun toggleAvailability(newStatus: Boolean) {
        viewModelScope.launch {
            _isSavingAvailability.value = true
            val result = repository.updateAvailability(newStatus)
            if (result.isSuccess) {
                _userProfile.value = _userProfile.value?.copy(isAvailable = newStatus)
                val msg = if (newStatus) "You are now available to donate" else "Availability turned off"
                _statusMessage.value = Result.success(msg)
            } else {
                val friendly = ErrorUtils.logAndFriendly(
                    "toggleAvailability",
                    result.exceptionOrNull() ?: Exception("Failed to update availability")
                )
                _statusMessage.value = Result.failure(Exception(friendly))
            }
            _isSavingAvailability.value = false
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}
