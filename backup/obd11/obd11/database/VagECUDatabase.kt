package com.spacetec.diagnostic.obd11.database

import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.obd11.models.*

object VagECUDatabase {
    
    // ECU Functions
    private val engineFunctions = listOf(
        ECUFunction("eng_basic", "Basic Settings", "Basic engine parameters", R.drawable.ic_settings_24, ECUFunctionCategory.BASIC_SETTINGS),
        ECUFunction("eng_coding", "Coding", "Engine coding parameters", R.drawable.ic_code_24, ECUFunctionCategory.CODING),
        ECUFunction("eng_live", "Live Data", "Real-time engine data", R.drawable.ic_live_tv_24, ECUFunctionCategory.LIVE_DATA),
        ECUFunction("eng_faults", "Fault Codes", "Engine fault codes", R.drawable.ic_error_24, ECUFunctionCategory.FAULT_CODES),
        ECUFunction("eng_output", "Output Tests", "Engine output testing", R.drawable.ic_test_24, ECUFunctionCategory.OUTPUT_TESTS)
    )
    
    private val transmissionFunctions = listOf(
        ECUFunction("trans_basic", "Basic Settings", "Transmission parameters", R.drawable.ic_settings_24, ECUFunctionCategory.BASIC_SETTINGS),
        ECUFunction("trans_adapt", "Adaptations", "Transmission adaptations", R.drawable.ic_tune_24, ECUFunctionCategory.ADAPTATIONS),
        ECUFunction("trans_live", "Live Data", "Transmission live data", R.drawable.ic_live_tv_24, ECUFunctionCategory.LIVE_DATA),
        ECUFunction("trans_faults", "Fault Codes", "Transmission faults", R.drawable.ic_error_24, ECUFunctionCategory.FAULT_CODES)
    )
    
    private val absEspFunctions = listOf(
        ECUFunction("abs_basic", "Basic Settings", "ABS/ESP parameters", R.drawable.ic_settings_24, ECUFunctionCategory.BASIC_SETTINGS),
        ECUFunction("abs_coding", "Coding", "ABS/ESP coding", R.drawable.ic_code_24, ECUFunctionCategory.CODING),
        ECUFunction("abs_live", "Live Data", "ABS/ESP live data", R.drawable.ic_live_tv_24, ECUFunctionCategory.LIVE_DATA),
        ECUFunction("abs_faults", "Fault Codes", "ABS/ESP faults", R.drawable.ic_error_24, ECUFunctionCategory.FAULT_CODES),
        ECUFunction("abs_bleed", "Brake Bleeding", "Brake system bleeding", R.drawable.ic_build_24, ECUFunctionCategory.GUIDED_FUNCTIONS)
    )
    
    private val airbagFunctions = listOf(
        ECUFunction("airbag_basic", "Basic Settings", "Airbag parameters", R.drawable.ic_settings_24, ECUFunctionCategory.BASIC_SETTINGS),
        ECUFunction("airbag_coding", "Coding", "Airbag coding", R.drawable.ic_code_24, ECUFunctionCategory.CODING),
        ECUFunction("airbag_faults", "Fault Codes", "Airbag faults", R.drawable.ic_error_24, ECUFunctionCategory.FAULT_CODES),
        ECUFunction("airbag_crash", "Crash Data", "Crash data retrieval", R.drawable.ic_info_24, ECUFunctionCategory.SYSTEM_INFO)
    )
    
    private val instrumentFunctions = listOf(
        ECUFunction("instr_basic", "Basic Settings", "Instrument cluster settings", R.drawable.ic_settings_24, ECUFunctionCategory.BASIC_SETTINGS),
        ECUFunction("instr_coding", "Coding", "Instrument cluster coding", R.drawable.ic_code_24, ECUFunctionCategory.CODING),
        ECUFunction("instr_adapt", "Adaptations", "Service intervals", R.drawable.ic_tune_24, ECUFunctionCategory.ADAPTATIONS),
        ECUFunction("instr_faults", "Fault Codes", "Instrument cluster faults", R.drawable.ic_error_24, ECUFunctionCategory.FAULT_CODES)
    )
    
    private val centralElectronicsFunctions = listOf(
        ECUFunction("ce_basic", "Basic Settings", "Central electronics settings", R.drawable.ic_settings_24, ECUFunctionCategory.BASIC_SETTINGS),
        ECUFunction("ce_coding", "Coding", "Central electronics coding", R.drawable.ic_code_24, ECUFunctionCategory.CODING),
        ECUFunction("ce_adapt", "Adaptations", "Convenience settings", R.drawable.ic_tune_24, ECUFunctionCategory.ADAPTATIONS),
        ECUFunction("ce_faults", "Fault Codes", "Central electronics faults", R.drawable.ic_error_24, ECUFunctionCategory.FAULT_CODES),
        ECUFunction("ce_keys", "Key Programming", "Key and remote programming", R.drawable.ic_key_24, ECUFunctionCategory.SECURITY_ACCESS)
    )
    
    private val climateFunctions = listOf(
        ECUFunction("climate_basic", "Basic Settings", "Climate control settings", R.drawable.ic_settings_24, ECUFunctionCategory.BASIC_SETTINGS),
        ECUFunction("climate_coding", "Coding", "Climate control coding", R.drawable.ic_code_24, ECUFunctionCategory.CODING),
        ECUFunction("climate_adapt", "Adaptations", "Climate adaptations", R.drawable.ic_tune_24, ECUFunctionCategory.ADAPTATIONS),
        ECUFunction("climate_live", "Live Data", "Climate live data", R.drawable.ic_live_tv_24, ECUFunctionCategory.LIVE_DATA),
        ECUFunction("climate_faults", "Fault Codes", "Climate faults", R.drawable.ic_error_24, ECUFunctionCategory.FAULT_CODES)
    )
    
    // ECU Definitions
    private val commonECUs = listOf(
        VagECU("01", "Engine", "Engine Control Unit", "01", R.drawable.ic_engine, engineFunctions),
        VagECU("02", "Transmission", "Transmission Control Unit", "02", R.drawable.ic_transmission, transmissionFunctions),
        VagECU("03", "ABS/ESP", "Anti-lock Braking System", "03", R.drawable.ic_abs, absEspFunctions),
        VagECU("15", "Airbag", "Airbag Control Unit", "15", R.drawable.ic_airbag, airbagFunctions),
        VagECU("17", "Instrument Cluster", "Instrument Cluster", "17", R.drawable.ic_dashboard, instrumentFunctions),
        VagECU("09", "Central Electronics", "Central Electronics", "09", R.drawable.ic_central_electronics, centralElectronicsFunctions),
        VagECU("08", "Climate Control", "Climate Control", "08", R.drawable.ic_climate, climateFunctions)
    )
    
    // Audi Models
    private val audiA3Models = listOf(
        VagModel("a3_8v", "A3 (8V)", "2012-2020", R.drawable.ic_audi_a3, 2012, 2020, "MQB", commonECUs),
        VagModel("a3_8y", "A3 (8Y)", "2020-Present", R.drawable.ic_audi_a3, 2020, 2024, "MQB Evo", commonECUs)
    )
    
    private val audiA4Models = listOf(
        VagModel("a4_b8", "A4 (B8)", "2007-2015", R.drawable.ic_audi_a4, 2007, 2015, "MLB", commonECUs),
        VagModel("a4_b9", "A4 (B9)", "2015-Present", R.drawable.ic_audi_a4, 2015, 2024, "MLB Evo", commonECUs)
    )
    
    private val audiA6Models = listOf(
        VagModel("a6_c7", "A6 (C7)", "2011-2018", R.drawable.ic_audi_a6, 2011, 2018, "MLB", commonECUs),
        VagModel("a6_c8", "A6 (C8)", "2018-Present", R.drawable.ic_audi_a6, 2018, 2024, "MLB Evo", commonECUs)
    )
    
    private val audiQ3Models = listOf(
        VagModel("q3_8u", "Q3 (8U)", "2011-2018", R.drawable.ic_audi_q3, 2011, 2018, "PQ35", commonECUs),
        VagModel("q3_f3", "Q3 (F3)", "2018-Present", R.drawable.ic_audi_q3, 2018, 2024, "MQB", commonECUs)
    )
    
    private val audiQ5Models = listOf(
        VagModel("q5_8r", "Q5 (8R)", "2008-2017", R.drawable.ic_audi_q5, 2008, 2017, "MLB", commonECUs),
        VagModel("q5_fy", "Q5 (FY)", "2017-Present", R.drawable.ic_audi_q5, 2017, 2024, "MLB Evo", commonECUs)
    )
    
    // Volkswagen Models
    private val golfModels = listOf(
        VagModel("golf_6", "Golf VI", "2008-2013", R.drawable.ic_vw_golf, 2008, 2013, "PQ35", commonECUs),
        VagModel("golf_7", "Golf VII", "2012-2020", R.drawable.ic_vw_golf, 2012, 2020, "MQB", commonECUs),
        VagModel("golf_8", "Golf VIII", "2019-Present", R.drawable.ic_vw_golf, 2019, 2024, "MQB Evo", commonECUs)
    )
    
    private val passatModels = listOf(
        VagModel("passat_b7", "Passat B7", "2010-2014", R.drawable.ic_vw_passat, 2010, 2014, "PQ46", commonECUs),
        VagModel("passat_b8", "Passat B8", "2014-Present", R.drawable.ic_vw_passat, 2014, 2024, "MQB", commonECUs)
    )
    
    private val tiguanModels = listOf(
        VagModel("tiguan_5n", "Tiguan (5N)", "2007-2016", R.drawable.ic_vw_tiguan, 2007, 2016, "PQ35", commonECUs),
        VagModel("tiguan_ad", "Tiguan (AD)", "2016-Present", R.drawable.ic_vw_tiguan, 2016, 2024, "MQB", commonECUs)
    )
    
    private val touaregModels = listOf(
        VagModel("touareg_7p", "Touareg (7P)", "2010-2018", R.drawable.ic_vw_touareg, 2010, 2018, "MLB", commonECUs),
        VagModel("touareg_cr", "Touareg (CR)", "2018-Present", R.drawable.ic_vw_touareg, 2018, 2024, "MLB Evo", commonECUs)
    )
    
    // Skoda Models
    private val octaviaModels = listOf(
        VagModel("octavia_1z", "Octavia II (1Z)", "2004-2013", R.drawable.ic_skoda_octavia, 2004, 2013, "PQ35", commonECUs),
        VagModel("octavia_5e", "Octavia III (5E)", "2013-2020", R.drawable.ic_skoda_octavia, 2013, 2020, "MQB", commonECUs),
        VagModel("octavia_nw", "Octavia IV (NW)", "2020-Present", R.drawable.ic_skoda_octavia, 2020, 2024, "MQB Evo", commonECUs)
    )
    
    private val superbModels = listOf(
        VagModel("superb_3t", "Superb II (3T)", "2008-2015", R.drawable.ic_skoda_superb, 2008, 2015, "PQ46", commonECUs),
        VagModel("superb_3v", "Superb III (3V)", "2015-Present", R.drawable.ic_skoda_superb, 2015, 2024, "MQB", commonECUs)
    )
    
    private val kodiaqModels = listOf(
        VagModel("kodiaq_ns", "Kodiaq (NS)", "2016-Present", R.drawable.ic_skoda_kodiaq, 2016, 2024, "MQB", commonECUs)
    )
    
    // SEAT Models
    private val leonModels = listOf(
        VagModel("leon_1p", "Leon II (1P)", "2005-2012", R.drawable.ic_seat_leon, 2005, 2012, "PQ35", commonECUs),
        VagModel("leon_5f", "Leon III (5F)", "2012-2020", R.drawable.ic_seat_leon, 2012, 2020, "MQB", commonECUs),
        VagModel("leon_kl", "Leon IV (KL)", "2020-Present", R.drawable.ic_seat_leon, 2020, 2024, "MQB Evo", commonECUs)
    )
    
    private val alhhambraModels = listOf(
        VagModel("alhambra_7n", "Alhambra (7N)", "2010-2020", R.drawable.ic_seat_alhambra, 2010, 2020, "PQ46", commonECUs)
    )
    
    private val ataecaModels = listOf(
        VagModel("ateca_5fp", "Ateca (5FP)", "2016-Present", R.drawable.ic_seat_ateca, 2016, 2024, "MQB", commonECUs)
    )
    
    // Brands
    val brands = listOf(
        VagBrand(
            "audi",
            "Audi",
            "Premium German automotive brand",
            R.drawable.ic_audi_logo,
            audiA3Models + audiA4Models + audiA6Models + audiQ3Models + audiQ5Models
        ),
        VagBrand(
            "volkswagen",
            "Volkswagen",
            "German automotive manufacturer",
            R.drawable.ic_vw_logo,
            golfModels + passatModels + tiguanModels + touaregModels
        ),
        VagBrand(
            "skoda",
            "Škoda",
            "Czech automotive manufacturer",
            R.drawable.ic_skoda_logo,
            octaviaModels + superbModels + kodiaqModels
        ),
        VagBrand(
            "seat",
            "SEAT",
            "Spanish automotive manufacturer",
            R.drawable.ic_seat_logo,
            leonModels + alhhambraModels + ataecaModels
        )
    )
    
    fun getBrandById(brandId: String): VagBrand? {
        return brands.find { it.id == brandId }
    }
    
    fun getModelById(brandId: String, modelId: String): VagModel? {
        return getBrandById(brandId)?.models?.find { it.id == modelId }
    }
    
    fun getECUById(brandId: String, modelId: String, ecuId: String): VagECU? {
        return getModelById(brandId, modelId)?.ecus?.find { it.id == ecuId }
    }
    
    fun getFunctionById(brandId: String, modelId: String, ecuId: String, functionId: String): ECUFunction? {
        return getECUById(brandId, modelId, ecuId)?.functions?.find { it.id == functionId }
    }
    
    fun getModelsForBrand(brand: VagBrand): List<VagModel> {
        return brand.models
    }
    
    fun getModelsForBrandId(brandId: String): List<VagModel> {
        return getBrandById(brandId)?.models ?: emptyList()
    }
}
