package com.example.zcarrider.ui.home

import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.zcarrider.R
import com.example.zcarrider.databinding.SuggestionListItemBinding
import com.example.zcarrider.dto.AutoCompleteItem

class AutoCompleteSuggestionAdapter(val onItemClickListener: ItemClickListener): ListAdapter<AutoCompleteItem, AutoCompleteSuggestionAdapter.AutoCompleteSuggestionViewHolder>(DIFF_CALLBACK) {
    override fun onCreateViewHolder(
        parent: ViewGroup,
        typeType: Int
    ): AutoCompleteSuggestionViewHolder {
        val binding = SuggestionListItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AutoCompleteSuggestionViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: AutoCompleteSuggestionViewHolder,
        position: Int
    ) {
        holder.bind(getItem(position))
    }


    companion object {
        val DIFF_CALLBACK = object : DiffUtil.ItemCallback<AutoCompleteItem>() {
            override fun areItemsTheSame(
                oldItem: AutoCompleteItem,
                newItem: AutoCompleteItem
            ): Boolean {
                return oldItem.display_name == newItem.display_name
            }

            override fun areContentsTheSame(
                oldItem: AutoCompleteItem,
                newItem: AutoCompleteItem
            ): Boolean {
                return oldItem == newItem
            }
        }
    }
    inner class AutoCompleteSuggestionViewHolder(val binding: SuggestionListItemBinding) : RecyclerView.ViewHolder(binding.root){
        fun bind(autoCompleteItem: AutoCompleteItem){
            Log.d("viewHolder", "bind: ${autoCompleteItem.display_name}")
            binding.suggestionTitle.text = autoCompleteItem.display_place
            binding.suggestionBody.text = autoCompleteItem.display_address

            binding.root.setOnClickListener {
                onItemClickListener.onItemClicked(autoCompleteItem)
            }
        }
    }

    interface ItemClickListener{
        fun onItemClicked(item: AutoCompleteItem)
    }
}