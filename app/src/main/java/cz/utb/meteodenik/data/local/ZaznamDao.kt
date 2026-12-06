package cz.utb.meteodenik.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy

@Dao
interface ZaznamDao {

    /** Stejné měření (město + čas měření) už uložené je, druhé se tiše přeskočí. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun vloz(zaznam: ZaznamEntity)
}
