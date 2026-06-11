package com.speedmaster.data.db;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import com.speedmaster.data.model.CornerHit;
import com.speedmaster.data.model.Drill;
import com.speedmaster.data.model.Player;

@Database(
    entities = { Player.class, Drill.class, CornerHit.class },
    version  = 1,
    exportSchema = false
)
public abstract class SpeedMasterDatabase extends RoomDatabase {

    public abstract PlayerDao    playerDao();
    public abstract DrillDao     drillDao();
    public abstract CornerHitDao cornerHitDao();

    private static volatile SpeedMasterDatabase INSTANCE;

    public static SpeedMasterDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (SpeedMasterDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                        context.getApplicationContext(),
                        SpeedMasterDatabase.class,
                        "speedmaster.db"
                    ).build();
                }
            }
        }
        return INSTANCE;
    }
}
