package com.example.smartanalyserbudget

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment

class TitleFragment : Fragment() {
    companion object {
        fun newInstance(title: String) = TitleFragment().apply {
            arguments = Bundle().apply { putString("title", title) }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View =
        TextView(requireContext()).apply {
            text = arguments?.getString("title") ?: ""
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(0xFF1B2A47.toInt())
            setBackgroundColor(0xFFEAF3FF.toInt())
        }
}
