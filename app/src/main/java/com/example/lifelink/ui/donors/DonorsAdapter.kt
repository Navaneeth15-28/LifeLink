package com.example.lifelink.ui.donors

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.lifelink.databinding.ItemDonorBinding
import com.example.lifelink.location.GeoUtils
import com.example.lifelink.repository.DonorResult

class DonorsAdapter(
    private var donors: List<DonorResult>,
    private var neededBloodGroup: String = "",
    private val onDonorClicked: (DonorResult) -> Unit
) : RecyclerView.Adapter<DonorsAdapter.DonorViewHolder>() {

    class DonorViewHolder(val binding: ItemDonorBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DonorViewHolder {
        val binding = ItemDonorBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return DonorViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DonorViewHolder, position: Int) {
        val item = donors[position]
        val donor = item.user
        with(holder.binding) {
            tvBloodGroupBadge.text = donor.bloodGroup
            tvDonorName.text = donor.fullName.ifEmpty { "Donor" }
            tvLocation.text = donor.city.ifEmpty { "Nearby" }
            tvDistance.text = "${GeoUtils.formatDistance(item.distanceKm)} away"
            tvAvailableBadge.text = "Available"

            if (neededBloodGroup.isNotEmpty() && !donor.bloodGroup.equals(neededBloodGroup, ignoreCase = true)) {
                tvCompatibleNote.visibility = View.VISIBLE
                tvCompatibleNote.text = "Compatible with $neededBloodGroup"
            } else {
                tvCompatibleNote.visibility = View.GONE
            }

            root.setOnClickListener {
                onDonorClicked(item)
            }
        }
    }

    override fun getItemCount(): Int = donors.size

    fun updateList(newList: List<DonorResult>, neededGroup: String) {
        donors = newList
        neededBloodGroup = neededGroup
        notifyDataSetChanged()
    }
}
