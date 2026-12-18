package com.example.androidai.ui.bench

import android.content.Context
import com.example.androidai.data.model.Bench
import com.example.androidai.data.model.bench
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject

interface ModelBenchClient {
    fun getModelFiles(): List<File>
    suspend fun runBench(file: File, onProgress: (probe: Int, total: Int) -> Unit): Bench
}

class RealModelBenchClient @Inject constructor(
    @ApplicationContext private val context: Context,
) : ModelBenchClient {

    override fun getModelFiles(): List<File> {
        val dir = context.getExternalFilesDir(null) ?: return emptyList()
        val files = dir.listFiles { file -> file.extension == "litertlm" } ?: emptyArray()
        return files.sortedBy { it.length() }
    }

    override suspend fun runBench(
        file: File,
        onProgress: (probe: Int, total: Int) -> Unit
    ): Bench {
        return bench(context, file, onProgress)
    }
}
