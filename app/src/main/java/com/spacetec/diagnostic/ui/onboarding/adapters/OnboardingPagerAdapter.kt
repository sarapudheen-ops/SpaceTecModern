package com.spacetec.diagnostic.ui.onboarding.adapters

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.spacetec.diagnostic.ui.onboarding.fragments.OnboardingStepFragment
import com.spacetec.diagnostic.ui.onboarding.models.OnboardingStep

class OnboardingPagerAdapter(fragmentActivity: FragmentActivity) : FragmentStateAdapter(fragmentActivity) {

    private var onboardingSteps: List<OnboardingStep> = emptyList()

    fun updateSteps(steps: List<OnboardingStep>) {
        onboardingSteps = steps
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = onboardingSteps.size

    override fun createFragment(position: Int): Fragment {
        return OnboardingStepFragment.newInstance(onboardingSteps[position])
    }
}
