package com.example.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.domain.ChainLine
import com.example.domain.ChainRoundingMode
import com.example.domain.ChainSheet
import com.example.domain.ChainTokenCodec

/**
 * Room entity storing metadata for a named Chains reactive calculation sheet.
 */
@Entity(
    tableName = "chains_sheets",
    indices = [Index(value = ["updatedAtMillis"])]
)
data class ChainSheetEntity(
    @PrimaryKey val id: String,
    val title: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

/**
 * Room entity storing a single line inside a [ChainSheetEntity].
 * Tokens are persisted via the versioned zero-dependency [ChainTokenCodec].
 */
@Entity(
    tableName = "chains_lines",
    foreignKeys = [
        ForeignKey(
            entity = ChainSheetEntity::class,
            parentColumns = ["id"],
            childColumns = ["sheetId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sheetId", "position"])]
)
data class ChainLineEntity(
    @PrimaryKey val id: String,
    val sheetId: String,
    val position: Int,
    val label: String,
    val tokensPayload: String,
    val formatVersion: Int = ChainTokenCodec.CURRENT_FORMAT_VERSION,
    val roundingMode: String = ChainRoundingMode.EXACT.name
) {
    fun toDomain(): ChainLine = ChainLine(
        id = id,
        position = position,
        label = label,
        tokens = ChainTokenCodec.decode(tokensPayload, formatVersion),
        roundingMode = enumValues<ChainRoundingMode>().firstOrNull { it.name == roundingMode }
            ?: ChainRoundingMode.EXACT
    )

    companion object {
        fun fromDomain(sheetId: String, line: ChainLine): ChainLineEntity = ChainLineEntity(
            id = line.id,
            sheetId = sheetId,
            position = line.position,
            label = line.label,
            tokensPayload = ChainTokenCodec.encode(line.tokens),
            formatVersion = ChainTokenCodec.CURRENT_FORMAT_VERSION,
            roundingMode = line.roundingMode.name
        )
    }
}

/**
 * Joined relation loading a sheet alongside all of its ordered lines.
 */
data class ChainSheetWithLines(
    @Embedded val sheet: ChainSheetEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "sheetId"
    )
    val lines: List<ChainLineEntity>
) {
    fun toDomain(): ChainSheet = ChainSheet(
        id = sheet.id,
        title = sheet.title,
        createdAtMillis = sheet.createdAtMillis,
        updatedAtMillis = sheet.updatedAtMillis,
        lines = lines.sortedBy { it.position }.map { it.toDomain() }
    )
}
