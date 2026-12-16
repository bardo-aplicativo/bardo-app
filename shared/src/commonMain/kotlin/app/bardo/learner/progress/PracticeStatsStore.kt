package app.bardo.learner.progress

/** Where the [PracticeStats] of one account are kept. */
interface PracticeStatsStore {
    fun load(): PracticeStats
    fun save(stats: PracticeStats)
}
