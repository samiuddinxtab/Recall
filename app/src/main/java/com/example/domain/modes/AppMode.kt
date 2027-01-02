package com.example.domain.modes

/**
 * Top-level calculation workspaces hosted inside Recall's root shell.
 * Standard remains the default entry screen; Scientific & Engineering are intentionally omitted.
 */
enum class AppMode {
    STANDARD,
    CHAINS,
    FINANCIAL,
    CONVERTER,
    DATE_TIME,
    QUICK_STAT
}

enum class FinancialTool {
    TVM,
    LOAN,
    COMPOUND,
    MARGIN,
    TAX
}

enum class TvmTarget {
    N,
    RATE,
    PV,
    PMT,
    FV
}

enum class PaymentTiming {
    END,
    BEGIN
}

enum class LoanFrequency(val paymentsPerYear: Int) {
    MONTHLY(12),
    BIWEEKLY(26)
}

enum class CompoundFrequency(val periodsPerYear: Int) {
    MONTHLY(12),
    QUARTERLY(4),
    ANNUALLY(1)
}

enum class MarginSolveMode {
    COST_AND_PRICE,
    COST_AND_MARGIN,
    COST_AND_MARKUP,
    PRICE_AND_MARGIN
}

enum class TaxMode {
    EXCLUSIVE,
    INCLUSIVE
}

enum class UnitCategory {
    LENGTH,
    WEIGHT,
    TEMPERATURE,
    DATA_STORAGE,
    COOKING,
    CURRENCY
}

enum class CookingStandard {
    US,
    METRIC,
    IMPERIAL
}

enum class DataStandard {
    SI_DECIMAL,
    IEC_BINARY
}

enum class DateTimeTab {
    INTERVAL,
    ADD_SUB,
    ZONES
}

enum class DateAddUnit {
    BUSINESS_DAYS,
    DAYS,
    WEEKS,
    MONTHS,
    YEARS
}

enum class WeekendPattern {
    SAT_SUN,
    FRI_SAT,
    SUN_ONLY
}

enum class QuickStatTool {
    BMI,
    PACE,
    TIP,
    DISCOUNT
}

enum class MeasurementSystem {
    METRIC,
    IMPERIAL
}

enum class TipRoundingMode {
    NONE,
    NEAREST_WHOLE,
    UP_PER_PERSON
}
