package com.example.lifelink.repository

import android.util.Log
import com.example.lifelink.location.GeoUtils
import com.example.lifelink.location.PlaceInfo
import com.example.lifelink.model.BloodRequest
import com.example.lifelink.model.Report
import com.example.lifelink.model.User
import com.example.lifelink.utils.BloodCompatibility
import com.example.lifelink.utils.Constants
import com.example.lifelink.utils.CooldownUtils
import com.example.lifelink.utils.DonationTimelineUtils
import com.example.lifelink.utils.ErrorUtils
import com.firebase.geofire.GeoFireUtils
import com.firebase.geofire.GeoLocation
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DonorResult(
    val user: User,
    val distanceKm: Double
)

data class RequestWithDistance(
    val request: BloodRequest,
    val distanceKm: Double
)

data class RequestsFeedResult(
    val items: List<RequestWithDistance>,
    val isFallbackAll: Boolean
)

class FirebaseRepository {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val tag = ErrorUtils.TAG

    private val dayMs = 24L * 60 * 60 * 1000
    private val dateFormatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    val currentUserId: String?
        get() = auth.currentUser?.uid

    val currentUserEmail: String?
        get() = auth.currentUser?.email

    fun isUserLoggedIn(): Boolean = auth.currentUser != null

    /**
     * A donor appears in nearby searches only when all three are true:
     * available toggle is ON, location sharing is ON, and cooldown has ended.
     */
    fun effectivelyAvailable(user: User): Boolean =
        user.isAvailable &&
                user.shareLocation &&
                CooldownUtils.isEligible(user.lastDonationDate, user.gender)

    // ---------- Document reference helpers ----------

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
     *  - users/{uid}                      (public profile, NO phone; coords rounded if present)
     *  - users/{uid}/private/contact      (phone, readable only by the owner)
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

            val hasCoords = user.latitude != 0.0 || user.longitude != 0.0
            val approxLat = if (hasCoords) GeoUtils.approximate(user.latitude) else 0.0
            val approxLng = if (hasCoords) GeoUtils.approximate(user.longitude) else 0.0
            val hash = if (hasCoords) GeoUtils.geohash(approxLat, approxLng) else ""

            val finalUser = user.copy(
                uid = uid,
                latitude = approxLat,
                longitude = approxLng,
                geohash = hash,
                locationUpdatedAt = if (hasCoords) System.currentTimeMillis() else 0L
            )

            val batch = db.batch()
            batch.set(userDoc(uid), finalUser)
            batch.set(
                userContactDoc(uid),
                mapOf(
                    "phone" to user.phone,
                    "email" to user.email,
                    "age" to user.age
                )
            )
            batch.commit().await()

            if (password.isNotEmpty()) {
                runCatching { auth.currentUser?.sendEmailVerification()?.await() }
                    .onFailure { Log.e(tag, "Initial sendEmailVerification failed: ${it.message}", it) }
            }

            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in saveUserProfile: ${e.message}", e)
            runCatching { createdAuthUser?.delete()?.await() }
            Result.failure(e)
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Boolean> {
        return try {
            auth.sendPasswordResetEmail(email).await()
            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in sendPasswordReset: ${e.message}", e)
            Result.failure(e)
        }
    }

    fun isEmailVerified(): Boolean = auth.currentUser?.isEmailVerified == true

    suspend fun sendVerificationEmail(): Result<Boolean> {
        val user = auth.currentUser ?: return Result.failure(Exception("Not logged in"))
        return try {
            user.sendEmailVerification().await()
            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in sendVerificationEmail: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Reloads the FirebaseAuth user and refreshes the ID token so Firestore
     * security rules immediately see email_verified == true.
     */
    suspend fun refreshVerificationStatus(): Result<Boolean> {
        val user = auth.currentUser ?: return Result.failure(Exception("Not logged in"))
        return try {
            user.reload().await()
            user.getIdToken(true).await()
            Result.success(user.isEmailVerified)
        } catch (e: Exception) {
            Log.e(tag, "Error in refreshVerificationStatus: ${e.message}", e)
            Result.failure(e)
        }
    }

    fun logout() = auth.signOut()

    // =====================================================
    // 2. PROFILE & LOCATION
    // =====================================================

    /**
     * Loads a profile. Private fields (phone, email, age) are filled in only when loading
     * your own profile. Also migrates legacy public email/age fields into private/contact.
     */
    suspend fun getUserProfile(uid: String = currentUserId ?: ""): User? {
        return try {
            if (uid.isEmpty()) return null
            val doc = userDoc(uid).get().await()
            if (!doc.exists()) {
                Log.d(tag, "Profile document users/$uid does not exist")
                return null
            }
            var user = doc.toObject(User::class.java)?.copy(uid = doc.id) ?: return null
            if (uid == currentUserId) {
                val privateSnap = userContactDoc(uid).get().await()
                var phone = privateSnap.getString("phone") ?: ""
                var email = privateSnap.getString("email") ?: ""
                var age = (privateSnap.getLong("age") ?: 0L).toInt()

                // One-time migration if old public document still has email or age
                val hasPublicEmail = doc.contains("email")
                val hasPublicAge = doc.contains("age")
                if (hasPublicEmail || hasPublicAge) {
                    val pubEmail = doc.getString("email") ?: ""
                    val pubAge = (doc.getLong("age") ?: 0L).toInt()
                    if (email.isEmpty() && pubEmail.isNotEmpty()) email = pubEmail
                    if (age == 0 && pubAge > 0) age = pubAge

                    val migrateBatch = db.batch()
                    migrateBatch.set(
                        userContactDoc(uid),
                        mapOf(
                            "phone" to phone,
                            "email" to email.ifEmpty { currentUserEmail ?: "" },
                            "age" to age
                        ),
                        SetOptions.merge()
                    )
                    val deletes = mutableMapOf<String, Any>()
                    if (hasPublicEmail) deletes["email"] = FieldValue.delete()
                    if (hasPublicAge) deletes["age"] = FieldValue.delete()
                    migrateBatch.update(userDoc(uid), deletes)
                    runCatching { migrateBatch.commit().await() }
                        .onFailure { Log.e(tag, "Profile migration failed for users/$uid: ${it.message}", it) }
                }

                if (email.isEmpty()) {
                    email = currentUserEmail ?: ""
                }
                user = user.copy(phone = phone, email = email, age = age)
            }
            user
        } catch (e: Exception) {
            Log.e(tag, "Error in getUserProfile at users/$uid: ${e.message}", e)
            null
        }
    }

    suspend fun updateProfile(user: User): Result<Boolean> {
        val uid = currentUserId ?: return Result.failure(Exception("Not logged in"))
        return try {
            val email = user.email.ifEmpty { currentUserEmail ?: "" }
            val hasCoords = user.latitude != 0.0 || user.longitude != 0.0
            val approxLat = if (hasCoords) GeoUtils.approximate(user.latitude) else 0.0
            val approxLng = if (hasCoords) GeoUtils.approximate(user.longitude) else 0.0
            val hash = if (hasCoords) GeoUtils.geohash(approxLat, approxLng) else ""

            val updates = mutableMapOf<String, Any>(
                "uid" to uid,
                "fullName" to user.fullName,
                "bloodGroup" to user.bloodGroup,
                "gender" to user.gender,
                "city" to user.city,
                "district" to user.district,
                "state" to user.state,
                "area" to user.area,
                "shareLocation" to user.shareLocation,
                "isAvailable" to user.isAvailable
            )
            if (hasCoords) {
                updates["latitude"] = approxLat
                updates["longitude"] = approxLng
                updates["geohash"] = hash
                updates["locationUpdatedAt"] = System.currentTimeMillis()
            }

            val batch = db.batch()
            batch.set(userDoc(uid), updates, SetOptions.merge())
            batch.set(
                userContactDoc(uid),
                mapOf(
                    "phone" to user.phone,
                    "email" to email,
                    "age" to user.age
                ),
                SetOptions.merge()
            )
            batch.commit().await()
            Log.d(tag, "Profile saved/updated at users/$uid")
            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in updateProfile at users/$uid: ${e.message}", e)
            Result.failure(e)
        }
    }

    /** Saves approximate (~1 km) donor location and geohash using merge so it never fails with NOT_FOUND. */
    suspend fun updateLocation(place: PlaceInfo, share: Boolean): Result<Boolean> {
        val uid = currentUserId ?: return Result.failure(Exception("Not logged in"))
        return try {
            val hasCoords = place.latitude != 0.0 || place.longitude != 0.0
            val approxLat = if (hasCoords) GeoUtils.approximate(place.latitude) else 0.0
            val approxLng = if (hasCoords) GeoUtils.approximate(place.longitude) else 0.0
            val hash = if (hasCoords) GeoUtils.geohash(approxLat, approxLng) else ""

            val data = mapOf(
                "latitude" to approxLat,
                "longitude" to approxLng,
                "geohash" to hash,
                "city" to place.town,
                "district" to place.district,
                "state" to place.state,
                "shareLocation" to share,
                "locationUpdatedAt" to System.currentTimeMillis()
            )
            userDoc(uid).set(data, SetOptions.merge()).await()
            Log.d(tag, "Updated approximate location at users/$uid (${place.town})")
            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in updateLocation at users/$uid: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun updateAvailability(uid: String, isAvailable: Boolean): Result<Boolean> {
        Log.d(tag, "Updating availability at users/$uid to $isAvailable")
        return try {
            userDoc(uid).set(mapOf("isAvailable" to isAvailable), SetOptions.merge()).await()
            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in updateAvailability at users/$uid: ${e.message}", e)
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
            userDoc(uid).set(mapOf("lastDonationDate" to millis), SetOptions.merge()).await()
            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in updateLastDonationDate at users/$uid: ${e.message}", e)
            Result.failure(e)
        }
    }

    // =====================================================
    // 3. NEARBY DONOR SEARCH (Geohash + Compatibility + Cooldown)
    // =====================================================

    suspend fun searchNearbyDonors(
        neededGroup: String,
        centerLat: Double,
        centerLng: Double,
        radiusKm: Double
    ): List<DonorResult> = coroutineScope {
        try {
            val center = GeoLocation(centerLat, centerLng)
            val bounds = GeoFireUtils.getGeoHashQueryBounds(center, radiusKm * 1000.0)
            val compatibleGroups = BloodCompatibility.compatibleDonorGroups(neededGroup)

            val snapshots = bounds.map { bound ->
                async {
                    db.collection("users")
                        .orderBy("geohash")
                        .startAt(bound.startHash)
                        .endAt(bound.endHash)
                        .get()
                        .await()
                }
            }.awaitAll()

            val uniqueUsers = LinkedHashMap<String, User>()
            for (snap in snapshots) {
                for (doc in snap.documents) {
                    val user = runCatching {
                        doc.toObject(User::class.java)?.copy(uid = doc.id)
                    }.getOrNull() ?: continue
                    uniqueUsers[user.uid] = user
                }
            }

            uniqueUsers.values
                .asSequence()
                .filter { it.uid != currentUserId }
                .filter { it.bloodGroup in compatibleGroups }
                .filter { effectivelyAvailable(it) }
                .filter { it.latitude != 0.0 || it.longitude != 0.0 }
                .map { user ->
                    val dist = GeoUtils.distanceKm(centerLat, centerLng, user.latitude, user.longitude)
                    DonorResult(user = user, distanceKm = dist)
                }
                .filter { it.distanceKm <= radiusKm }
                .sortedBy { it.distanceKm }
                .toList()
        } catch (e: Exception) {
            Log.e(tag, "Error in searchNearbyDonors: ${e.message}", e)
            emptyList()
        }
    }

    // =====================================================
    // 4. BLOOD REQUESTS
    // =====================================================

    /** Creates the request (with hospital lat/lng/geohash, no phone) and its private requesterContact together. */
    suspend fun createBloodRequest(request: BloodRequest): Result<Boolean> {
        return try {
            val uid = currentUserId ?: throw Exception("Not logged in")
            val docRef = db.collection("requests").document()
            val hasCoords = request.hospitalLatitude != 0.0 || request.hospitalLongitude != 0.0
            val hash = if (hasCoords) {
                request.hospitalGeohash.ifEmpty {
                    GeoUtils.geohash(request.hospitalLatitude, request.hospitalLongitude)
                }
            } else ""

            val finalRequest = request.copy(
                requestId = docRef.id,
                requesterId = uid,
                hospitalGeohash = hash,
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

    /**
     * Open requests near the donor's saved location within [radiusKm],
     * matching blood compatibility, excluding own and expired requests.
     * If no nearby compatible requests are found (or donor has no location),
     * falls back to showing all open requests made by all users.
     */
    suspend fun getRequestsNearDonor(donor: User, radiusKm: Int): RequestsFeedResult {
        val hasLocation = donor.latitude != 0.0 || donor.longitude != 0.0

        return try {
            val canGiveTo = if (donor.bloodGroup.isNotEmpty()) {
                BloodCompatibility.compatibleRecipientGroups(donor.bloodGroup)
            } else {
                Constants.BLOOD_GROUPS
            }
            val snapshot = db.collection("requests")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .get()
                .await()

            fun urgencyRank(urgency: String): Int = when {
                urgency.equals("Critical", ignoreCase = true) -> 0
                urgency.equals("Urgent", ignoreCase = true) -> 1
                else -> 2
            }

            val allOpen = snapshot.documents
                .asSequence()
                .mapNotNull { doc ->
                    runCatching { doc.toObject(BloodRequest::class.java)?.copy(requestId = doc.id) }.getOrNull()
                }
                .filter {
                    it.status.isEmpty() ||
                            it.status.equals(Constants.STATUS_PENDING, ignoreCase = true) ||
                            it.status.equals("Active", ignoreCase = true)
                }
                .filter { !isExpired(it) }
                .filter { it.requesterId != donor.uid }
                .map { req ->
                    val reqHasCoords = req.hospitalLatitude != 0.0 || req.hospitalLongitude != 0.0
                    val dist = if (hasLocation && reqHasCoords) {
                        GeoUtils.distanceKm(
                            donor.latitude, donor.longitude,
                            req.hospitalLatitude, req.hospitalLongitude
                        )
                    } else {
                        -1.0
                    }
                    RequestWithDistance(request = req, distanceKm = dist)
                }
                .toList()

            val nearbyCompatible = if (hasLocation) {
                allOpen
                    .filter { it.request.bloodGroup in canGiveTo }
                    .filter { it.distanceKm >= 0.0 && it.distanceKm <= radiusKm }
                    .sortedWith(
                        compareBy<RequestWithDistance> { urgencyRank(it.request.urgency) }
                            .thenBy { it.distanceKm }
                            .thenByDescending { it.request.createdAt }
                    )
            } else {
                emptyList()
            }

            if (nearbyCompatible.isNotEmpty()) {
                RequestsFeedResult(items = nearbyCompatible, isFallbackAll = false)
            } else {
                val fallbackSorted = allOpen.sortedWith(
                    compareBy<RequestWithDistance> { urgencyRank(it.request.urgency) }
                        .thenBy { if (it.distanceKm >= 0.0) it.distanceKm else Double.MAX_VALUE }
                        .thenByDescending { it.request.createdAt }
                )
                RequestsFeedResult(items = fallbackSorted, isFallbackAll = hasLocation && fallbackSorted.isNotEmpty())
            }
        } catch (e: Exception) {
            Log.e(tag, "Error in getRequestsNearDonor: ${e.message}", e)
            RequestsFeedResult(items = emptyList(), isFallbackAll = false)
        }
    }

    /**
     * Fallback for brand-new accounts before a user profile document exists:
     * returns all open, non-expired blood requests (excluding the user's own).
     */
    suspend fun getAllOpenRequests(excludeUid: String? = currentUserId): List<RequestWithDistance> {
        return try {
            val snapshot = db.collection("requests")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .get()
                .await()

            fun urgencyRank(urgency: String): Int = when {
                urgency.equals("Critical", ignoreCase = true) -> 0
                urgency.equals("Urgent", ignoreCase = true) -> 1
                else -> 2
            }

            snapshot.documents
                .asSequence()
                .mapNotNull { doc ->
                    runCatching { doc.toObject(BloodRequest::class.java)?.copy(requestId = doc.id) }.getOrNull()
                }
                .filter {
                    it.status.isEmpty() ||
                            it.status.equals(Constants.STATUS_PENDING, ignoreCase = true) ||
                            it.status.equals("Active", ignoreCase = true)
                }
                .filter { !isExpired(it) }
                .filter { excludeUid.isNullOrEmpty() || it.requesterId != excludeUid }
                .map { RequestWithDistance(request = it, distanceKm = -1.0) }
                .sortedWith(
                    compareBy<RequestWithDistance> { urgencyRank(it.request.urgency) }
                        .thenByDescending { it.request.createdAt }
                )
                .toList()
        } catch (e: Exception) {
            Log.e(tag, "Error in getAllOpenRequests: ${e.message}", e)
            emptyList()
        }
    }

    /**
     * Fetches the newest [limit] blood requests for local aggregate demand insights.
     */
    suspend fun getRecentRequests(limit: Long = 200L): Result<List<BloodRequest>> {
        return try {
            val snapshot = db.collection("requests")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .await()
            val list = snapshot.documents.mapNotNull { doc ->
                runCatching { doc.toObject(BloodRequest::class.java)?.copy(requestId = doc.id) }.getOrNull()
            }
            Result.success(list)
        } catch (e: Exception) {
            Log.e(tag, "Error in getRecentRequests: ${e.message}", e)
            Result.failure(e)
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

    suspend fun getRequestById(requestId: String): BloodRequest? {
        return try {
            if (requestId.isEmpty()) return null
            val doc = requestDoc(requestId).get().await()
            if (!doc.exists()) return null
            doc.toObject(BloodRequest::class.java)?.copy(requestId = doc.id)
        } catch (e: Exception) {
            Log.e(tag, "Error in getRequestById: ${e.message}", e)
            null
        }
    }

    // =====================================================
    // 5. ACCEPT FLOW (transaction) + PHONE REVEAL
    // =====================================================

    suspend fun acceptRequest(requestId: String): Result<Boolean> {
        val currentUser = auth.currentUser ?: return Result.failure(Exception("Not logged in"))
        val uid = currentUser.uid
        return try {
            // Refresh ID token so Firestore rules see the latest email_verified claim.
            currentUser.getIdToken(true).await()
            val reqRef = requestDoc(requestId)
            val donorRef = userDoc(uid)
            val donorPhoneRef = userContactDoc(uid)
            val donorContactCopyRef = donorContactDoc(requestId)

            db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                val donorSnap = tx.get(donorRef)
                val phoneSnap = tx.get(donorPhoneRef)

                fun fail(msg: String): Nothing =
                    throw FirebaseFirestoreException(msg, FirebaseFirestoreException.Code.FAILED_PRECONDITION)

                if (!reqSnap.exists()) fail("Request not found")
                val request = reqSnap.toObject(BloodRequest::class.java) ?: fail("Request unreadable")
                val donor = donorSnap.toObject(User::class.java) ?: fail("Profile not found, please complete your profile")

                if (request.status != Constants.STATUS_PENDING) fail("Already accepted by another donor")
                if (request.requesterId == uid) fail("You cannot accept your own request")
                if (!donor.isAvailable) fail("Turn on 'Available to donate' first")

                if (!CooldownUtils.isEligible(donor.lastDonationDate, donor.gender)) {
                    val nextMillis = CooldownUtils.getNextEligibleDate(donor.lastDonationDate, donor.gender)
                    val dateStr = if (nextMillis != null) dateFormatter.format(Date(nextMillis)) else "later"
                    fail("You are in your cooldown period until $dateStr")
                }

                tx.update(
                    reqRef, mapOf(
                        "status" to Constants.STATUS_ACCEPTED,
                        "acceptedBy" to uid,
                        "acceptedByName" to donor.fullName,
                        "acceptedAt" to System.currentTimeMillis()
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

    suspend fun getDonorPhone(requestId: String): String? = try {
        donorContactDoc(requestId).get().await().getString("phone")
    } catch (e: Exception) {
        Log.e(tag, "getDonorPhone failed: ${e.message}", e)
        null
    }

    suspend fun getRequesterPhone(requestId: String): String? = try {
        requesterContactDoc(requestId).get().await().getString("phone")
    } catch (e: Exception) {
        Log.e(tag, "getRequesterPhone failed: ${e.message}", e)
        null
    }

    // =====================================================
    // 6. CANCEL / COMPLETE
    // =====================================================

    suspend fun cancelRequest(requestId: String): Result<Boolean> {
        return try {
            requestDoc(requestId).update(
                mapOf(
                    "status" to Constants.STATUS_CANCELLED,
                    "cancelledAt" to System.currentTimeMillis()
                )
            ).await()
            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in cancelRequest: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Accepted donor withdraws from a request.
     * Resets status back to Pending, clears acceptedBy/acceptedByName/acceptedAt,
     * and deletes requests/{id}/private/donorContact in one transaction.
     */
    suspend fun withdrawFromRequest(requestId: String): Result<Boolean> {
        val uid = currentUserId ?: return Result.failure(Exception("Not logged in"))
        return try {
            val reqRef = requestDoc(requestId)
            val donorContactRef = donorContactDoc(requestId)

            db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)

                fun fail(msg: String): Nothing =
                    throw FirebaseFirestoreException(msg, FirebaseFirestoreException.Code.FAILED_PRECONDITION)

                if (!reqSnap.exists()) fail("Request not found")
                val request = reqSnap.toObject(BloodRequest::class.java) ?: fail("Request unreadable")

                if (request.status != Constants.STATUS_ACCEPTED) {
                    fail("This request is no longer accepted")
                }
                if (request.acceptedBy != uid) {
                    fail("Only the donor who accepted can withdraw")
                }

                tx.update(
                    reqRef,
                    mapOf(
                        "status" to Constants.STATUS_PENDING,
                        "acceptedBy" to "",
                        "acceptedByName" to "",
                        "acceptedAt" to 0L
                    )
                )
                tx.delete(donorContactRef)
                null
            }.await()

            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in withdrawFromRequest: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Step 1 of two-sided confirmation: accepted donor reports "I have donated".
     * Moves request from Accepted -> Donated. Cooldown and badges do not start yet.
     */
    suspend fun reportDonation(requestId: String): Result<Boolean> {
        val uid = currentUserId ?: return Result.failure(Exception("Not logged in"))
        return try {
            val reqRef = requestDoc(requestId)
            db.runTransaction { tx ->
                val snap = tx.get(reqRef)
                fun fail(msg: String): Nothing =
                    throw FirebaseFirestoreException(msg, FirebaseFirestoreException.Code.FAILED_PRECONDITION)

                if (!snap.exists()) fail("Request not found")
                val request = snap.toObject(BloodRequest::class.java) ?: fail("Request unreadable")
                if (request.status != Constants.STATUS_ACCEPTED) fail("Request is not in Accepted state")
                if (request.acceptedBy != uid) fail("Only the accepted donor can report donation")

                tx.update(
                    reqRef,
                    mapOf(
                        "status" to Constants.STATUS_DONATED,
                        "donatedAt" to System.currentTimeMillis()
                    )
                )
                null
            }.await()
            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in reportDonation: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Step 2a of two-sided confirmation: requester confirms the donation happened.
     * Moves request from Donated -> Fulfilled.
     */
    suspend fun confirmDonation(requestId: String): Result<Boolean> {
        val uid = currentUserId ?: return Result.failure(Exception("Not logged in"))
        return try {
            val reqRef = requestDoc(requestId)
            db.runTransaction { tx ->
                val snap = tx.get(reqRef)
                fun fail(msg: String): Nothing =
                    throw FirebaseFirestoreException(msg, FirebaseFirestoreException.Code.FAILED_PRECONDITION)

                if (!snap.exists()) fail("Request not found")
                val request = snap.toObject(BloodRequest::class.java) ?: fail("Request unreadable")
                if (request.status != Constants.STATUS_DONATED) fail("Request is not awaiting confirmation")
                if (request.requesterId != uid) fail("Only the requester can confirm this donation")

                tx.update(
                    reqRef,
                    mapOf(
                        "status" to Constants.STATUS_FULFILLED,
                        "fulfilledAt" to System.currentTimeMillis()
                    )
                )
                null
            }.await()
            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in confirmDonation: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Step 2b: requester disputes the donation ("This donation did not happen").
     * Moves request from Donated -> Accepted and resets donatedAt = 0.
     */
    suspend fun disputeDonation(requestId: String): Result<Boolean> {
        val uid = currentUserId ?: return Result.failure(Exception("Not logged in"))
        return try {
            val reqRef = requestDoc(requestId)
            db.runTransaction { tx ->
                val snap = tx.get(reqRef)
                fun fail(msg: String): Nothing =
                    throw FirebaseFirestoreException(msg, FirebaseFirestoreException.Code.FAILED_PRECONDITION)

                if (!snap.exists()) fail("Request not found")
                val request = snap.toObject(BloodRequest::class.java) ?: fail("Request unreadable")
                if (request.status != Constants.STATUS_DONATED) fail("Request is not awaiting confirmation")
                if (request.requesterId != uid) fail("Only the requester can dispute this donation")

                tx.update(
                    reqRef,
                    mapOf(
                        "status" to Constants.STATUS_ACCEPTED,
                        "donatedAt" to 0L
                    )
                )
                null
            }.await()
            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in disputeDonation: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Fallback confirmation: if > 72 hours passed since donatedAt and the requester
     * never responded, the accepted donor can finalize Donated -> Fulfilled (selfConfirmed = true).
     */
    suspend fun selfConfirmDonation(requestId: String): Result<Boolean> {
        val uid = currentUserId ?: return Result.failure(Exception("Not logged in"))
        return try {
            val reqRef = requestDoc(requestId)
            val now = System.currentTimeMillis()
            db.runTransaction { tx ->
                val snap = tx.get(reqRef)
                fun fail(msg: String): Nothing =
                    throw FirebaseFirestoreException(msg, FirebaseFirestoreException.Code.FAILED_PRECONDITION)

                if (!snap.exists()) fail("Request not found")
                val request = snap.toObject(BloodRequest::class.java) ?: fail("Request unreadable")
                if (request.status != Constants.STATUS_DONATED) fail("Request is not awaiting confirmation")
                if (request.acceptedBy != uid) fail("Only the accepted donor can finalize")
                if (!DonationTimelineUtils.canSelfConfirm(request.donatedAt, now)) {
                    val hrs = DonationTimelineUtils.hoursUntilSelfConfirm(request.donatedAt, now)
                    fail("You can finalize in $hrs hours")
                }

                tx.update(
                    reqRef,
                    mapOf(
                        "status" to Constants.STATUS_FULFILLED,
                        "fulfilledAt" to now,
                        "selfConfirmed" to true
                    )
                )
                null
            }.await()
            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in selfConfirmDonation: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Syncs confirmed Fulfilled donations into `donations/{requestId}` and updates
     * the donor's `totalDonations`, `lastDonationDate`, and `lastDonationRequestId`.
     * Uses `donations/{requestId}` as document ID so a donation can never be counted twice.
     */
    suspend fun syncConfirmedDonations(): Result<Int> {
        val currentUser = auth.currentUser ?: return Result.failure(Exception("Not logged in"))
        val uid = currentUser.uid
        return try {
            currentUser.getIdToken(true).await()
            val fulfilledSnap = db.collection("requests")
                .whereEqualTo("acceptedBy", uid)
                .whereEqualTo("status", Constants.STATUS_FULFILLED)
                .get()
                .await()

            if (fulfilledSnap.isEmpty) return Result.success(0)

            // Query existing donations by donorId instead of get() on potentially non-existent docs,
            // because Firestore rules reject single-doc get() when resource == null.
            val existingIds = db.collection("donations")
                .whereEqualTo("donorId", uid)
                .get()
                .await()
                .documents
                .mapTo(mutableSetOf()) { it.id }

            val userSnap = userDoc(uid).get().await()
            var latestRecordedDate = userSnap.getLong("lastDonationDate") ?: 0L
            val now = System.currentTimeMillis()
            var syncedCount = 0

            for (doc in fulfilledSnap.documents) {
                val req = runCatching {
                    doc.toObject(BloodRequest::class.java)?.copy(requestId = doc.id)
                }.getOrNull() ?: continue

                if (req.requestId in existingIds) continue
                val donationRef = db.collection("donations").document(req.requestId)

                val rawDate = when {
                    req.donatedAt > 0L -> req.donatedAt
                    req.fulfilledAt > 0L -> req.fulfilledAt
                    else -> now
                }
                val cappedDate = rawDate.coerceAtMost(now)
                val safeLastDate = maxOf(latestRecordedDate, cappedDate)

                val batch = db.batch()
                batch.set(
                    donationRef,
                    mapOf(
                        "donorId" to uid,
                        "requestId" to req.requestId,
                        "hospitalName" to req.hospitalName,
                        "patientName" to req.patientName,
                        "date" to cappedDate,
                        "selfConfirmed" to req.selfConfirmed
                    )
                )
                batch.set(
                    userDoc(uid),
                    mapOf(
                        "totalDonations" to FieldValue.increment(1),
                        "lastDonationDate" to safeLastDate,
                        "lastDonationRequestId" to req.requestId
                    ),
                    SetOptions.merge()
                )
                batch.commit().await()
                latestRecordedDate = safeLastDate
                syncedCount++
            }

            Result.success(syncedCount)
        } catch (e: Exception) {
            Log.e(tag, "Error in syncConfirmedDonations: ${e.message}", e)
            Result.failure(e)
        }
    }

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
            Log.e(tag, "Error in getMyDonations: ${e.message}", e)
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
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "reason" to reason,
                    "note" to note,
                    "status" to "Open",
                    "reviewedAt" to 0L,
                    "reviewedBy" to "",
                    "createdAt" to System.currentTimeMillis()
                )
            ).await()
            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in report: ${e.message}", e)
            Result.failure(e)
        }
    }

    /** Returns true only if `admins/{currentUid}` exists in Firestore. */
    suspend fun isCurrentUserAdmin(): Boolean {
        val uid = currentUserId ?: return false
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (e: Exception) {
            Log.e(tag, "isCurrentUserAdmin check failed: ${e.message}", e)
            false
        }
    }

    suspend fun getReports(): Result<List<Report>> {
        return try {
            val snap = db.collection("reports")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()
            val list = snap.documents.mapNotNull { doc ->
                runCatching {
                    doc.toObject(Report::class.java)?.copy(reportId = doc.id)
                }.getOrNull()
            }
            Result.success(list)
        } catch (e: Exception) {
            Log.e(tag, "Error in getReports: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun markReportReviewed(reportId: String): Result<Boolean> {
        val uid = currentUserId ?: return Result.failure(Exception("Not logged in"))
        return try {
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to "Reviewed",
                    "reviewedAt" to System.currentTimeMillis(),
                    "reviewedBy" to uid
                )
            ).await()
            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in markReportReviewed: ${e.message}", e)
            Result.failure(e)
        }
    }

    // =====================================================
    // 8. ACCOUNT DELETION
    // =====================================================

    /**
     * Permanently deletes the current user's account after re-authenticating with their password.
     * Order: re-auth -> cancel own open requests -> withdraw from accepted requests ->
     * delete own donations -> delete private/contact & public profile -> delete Firebase Auth user.
     */
    suspend fun deleteAccount(password: String): Result<Boolean> {
        val user = auth.currentUser ?: return Result.failure(Exception("Not logged in"))
        val uid = user.uid
        val email = user.email ?: return Result.failure(Exception("No email linked to this account"))
        return try {
            // 1. Re-authenticate so Firebase Auth allows account deletion
            val credential = EmailAuthProvider.getCredential(email, password)
            user.reauthenticate(credential).await()

            // 2. Cancel any open requests created by this user
            val ownRequests = db.collection("requests")
                .whereEqualTo("requesterId", uid)
                .get()
                .await()
            for (doc in ownRequests.documents) {
                val status = doc.getString("status") ?: ""
                if (status == Constants.STATUS_PENDING ||
                    status == Constants.STATUS_ACCEPTED
                ) {
                    doc.reference.update(
                        mapOf(
                            "status" to Constants.STATUS_CANCELLED,
                            "cancelledAt" to System.currentTimeMillis()
                        )
                    ).await()
                }
            }

            // 3. Withdraw from any requests this user accepted
            val acceptedRequests = db.collection("requests")
                .whereEqualTo("acceptedBy", uid)
                .whereEqualTo("status", Constants.STATUS_ACCEPTED)
                .get()
                .await()
            for (doc in acceptedRequests.documents) {
                withdrawFromRequest(doc.id).getOrThrow()
            }

            // 4. Delete this user's donation history records
            val donations = db.collection("donations")
                .whereEqualTo("donorId", uid)
                .get()
                .await()
            for (doc in donations.documents) {
                doc.reference.delete().await()
            }

            // 5. Delete private contact sub-document and public user profile in one batch
            val batch = db.batch()
            batch.delete(userContactDoc(uid))
            batch.delete(userDoc(uid))
            batch.commit().await()

            // 6. Delete the Firebase Auth user
            user.delete().await()
            Result.success(true)
        } catch (e: Exception) {
            Log.e(tag, "Error in deleteAccount: ${e.message}", e)
            Result.failure(e)
        }
    }
}
