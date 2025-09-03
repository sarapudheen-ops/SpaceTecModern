package com.spacetec.diagnostic.advanced

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

class AdvancedDiagnosticPagerAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {

    override fun getItemCount(): Int = 4

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> SymptomsFragment()
            1 -> FlowchartsFragment()
            2 -> RecommendationsFragment()
            3 -> MaintenanceFragment()
            else -> SymptomsFragment()
        }
    }
}

// Placeholder fragments - these would be implemented with proper UI
class SymptomsFragment : Fragment()
class FlowchartsFragment : Fragment()
class RecommendationsFragment : Fragment()
class MaintenanceFragment : Fragment()
