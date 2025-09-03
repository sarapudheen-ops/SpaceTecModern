package com.spacetec.diagnostic.ui.onboarding.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.FragmentOnboardingStepBinding
import com.spacetec.diagnostic.ui.onboarding.models.InteractionType
import com.spacetec.diagnostic.ui.onboarding.models.OnboardingStep

class OnboardingStepFragment : Fragment() {

    private lateinit var binding: FragmentOnboardingStepBinding
    private lateinit var onboardingStep: OnboardingStep

    companion object {
        private const val ARG_ONBOARDING_STEP = "onboarding_step"

        fun newInstance(step: OnboardingStep): OnboardingStepFragment {
            return OnboardingStepFragment().apply {
                arguments = bundleOf(ARG_ONBOARDING_STEP to step)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onboardingStep = arguments?.getSerializable(ARG_ONBOARDING_STEP) as OnboardingStep
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentOnboardingStepBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupViews()
        setupInteractions()
        animateEntry()
    }

    private fun setupViews() {
        binding.apply {
            tvTitle.setText(onboardingStep.title)
            tvDescription.setText(onboardingStep.description)
            ivImage.setImageResource(onboardingStep.image)

            // Show interaction button if needed
            if (onboardingStep.hasInteraction && onboardingStep.interactionType == InteractionType.BUTTON) {
                btnInteraction.visibility = View.VISIBLE
                btnInteraction.text = onboardingStep.buttonText
            } else {
                btnInteraction.visibility = View.GONE
            }
        }
    }

    private fun setupInteractions() {
        when (onboardingStep.interactionType) {
            InteractionType.BUTTON -> {
                binding.btnInteraction.setOnClickListener {
                    onboardingStep.buttonAction?.invoke()
                }
            }
            InteractionType.ANIMATION -> {
                startImageAnimation()
            }
            InteractionType.TUTORIAL_OVERLAY -> {
                showTutorialOverlay()
            }
            else -> {
                // No interaction needed
            }
        }
    }

    private fun animateEntry() {
        // Animate title
        val titleAnimation = AnimationUtils.loadAnimation(context, R.anim.slide_in_from_top)
        binding.tvTitle.startAnimation(titleAnimation)

        // Animate image
        val imageAnimation = AnimationUtils.loadAnimation(context, R.anim.fade_in_scale)
        binding.ivImage.startAnimation(imageAnimation)

        // Animate description with delay
        binding.tvDescription.postDelayed({
            val descAnimation = AnimationUtils.loadAnimation(context, R.anim.slide_in_from_bottom)
            binding.tvDescription.startAnimation(descAnimation)
        }, 300)
    }

    private fun startImageAnimation() {
        val pulseAnimation = AnimationUtils.loadAnimation(context, R.anim.pulse)
        binding.ivImage.startAnimation(pulseAnimation)
    }

    private fun showTutorialOverlay() {
        // Tutorial overlay functionality would go here if layout exists
        // For now, just skip this feature
    }
}
