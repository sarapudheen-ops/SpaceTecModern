# TPMS Testing Documentation

## Test Coverage Overview

This document outlines the comprehensive testing strategy for the TPMS (Tire Pressure Monitoring System) implementation.

### 1. Unit Tests (TpmsServiceTest.kt)
Located in: `app/src/test/java/com/spacetec/diagnostic/services/tpms/`

#### Coverage Areas:
- **Sensor Activation**
  - Single sensor activation
  - Bulk sensor activation (all wheels)
  - Mock mode validation
  
- **Sensor Reading**
  - Real-time data flow
  - Reading variations
  - Scanning state management
  
- **Data Decoding**
  - Direct TPMS protocol
  - Universal protocol
  - OEM-specific protocol
  - Invalid data handling
  
- **Configuration**
  - Vehicle TPMS config retrieval
  - Pressure threshold calculations
  - Battery status monitoring
  
- **Programming & Relearn**
  - Sensor programming
  - Relearn mode triggering
  
### 2. UI Tests (TpmsSensorStatusFragmentTest.kt)
Located in: `app/src/androidTest/java/com/spacetec/diagnostic/fragments/tpms/`

#### Coverage Areas:
- **Initial UI State**
  - Component visibility
  - Default values
  
- **User Interactions**
  - Refresh button functionality
  - Unit toggle (PSI/Bar)
  - Navigation
  
- **Data Display**
  - Sensor status updates
  - Pressure warnings (color coding)
  - Signal strength indicators
  - Last update timestamps
  
### 3. Integration Tests (TpmsObdIntegrationTest.kt)
Located in: `app/src/androidTest/java/com/spacetec/diagnostic/integration/`

#### Coverage Areas:
- **OBD Communication**
  - Vehicle configuration retrieval
  - TPMS-specific OBD commands
  - Relearn mode triggering via OBD
  
- **Sensor Data Integration**
  - OBD TPMS data processing
  - Real-time data flow with OBD
  - DTC (Diagnostic Trouble Code) handling
  
- **Protocol Validation**
  - All TPMS protocols tested
  - Data format validation
  
### 4. Performance Tests (TpmsPerformanceTest.kt)

#### Coverage Areas:
- **Latency Testing**
  - Sensor activation time
  - Real-time update latency
  - Data decoding performance
  
- **Throughput Testing**
  - Concurrent sensor reading
  - Scalability with multiple sensors
  - Rapid activation/deactivation cycles
  
- **Resource Usage**
  - Memory usage under load
  - Memory leak detection
  - StateFlow update performance

## Test Execution Commands

### Run Unit Tests
```bash
./gradlew :app:testDebugUnitTest --tests "*Tpms*"
```

### Run UI Tests
```bash
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.spacetec.diagnostic.fragments.tpms.TpmsSensorStatusFragmentTest
```

### Run Integration Tests
```bash
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.spacetec.diagnostic.integration.TpmsObdIntegrationTest
```

### Run All TPMS Tests
```bash
./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.package=com.spacetec.diagnostic
```

## Mock Data Configuration

The TPMS service includes a mock mode for testing without hardware:

```kotlin
tpmsService.setMockMode(true)
```

Mock mode provides:
- Simulated sensor activation
- Random but realistic sensor readings
- Configurable test data generation

## Performance Benchmarks

Expected performance metrics:
- Sensor activation: < 3s per sensor
- Update latency: 1000ms ± 200ms
- Data decoding: < 1ms average
- Memory usage: < 10MB for 100 readings

## Test Data Validation

### Pressure Ranges
- Normal: 30-40 PSI
- Low warning: < 75% of recommended
- High warning: > 125% of recommended

### Temperature Ranges
- Normal operation: 20-30°C
- Valid range: -40°C to 125°C

### Battery Voltage
- Normal: 2.5-3.0V
- Low warning: < 2.5V

## Continuous Integration

Tests should be run as part of CI/CD pipeline:
1. Unit tests on every commit
2. UI/Integration tests on PR merge
3. Performance tests weekly or before release
