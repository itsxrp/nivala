package pk.nivala.core.presentation

import java.util.Locale

/**
 * A picture for a food row, picked from its name (and category when known). Emoji are used as food
 * illustrations only, never as buttons; the food's name is always printed next to them.
 */
object FoodEmoji {
    private val byName: List<Pair<Regex, String>> = listOf(
        "biryani|pulao|pulaw|chawal|rice|khichdi" to "🍚",
        // Specific dishes first, so "tandoori fish" is fish and "paratha roll" is a roll.
        "fish|machli|prawn|shrimp|jhinga" to "🐟",
        "hot dog" to "🌭",
        "burger(?! ?(bun|rusk))|bun kabab|mcmuffin" to "🍔",
        "pizza" to "🍕",
        "shawarma|wrap|sandwich|club|paratha roll" to "🌯",
        "soup|yakhni" to "🍲",
        "samosa" to "🥟",
        "noodle|chow mein|pasta|macaroni|spaghetti" to "🍜",
        "roti|chapati|naan|paratha|puri|kulcha|tandoori|phulka|sheermal|bread|bun|rusk|toast" to "🫓",
        "chai|tea|coffee|kehwa|qehwa|latte|cappuccino" to "☕",
        "egg|anda|omelette|omelet" to "🍳",
        "chicken|murgh|karahi|tikka|broast|zinger|wing|nugget|crispy strips|tender" to "🍗",
        "kabab|kebab|seekh|chapli|shami|boti|qeema|keema|mince|beef|mutton|gosht|goat|nihari|paya|haleem|steak" to "🍖",
        "daal|dal|lentil|chana|chole|lobia|rajma|mash|moong|masoor" to "🥣",
        "samosa|pakora|pakoda|roll|spring roll|papri chaat|chaat papdi|gol gappay|kachori|tikki" to "🥟",
        "fries|hash brown|onion ring|chips|crisps|lays|kurkure|nimco|namkeen|slanty|papad" to "🍟",
        "biscuit|cookie|cracker|rio|zeera|nankhatai|wafer|digestive" to "🍪",
        "cake|pastry|brownie|muffin|cupcake|cake rusk" to "🍰",
        "chocolate|dairy milk|kitkat|snickers|candy|toffee|lollipop" to "🍫",
        "gulab jamun|jalebi|barfi|ladoo|laddu|halwa|kheer|mithai|rasmalai|gajar|sheer|zarda|firni|custard" to "🍮",
        "ice cream|kulfi|cone|sundae|mcflurry" to "🍦",
        "milk|doodh|lassi|yogurt|yoghurt|dahi|raita|cheese|paneer|butter|cream" to "🥛",
        "juice|nectar|shake|smoothie|sharbat|rooh afza|squash|tang" to "🧃",
        "cola|pepsi|coke|sprite|7up|fanta|dew|soda|soft drink|energy drink|sting|pakola" to "🥤",
        "water" to "💧",
        "banana|kela" to "🍌",
        "apple|saib" to "🍎",
        "mango|aam" to "🥭",
        "orange|kinnow|malta" to "🍊",
        "grape|angoor" to "🍇",
        "watermelon|tarbooz|melon|kharbooza" to "🍉",
        "dates|khajoor|khajur" to "🌴",
        "guava|amrood|pear|peach|plum|apricot|fruit|chaat" to "🍐",
        "potato|aloo" to "🥔",
        "salad|coleslaw|cucumber|kheera|tomato|tamatar|onion|piaz|carrot|gajar|spinach|palak|saag|vegetable|sabzi|bhindi|okra|gobi|cauliflower|peas|matar|karela|baingan|tinda|lauki" to "🥗",
        "nuts|almond|badam|pista|cashew|kaju|walnut|akhrot|peanut|moong phali" to "🥜",
        "honey|jam|ketchup|sauce|mayo|chutney|pickle|achar" to "🍯",
        "oil|ghee|banaspati" to "🫙",
        "corn|makai|bhutta|popcorn" to "🌽",
        "cereal|cornflakes|oats|daliya|porridge|granola" to "🥣",
        "masala|spice|mix|recipe mix" to "🧂",
    ).map { (pattern, emoji) -> Regex("\\b($pattern)", RegexOption.IGNORE_CASE) to emoji }

    private val byCategory: Map<String, String> = mapOf(
        "roti_chawal" to "🍚", "salan" to "🍛", "dal" to "🥣", "sabzi" to "🥗", "nashta" to "🍳", "bbq" to "🍢", "fast_food" to "🍔",
        "meetha" to "🍮", "snacks" to "🥟", "salad" to "🥗", "biscuits" to "🍪", "chips_nimco" to "🍟",
        "chocolate_sweets" to "🍫", "bakery" to "🍞", "cereals" to "🥣", "dairy" to "🥛", "frozen_meat" to "🍗",
        "sauces" to "🍯", "spreads" to "🍯", "drinks" to "🥤", "drinks_other" to "🧃", "juices" to "🧃",
        "soft_drinks" to "🥤", "tea_coffee" to "☕", "water" to "💧", "fruit" to "🍎", "dry_fruit" to "🥜",
        "noodles_pasta" to "🍜", "oil_ghee" to "🫙", "masala_mixes" to "🧂", "grocery" to "🛒", "pantry" to "🛒",
        "packaged_other" to "🛒", "ingredient" to "🧺", "custom" to "🛒", "home_recipe" to "🍲",
    )

    fun of(name: String, category: String? = null): String {
        val lower = name.lowercase(Locale.ROOT)
        byName.firstOrNull { (re, _) -> re.containsMatchIn(lower) }?.let { return it.second }
        category?.let { cat -> byCategory[cat]?.let { return it } }
        return "🍽️"
    }
}
