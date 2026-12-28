package com.sorryhorse.RateLimit.services

class WorkerDataBridge {

    var apps: Set<String> = setOf()
    var threshold: Int = 0
    var seed: Int = 0

    companion object {

        @Volatile
        private var instance: WorkerDataBridge? = null

        fun getInstance() =
            instance ?: synchronized(this) {
                instance ?: WorkerDataBridge().also { instance = it }
            }
    }
}