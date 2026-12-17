package com.example.lifelink.ui.info

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.lifelink.databinding.ItemBloodBankBinding
import com.example.lifelink.location.GeoUtils
import com.example.lifelink.model.BloodBankEntry

class BloodBanksAdapter(
    private var entries: List<BloodBankEntry>,
    private val onCallClicked: (BloodBankEntry) -> Unit,
    private val onDirectionsClicked: (BloodBankEntry) -> Unit
) : RecyclerView.Adapter<BloodBanksAdapter.BankViewHolder>() {

    private var userLat: Double = 0.0
    private var userLng: Double = 0.0

    class BankViewHolder(val binding: ItemBloodBankBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BankViewHolder {
        val binding = ItemBloodBankBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return BankViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BankViewHolder, position: Int) {
        val entry = entries[position]
        with(holder.binding) {
            tvBankName.text = entry.name
            tvBankType.text = entry.type

            val loc = listOf(entry.town, entry.district, entry.state)
                .filter { it.isNotEmpty() }
                .distinct()
                .joinToString(", ")
            val hasUserCoords = userLat != 0.0 || userLng != 0.0
            val hasEntryCoords = entry.latitude != 0.0 || entry.longitude != 0.0
            tvBankLocation.text = if (hasUserCoords && hasEntryCoords) {
                val km = GeoUtils.distanceKm(userLat, userLng, entry.latitude, entry.longitude)
                "$loc • ${GeoUtils.formatDistance(km)} away"
            } else {
                loc
            }

            if (entry.address.isNotEmpty()) {
                tvBankAddress.visibility = View.VISIBLE
                tvBankAddress.text = entry.address
            } else {
                tvBankAddress.visibility = View.GONE
            }

            if (entry.note.isNotEmpty()) {
                tvBankNote.visibility = View.VISIBLE
                tvBankNote.text = entry.note
            } else {
                tvBankNote.visibility = View.GONE
            }

            // Hide Call button when phone is empty
            if (entry.phone.isNotEmpty()) {
                btnCallBank.visibility = View.VISIBLE
                btnCallBank.setOnClickListener { onCallClicked(entry) }
            } else {
                btnCallBank.visibility = View.GONE
            }

            btnDirectionsBank.setOnClickListener { onDirectionsClicked(entry) }
        }
    }

    override fun getItemCount(): Int = entries.size

    fun updateList(newList: List<BloodBankEntry>, lat: Double = 0.0, lng: Double = 0.0) {
        entries = newList
        userLat = lat
        userLng = lng
        notifyDataSetChanged()
    }
}
