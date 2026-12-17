package com.example.lifelink.ui.requests

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.format.DateUtils
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.lifelink.R
import com.example.lifelink.databinding.FragmentRequestDetailBinding
import com.example.lifelink.location.GeoUtils
import com.example.lifelink.model.BloodRequest
import com.example.lifelink.utils.CertificateHelper
import com.example.lifelink.utils.Constants
import com.example.lifelink.utils.CooldownUtils
import com.example.lifelink.utils.DonationTimelineUtils
import com.example.lifelink.utils.NetworkUtils
import com.example.lifelink.utils.TimelineStepState
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RequestDetailFragment : Fragment() {

    private var _binding: FragmentRequestDetailBinding? = null
    private val binding get() = _binding!!

    private val viewModel: RequestsViewModel by viewModels()
    private val dateFormatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private var requestId: String = ""
    private var wasPreviouslyAccepted: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRequestDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requestId = arguments?.getString("requestId") ?: ""

        binding.btnAcceptRequest.setOnClickListener {
            if (!ensureEmailVerified() || !ensureOnline()) return@setOnClickListener
            if (requestId.isNotEmpty()) {
                viewModel.acceptRequest(requestId)
            }
        }

        binding.btnCompleteDonation.setOnClickListener {
            if (!ensureEmailVerified() || !ensureOnline()) return@setOnClickListener
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.report_donation_dialog_title)
                .setMessage(R.string.report_donation_dialog_message)
                .setPositiveButton(R.string.ok) { _, _ ->
                    if (ensureOnline() && requestId.isNotEmpty()) {
                        viewModel.reportDonation(requestId)
                    }
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }

        binding.btnConfirmDonation.setOnClickListener {
            if (!ensureEmailVerified() || !ensureOnline()) return@setOnClickListener
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.confirm_donation_dialog_title)
                .setMessage(R.string.confirm_donation_dialog_message)
                .setPositiveButton(R.string.btn_yes_confirm) { _, _ ->
                    if (ensureOnline() && requestId.isNotEmpty()) {
                        viewModel.confirmDonation(requestId)
                    }
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }

        binding.btnDisputeDonation.setOnClickListener {
            if (!ensureEmailVerified() || !ensureOnline()) return@setOnClickListener
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dispute_donation_dialog_title)
                .setMessage(R.string.dispute_donation_dialog_message)
                .setPositiveButton(R.string.btn_no_did_not_happen) { _, _ ->
                    if (ensureOnline() && requestId.isNotEmpty()) {
                        viewModel.disputeDonation(requestId)
                    }
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }

        binding.btnSelfConfirmDonation.setOnClickListener {
            if (!ensureEmailVerified() || !ensureOnline()) return@setOnClickListener
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.self_confirm_dialog_title)
                .setMessage(R.string.self_confirm_dialog_message)
                .setPositiveButton(R.string.btn_self_confirm_donation) { _, _ ->
                    if (ensureOnline() && requestId.isNotEmpty()) {
                        viewModel.selfConfirmDonation(requestId)
                    }
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }

        binding.btnWithdraw.setOnClickListener {
            if (!ensureEmailVerified() || !ensureOnline()) return@setOnClickListener
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Withdraw from Request?")
                .setMessage("The requester will be told you can no longer donate and the request goes back to the list.")
                .setPositiveButton("Withdraw") { _, _ ->
                    if (ensureOnline() && requestId.isNotEmpty()) {
                        viewModel.withdrawFromRequest(requestId)
                    }
                }
                .setNegativeButton("Keep", null)
                .show()
        }

        binding.btnShareRequest.setOnClickListener {
            viewModel.selectedRequest.value?.let { req ->
                shareRequestText(req)
            }
        }

        binding.btnShareCertificate.setOnClickListener {
            val req = viewModel.selectedRequest.value ?: return@setOnClickListener
            val donorName = viewModel.currentUser.value?.fullName.orEmpty()
                .ifEmpty { req.acceptedByName }
            val dateMillis = req.donatedAt.takeIf { it > 0L } ?: req.fulfilledAt
            CertificateHelper.shareCertificate(
                requireContext(),
                donorName = donorName,
                hospitalName = req.hospitalName,
                donationDateMillis = dateMillis
            )
        }

        binding.btnCancelRequest.setOnClickListener {
            if (!ensureOnline()) return@setOnClickListener
            if (requestId.isNotEmpty()) {
                viewModel.cancelRequest(requestId)
            }
        }

        binding.btnViewMap.setOnClickListener {
            viewModel.selectedRequest.value?.let { req ->
                openHospitalDirections(req)
            }
        }

        binding.btnReport.setOnClickListener {
            if (!ensureEmailVerified() || !ensureOnline()) return@setOnClickListener
            showReportDialog()
        }

        observeViewModel()

        if (requestId.isNotEmpty()) {
            viewModel.loadRequestDetail(requestId)
        } else {
            binding.tvEmpty.visibility = View.VISIBLE
            binding.cardRequest.visibility = View.GONE
        }
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
            binding.btnCompleteDonation.isEnabled = !loading
            binding.btnWithdraw.isEnabled = !loading
            binding.btnCancelRequest.isEnabled = !loading
            binding.btnReport.isEnabled = !loading
            binding.btnConfirmDonation.isEnabled = !loading
            binding.btnDisputeDonation.isEnabled = !loading
            binding.btnSelfConfirmDonation.isEnabled = !loading
            if (loading) {
                binding.btnAcceptRequest.isEnabled = false
            } else {
                val user = viewModel.currentUser.value
                val inCooldown = user != null && !CooldownUtils.isEligible(user.lastDonationDate, user.gender)
                binding.btnAcceptRequest.isEnabled = !inCooldown
            }
        }

        viewModel.selectedRequest.observe(viewLifecycleOwner) { req ->
            if (req == null) {
                binding.cardRequest.visibility = View.GONE
                binding.tvEmpty.visibility = View.VISIBLE
            } else {
                binding.cardRequest.visibility = View.VISIBLE
                binding.tvEmpty.visibility = View.GONE
                bindRequest(req, viewModel.revealedPhone.value)
            }
        }

        viewModel.currentUser.observe(viewLifecycleOwner) {
            viewModel.selectedRequest.value?.let { req ->
                bindRequest(req, viewModel.revealedPhone.value)
            }
        }

        viewModel.revealedPhone.observe(viewLifecycleOwner) { phone ->
            viewModel.selectedRequest.value?.let { req ->
                bindRequest(req, phone)
            }
        }

        viewModel.actionResult.observe(viewLifecycleOwner) { result ->
            result ?: return@observe
            result.onSuccess { msg ->
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(
                    requireContext(),
                    err.message ?: "Action failed",
                    Toast.LENGTH_LONG
                ).show()
            }
            viewModel.clearActionResult()
        }

        viewModel.withdrewEvent.observe(viewLifecycleOwner) { withdrew ->
            if (withdrew) {
                binding.layoutContactReveal.visibility = View.GONE
                viewModel.clearWithdrewEvent()
                findNavController().navigateUp()
            }
        }

        viewModel.newlyEarnedBadge.observe(viewLifecycleOwner) { badge ->
            badge ?: return@observe
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.badge_congrats_title)
                .setMessage(getString(R.string.badge_congrats_message, badge.title))
                .setPositiveButton(R.string.ok, null)
                .show()
            viewModel.clearNewlyEarnedBadge()
        }
    }

    private fun bindRequest(req: BloodRequest, phone: String?) {
        val currentUid = viewModel.currentUserId ?: ""
        val currentUser = viewModel.currentUser.value
        val isRequester = req.requesterId == currentUid
        val isAcceptedDonor = req.acceptedBy == currentUid && currentUid.isNotEmpty()
        val effectiveStatus = req.status.ifEmpty { Constants.STATUS_PENDING }
        val isOpen = effectiveStatus.equals(Constants.STATUS_PENDING, ignoreCase = true) ||
                effectiveStatus.equals("Active", ignoreCase = true)

        binding.tvBloodGroup.text = req.bloodGroup
        binding.tvPatientName.text = req.patientName

        val timeAgo = DateUtils.getRelativeTimeSpanString(
            req.createdAt,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS
        )
        binding.tvUnitsAndTime.text = "${req.unitsNeeded} unit${if (req.unitsNeeded > 1) "s" else ""} • $timeAgo"

        // Urgency badge
        binding.tvUrgency.text = req.urgency
        binding.tvUrgency.setBackgroundResource(R.drawable.bg_urgency_tag)
        when {
            req.urgency.equals("Critical", ignoreCase = true) -> {
                binding.tvUrgency.setTextColor(ContextCompat.getColor(requireContext(), R.color.urgency_critical_red))
                ViewCompat.setBackgroundTintList(binding.tvUrgency, ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.urgency_critical_bg)))
            }
            req.urgency.equals("Urgent", ignoreCase = true) -> {
                binding.tvUrgency.setTextColor(ContextCompat.getColor(requireContext(), R.color.urgency_urgent_orange))
                ViewCompat.setBackgroundTintList(binding.tvUrgency, ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.urgency_urgent_bg)))
            }
            else -> {
                binding.tvUrgency.setTextColor(ContextCompat.getColor(requireContext(), R.color.urgency_normal_green))
                ViewCompat.setBackgroundTintList(binding.tvUrgency, ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.urgency_normal_bg)))
            }
        }

        // Status badge
        binding.tvStatus.text = effectiveStatus
        binding.tvStatus.setBackgroundResource(R.drawable.bg_urgency_tag)
        when (effectiveStatus) {
            Constants.STATUS_ACCEPTED -> {
                binding.tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.urgency_urgent_orange))
                ViewCompat.setBackgroundTintList(binding.tvStatus, ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.urgency_urgent_bg)))
            }
            Constants.STATUS_DONATED -> {
                binding.tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.secondary_slate))
                ViewCompat.setBackgroundTintList(binding.tvStatus, ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.secondary_container)))
            }
            Constants.STATUS_FULFILLED -> {
                binding.tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.urgency_normal_green))
                ViewCompat.setBackgroundTintList(binding.tvStatus, ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.urgency_normal_bg)))
            }
            Constants.STATUS_CANCELLED -> {
                binding.tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_unavailable_grey))
                ViewCompat.setBackgroundTintList(binding.tvStatus, ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.urgency_critical_bg)))
            }
            else -> {
                binding.tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary_red))
                ViewCompat.setBackgroundTintList(binding.tvStatus, ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.primary_container_pink)))
            }
        }

        val locationParts = listOf(req.hospitalName, req.hospitalArea, req.hospitalCity).filter { it.isNotEmpty() }
        binding.tvHospital.text = locationParts.joinToString(", ")

        // Distance from user's saved location
        val userHasCoords = currentUser != null && (currentUser.latitude != 0.0 || currentUser.longitude != 0.0)
        val reqHasCoords = req.hospitalLatitude != 0.0 || req.hospitalLongitude != 0.0
        if (userHasCoords && reqHasCoords && currentUser != null) {
            val km = GeoUtils.distanceKm(
                currentUser.latitude, currentUser.longitude,
                req.hospitalLatitude, req.hospitalLongitude
            )
            binding.tvDistanceFromUser.visibility = View.VISIBLE
            binding.tvDistanceFromUser.text = "${GeoUtils.formatDistance(km)} from your saved location"
        } else {
            binding.tvDistanceFromUser.visibility = View.GONE
        }

        binding.tvRequesterName.text = req.requesterName.ifEmpty { "User" }
        binding.tvNotes.text = req.notes.ifEmpty { "None" }

        // Cooldown check for Accept button
        val inCooldown = currentUser != null && !CooldownUtils.isEligible(currentUser.lastDonationDate, currentUser.gender)
        if (!isRequester && isOpen && inCooldown && currentUser != null) {
            val nextMillis = CooldownUtils.getNextEligibleDate(currentUser.lastDonationDate, currentUser.gender)
            val dateStr = if (nextMillis != null) dateFormatter.format(Date(nextMillis)) else ""
            val daysLeft = CooldownUtils.daysRemaining(currentUser.lastDonationDate, currentUser.gender)
            binding.cardCooldownBanner.visibility = View.VISIBLE
            binding.tvCooldownBanner.text = "You can donate again on $dateStr ($daysLeft days left)"
        } else {
            binding.cardCooldownBanner.visibility = View.GONE
        }

        binding.btnAcceptRequest.visibility = if (!isRequester && isOpen) View.VISIBLE else View.GONE
        binding.btnAcceptRequest.isEnabled = !inCooldown

        val showAcceptedDonorActions = isAcceptedDonor && effectiveStatus == Constants.STATUS_ACCEPTED
        binding.btnCompleteDonation.visibility = if (showAcceptedDonorActions) View.VISIBLE else View.GONE
        binding.btnWithdraw.visibility = if (showAcceptedDonorActions) View.VISIBLE else View.GONE

        // Two-sided Donated confirmation UI
        val isDonatedState = effectiveStatus == Constants.STATUS_DONATED
        if (isDonatedState && isAcceptedDonor) {
            binding.cardDonatedDonorNotice.visibility = View.VISIBLE
            binding.tvWaitingForConfirmation.text = getString(
                R.string.donation_waiting_confirmation,
                req.requesterName.ifEmpty { "the requester" }
            )
            val now = System.currentTimeMillis()
            if (DonationTimelineUtils.canSelfConfirm(req.donatedAt, now)) {
                binding.tvSelfConfirmCountdown.visibility = View.GONE
                binding.btnSelfConfirmDonation.visibility = View.VISIBLE
            } else {
                val hoursLeft = DonationTimelineUtils.hoursUntilSelfConfirm(req.donatedAt, now)
                binding.tvSelfConfirmCountdown.visibility = View.VISIBLE
                binding.tvSelfConfirmCountdown.text = getString(R.string.donation_finalize_countdown, hoursLeft)
                binding.btnSelfConfirmDonation.visibility = View.GONE
            }
        } else {
            binding.cardDonatedDonorNotice.visibility = View.GONE
        }

        if (isDonatedState && isRequester) {
            binding.cardRequesterConfirm.visibility = View.VISIBLE
            binding.tvRequesterConfirmQuestion.text = getString(
                R.string.requester_confirm_question,
                req.acceptedByName.ifEmpty { "The donor" }
            )
        } else {
            binding.cardRequesterConfirm.visibility = View.GONE
        }

        binding.btnShareRequest.visibility = if (isRequester) View.VISIBLE else View.GONE
        binding.btnShareCertificate.visibility =
            if (isAcceptedDonor && effectiveStatus == Constants.STATUS_FULFILLED) View.VISIBLE else View.GONE

        if (effectiveStatus == Constants.STATUS_ACCEPTED) {
            wasPreviouslyAccepted = true
        }
        binding.cardDonorWithdrew.visibility =
            if (isRequester && isOpen && wasPreviouslyAccepted && req.acceptedByName.isEmpty()) View.VISIBLE else View.GONE

        binding.btnCancelRequest.visibility =
            if (isRequester && (isOpen || effectiveStatus == Constants.STATUS_ACCEPTED)) View.VISIBLE else View.GONE

        val showContact = (effectiveStatus == Constants.STATUS_ACCEPTED || isDonatedState) &&
                (isRequester || isAcceptedDonor) &&
                !phone.isNullOrEmpty()
        if (showContact) {
            binding.layoutContactReveal.visibility = View.VISIBLE
            if (isRequester) {
                binding.tvContactTitle.text = "Accepted by ${req.acceptedByName.ifEmpty { "Donor" }}"
                binding.tvContactPerson.text = "Donor Phone: $phone"
                binding.btnCall.text = "Call Donor"
            } else {
                binding.tvContactTitle.text = "Requester Contact Unlocked"
                binding.tvContactPerson.text = "Requester Phone: $phone"
                binding.btnCall.text = "Call Requester"
            }
            binding.btnCall.setOnClickListener {
                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                startActivity(dialIntent)
            }
        } else {
            binding.layoutContactReveal.visibility = View.GONE
        }

        renderTimeline(req)
    }

    private fun renderTimeline(req: BloodRequest) {
        val container = binding.layoutTimelineSteps
        container.removeAllViews()
        val ctx = requireContext()
        val density = resources.displayMetrics.density
        val steps = DonationTimelineUtils.buildTimelineSteps(req)
        val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

        steps.forEachIndexed { index, step ->
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.TOP
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            // Left indicator column: dot + vertical line
            val indicatorCol = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    (20 * density).toInt(),
                    LinearLayout.LayoutParams.MATCH_PARENT
                )
            }

            val dotColor = when (step.state) {
                TimelineStepState.COMPLETED -> ContextCompat.getColor(ctx, R.color.status_available_green)
                TimelineStepState.CURRENT -> ContextCompat.getColor(ctx, R.color.primary_red)
                TimelineStepState.CANCELLED -> ContextCompat.getColor(ctx, R.color.urgency_critical_red)
                TimelineStepState.FUTURE -> ContextCompat.getColor(ctx, R.color.outline_grey)
            }

            val dot = View(ctx).apply {
                val size = (12 * density).toInt()
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    topMargin = (4 * density).toInt()
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(dotColor)
                }
            }
            indicatorCol.addView(dot)

            if (index < steps.lastIndex) {
                val line = View(ctx).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        (2 * density).toInt(),
                        (28 * density).toInt()
                    ).apply {
                        topMargin = (2 * density).toInt()
                    }
                    setBackgroundColor(dotColor)
                    alpha = if (step.state == TimelineStepState.FUTURE) 0.4f else 0.7f
                }
                indicatorCol.addView(line)
            }

            // Right text column: title + date/time + optional note
            val textCol = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply {
                    marginStart = (10 * density).toInt()
                    bottomMargin = if (index < steps.lastIndex) (10 * density).toInt() else 0
                }
            }

            val onSurface = MaterialColors.getColor(
                ctx,
                com.google.android.material.R.attr.colorOnSurface,
                ContextCompat.getColor(ctx, R.color.on_surface_dark)
            )
            val onSurfaceVariant = MaterialColors.getColor(
                ctx,
                com.google.android.material.R.attr.colorOnSurfaceVariant,
                ContextCompat.getColor(ctx, R.color.on_surface_variant_grey)
            )

            val titleTv = TextView(ctx).apply {
                text = if (step.note.isNotEmpty()) "${step.title} (${step.note})" else step.title
                textSize = 14f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(
                    when (step.state) {
                        TimelineStepState.FUTURE -> onSurfaceVariant
                        TimelineStepState.CANCELLED -> ContextCompat.getColor(ctx, R.color.urgency_critical_red)
                        else -> onSurface
                    }
                )
                if (step.state == TimelineStepState.FUTURE) alpha = 0.6f
            }
            textCol.addView(titleTv)

            val dateText = if (step.timestamp > 0L) {
                dateTimeFormat.format(Date(step.timestamp))
            } else if (step.state == TimelineStepState.FUTURE) {
                "Pending"
            } else {
                ""
            }
            if (dateText.isNotEmpty()) {
                val dateTv = TextView(ctx).apply {
                    text = dateText
                    textSize = 12f
                    setTextColor(onSurfaceVariant)
                    if (step.state == TimelineStepState.FUTURE) alpha = 0.6f
                }
                textCol.addView(dateTv)
            }

            row.addView(indicatorCol)
            row.addView(textCol)
            container.addView(row)
        }
    }

    private fun ensureOnline(): Boolean {
        if (NetworkUtils.isOnline(requireContext())) return true
        Toast.makeText(
            requireContext(),
            getString(R.string.error_no_internet_action),
            Toast.LENGTH_LONG
        ).show()
        return false
    }

    private fun ensureEmailVerified(): Boolean {
        if (FirebaseAuth.getInstance().currentUser?.isEmailVerified == true) return true
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.verify_email_title)
            .setMessage(R.string.verify_required_message)
            .setPositiveButton(R.string.verify_now) { _, _ ->
                findNavController().navigate(R.id.action_global_verifyEmailFragment)
            }
            .setNegativeButton(R.string.ok, null)
            .show()
        return false
    }

    private fun shareRequestText(req: BloodRequest) {
        val message = getString(
            R.string.share_request_template,
            req.bloodGroup,
            req.unitsNeeded,
            req.urgency,
            req.hospitalName,
            req.hospitalCity
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        try {
            startActivity(Intent.createChooser(sendIntent, "Share blood request"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(requireContext(), "No app available to share this request.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openHospitalDirections(req: BloodRequest) {
        val hasCoords = req.hospitalLatitude != 0.0 || req.hospitalLongitude != 0.0
        if (hasCoords) {
            val label = Uri.encode(req.hospitalName.ifEmpty { "Hospital" })
            val geoUri = Uri.parse("geo:${req.hospitalLatitude},${req.hospitalLongitude}?q=${req.hospitalLatitude},${req.hospitalLongitude}($label)")
            val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
            if (mapIntent.resolveActivity(requireContext().packageManager) != null) {
                startActivity(mapIntent)
            } else {
                val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${req.hospitalLatitude},${req.hospitalLongitude}")
                startActivity(Intent(Intent.ACTION_VIEW, webUri))
            }
        } else {
            val query = Uri.encode("${req.hospitalName}, ${req.hospitalCity}")
            val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$query")
            startActivity(Intent(Intent.ACTION_VIEW, webUri))
        }
    }

    private fun showReportDialog() {
        val reasons = arrayOf("Fake request", "Fake user", "Misuse", "Other")
        var selectedReason = reasons[0]

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Report Blood Request")
            .setSingleChoiceItems(reasons, 0) { _, which ->
                selectedReason = reasons[which]
            }
            .setPositiveButton("Submit") { _, _ ->
                if (requestId.isNotEmpty()) {
                    viewModel.reportRequest(requestId, selectedReason)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
