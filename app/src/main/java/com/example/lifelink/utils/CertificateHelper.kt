package com.example.lifelink.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.lifelink.R
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a simple portrait PDF "Certificate of Appreciation" in cacheDir
 * using Android's built-in PdfDocument + Canvas and shares it via FileProvider.
 * Never includes phone numbers or email addresses.
 */
object CertificateHelper {

    fun shareCertificate(
        context: Context,
        donorName: String,
        hospitalName: String,
        donationDateMillis: Long
    ) {
        try {
            val certsDir = File(context.cacheDir, "certificates").apply { mkdirs() }
            val pdfFile = File(certsDir, "LifeLink_Certificate_${System.currentTimeMillis()}.pdf")

            val pageWidth = 595
            val pageHeight = 842
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            canvas.drawColor(Color.WHITE)

            // Outer crimson border
            val borderPaint = Paint().apply {
                color = Color.parseColor("#D32F2F")
                style = Paint.Style.STROKE
                strokeWidth = 6f
            }
            canvas.drawRect(36f, 36f, pageWidth - 36f, pageHeight - 36f, borderPaint)

            val innerBorderPaint = Paint().apply {
                color = Color.parseColor("#FFCDD2")
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            canvas.drawRect(48f, 48f, pageWidth - 48f, pageHeight - 48f, innerBorderPaint)

            val centerX = pageWidth / 2f

            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D32F2F")
                textSize = 28f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(context.getString(R.string.app_name), centerX, 130f, brandPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1A1C1E")
                textSize = 30f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(context.getString(R.string.cert_title), centerX, 200f, titlePaint)

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#5C6268")
                textSize = 16f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(context.getString(R.string.cert_presented_to), centerX, 270f, labelPaint)

            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D32F2F")
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(donorName.ifEmpty { "LifeLink Donor" }, centerX, 325f, namePaint)

            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1A1C1E")
                textSize = 16f
                textAlign = Paint.Align.CENTER
            }
            val dateStr = if (donationDateMillis > 0L) {
                SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(donationDateMillis))
            } else {
                SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
            }
            val hospital = hospitalName.ifEmpty { "Partner Hospital" }

            canvas.drawText(context.getString(R.string.cert_body_line1), centerX, 395f, bodyPaint)
            canvas.drawText(context.getString(R.string.cert_hospital_line, hospital), centerX, 430f, bodyPaint)
            canvas.drawText(context.getString(R.string.cert_date_line, dateStr), centerX, 465f, bodyPaint)

            val disclaimerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#757575")
                textSize = 12f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                context.getString(R.string.cert_self_recorded_note),
                centerX,
                pageHeight - 80f,
                disclaimerPaint
            )

            document.finishPage(page)
            FileOutputStream(pdfFile).use { out ->
                document.writeTo(out)
            }
            document.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(shareIntent, context.getString(R.string.btn_share_certificate))
            )
        } catch (e: ActivityNotFoundException) {
            Log.e(ErrorUtils.TAG, "No app to share certificate: ${e.message}", e)
            Toast.makeText(context, R.string.cert_share_no_app, Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e(ErrorUtils.TAG, "Failed to create certificate: ${e.message}", e)
            Toast.makeText(context, R.string.cert_share_error, Toast.LENGTH_LONG).show()
        }
    }
}
