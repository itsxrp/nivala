package pk.nivala.core.data.food

/**
 * Roman Urdu words people actually type, keyed by English words found in food names.
 * Added to the search text so "anda", "chawal" or "murgh" find the right foods.
 */
internal object SearchAliases {
    private val aliases = mapOf(
        "egg" to "anda anday", "omelette" to "omelet omelete omlet omlette amlet amlate anda", "rice" to "chawal", "potato" to "aloo alu", "milk" to "doodh dudh",
        "chicken" to "murgh murghi", "goat" to "mutton bakra gosht", "mutton" to "bakra gosht",
        "beef" to "bara gosht gaye", "lentil" to "daal dal", "chickpea" to "chana chanay cholay",
        "yogurt" to "dahi", "yoghurt" to "dahi", "spinach" to "palak saag", "okra" to "bhindi",
        "cauliflower" to "gobi phool gobhi", "cabbage" to "band gobi", "tea" to "chai",
        "sugar" to "cheeni", "bread" to "double roti dabal", "banana" to "kela", "apple" to "seb",
        "mango" to "aam", "orange" to "malta kinnow", "dates" to "khajoor khajur",
        "almond" to "badam", "onion" to "pyaz piyaz", "tomato" to "tamatar", "peas" to "matar",
        "cucumber" to "kheera", "carrot" to "gajar", "butter" to "makhan", "flour" to "atta",
        "peanut" to "moongphali mungphali", "fish" to "machli machhli machhi macchli machi machhlee", "guava" to "amrood",
        "pomegranate" to "anar", "grapes" to "angoor", "watermelon" to "tarbooz", "melon" to "kharbooza",
        "honey" to "shehad", "cream" to "malai", "cheese" to "paneer", "biscuit" to "biscuit biskut",
        "cookie" to "biscuit", "chips" to "crisps", "water" to "pani", "turnip" to "shaljam",
        "bitter gourd" to "karela", "eggplant" to "baingan", "bottle gourd" to "lauki ghiya kaddu",
        "pumpkin" to "kaddu halwa kaddu", "radish" to "mooli", "walnut" to "akhrot",
        "pistachio" to "pista", "raisin" to "kishmish", "coconut" to "naryal", "corn" to "makai",
        "semolina" to "sooji suji", "vermicelli" to "seviyan", "soft drink" to "cold drink",
        "cola" to "cold drink", "kidney bean" to "lobia rajma", "liver" to "kaleji",
        "prawn" to "jhinga jheenga shrimp", "shawarma" to "shwarma shawarma", "chow mein" to "chowmein noodles",
        "gol gappay" to "golgappay golgappe gol gappe pani puri panipuri", "jalebi" to "jalaibi jilebi",
        "laddu" to "ladoo laddoo ladu", "kahwa" to "qehwa kehwa kawa", "ras malai" to "rasmalai",
        "barfi" to "barfee burfi", "kaleji" to "kalegi kalaiji", "kofta" to "kofte koftay",
        "broast" to "fried chicken", "zinger" to "burger fried chicken", "arvi" to "arbi", "turai" to "tori torai",
        "tinda" to "tinday tinde", "capsicum" to "shimla mirch", "kadhi" to "karhi kari", "kashmiri chai" to "pink tea gulabi chai",
        "nimbu pani" to "lemonade shikanji sikanjvi", "firni" to "phirni", "falooda" to "faluda", "jalfrezi" to "jalfarezi",
        "manchurian" to "manchoorian", "papri" to "papdi", "kachori" to "kachauri", "yakhni" to "akhni",
        "biryani" to "biriyani briyani", "pulao" to "pulaw palao", "grilled" to "bbq", "fried fish" to "fish fry machli fry",
        "burger" to "burgar fast food", "pizza" to "piza fast food", "fries" to "french fries finger chips",
        "nugget" to "nuggets", "hot dog" to "hotdog", "samosa" to "samosay samose", "patty" to "pattie",
        "mcdonald" to "mcdonalds macdonalds mcd", "kfc" to "kentucky", "pizza hut" to "pizzahut",
        "domino" to "dominos", "burger king" to "bk", "subway" to "sub sandwich", "shami" to "shami kabab",
    )

    fun searchText(name: String, brand: String?, urdu: String?, category: String): String {
        val lower = name.lowercase()
        val extra = aliases.filterKeys { lower.contains(it) }.values.joinToString(" ")
        return listOfNotNull(lower, brand?.lowercase(), urdu, extra, category.replace('_', ' '))
            .joinToString(" ")
            .replace(Regex("[()/,]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
