package com.example.lifelink.ui.requests

import android.content.res.ColorStateList
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.lifelink.R
import com.example.lifelink.databinding.ItemBloodRequestBinding
import com.example.lifelink.location.GeoUtils
import com.example.lifelink.model.BloodRequest
import com.example.lifelink.repository.RequestWithDistance
import com.example.lifelink.utils.Constants

class BloodRequestsAdapter(
    private var items: List<RequestWithDistance>,
    private val showStatusChip: Boolean = false,
    private val showDistance: Boolean = false,
    private val onRequestClicked: (BloodRequest) -> Unit
) : RecyclerView.Adapter<BloodRequestsAdapter.RequestViewHolder>() {

    class RequestViewHolder(val binding: ItemBloodRequestBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RequestViewHolder {
        val binding = ItemBloodRequestBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return RequestViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RequestViewHolder, position: Int) {
        val item = items[position]
        val request = item.request
        val context = holder.itemView.context

        with(holder.binding) {
            tvBloodGroupBadge.text = request.bloodGroup
            tvPatientName.text = request.patientName

            val areaPrefix = if (request.hospitalArea.isNotEmpty()) "${request.hospitalArea}, " else ""
            tvHospitalInfo.text = "${request.hospitalName}, $areaPrefix${request.hospitalCity}"
            tvUnitsNeeded.text = "${request.unitsNeeded} unit${if (request.unitsNeeded > 1) "s" else ""}"

            if (showDistance && item.distanceKm >= 0.0) {
                tvDistance.visibility = View.VISIBLE
                tvDistance.text = "${GeoUtils.formatDistance(item.distanceKm)} away"
            } else {
                tvDistance.visibility = View.GONE
            }

            tvTimePosted.text = DateUtils.getRelativeTimeSpanString(
                request.createdAt,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS
            )

            tvUrgency.text = request.urgency
            tvUrgency.setBackgroundResource(R.drawable.bg_urgency_tag)
            when {
                request.urgency.equals("Critical", ignoreCase = true) -> {
                    tvUrgency.setTextColor(ContextCompat.getColor(context, R.color.urgency_critical_red))
                    ViewCompat.setBackgroundTintList(tvUrgency, ColorStateList.valueOf(ContextCompat.getColor(context, R.color.urgency_critical_bg)))
                }
                request.urgency.equals("Urgent", ignoreCase = true) -> {
                    tvUrgency.setTextColor(ContextCompat.getColor(context, R.color.urgency_urgent_orange))
                    ViewCompat.setBackgroundTintList(tvUrgency, ColorStateList.valueOf(ContextCompat.getColor(context, R.color.urgency_urgent_bg)))
                }
                else -> {
                    tvUrgency.setTextColor(ContextCompat.getColor(context, R.color.urgency_normal_green))
                    ViewCompat.setBackgroundTintList(tvUrgency, ColorStateList.valueOf(ContextCompat.getColor(context, R.color.urgency_normal_bg)))
                }
            }

            if (showStatusChip) {
                tvStatusChip.visibility = View.VISIBLE
                tvStatusChip.setBackgroundResource(R.drawable.bg_urgency_tag)
                tvStatusChip.text = request.status.ifEmpty { Constants.STATUS_PENDING }
                when (request.status) {
                    Constants.STATUS_ACCEPTED -> {
                        tvStatusChip.setTextColor(ContextCompat.getColor(context, R.color.urgency_urgent_orange))
                        ViewCompat.setBackgroundTintList(tvStatusChip, ColorStateList.valueOf(ContextCompat.getColor(context, R.color.urgency_urgent_bg)))
                    }
                    Constants.STATUS_DONATED -> {
                        tvStatusChip.setTextColor(ContextCompat.getColor(context, R.color.secondary_slate))
                        ViewCompat.setBackgroundTintList(tvStatusChip, ColorStateList.valueOf(ContextCompat.getColor(context, R.color.secondary_container)))
                    }
                    Constants.STATUS_FULFILLED -> {
                        tvStatusChip.setTextColor(ContextCompat.getColor(context, R.color.urgency_normal_green))
                        ViewCompat.setBackgroundTintList(tvStatusChip, ColorStateList.valueOf(ContextCompat.getColor(context, R.color.urgency_normal_bg)))
                    }
                    Constants.STATUS_CANCELLED -> {
                        tvStatusChip.setTextColor(ContextCompat.getColor(context, R.color.status_unavailable_grey))
                        ViewCompat.setBackgroundTintList(tvStatusChip, ColorStateList.valueOf(ContextCompat.getColor(context, R.color.urgency_critical_bg)))
                    }
                    else -> {
                        tvStatusChip.setTextColor(ContextCompat.getColor(context, R.color.primary_red))
                        ViewCompat.setBackgroundTintList(tvStatusChip, ColorStateList.valueOf(ContextCompat.getColor(context, R.color.primary_container_pink)))
                    }
                }
            } else {
                tvStatusChip.visibility = View.GONE
            }

            root.setOnClickListener {
                onRequestClicked(request)
            }
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateListWithDistance(newList: List<RequestWithDistance>) {
        items = newList
        notifyDataSetChanged()
    }

    fun updateRequests(newList: List<BloodRequest>) {
        items = newList.map { RequestWithDistance(it, -1.0) }
        notifyDataSetChanged()
    }
}
