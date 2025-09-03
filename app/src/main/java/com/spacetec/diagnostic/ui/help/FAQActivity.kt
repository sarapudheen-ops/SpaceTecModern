package com.spacetec.diagnostic.ui.help

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.ActivityFaqBinding

class FAQActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFaqBinding
    private lateinit var faqAdapter: FAQAdapter
    private var allFAQItems = listOf<FAQItem>()
    private var filteredItems = listOf<FAQItem>()
    private var selectedCategory = "All"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFaqBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupFAQData()
        setupRecyclerView()
        setupSearch()
        setupCategoryFilter()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun setupFAQData() {
        allFAQItems = listOf(
            // General FAQs
            FAQItem(
                "What is SpaceTec Diagnostic?",
                "SpaceTec Diagnostic is a professional automotive diagnostic tool that allows you to read and clear diagnostic trouble codes, view live data, perform service functions, and access advanced diagnostic features for various vehicle makes and models.",
                "General"
            ),
            FAQItem(
                "Which vehicles are supported?",
                "SpaceTec supports most vehicles manufactured after 1996 that are OBD-II compliant. This includes cars from major manufacturers like Audi, BMW, Mercedes-Benz, Volkswagen, Toyota, Honda, Ford, Chevrolet, and many more. Check our compatibility list for specific models.",
                "General"
            ),
            FAQItem(
                "Do I need an internet connection?",
                "An internet connection is required for initial setup, software updates, and cloud features. However, most diagnostic functions work offline once the app is properly configured.",
                "General"
            ),

            // Diagnostic FAQs
            FAQItem(
                "How do I read diagnostic trouble codes?",
                "1. Connect your diagnostic adapter to the vehicle's OBD port\n2. Turn on the vehicle's ignition (engine can be off)\n3. Open the app and select 'Read Codes'\n4. The app will automatically scan all vehicle modules\n5. View the list of active and pending codes with descriptions",
                "Diagnostic"
            ),
            FAQItem(
                "What's the difference between pending and active codes?",
                "Active codes are current faults that have triggered the check engine light. Pending codes are potential issues that haven't yet met the criteria to trigger a warning light but may develop into active codes if the condition persists.",
                "Diagnostic"
            ),
            FAQItem(
                "Can I clear codes myself?",
                "Yes, you can clear codes using the 'Clear Codes' function. However, we recommend addressing the underlying issue first. Clearing codes without fixing the problem will likely result in the codes returning.",
                "Diagnostic"
            ),

            // OBD11 FAQs
            FAQItem(
                "What are OBD11 features?",
                "OBD11 features include advanced coding and adaptation functions specific to VAG vehicles (Volkswagen, Audi, Seat, Skoda). You can enable/disable features, adjust comfort settings, and perform long coding modifications.",
                "OBD11"
            ),
            FAQItem(
                "Is OBD11 safe to use?",
                "OBD11 functions are safe when used correctly. Always create a backup before making changes, follow instructions carefully, and only modify settings you understand. The app includes safety checks to prevent harmful modifications.",
                "OBD11"
            ),
            FAQItem(
                "What's the difference between coding and adaptation?",
                "Coding changes the configuration of a control module (like enabling features), while adaptation calibrates or adjusts existing functions (like throttle position learning or steering angle calibration).",
                "OBD11"
            ),

            // Troubleshooting FAQs
            FAQItem(
                "The app won't connect to my vehicle",
                "1. Ensure the adapter is properly connected to the OBD port\n2. Check that Bluetooth is enabled on your device\n3. Verify the vehicle's ignition is on\n4. Try restarting both the app and adapter\n5. Check adapter compatibility with your vehicle",
                "Troubleshooting"
            ),
            FAQItem(
                "I'm getting 'No Communication' errors",
                "This usually indicates:\n• Wrong protocol selected\n• Vehicle not compatible\n• Faulty OBD port or adapter\n• Vehicle requires special protocol\n\nTry auto-detect protocol or consult vehicle documentation.",
                "Troubleshooting"
            ),
            FAQItem(
                "Live data is not updating",
                "1. Check connection stability\n2. Reduce the number of parameters being monitored\n3. Some vehicles have slower data rates\n4. Try reconnecting to the vehicle\n5. Ensure no other diagnostic tools are connected",
                "Troubleshooting"
            )
        )

        filteredItems = allFAQItems
    }

    private fun setupRecyclerView() {
        faqAdapter = FAQAdapter()
        binding.faqRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@FAQActivity)
            adapter = faqAdapter
        }
        faqAdapter.submitList(filteredItems)
        updateEmptyState()
    }

    private fun setupSearch() {
        binding.searchEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                filterFAQs(s?.toString() ?: "")
            }
        })
    }

    private fun setupCategoryFilter() {
        binding.categoryChipGroup.setOnCheckedChangeListener { _, checkedId ->
            selectedCategory = when (checkedId) {
                R.id.chipAll -> "All"
                R.id.chipGeneral -> "General"
                R.id.chipDiagnostic -> "Diagnostic"
                R.id.chipOBD11 -> "OBD11"
                R.id.chipTroubleshooting -> "Troubleshooting"
                else -> "All"
            }
            filterFAQs(binding.searchEditText.text?.toString() ?: "")
        }
    }

    private fun filterFAQs(searchQuery: String) {
        filteredItems = allFAQItems.filter { faq ->
            val matchesCategory = selectedCategory == "All" || faq.category == selectedCategory
            val matchesSearch = searchQuery.isEmpty() || faq.question.contains(searchQuery, ignoreCase = true) ||
                faq.answer.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesSearch
        }
        faqAdapter.submitList(filteredItems)
        updateEmptyState()
    }

    private fun updateEmptyState() {
        binding.emptyState.isVisible = filteredItems.isEmpty()
        binding.faqRecyclerView.isVisible = filteredItems.isNotEmpty()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }

    // FAQ Data Model
    data class FAQItem(
        val question: String,
        val answer: String,
        val category: String,
        var isExpanded: Boolean = false
    )

    // FAQ Adapter
    inner class FAQAdapter : RecyclerView.Adapter<FAQAdapter.FAQViewHolder>() {

        private var items = listOf<FAQItem>()

        fun submitList(newItems: List<FAQItem>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FAQViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_faq, parent, false)
            return FAQViewHolder(view)
        }

        override fun onBindViewHolder(holder: FAQViewHolder, position: Int) {
            holder.bind(items[position])
        }

        override fun getItemCount() = items.size

        inner class FAQViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val cardView: MaterialCardView = itemView.findViewById(R.id.faqCard)
            private val questionText: TextView = itemView.findViewById(R.id.questionText)
            private val answerText: TextView = itemView.findViewById(R.id.answerText)
            private val expandIcon: View = itemView.findViewById(R.id.expandIcon)

            fun bind(item: FAQItem) {
                questionText.text = item.question
                answerText.text = item.answer
                answerText.isVisible = item.isExpanded
                expandIcon.rotation = if (item.isExpanded) 180f else 0f

                cardView.setOnClickListener {
                    item.isExpanded = !item.isExpanded
                    answerText.isVisible = item.isExpanded
                    expandIcon.animate()
                        .rotation(if (item.isExpanded) 180f else 0f)
                        .setDuration(200)
                        .start()
                }
            }
        }
    }
}
