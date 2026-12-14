package com.pocketbuddy.twod

data class PetHitbox(
    var l: Float, var t: Float, var r: Float, var b: Float,
    var action: Int = 0
) {
    fun encode() = "$l,$t,$r,$b,$action"
    fun contains(x: Float, y: Float) = x in l..r && y in t..b
    companion object {
        fun decode(s: String): PetHitbox? = try {
            val p = s.split(",").map { it.toFloat() }
            if (p.size != 5) null else PetHitbox(p[0],p[1],p[2],p[3],p[4].toInt())
        } catch (_: Exception) { null }
    }
}
object Actions {
    const val JUMP = 0
    const val SLEEP = 1
    const val WAVE = 2
    const val WALK = 3
    const val NONE = 4
    val labels = listOf("Прыжок", "Сон / пробуждение", "Реакция", "Сменить направление", "Ничего")
}
