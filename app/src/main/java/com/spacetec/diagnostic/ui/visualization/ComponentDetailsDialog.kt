package com.spacetec.diagnostic.ui.visualization

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.Window
import com.spacetec.diagnostic.databinding.DialogComponentDetailsBinding

class ComponentDetailsDialog(
    context: Context,
    private val component: CarComponent,
    private val details: Map<String, String>
) : Dialog(context) {

    private lateinit var binding: DialogComponentDetailsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        binding = DialogComponentDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.componentName.text = component.name
        binding.componentDetails.text = details.map { "${it.key}: ${it.value}" }.joinToString("\n")

        binding.closeButton.setOnClickListener {
            dismiss()
        }
    }
}
