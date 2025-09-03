package com.spacetec.diagnostic.ui.onboarding.models

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

data class OnboardingStep(
    val id: Int,
    @StringRes val title: Int,
    @StringRes val description: Int,
    @DrawableRes val image: Int,
    val hasInteraction: Boolean = false,
    val interactionType: InteractionType = InteractionType.NONE,
    val buttonText: String? = null,
    val buttonAction: (() -> Unit)? = null
)

enum class InteractionType {
    NONE,
    BUTTON,
    ANIMATION,
    TUTORIAL_OVERLAY
}

object OnboardingSteps {

    fun getSteps(): List<OnboardingStep> {
        return listOf(
            OnboardingStep(
                id = 1,
                title = com.spacetec.diagnostic.R.string.onboarding_welcome_title,
                description = com.spacetec.diagnostic.R.string.onboarding_welcome_description,
                image = com.spacetec.diagnostic.R.drawable.ic_spacetec_logo
            ),
            OnboardingStep(
                id = 2,
                title = com.spacetec.diagnostic.R.string.onboarding_device_connection_title,
                description = com.spacetec.diagnostic.R.string.onboarding_device_connection_description,
                image = com.spacetec.diagnostic.R.drawable.ic_bluetooth_device,
                hasInteraction = true,
                interactionType = InteractionType.ANIMATION
            ),
            OnboardingStep(
                id = 3,
                title = com.spacetec.diagnostic.R.string.onboarding_vehicle_selection_title,
                description = com.spacetec.diagnostic.R.string.onboarding_vehicle_selection_description,
                image = com.spacetec.diagnostic.R.drawable.ic_car_selection
            ),
            OnboardingStep(
                id = 4,
                title = com.spacetec.diagnostic.R.string.onboarding_diagnostic_features_title,
                description = com.spacetec.diagnostic.R.string.onboarding_diagnostic_features_description,
                image = com.spacetec.diagnostic.R.drawable.ic_diagnostics_filled
            ),
            OnboardingStep(
                id = 5,
                title = com.spacetec.diagnostic.R.string.onboarding_maintenance_title,
                description = com.spacetec.diagnostic.R.string.onboarding_maintenance_description,
                image = com.spacetec.diagnostic.R.drawable.ic_services_filled
            ),
            OnboardingStep(
                id = 6,
                title = com.spacetec.diagnostic.R.string.onboarding_help_support_title,
                description = com.spacetec.diagnostic.R.string.onboarding_help_support_description,
                image = com.spacetec.diagnostic.R.drawable.ic_help_support,
                hasInteraction = true,
                interactionType = InteractionType.BUTTON,
                buttonText = "Open Help Center"
            )
        )
    }
}
