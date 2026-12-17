package com.example.lifelink.location

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.lifelink.databinding.ItemPlaceSuggestionBinding

class PlaceSuggestionsAdapter(
    private var places: List<PlaceInfo>,
    private val onPlaceSelected: (PlaceInfo) -> Unit
) : RecyclerView.Adapter<PlaceSuggestionsAdapter.PlaceViewHolder>() {

    class PlaceViewHolder(val binding: ItemPlaceSuggestionBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlaceViewHolder {
        val binding = ItemPlaceSuggestionBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return PlaceViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PlaceViewHolder, position: Int) {
        val place = places[position]
        with(holder.binding) {
            tvPlaceTitle.text = place.town.ifEmpty { place.district.ifEmpty { "Selected Place" } }
            val sub = listOf(place.district, place.state)
                .filter { it.isNotEmpty() && !it.equals(tvPlaceTitle.text.toString(), ignoreCase = true) }
                .joinToString(", ")
            if (sub.isNotEmpty()) {
                tvPlaceSubtitle.visibility = View.VISIBLE
                tvPlaceSubtitle.text = sub
            } else {
                tvPlaceSubtitle.visibility = View.GONE
            }

            root.setOnClickListener {
                onPlaceSelected(place)
            }
        }
    }

    override fun getItemCount(): Int = places.size

    fun updateList(newList: List<PlaceInfo>) {
        places = newList
        notifyDataSetChanged()
    }
}
