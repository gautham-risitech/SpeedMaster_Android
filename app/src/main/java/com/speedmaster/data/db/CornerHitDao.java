package com.speedmaster.data.db;

import androidx.room.*;
import com.speedmaster.data.model.CornerHit;
import java.util.List;

@Dao
public interface CornerHitDao {
    @Query("SELECT * FROM corner_hits WHERE drillId = :drillId ORDER BY sequenceNo ASC")
    List<CornerHit> getHitsForDrill(long drillId);

    @Insert
    void insert(CornerHit hit);

    @Insert
    void insertAll(List<CornerHit> hits);
}
