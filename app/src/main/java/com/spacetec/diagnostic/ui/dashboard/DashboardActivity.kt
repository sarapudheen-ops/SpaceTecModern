package com.spacetec.diagnostic.ui.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.ActivityDashboardBinding
import com.spacetec.diagnostic.ui.settings.DashboardSettingsActivity
import com.spacetec.diagnostic.ui.widgets.WidgetConfigurationActivity
import com.spacetec.diagnostic.visualization.models.WidgetType
import com.spacetec.diagnostic.visualization.views.GaugeWidgetView
import com.spacetec.diagnostic.visualization.views.LineChartWidgetView
import com.spacetec.diagnostic.visualization.views.NumberDisplayWidgetView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private val viewModel: DashboardViewModel by viewModels()

    private val widgetConfigLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val widgetType = result.data?.getStringExtra(WidgetConfigurationActivity.EXTRA_WIDGET_TYPE)
                ?.let { type -> DashboardWidget.WidgetType.valueOf(type) }
            widgetType?.let { viewModel.addWidget(it) }
        }
    }

    private val widgetAdapter = DashboardWidgetAdapter(
        onWidgetClick = { widget ->
            // Handle widget click (e.g., show details)
        },
        onWidgetLongClick = { widget ->
            // Handle long click (e.g., show delete option)
            true
        }
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        observeUiState()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(true)
    }

    private fun setupRecyclerView() {
        binding.widgetsRecyclerView.apply {
            layoutManager = GridLayoutManager(this@DashboardActivity, 2)
            adapter = widgetAdapter
            setHasFixedSize(true)
        }
    }

    private fun observeUiState() {
        lifecycleScope.launch {
            viewModel.uiState.collectLatest { state ->
                when (state) {
                    is DashboardUiState.Loading -> showLoading()
                    is DashboardUiState.Error -> showError(state.message)
                    is DashboardUiState.Success -> showDashboard(state)
                }
            }
        }
    }

    private fun showLoading() {
        binding.progressBar.isVisible = true
        binding.errorText.isVisible = false
        binding.widgetsRecyclerView.isVisible = false
    }

    private fun showError(message: String) {
        binding.progressBar.isVisible = false
        binding.errorText.isVisible = true
        binding.errorText.text = message
        binding.widgetsRecyclerView.isVisible = false
    }

    private fun showDashboard(state: DashboardUiState.Success) {
        binding.progressBar.isVisible = false
        binding.errorText.isVisible = false
        binding.widgetsRecyclerView.isVisible = true

        // Update grid columns
        (binding.widgetsRecyclerView.layoutManager as? GridLayoutManager)?.spanCount = state.gridColumns

        // Update widgets
        widgetAdapter.submitList(state.widgets)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.dashboard_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_add_widget -> {
                widgetConfigLauncher.launch(
                    Intent(this, WidgetConfigurationActivity::class.java)
                )
                true
            }
            R.id.action_settings -> {
                startActivity(Intent(this, DashboardSettingsActivity::class.java))
                true
            }
            R.id.action_refresh -> {
                viewModel.loadDashboardConfig()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    // Removed deprecated onActivityResult - now using Activity Result API

    private inner class DashboardWidgetAdapter(
        private val onWidgetClick: (DashboardWidget) -> Unit,
        private val onWidgetLongClick: (DashboardWidget) -> Boolean
    ) : androidx.recyclerview.widget.ListAdapter<DashboardWidget, DashboardWidgetViewHolder>(
        DashboardWidgetDiffCallback()
    ) {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DashboardWidgetViewHolder {
            return when (DashboardWidget.WidgetType.values()[viewType]) {
                DashboardWidget.WidgetType.CHART -> LineChartWidgetViewHolder(
                    LineChartWidgetView(parent.context),
                    onWidgetClick,
                    onWidgetLongClick
                )
                DashboardWidget.WidgetType.GAUGE -> GaugeWidgetViewHolder(
                    GaugeWidgetView(parent.context),
                    onWidgetClick,
                    onWidgetLongClick
                )
                DashboardWidget.WidgetType.NUMERIC -> NumberWidgetViewHolder(
                    NumberDisplayWidgetView(parent.context),
                    onWidgetClick,
                    onWidgetLongClick
                )
                DashboardWidget.WidgetType.TEXT -> NumberWidgetViewHolder(
                    NumberDisplayWidgetView(parent.context),
                    onWidgetClick,
                    onWidgetLongClick
                )
                else -> NumberWidgetViewHolder(
                    NumberDisplayWidgetView(parent.context),
                    onWidgetClick,
                    onWidgetLongClick
                )
            }
        }

        override fun onBindViewHolder(holder: DashboardWidgetViewHolder, position: Int) {
            holder.bind(getItem(position))
        }

        override fun getItemViewType(position: Int): Int {
            return getItem(position).widgetType.ordinal
        }
    }

    private abstract class DashboardWidgetViewHolder(
        view: View,
        private val onWidgetClick: (DashboardWidget) -> Unit,
        private val onWidgetLongClick: (DashboardWidget) -> Boolean
    ) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
        abstract fun bind(widget: DashboardWidget)

        protected fun setupClickListeners(widget: DashboardWidget) {
            itemView.setOnClickListener { onWidgetClick(widget) }
            itemView.setOnLongClickListener { onWidgetLongClick(widget) }
        }
    }

    private class LineChartWidgetViewHolder(
        private val widgetView: LineChartWidgetView,
        onWidgetClick: (DashboardWidget) -> Unit,
        onWidgetLongClick: (DashboardWidget) -> Boolean
    ) : DashboardWidgetViewHolder(widgetView, onWidgetClick, onWidgetLongClick) {
        override fun bind(widget: DashboardWidget) {
            setupClickListeners(widget)
            // Configure line chart widget
            widgetView.setTitle(widget.label)
            // Note: dataPoints property not available in current DashboardWidget
            // widgetView.updateValue(0f) // placeholder
        }
    }

    private class GaugeWidgetViewHolder(
        private val widgetView: GaugeWidgetView,
        onWidgetClick: (DashboardWidget) -> Unit,
        onWidgetLongClick: (DashboardWidget) -> Boolean
    ) : DashboardWidgetViewHolder(widgetView, onWidgetClick, onWidgetLongClick) {
        override fun bind(widget: DashboardWidget) {
            setupClickListeners(widget)
            // Configure gauge widget
            widgetView.setTitle(widget.label)
            widgetView.setupGauge(
                title = widget.label,
                minValue = widget.minValue,
                maxValue = widget.maxValue,
                unit = widget.unit
            )
            // Note: dataPoints property not available in current DashboardWidget
            // widgetView.updateValue(0f) // placeholder
        }
    }

    private class NumberWidgetViewHolder(
        private val widgetView: NumberDisplayWidgetView,
        onWidgetClick: (DashboardWidget) -> Unit,
        onWidgetLongClick: (DashboardWidget) -> Boolean
    ) : DashboardWidgetViewHolder(widgetView, onWidgetClick, onWidgetLongClick) {
        override fun bind(widget: DashboardWidget) {
            setupClickListeners(widget)
            // Configure number widget
            widgetView.setTitle(widget.label)
            widgetView.setupDisplay(
                title = widget.label,
                unit = widget.unit
            )
            // Note: dataPoints property not available in current DashboardWidget
            // widgetView.updateValue(0f) // placeholder
        }
    }

    private class DashboardWidgetDiffCallback : androidx.recyclerview.widget.DiffUtil.ItemCallback<DashboardWidget>() {
        override fun areItemsTheSame(oldItem: DashboardWidget, newItem: DashboardWidget): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: DashboardWidget, newItem: DashboardWidget): Boolean {
            return oldItem == newItem
        }
    }
}
