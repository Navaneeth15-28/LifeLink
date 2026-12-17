package com.example.lifelink.repository

import android.util.Log
import com.example.lifelink.model.BloodRequest
import com.example.lifelink.model.User
import com.example.lifelink.utils.BloodCompatibility
import com.example.lifelink.utils.Constants
import com.example.lifelink.utils.CooldownUtils
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.tasks.await

class FirebaseRepository {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val tag = "FirestoreDebug"

    private val dayMs = 24L * 60 * 60 * 1000

    val currentUserId: String?
        get() = auth.currentUser?.uid

    fun isUserLoggedIn(): Boolean = auth.currentUser != null

    // ---------- Small helpers ----------

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun userContactDoc(uid: String) = userDoc(uid).collection("private").document("contact")
    private fun requestDoc(id: String) = db.collection("requests").document(id)
    private fun requesterContactDoc(id: String) = requestDoc(id).collection("private").document("requesterContact")
    private fun donorContactDoc(id: String) = requestDoc(id).collection("private").document("donorContact")

    private fun isExpired(request: BloodRequest): Boolean =
        System.currentTimeMillis() - request.createdAt > Constants.REQUEST_EXPIRY_DAYS * dayMs

    // =====================================================
    // 1. AUTHENTICATION
    // =====================================================

    suspend fun login(email: String, pass: String): Result<String> = loginUser(email, pass)

    suspend fun loginUser(email: String, pass: String): Result<String> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, pass).await()
            val uid = result.user?.uid ?: throw Exception("User ID is null")
            Result.success(uid)
        } catch (e: Exception) {
            Log.e(tag, "Login failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Main register function. Creates the Auth account, then writes:
     *  - users/{uid}                      (public profile, NO phone)
     *  - users/{uid}/private/contact      (phone, readable only by the owner)
     * If the Firestore write fails, the Auth account is deleted so no half-made user is left.
     */
    suspend fun saveUserProfile(user: User, password: String = ""): Result<Boolean> {
        var createdAuthUser: FirebaseUser? = null
        return try {
            val uid = if (password.isNotEmpty()) {
                val authResult = auth.createUserWithEmailAndPassword(user.email, password).await()
                createdAuthUser = authResult.user
                authResult.user?.uid ?: throw Exception("Failed to create user UID")
            } else {
                user.uid.ifEmpty { currentUserId ?: throw Exception("No logged in user found") }
            }

            val finalUser = user.copy(uid = uid)
            val batch = db.batch()
            batch.set(userDoc(uid), finalUser)                                   // phone is excluded
            batch.set(userContactDoc(uid), mapOf("phone" to user.phone))         // phone goes here
            batch.commit().await()

            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in saveUserProfile: ${e.message}", e)
            runCatching { createdAuthUser?.delete()?.await() }
            Result.failure(e)
        }
    }

    // Thin wrappers so your existing ViewModel/Fragments still compile.
    // Delete the ones you don't use once your ViewModel is cleaned up.
    suspend fun register(user: User, password: String): Result<Boolean> = saveUserProfile(user, password)
    suspend fun register(password: String, user: User): Result<Boolean> = saveUserProfile(user, password)
    suspend fun register(email: String, password: String, user: User): Result<Boolean> =
        saveUserProfile(user.copy(email = email), password)
    suspend fun registerUser(user: User, password: String): Result<Boolean> = saveUserProfile(user, password)
    suspend fun registerUser(email: String, password: String, user: User): Result<Boolean> =
        saveUserProfile(user.copy(email = email), password)

    suspend fun sendPasswordReset(email: String): Result<Boolean> {
        return try {
            auth.sendPasswordResetEmail(email).await()
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun logout() = auth.signOut()

    // =====================================================
    // 2. PROFILE
    // =====================================================

    /** Loads a profile. The phone is filled in only when you load YOUR OWN profile. */
    suspend fun getUserProfile(uid: String = currentUserId ?: ""): User? {
        return try {
            if (uid.isEmpty()) return null
            val doc = userDoc(uid).get().await()
            if (!doc.exists()) return null
            var user = doc.toObject(User::class.java)?.copy(uid = doc.id) ?: return null
            if (uid == currentUserId) {
                val phone = userContactDoc(uid).get().await().getString("phone") ?: ""
                user = user.copy(phone = phone)
            }
            user
        } catch (e: Exception) {
            Log.e(tag, "Error in getUserProfile: ${e.message}", e)
            null
        }
    }

    suspend fun updateProfile(user: User): Result<Boolean> {
        val uid = currentUserId ?: return Result.failure(Exception("Not logged in"))
        return try {
            val batch = db.batch()
            batch.update(
                userDoc(uid), mapOf(
                    "fullName" to user.fullName,
                    "age" to user.age,
                    "bloodGroup" to user.bloodGroup,
                    "gender" to user.gender,
                    "city" to user.city,
                    "area" to user.area
                )
            )
            batch.set(userContactDoc(uid), mapOf("phone" to user.phone))
            batch.commit().await()
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateAvailability(uid: String, isAvailable: Boolean): Result<Boolean> {
        return try {
            userDoc(uid).update("isAvailable", isAvailable).await()
            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in updateAvailability: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun updateAvailability(isAvailable: Boolean): Result<Boolean> {
        val uid = currentUserId ?: return Result.failure(Exception("Not logged in"))
        return updateAvailability(uid, isAvailable)
    }

    /** Lets the donor set/correct their last donation date manually (from the date picker). */
    suspend fun updateLastDonationDate(millis: Long): Result<Boolean> {
        val uid = currentUserId ?: return Result.failure(Exception("Not logged in"))
        return try {
            userDoc(uid).update("lastDonationDate", millis).await()
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // =====================================================
    // 3. DONOR SEARCH (compatibility + city + cooldown)
    // =====================================================

    /**
     * Find donors who can give blood to someone needing [neededGroup] in [city].
     * Firestore does the blood group + city filter, Kotlin does availability + cooldown.
     * If Logcat shows an "index required" link, tap it once to create the index.
     */
    suspend fun searchDonors(neededGroup: String, city: String): List<User> {
        return try {
            val groups = BloodCompatibility.compatibleDonorGroups(neededGroup)
            val snapshot = db.collection("users")
                .whereIn("bloodGroup", groups)
                .whereEqualTo("city", city)
                .get()
                .await()

            snapshot.documents
                .mapNotNull { it.toObject(User::class.java)?.copy(uid = it.id) }
                .filter { it.uid != currentUserId }
                .filter { it.isAvailable }
                .filter { CooldownUtils.isEligible(it.lastDonationDate, it.gender) }
                .sortedBy { it.fullName }
        } catch (e: Exception) {
            Log.e(tag, "Error in searchDonors: ${e.message}", e)
            emptyList()
        }
    }

    // =====================================================
    // 4. BLOOD REQUESTS
    // =====================================================

    /** Creates the request (no phone) and its private requesterContact (phone) together. */
    suspend fun createBloodRequest(request: BloodRequest): Result<Boolean> {
        return try {
            val uid = currentUserId ?: throw Exception("Not logged in")
            val docRef = db.collection("requests").document()
            val finalRequest = request.copy(
                requestId = docRef.id,
                requesterId = uid,
                status = Constants.STATUS_PENDING,
                acceptedBy = "",
                acceptedByName = "",
                createdAt = System.currentTimeMillis()
            )
            val batch = db.batch()
            batch.set(docRef, finalRequest)
            batch.set(requesterContactDoc(docRef.id), mapOf("phone" to request.contactPhone))
            batch.commit().await()
            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in createBloodRequest: ${e.message}", e)
            Result.failure(e)
        }
    }

    /** All open requests (Pending, not older than 7 days). Old "Active" test data still shows. */
    suspend fun getAllActiveRequests(): List<BloodRequest> {
        return try {
            val snapshot = db.collection("requests").get().await()
            snapshot.documents
                .mapNotNull { doc ->
                    runCatching { doc.toObject(BloodRequest::class.java)?.copy(requestId = doc.id) }.getOrNull()
                }
                .filter {
                    it.status.isEmpty() ||
                            it.status.equals(Constants.STATUS_PENDING, ignoreCase = true) ||
                            it.status.equals("Active", ignoreCase = true)
                }
                .filter { !isExpired(it) }
                .sortedByDescending { it.createdAt }
        } catch (e: Exception) {
            Log.e(tag, "Error in getAllActiveRequests: ${e.message}", e)
            emptyList()
        }
    }

    /**
     * Requests THIS donor can fulfil: open, blood group the donor can give to,
     * same city, not created by the donor.
     */
    suspend fun getRequestsForDonor(donor: User): List<BloodRequest> {
        val canGiveTo = BloodCompatibility.compatibleRecipientGroups(donor.bloodGroup)
        return getAllActiveRequests().filter {
            it.bloodGroup in canGiveTo &&
                    it.hospitalCity.equals(donor.city, ignoreCase = true) &&
                    it.requesterId != donor.uid
        }
    }

    suspend fun getMyRequests(userId: String = currentUserId ?: ""): List<BloodRequest> {
        return try {
            if (userId.isEmpty()) return emptyList()
            val snapshot = db.collection("requests")
                .whereEqualTo("requesterId", userId)
                .get()
                .await()
            snapshot.documents
                .mapNotNull { doc ->
                    runCatching { doc.toObject(BloodRequest::class.java)?.copy(requestId = doc.id) }.getOrNull()
                }
                .sortedByDescending { it.createdAt }
        } catch (e: Exception) {
            Log.e(tag, "Error in getMyRequests: ${e.message}", e)
            emptyList()
        }
    }

    // =====================================================
    // 5. ACCEPT FLOW (transaction) + PHONE REVEAL
    // =====================================================

    /**
     * Donor accepts a request. Everything happens in ONE transaction, so if two donors
     * tap Accept at the same time, only one succeeds and the other gets an error.
     * Also checks the donor is available and outside the cooldown period.
     */
    suspend fun acceptRequest(requestId: String): Result<Boolean> {
        val uid = currentUserId ?: return Result.failure(Exception("Not logged in"))
        return try {
            val reqRef = requestDoc(requestId)
            val donorRef = userDoc(uid)
            val donorPhoneRef = userContactDoc(uid)
            val donorContactCopyRef = donorContactDoc(requestId)

            db.runTransaction { tx ->
                // ALL reads first
                val reqSnap = tx.get(reqRef)
                val donorSnap = tx.get(donorRef)
                val phoneSnap = tx.get(donorPhoneRef)

                fun fail(msg: String): Nothing =
                    throw FirebaseFirestoreException(msg, FirebaseFirestoreException.Code.FAILED_PRECONDITION)

                if (!reqSnap.exists()) fail("Request not found")
                val request = reqSnap.toObject(BloodRequest::class.java) ?: fail("Request unreadable")
                val donor = donorSnap.toObject(User::class.java) ?: fail("Profile not found")

                if (request.status != Constants.STATUS_PENDING) fail("Already accepted by another donor")
                if (request.requesterId == uid) fail("You cannot accept your own request")
                if (!donor.isAvailable) fail("Turn on 'Available to donate' first")
                if (!CooldownUtils.isEligible(donor.lastDonationDate, donor.gender)) {
                    fail("You are still in your cooldown period")
                }

                // Then writes
                tx.update(
                    reqRef, mapOf(
                        "status" to Constants.STATUS_ACCEPTED,
                        "acceptedBy" to uid,
                        "acceptedByName" to donor.fullName
                    )
                )
                tx.set(donorContactCopyRef, mapOf("phone" to (phoneSnap.getString("phone") ?: "")))
                null
            }.await()

            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in acceptRequest: ${e.message}", e)
            Result.failure(e)
        }
    }

    /** Donor's phone. Works only for the requester or the accepted donor (rules enforce this). */
    suspend fun getDonorPhone(requestId: String): String? = try {
        donorContactDoc(requestId).get().await().getString("phone")
    } catch (e: Exception) {
        Log.e(tag, "getDonorPhone failed: ${e.message}")
        null
    }

    /** Requester's phone. Works only for the requester or the accepted donor. */
    suspend fun getRequesterPhone(requestId: String): String? = try {
        requesterContactDoc(requestId).get().await().getString("phone")
    } catch (e: Exception) {
        Log.e(tag, "getRequesterPhone failed: ${e.message}")
        null
    }

    // =====================================================
    // 6. CANCEL / COMPLETE
    // =====================================================

    /** Requester cancels their own request. */
    suspend fun cancelRequest(requestId: String): Result<Boolean> {
        return try {
            requestDoc(requestId).update("status", Constants.STATUS_CANCELLED).await()
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * The accepted DONOR taps "I have donated". In one batch this:
     *  - marks the request Fulfilled
     *  - sets the donor's lastDonationDate = now (cooldown starts) and totalDonations + 1
     *  - adds a record to the donations collection
     * (The donor does this, because security rules let users edit only their own profile.)
     */
    suspend fun completeDonation(request: BloodRequest): Result<Boolean> {
        val uid = currentUserId ?: return Result.failure(Exception("Not logged in"))
        return try {
            val now = System.currentTimeMillis()
            val batch = db.batch()
            batch.update(requestDoc(request.requestId), "status", Constants.STATUS_FULFILLED)
            batch.update(
                userDoc(uid), mapOf(
                    "lastDonationDate" to now,
                    "totalDonations" to FieldValue.increment(1)
                )
            )
            batch.set(
                db.collection("donations").document(), mapOf(
                    "donorId" to uid,
                    "requestId" to request.requestId,
                    "hospitalName" to request.hospitalName,
                    "patientName" to request.patientName,
                    "date" to now
                )
            )
            batch.commit().await()
            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in completeDonation: ${e.message}", e)
            Result.failure(e)
        }
    }

    /** Donation history for the logged-in donor, newest first. */
    suspend fun getMyDonations(): List<Map<String, Any>> {
        val uid = currentUserId ?: return emptyList()
        return try {
            db.collection("donations")
                .whereEqualTo("donorId", uid)
                .get()
                .await()
                .documents
                .mapNotNull { it.data }
                .sortedByDescending { (it["date"] as? Long) ?: 0L }
        } catch (e: Exception) {
            emptyList()
        }
    }

    // =====================================================
    // 7. REPORT
    // =====================================================

    suspend fun report(targetType: String, targetId: String, reason: String, note: String = ""): Result<Boolean> {
        val uid = currentUserId ?: return Result.failure(Exception("Not logged in"))
        return try {
            db.collection("reports").add(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,   // "user" or "request"
                    "targetId" to targetId,
                    "reason" to reason,
                    "note" to note,
                    "createdAt" to System.currentTimeMillis()
                )
            ).await()
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
