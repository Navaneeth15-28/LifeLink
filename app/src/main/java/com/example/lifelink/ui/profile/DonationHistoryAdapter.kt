package com.example.lifelink.ui.profile

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.lifelink.databinding.ItemDonationBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DonationHistoryAdapter(
    private var donations: List<Map<String, Any>>,
    private val onShareCertificate: (hospitalName: String, dateMillis: Long) -> Unit
) : RecyclerView.Adapter<DonationHistoryAdapter.DonationViewHolder>() {

    private val dateFormatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    class DonationViewHolder(val binding: ItemDonationBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DonationViewHolder {
        val binding = ItemDonationBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return DonationViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DonationViewHolder, position: Int) {
        val item = donations[position]
        val hospital = (item["hospitalName"] as? String).orEmpty().ifEmpty { "Hospital" }
        val patient = (item["patientName"] as? String).orEmpty().ifEmpty { "Patient" }
        val dateMillis = (item["date"] as? Long) ?: 0L

        with(holder.binding) {
            tvHospitalName.text = hospital
            tvPatientName.text = "Patient: $patient"
            tvDonationDate.text = if (dateMillis > 0L) {
                "Donated on ${dateFormatter.format(Date(dateMillis))}"
            } else {
                "Date unknown"
            }
            btnShareCertificate.setOnClickListener {
                onShareCertificate(hospital, dateMillis)
            }
        }
    }

    override fun getItemCount(): Int = donations.size

    fun updateList(newList: List<Map<String, Any>>) {
        donations = newList
        notifyDataSetChanged()
    }
}
