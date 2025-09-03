package com.spacetec.diagnostic.ui.onboarding

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.widget.ViewPager2
import com.spacetec.diagnostic.MainActivity
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.ActivityOnboardingBinding
import com.spacetec.diagnostic.ui.onboarding.adapters.OnboardingPagerAdapter
import com.spacetec.diagnostic.ui.onboarding.viewmodels.OnboardingViewModel
import com.spacetec.diagnostic.utils.PreferenceManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding
    private lateinit var onboardingAdapter: OnboardingPagerAdapter
    private val viewModel: OnboardingViewModel by viewModels()

    @Inject
    lateinit var preferenceManager: PreferenceManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Check if onboarding was already completed
        if (preferenceManager.isOnboardingCompleted()) {
            startMainActivity()
            return
        }

        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupViewPager()
        setupObservers()
        setupClickListeners()

        // Load onboarding steps
        viewModel.loadOnboardingSteps()
    }

    private fun setupViewPager() {
        onboardingAdapter = OnboardingPagerAdapter(this)
        binding.viewPager.adapter = onboardingAdapter
        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                viewModel.setCurrentStep(position)
                updateNavigationButtons(position)
            }
        })
    }

    private fun setupObservers() {
        lifecycleScope.launch {
            viewModel.onboardingSteps.collect { steps ->
                onboardingAdapter.updateSteps(steps)
                // Page indicator setup would go here if layout exists
            }
        }

        lifecycleScope.launch {
            viewModel.currentStep.collect { step ->
                updateNavigationButtons(step)
            }
        }
    }

    private fun setupClickListeners() {
        binding.btnNext.setOnClickListener {
            val currentItem = binding.viewPager.currentItem
            if (currentItem < onboardingAdapter.itemCount - 1) {
                binding.viewPager.currentItem = currentItem + 1
            } else {
                completeOnboarding()
            }
        }

        // Previous button setup would go here if layout exists

        binding.btnSkip.setOnClickListener {
            completeOnboarding()
        }
    }

    private fun updateNavigationButtons(position: Int) {
        val isLastStep = position == onboardingAdapter.itemCount - 1
        val isFirstStep = position == 0

        // Update navigation button visibility here if layout exists
        binding.btnNext.text = if (isLastStep) getString(R.string.get_started) else getString(R.string.next)
        binding.btnSkip.visibility = if (isLastStep) View.GONE else View.VISIBLE
    }

    private fun completeOnboarding() {
        preferenceManager.setOnboardingCompleted(true)
        startMainActivity()
    }

    private fun startMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }
}
