package com.example.lifelink.ui.info

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.lifelink.R
import com.example.lifelink.databinding.ItemReportBinding
import com.example.lifelink.model.Report
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdminReportsAdapter(
    private var items: List<Report>,
    private val onViewTarget: (Report) -> Unit,
    private val onMarkReviewed: (Report) -> Unit
) : RecyclerView.Adapter<AdminReportsAdapter.ReportViewHolder>() {

    private val dateFormatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    class ReportViewHolder(val binding: ItemReportBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReportViewHolder {
        val binding = ItemReportBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ReportViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ReportViewHolder, position: Int) {
        val report = items[position]
        val ctx = holder.itemView.context
        with(holder.binding) {
            tvReportReason.text = report.reason.ifEmpty { "Reported item" }
            tvReportTarget.text = "${report.targetType.replaceFirstChar { it.uppercase() }} ID: ${report.targetId}"

            if (report.note.isNotEmpty()) {
                tvReportNote.visibility = View.VISIBLE
                tvReportNote.text = report.note
            } else {
                tvReportNote.visibility = View.GONE
            }

            tvReportDate.text = if (report.createdAt > 0L) {
                dateFormatter.format(Date(report.createdAt))
            } else {
                ""
            }

            val isReviewed = report.status.equals("Reviewed", ignoreCase = true)
            tvReportStatus.text = report.status.ifEmpty { "Open" }
            if (isReviewed) {
                tvReportStatus.setTextColor(ContextCompat.getColor(ctx, R.color.status_available_green))
                ViewCompat.setBackgroundTintList(
                    tvReportStatus,
                    ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.urgency_normal_bg))
                )
                btnMarkReviewed.visibility = View.GONE
            } else {
                tvReportStatus.setTextColor(ContextCompat.getColor(ctx, R.color.urgency_urgent_orange))
                ViewCompat.setBackgroundTintList(
                    tvReportStatus,
                    ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.urgency_urgent_bg))
                )
                btnMarkReviewed.visibility = View.VISIBLE
            }

            btnViewTarget.setOnClickListener { onViewTarget(report) }
            btnMarkReviewed.setOnClickListener { onMarkReviewed(report) }
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateList(newList: List<Report>) {
        items = newList
        notifyDataSetChanged()
    }
}
