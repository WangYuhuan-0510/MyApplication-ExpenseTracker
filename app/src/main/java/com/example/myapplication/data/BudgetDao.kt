package com.example.myapplication.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.util.Date

@Dao
interface BudgetDao {

    @Insert
    suspend fun insert(budget: BudgetEntity)

    @Update
    suspend fun update(budget: BudgetEntity)

    @Delete
    suspend fun delete(budget: BudgetEntity)

    @Query("SELECT * FROM budgets WHERE :date BETWEEN startDate AND endDate")
    fun getActiveBudgets(date: Date): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE id = :id")
    fun getBudgetById(id: Long): Flow<BudgetEntity?>

    @Query("""
        SELECT b.*, 
               COALESCE(SUM(t.amount), 0) as spent
        FROM budgets b
        LEFT JOIN transactions t ON t.category = b.category 
            AND t.date BETWEEN b.startDate AND b.endDate
            AND t.type = '支出'
        WHERE :date BETWEEN b.startDate AND b.endDate
        GROUP BY b.id
    """)
    fun getBudgetsWithSpending(date: Date): Flow<List<BudgetWithSpending>>

    data class BudgetWithSpending(
        val budget: BudgetEntity,
        val spent: Double
    )
}