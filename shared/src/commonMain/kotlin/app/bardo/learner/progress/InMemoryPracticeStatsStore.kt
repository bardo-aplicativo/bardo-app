package app.bardo.learner.progress

/** For tests, and when nothing can be written. */
class InMemoryPracticeStatsStore(private var stats: PracticeStats = PracticeStats()) : PracticeStatsStore {
    override fun load(): PracticeStats = stats
    override fun save(stats: PracticeStats) {
        this.stats = stats
    }
}
