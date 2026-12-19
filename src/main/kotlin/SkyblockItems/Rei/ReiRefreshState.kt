package SkyblockItems.Rei

class ReiRefreshState {
    data class Request(val session: Long, val repository: Any)

    @Volatile
    var session = 0L
        private set

    private var connected = false

    private var requestedRepository: Any? = null

    private var registeredRepository: Any? = null

    var running: Request? = null
        private set

    private var failures = 0

    fun connect() {
        session++
        connected = true
        registeredRepository = null
        running = null
        failures = 0
    }

    fun disconnect() {
        session++
        connected = false
        registeredRepository = null
        running = null
    }

    fun request(repository: Any) {
        if (requestedRepository !== repository) {
            requestedRepository = repository
            failures = 0
        }
    }

    fun retry() {
        failures = 0
    }

    fun begin(prepared: Boolean, reloading: Boolean): Request? {
        val repository = requestedRepository
        if (!connected || !prepared || reloading || running != null || failures >= 2 || repository == null || repository === registeredRepository) {
            return null
        }
        return Request(session, repository).also { running = it }
    }

    fun completed(completedSession: Long, repository: Any?) {
        if (completedSession != session || !connected) {
            return
        }
        if (repository != null) {
            registeredRepository = repository
            failures = 0
        } else {
            running?.let { if (it.repository === requestedRepository) failures++ }
        }
        running = null
    }

    fun failed(request: Request) {
        if (running !== request) {
            return
        }
        if (request.repository === requestedRepository) {
            failures++
        }
        running = null
    }
}
