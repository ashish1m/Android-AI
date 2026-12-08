package com.example.androidai.data.model

import com.google.firebase.ai.type.Schema

internal object QuizModelSpec {
    const val MODEL_NAME = "gemini-3.5-flash-lite"

    val responseSchema: Schema = Schema.obj(
        mapOf(
            "questions" to Schema.array(
                Schema.obj(
                    mapOf(
                        "question" to Schema.string(),
                        "options" to Schema.array(Schema.string()),
                        "answer" to Schema.integer(),
                        "explanation" to Schema.string(),
                        "level" to Schema.enumeration(listOf("easy", "medium", "hard")),
                    )
                ),
            )
        )
    )
}
