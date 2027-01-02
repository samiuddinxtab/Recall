package com.example.data

import com.example.domain.ChainSheet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Repository abstracting multi-sheet Chains persistence behind [ChainsDao].
 */
class ChainsRepository(private val chainsDao: ChainsDao) {

    val sheetsFlow: Flow<List<ChainSheet>> = chainsDao.observeAllSheetsWithLines()
        .distinctUntilChanged()
        .map { rows -> rows.map { it.toDomain() } }

    suspend fun saveSheet(sheet: ChainSheet) {
        val sheetEntity = ChainSheetEntity(
            id = sheet.id,
            title = sheet.title,
            createdAtMillis = sheet.createdAtMillis,
            updatedAtMillis = sheet.updatedAtMillis
        )
        val lineEntities = sheet.lines.mapIndexed { idx, line ->
            ChainLineEntity.fromDomain(
                sheetId = sheet.id,
                line = line.copy(position = idx)
            )
        }
        chainsDao.saveSheetWithLines(sheetEntity, lineEntities)
    }

    suspend fun renameSheet(sheetId: String, newTitle: String, updatedAtMillis: Long = System.currentTimeMillis()) {
        chainsDao.renameSheet(sheetId, newTitle.trim(), updatedAtMillis)
    }

    suspend fun deleteSheet(sheetId: String) {
        chainsDao.deleteSheetById(sheetId)
    }

    suspend fun sheetCount(): Int = chainsDao.sheetCount()
}
