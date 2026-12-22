package app.bardo.ui.practice

import app.bardo.account.AccountServices
import app.bardo.tutoring.gamification.PracticeEvent
import app.bardo.tutoring.gamification.Reward
import app.bardo.tutoring.gamification.RewardUseCase
import app.bardo.tutoring.rhythm.BeatResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The points of a finished pass, for the account on this device (the Tutoring decides how many). */
val defaultReward: (PracticeEvent) -> Reward? = { event ->
    runCatching {
        RewardUseCase.forAccount(AccountServices.knownAccountStore().load()?.email).reward(event, RewardUseCase.today())
    }.getOrNull()
}

/** The best score of each song for the account on this device; empty if it cannot be read. */
fun defaultBests(): Map<String, Int> = runCatching {
    RewardUseCase.forAccount(AccountServices.knownAccountStore().load()?.email).bests()
}.getOrDefault(emptyMap())

/** Whether today's challenge is done for the account on this device ([RewardUseCase.challengeDoneOn]). */
fun defaultChallengeDone(): Boolean = runCatching {
    RewardUseCase.forAccount(AccountServices.knownAccountStore().load()?.email).challengeDoneOn(RewardUseCase.today())
}.getOrDefault(false)

/**
 * Watches [states]: when a pass ends ([eventOf] gives an event), asks [reward] once for its points;
 * when a new pass starts, clears it. For the result screens of the play-along lessons.
 */
fun <S> CoroutineScope.rewardOnFinish(states: Flow<S>, eventOf: (S) -> PracticeEvent?, reward: (PracticeEvent) -> Reward?): StateFlow<Reward?> {
    val out = MutableStateFlow<Reward?>(null)
    launch {
        var given = false
        states.collect { state ->
            val event = eventOf(state)
            if (event == null) {
                given = false
                out.value = null
            } else if (!given) {
                given = true
                out.value = reward(event)
            }
        }
    }
    return out.asStateFlow()
}

/** The most right ones in a row. */
fun bestRun(results: List<BeatResult>): Int {
    var best = 0
    var run = 0
    results.forEach { if (it == BeatResult.RIGHT) { run++; best = maxOf(best, run) } else run = 0 }
    return best
}
