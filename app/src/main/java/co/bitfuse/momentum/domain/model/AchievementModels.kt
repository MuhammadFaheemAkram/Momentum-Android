package co.bitfuse.momentum.domain.model

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val unlockedAt: Long?,
    val sortOrder: Int,
    /** Phase 8B: the server's progress towards the badge ("4 of 7"). */
    val progress: Int = 0,
    val threshold: Int = 1,
)
