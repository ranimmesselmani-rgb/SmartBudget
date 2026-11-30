package com.example.smartanalyserbudget

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment

class PlaceholderFragment : Fragment(R.layout.fragment_placeholder) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<TextView>(R.id.tvTitle).text =
            requireArguments().getString("title")
    }

    companion object {
        fun newInstance(title: String) = PlaceholderFragment().apply {
            arguments = Bundle().apply { putString("title", title) }
        }
    }
}
