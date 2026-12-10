package com.example.model

enum class AnimeCategory(val label: String) {
  CUTE_ANIME_GIRL("Cute Anime Girl"),
  FUTURISTIC_AI_GIRL("Futuristic AI Girl"),
  CYBERPUNK("Cyberpunk Companion"),
  ROBOT_ASSISTANT("Robot Assistant"),
  HOLOGRAPHIC("Holographic Character"),
  FANTASY("Fantasy Anime"),
  MINIMALIST_DIGITAL("Minimalist Digital"),
  CHIBI("Chibi Anime"),
  FUTURISTIC_ANDROID("Futuristic Android")
}

enum class HairStyle {
  LONG_TWIN_TAILS,
  BOB_CUT,
  HIGH_PONYTAIL,
  SHORT_SPIKY,
  FLOWING_WAVES,
  MECHA_VISOR,
  FOX_EARS_HAIR,
  ELF_LONG,
  CHIBI_BUNS,
  HOLO_CROWN,
  MINIMAL_ORB,
  CYBER_SIDE_SWEEP
}

enum class OutfitStyle {
  SAILOR_UNIFORM,
  CYBER_JACKET,
  MECHA_ARMOR,
  KIMONO_SHRINE,
  HOLO_DRESS,
  FANTASY_MAGE,
  CHIBI_HOODIE,
  ANDROID_SUIT,
  MINIMAL_CLOAK,
  IDOL_STAGE
}

enum class CompanionAccessory {
  NONE,
  CAT_EARS,
  CYBER_HEADSET,
  HALO_RING,
  RIBBON_BOW,
  STAR_HAIRPIN,
  FOX_CHARM,
  HOLO_WINGS,
  ANTENNA,
  ELF_EARS
}

enum class CompanionAnimStyle(val label: String) {
  BOUNCY("Bouncy & Lively"),
  FLOATY("Zero-G Float"),
  CYBER_PULSE("Cyber Pulse"),
  ORBITAL("Orbital Drift"),
  SERENE("Serene Sway")
}

data class AnimeCompanion(
  val id: String,
  val name: String,
  val category: AnimeCategory,
  val personality: String,
  val greeting: String,
  val hairStyle: HairStyle,
  val outfitStyle: OutfitStyle,
  val accessory: CompanionAccessory,
  val animStyle: CompanionAnimStyle,
  val hairColorHex: Long,
  val hairHighlightHex: Long,
  val eyeColorHex: Long,
  val skinColorHex: Long,
  val outfitPrimaryHex: Long,
  val outfitAccentHex: Long,
  val auraColorHex: Long,
  val isChibiProportions: Boolean = false,
  val isRoboticChassis: Boolean = false,
  val isHolographic: Boolean = false,
  val isMinimalist: Boolean = false,
  val suggestedPitch: Float = 1.05f
)
