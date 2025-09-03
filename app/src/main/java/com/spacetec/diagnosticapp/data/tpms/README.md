# TPMS Database Module

This module provides a comprehensive Room database implementation for Tire Pressure Monitoring System (TPMS) data management.

## Overview

The TPMS database module includes:
- Room database setup with entities, DAOs, and type converters
- Repository pattern for clean data access
- Migration scripts for database version updates
- Dependency injection setup with Dagger/Hilt
- Comprehensive data validation and unit conversion utilities

## Key Components

### Entities
- **TpmsReading**: Stores tire pressure, temperature, and battery readings
- **TpmsSensor**: Manages sensor configurations and metadata
- **TpmsConfiguration**: Vehicle-specific TPMS settings and thresholds
- **TpmsAlert**: Tracks alerts and warnings generated from readings

### Database Features
- Automatic alert generation based on configured thresholds
- Historical data tracking with configurable retention
- Real-time data monitoring with Kotlin Flow
- Analytics and reporting capabilities
- Multi-vehicle and fleet support (via migrations)

### Repository Features
- Clean API for data operations
- Unit conversion utilities (PSI/BAR/KPA, Celsius/Fahrenheit)
- Data validation
- Automatic cleanup of old data
- Analytics functions (averages, statistics)

## Usage Example

```kotlin
// Inject repository
@Inject lateinit var tpmsRepository: TpmsRepository

// Setup new vehicle
suspend fun setupVehicle(vehicleId: String) {
    tpmsRepository.createDefaultConfiguration(vehicleId)
    // Add sensors...
}

// Record reading with automatic alerts
suspend fun recordReading(reading: TpmsReading, vehicleId: String) {
    tpmsRepository.insertReadingWithAlerts(reading, vehicleId)
}

// Monitor real-time data
fun monitorTpms(vehicleId: String) {
    tpmsRepository.getLatestReadingsForAllSensors(vehicleId)
        .collect { readings ->
            // Handle readings
        }
}
```

## Database Migrations

The module includes migration scripts from version 1 to 8, adding features like:
- Version 2: Rapid pressure loss detection
- Version 3: Vehicle information
- Version 4: GPS location and sensor history
- Version 5: Predictive maintenance
- Version 6: Fleet management
- Version 7: Advanced analytics
- Version 8: External system integration

## Configuration

Default thresholds:
- Min Pressure: 30 PSI
- Max Pressure: 35 PSI
- Max Temperature: 60°C
- Low Battery: 20%

These can be customized per vehicle through the TpmsConfiguration entity.

## Dependencies

Required dependencies in `build.gradle`:
```gradle
implementation "androidx.room:room-runtime:$room_version"
implementation "androidx.room:room-ktx:$room_version"
kapt "androidx.room:room-compiler:$room_version"
implementation "com.google.dagger:hilt-android:$hilt_version"
kapt "com.google.dagger:hilt-compiler:$hilt_version"
```

## Testing

The module is designed for testability:
- Repository can be easily mocked
- Database can use in-memory implementation for tests
- All operations are suspend functions for coroutine testing

## Future Enhancements

Potential additions:
- Cloud sync capabilities
- Machine learning for predictive maintenance
- Integration with vehicle diagnostic systems
- Advanced visualization components
- Export/import functionality
