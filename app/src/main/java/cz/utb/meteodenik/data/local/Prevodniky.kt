package cz.utb.meteodenik.data.local

import androidx.room.TypeConverter
import java.time.LocalDateTime

/** Room neumí LocalDateTime uložit sám, ukládáme ho jako text ve formátu ISO 8601. */
class Prevodniky {

    @TypeConverter
    fun zCasu(cas: LocalDateTime?): String? = cas?.toString()

    @TypeConverter
    fun naCas(text: String?): LocalDateTime? = text?.let(LocalDateTime::parse)
}
