package com.emanuel.dorisnooze.data

val OBJECT_HUNT_CATALOG: List<Pair<String, String>> = listOf(
    "Bottle" to "Garrafa",
    "Cup" to "Chávena",
    "Mug" to "Caneca",
    "Glasses" to "Óculos",
    "Sunglasses" to "Óculos de sol",
    "Watch" to "Relógio de pulso",
    "Clock" to "Relógio",
    "Shoe" to "Sapato",
    "Sock" to "Meia",
    "Hat" to "Chapéu",
    "Bag" to "Saco",
    "Backpack" to "Mochila",
    "Handbag" to "Mala de mão",
    "Wallet" to "Carteira",
    "Key" to "Chave",
    "Candle" to "Vela",
    "Vase" to "Jarra",
    "Flower" to "Flor",
    "Houseplant" to "Planta",
    "Book" to "Livro",
    "Pen" to "Caneta",
    "Pencil" to "Lápis",
    "Scissors" to "Tesoura",
    "Mobile phone" to "Telemóvel",
    "Laptop" to "Portátil",
    "Computer keyboard" to "Teclado",
    "Computer mouse" to "Rato",
    "Headphones" to "Auscultadores",
    "Remote control" to "Comando",
    "Television" to "Televisão",
    "Chair" to "Cadeira",
    "Table" to "Mesa",
    "Lamp" to "Candeeiro",
    "Pillow" to "Almofada",
    "Towel" to "Toalha",
    "Toothbrush" to "Escova de dentes",
    "Comb" to "Pente",
    "Mirror" to "Espelho",
    "Umbrella" to "Guarda-chuva",
    "Plate" to "Prato",
)

val DEFAULT_OBJECT_HUNT_LABELS: Set<String> = setOf("Bottle", "Cup", "Book", "Shoe", "Key")

fun labelDisplayName(englishLabel: String): String =
    OBJECT_HUNT_CATALOG.firstOrNull { it.first == englishLabel }?.second ?: englishLabel
