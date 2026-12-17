package com.example.lifelink.ui.requests

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifelink.model.BloodRequest
import com.example.lifelink.model.User
import com.example.lifelink.repository.FirebaseRepository
import com.example.lifelink.repository.RequestWithDistance
import com.example.lifelink.utils.Badge
import com.example.lifelink.utils.BadgeUtils
import com.example.lifelink.utils.Constants
import com.example.lifelink.utils.ErrorUtils
import kotlinx.coroutines.launch

class RequestsViewModel : ViewModel() {

    private val repository = FirebaseRepository()

    val currentUserId: String?
        get() = repository.currentUserId

    private val _currentUser = MutableLiveData<User?>()
    val currentUser: LiveData<User?> get() = _currentUser

    private val _nearRequests = MutableLiveData<List<RequestWithDistance>>()
    val nearRequests: LiveData<List<RequestWithDistance>> get() = _nearRequests

    private val _isFallbackAllRequests = MutableLiveData<Boolean>(false)
    val isFallbackAllRequests: LiveData<Boolean> get() = _isFallbackAllRequests

    private val _myRequests = MutableLiveData<List<BloodRequest>>()
    val myRequests: LiveData<List<BloodRequest>> get() = _myRequests

    private val _selectedRequest = MutableLiveData<BloodRequest?>()
    val selectedRequest: LiveData<BloodRequest?> get() = _selectedRequest

    private val _revealedPhone = MutableLiveData<String?>()
    val revealedPhone: LiveData<String?> get() = _revealedPhone

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading

    private val _createResult = MutableLiveData<Result<BloodRequest>?>()
    val createResult: LiveData<Result<BloodRequest>?> get() = _createResult

    private val _actionResult = MutableLiveData<Result<String>?>()
    val actionResult: LiveData<Result<String>?> get() = _actionResult

    private val _withdrewEvent = MutableLiveData<Boolean>()
    val withdrewEvent: LiveData<Boolean> get() = _withdrewEvent

    private val _newlyEarnedBadge = MutableLiveData<Badge?>()
    val newlyEarnedBadge: LiveData<Badge?> get() = _newlyEarnedBadge

    fun fetchRequestsNearDonor(radiusKm: Int) {
        val uid = repository.currentUserId ?: return
        viewModelScope.launch {
            _isLoading.value = true
            val donor = repository.getUserProfile(uid)
            _currentUser.value = donor
            if (donor != null) {
                val feed = repository.getRequestsNearDonor(donor, radiusKm)
                _nearRequests.value = feed.items
                _isFallbackAllRequests.value = feed.isFallbackAll
            } else {
                _nearRequests.value = repository.getAllOpenRequests(uid)
                _isFallbackAllRequests.value = false
            }
            _isLoading.value = false
        }
    }

    fun fetchMyRequests() {
        viewModelScope.launch {
            _isLoading.value = true
            _myRequests.value = repository.getMyRequests()
            _isLoading.value = false
        }
    }

    fun createBloodRequest(request: BloodRequest) {
        viewModelScope.launch {
            _isLoading.value = true
            val uid = repository.currentUserId
            val user = if (!uid.isNullOrEmpty()) repository.getUserProfile(uid) else null
            val enrichedRequest = request.copy(requesterName = user?.fullName ?: "")
            val result = repository.createBloodRequest(enrichedRequest)
            if (result.isSuccess) {
                _createResult.value = Result.success(enrichedRequest)
            } else {
                val friendly = ErrorUtils.logAndFriendly(
                    "createBloodRequest",
                    result.exceptionOrNull() ?: Exception("Failed to post request")
                )
                _createResult.value = Result.failure(Exception(friendly))
            }
            _isLoading.value = false
        }
    }

    fun loadRequestDetail(requestId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val uid = repository.currentUserId
            if (!uid.isNullOrEmpty()) {
                _currentUser.value = repository.getUserProfile(uid)
            }
            val req = repository.getRequestById(requestId)
            _selectedRequest.value = req

            if (req != null &&
                (req.status == Constants.STATUS_ACCEPTED || req.status == Constants.STATUS_DONATED) &&
                uid != null
            ) {
                _revealedPhone.value = when (uid) {
                    req.requesterId -> repository.getDonorPhone(req.requestId)
                    req.acceptedBy -> repository.getRequesterPhone(req.requestId)
                    else -> null
                }
            } else {
                _revealedPhone.value = null
            }
            _isLoading.value = false
        }
    }

    fun acceptRequest(requestId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.acceptRequest(requestId)
            if (result.isSuccess) {
                _actionResult.value = Result.success("Request accepted! Contact details unlocked.")
                loadRequestDetail(requestId)
            } else {
                val friendly = ErrorUtils.logAndFriendly(
                    "acceptRequest",
                    result.exceptionOrNull() ?: Exception("Could not accept request")
                )
                _actionResult.value = Result.failure(Exception(friendly))
                _isLoading.value = false
            }
        }
    }

    fun cancelRequest(requestId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.cancelRequest(requestId)
            if (result.isSuccess) {
                _actionResult.value = Result.success("Request cancelled.")
                loadRequestDetail(requestId)
            } else {
                val friendly = ErrorUtils.logAndFriendly(
                    "cancelRequest",
                    result.exceptionOrNull() ?: Exception("Could not cancel request")
                )
                _actionResult.value = Result.failure(Exception(friendly))
                _isLoading.value = false
            }
        }
    }

    fun withdrawFromRequest(requestId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.withdrawFromRequest(requestId)
            if (result.isSuccess) {
                _revealedPhone.value = null
                _actionResult.value = Result.success("You have withdrawn. Request is open again.")
                _withdrewEvent.value = true
            } else {
                val friendly = ErrorUtils.logAndFriendly(
                    "withdrawFromRequest",
                    result.exceptionOrNull() ?: Exception("Could not withdraw from request")
                )
                _actionResult.value = Result.failure(Exception(friendly))
            }
            _isLoading.value = false
        }
    }

    fun clearWithdrewEvent() {
        _withdrewEvent.value = false
    }

    fun reportDonation(requestId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.reportDonation(requestId)
            if (result.isSuccess) {
                _actionResult.value = Result.success("Donation reported. Waiting for requester confirmation.")
                loadRequestDetail(requestId)
            } else {
                val friendly = ErrorUtils.logAndFriendly(
                    "reportDonation",
                    result.exceptionOrNull() ?: Exception("Could not report donation")
                )
                _actionResult.value = Result.failure(Exception(friendly))
                _isLoading.value = false
            }
        }
    }

    fun confirmDonation(requestId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.confirmDonation(requestId)
            if (result.isSuccess) {
                _actionResult.value = Result.success("Donation confirmed! Thank you.")
                loadRequestDetail(requestId)
            } else {
                val friendly = ErrorUtils.logAndFriendly(
                    "confirmDonation",
                    result.exceptionOrNull() ?: Exception("Could not confirm donation")
                )
                _actionResult.value = Result.failure(Exception(friendly))
                _isLoading.value = false
            }
        }
    }

    fun disputeDonation(requestId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.disputeDonation(requestId)
            if (result.isSuccess) {
                _actionResult.value = Result.success("Donation marked as not completed.")
                loadRequestDetail(requestId)
            } else {
                val friendly = ErrorUtils.logAndFriendly(
                    "disputeDonation",
                    result.exceptionOrNull() ?: Exception("Could not update request")
                )
                _actionResult.value = Result.failure(Exception(friendly))
                _isLoading.value = false
            }
        }
    }

    fun selfConfirmDonation(requestId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val uid = repository.currentUserId
            val previousTotal = _currentUser.value?.totalDonations
                ?: (if (!uid.isNullOrEmpty()) repository.getUserProfile(uid)?.totalDonations else null)
                ?: 0

            val result = repository.selfConfirmDonation(requestId)
            if (result.isSuccess) {
                repository.syncConfirmedDonations()
                val updatedUser = if (!uid.isNullOrEmpty()) repository.getUserProfile(uid) else null
                val newTotal = updatedUser?.totalDonations ?: previousTotal
                val oldCount = BadgeUtils.earnedBadges(previousTotal).size
                val newEarned = BadgeUtils.earnedBadges(newTotal)
                if (newEarned.size > oldCount) {
                    _newlyEarnedBadge.value = newEarned.lastOrNull()
                }
                _actionResult.value = Result.success("Donation finalized! Cooldown started.")
                loadRequestDetail(requestId)
            } else {
                val friendly = ErrorUtils.logAndFriendly(
                    "selfConfirmDonation",
                    result.exceptionOrNull() ?: Exception("Could not finalize donation")
                )
                _actionResult.value = Result.failure(Exception(friendly))
                _isLoading.value = false
            }
        }
    }

    fun clearNewlyEarnedBadge() {
        _newlyEarnedBadge.value = null
    }

    fun reportRequest(requestId: String, reason: String) {
        viewModelScope.launch {
            val result = repository.report("request", requestId, reason)
            _actionResult.value = if (result.isSuccess) {
                Result.success("Report submitted. Thank you.")
            } else {
                val friendly = ErrorUtils.logAndFriendly(
                    "reportRequest",
                    result.exceptionOrNull() ?: Exception("Failed to submit report")
                )
                Result.failure(Exception(friendly))
            }
        }
    }

    fun clearCreateResult() {
        _createResult.value = null
    }

    fun clearActionResult() {
        _actionResult.value = null
    }
}
