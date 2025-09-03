package com.spacetec.diagnostic.maxisys.data

data class MaxiSysBrand(
    val id: String,
    val name: String,
    val displayName: String,
    val country: String? = null,
    val description: String? = null
) {
    companion object {
        // Common vehicle brands
        val BRANDS = listOf(
            MaxiSysBrand("audi", "Audi", "Audi", "Germany", "Vorsprung durch Technik"),
            MaxiSysBrand("bmw", "BMW", "BMW", "Germany", "The Ultimate Driving Machine"),
            MaxiSysBrand("mercedes", "Mercedes-Benz", "Mercedes-Benz", "Germany", "The Best or Nothing"),
            MaxiSysBrand("volkswagen", "Volkswagen", "Volkswagen", "Germany", "Das Auto"),
            MaxiSysBrand("ford", "Ford", "Ford", "USA", "Built Ford Tough"),
            MaxiSysBrand("toyota", "Toyota", "Toyota", "Japan", "Let's Go Places"),
            MaxiSysBrand("honda", "Honda", "Honda", "Japan", "The Power of Dreams"),
            MaxiSysBrand("nissan", "Nissan", "Nissan", "Japan", "Innovation that Excites"),
            MaxiSysBrand("chevrolet", "Chevrolet", "Chevrolet", "USA", "Find New Roads"),
            MaxiSysBrand("hyundai", "Hyundai", "Hyundai", "South Korea", "New Thinking. New Possibilities."),
            MaxiSysBrand("kia", "Kia", "Kia", "South Korea", "Movement that Inspires"),
            MaxiSysBrand("mazda", "Mazda", "Mazda", "Japan", "Zoom-Zoom")
        )

        fun getBrandById(id: String): MaxiSysBrand? {
            return BRANDS.find { it.id == id }
        }

        fun getBrandsByCountry(country: String): List<MaxiSysBrand> {
            return BRANDS.filter { it.country == country }
        }
    }
}
