package com.example.androidai.ui.chat

import android.content.Context
import com.example.androidai.data.model.LocalLlm
import com.example.androidai.data.model.ReplyStats
import com.example.androidai.data.model.sendMeasured
import java.io.File

interface LocalLlmClient {
    val modelFile: File
    val backend: String
    fun isModelFileExists(): Boolean
    suspend fun loadModel(model: File): Long
    fun newChat()
    suspend fun sendMeasured(text: String, onPiece: (String) -> Unit): ReplyStats
    fun close()
}

class RealLocalLlmClient(
    private val localLlm: LocalLlm
) : LocalLlmClient {
    constructor(context: Context) : this(LocalLlm(context))

    override val modelFile: File
        get() = localLlm.modelFile

    override val backend: String
        get() = localLlm.backend

    override fun isModelFileExists(): Boolean = localLlm.modelFile.exists()

    override suspend fun loadModel(model: File): Long = localLlm.load(model)

    override fun newChat() = localLlm.newChat()

    override suspend fun sendMeasured(
        text: String,
        onPiece: (String) -> Unit
    ): ReplyStats = localLlm.sendMeasured(text, onPiece)

    override fun close() = localLlm.close()
}
