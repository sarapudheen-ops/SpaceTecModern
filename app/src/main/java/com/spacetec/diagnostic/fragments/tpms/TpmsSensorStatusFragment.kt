package com.spacetec.diagnostic.fragments.tpms

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.spacetec.diagnostic.R

class TpmsSensorStatusFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        Toast.makeText(context, "TpmsSensorStatusFragment - Feature in development", Toast.LENGTH_SHORT).show()
        return inflater.inflate(R.layout.activity_placeholder, container, false)
    }
}
