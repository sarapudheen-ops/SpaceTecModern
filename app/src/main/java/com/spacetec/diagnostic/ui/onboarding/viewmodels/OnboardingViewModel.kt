package com.spacetec.diagnostic.ui.onboarding.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spacetec.diagnostic.ui.onboarding.models.OnboardingStep
import com.spacetec.diagnostic.ui.onboarding.models.OnboardingSteps
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class OnboardingViewModel @Inject constructor() : ViewModel() {

    private val _onboardingSteps = MutableStateFlow<List<OnboardingStep>>(emptyList())
    val onboardingSteps: StateFlow<List<OnboardingStep>> = _onboardingSteps.asStateFlow()

    private val _currentStep = MutableStateFlow(0)
    val currentStep: StateFlow<Int> = _currentStep.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun loadOnboardingSteps() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val steps = OnboardingSteps.getSteps()
                _onboardingSteps.value = steps
            } catch (e: Exception) {
                // Handle error
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun setCurrentStep(step: Int) {
        _currentStep.value = step
    }

    fun nextStep() {
        val currentSteps = _onboardingSteps.value
        val currentIndex = _currentStep.value
        if (currentIndex < currentSteps.size - 1) {
            _currentStep.value = currentIndex + 1
        }
    }

    fun previousStep() {
        val currentIndex = _currentStep.value
        if (currentIndex > 0) {
            _currentStep.value = currentIndex - 1
        }
    }

    fun isLastStep(): Boolean {
        val currentSteps = _onboardingSteps.value
        return _currentStep.value == currentSteps.size - 1
    }

    fun isFirstStep(): Boolean {
        return _currentStep.value == 0
    }
}
