package com.saku.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface SakuDao {

    @Query("SELECT * FROM pockets ORDER BY sortOrder ASC")
    suspend fun getAllPockets(): List<PocketEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPockets(pockets: List<PocketEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPocket(pocket: PocketEntity)

    @Query("DELETE FROM pockets WHERE id = :id")
    suspend fun deletePocketById(id: String)

    @Query("DELETE FROM pockets WHERE id IN (:ids)")
    suspend fun deletePocketsByIds(ids: List<String>)

    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC, id DESC")
    suspend fun getAllTransactions(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactions(transactions: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: String)

    @Query("DELETE FROM transactions WHERE id IN (:ids)")
    suspend fun deleteTransactionsByIds(ids: List<String>)

    @Query("SELECT * FROM assets ORDER BY sortOrder ASC")
    suspend fun getAllAssets(): List<AssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssets(assets: List<AssetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAsset(asset: AssetEntity)

    @Query("DELETE FROM assets WHERE id = :id")
    suspend fun deleteAssetById(id: String)

    @Query("DELETE FROM assets WHERE id IN (:ids)")
    suspend fun deleteAssetsByIds(ids: List<String>)

    @Query("DELETE FROM pockets")
    suspend fun deleteAllPockets()

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Query("DELETE FROM assets")
    suspend fun deleteAllAssets()

    @Transaction
    suspend fun replaceAllData(
        pockets: List<PocketEntity>,
        transactions: List<TransactionEntity>,
        assets: List<AssetEntity>
    ) {
        deleteAllPockets()
        deleteAllTransactions()
        deleteAllAssets()
        if (pockets.isNotEmpty()) upsertPockets(pockets)
        if (transactions.isNotEmpty()) upsertTransactions(transactions)
        if (assets.isNotEmpty()) upsertAssets(assets)
    }

    @Transaction
    suspend fun deleteAllData() {
        deleteAllPockets()
        deleteAllTransactions()
        deleteAllAssets()
    }
}
