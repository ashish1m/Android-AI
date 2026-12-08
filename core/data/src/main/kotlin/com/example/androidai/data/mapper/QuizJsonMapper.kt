package com.example.androidai.data.mapper

import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.Question

internal object QuizJsonMapper {

    fun parse(json: String): DomainResult<List<Question>> = try {
        val root = JsonReader(json).parseRootObject()
        val rawQuestions = (root["questions"] as? List<*>)
            ?: return DomainResult.Failure(DomainError.InvalidResponse("Missing 'questions' array."))

        val questions = rawQuestions.mapIndexed { index, item ->
            val obj = item as? Map<*, *>
                ?: return DomainResult.Failure(
                    DomainError.InvalidResponse("Question at index $index is not a JSON object."),
                )
            mapQuestion(obj, index)
        }
        DomainResult.Success(questions)
    } catch (e: IllegalArgumentException) {
        DomainResult.Failure(DomainError.InvalidResponse(e.message ?: "Invalid quiz JSON."))
    }

    private fun mapQuestion(obj: Map<*, *>, index: Int): Question {
        val question = obj["question"] as? String
            ?: throw IllegalArgumentException("Missing 'question' string at index $index.")
        val rawOptions = obj["options"] as? List<*>
            ?: throw IllegalArgumentException("Missing 'options' array at index $index.")
        val options = rawOptions.mapIndexed { optIndex, opt ->
            opt as? String
                ?: throw IllegalArgumentException("Option $optIndex at question $index is not a string.")
        }
        val answerNumber = obj["answer"] as? Long
            ?: throw IllegalArgumentException("Missing integer 'answer' at index $index.")
        val explanation = obj["explanation"] as? String
            ?: throw IllegalArgumentException("Missing 'explanation' string at index $index.")
        val level = obj["level"] as? String
            ?: throw IllegalArgumentException("Missing 'level' string at index $index.")

        return Question(
            question = question,
            options = options,
            answer = answerNumber.toInt(),
            explanation = explanation,
            level = level,
        )
    }
}

private class JsonReader(private val input: String) {
    private var index = 0

    fun parseRootObject(): Map<String, Any?> {
        skipWhitespace()
        val obj = parseObject()
        skipWhitespace()
        if (index != input.length) {
            throw IllegalArgumentException("Unexpected trailing content at position $index.")
        }
        return obj
    }

    private fun parseValue(): Any? {
        skipWhitespace()
        if (index >= input.length) throw IllegalArgumentException("Unexpected end of JSON.")
        return when (val ch = input[index]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't', 'f' -> parseBoolean()
            'n' -> parseNull()
            '-', in '0'..'9' -> parseNumber()
            else -> throw IllegalArgumentException("Unexpected character '$ch' at position $index.")
        }
    }

    private fun parseObject(): Map<String, Any?> {
        expect('{')
        val result = linkedMapOf<String, Any?>()
        skipWhitespace()
        if (peek('}')) {
            index++
            return result
        }
        while (true) {
            skipWhitespace()
            val key = parseString()
            skipWhitespace()
            expect(':')
            val value = parseValue()
            result[key] = value
            skipWhitespace()
            when {
                peek(',') -> index++
                peek('}') -> {
                    index++
                    return result
                }
                else -> throw IllegalArgumentException("Expected ',' or '}' at position $index.")
            }
        }
    }

    private fun parseArray(): List<Any?> {
        expect('[')
        val result = mutableListOf<Any?>()
        skipWhitespace()
        if (peek(']')) {
            index++
            return result
        }
        while (true) {
            result += parseValue()
            skipWhitespace()
            when {
                peek(',') -> index++
                peek(']') -> {
                    index++
                    return result
                }
                else -> throw IllegalArgumentException("Expected ',' or ']' at position $index.")
            }
        }
    }

    private fun parseString(): String {
        expect('"')
        val sb = StringBuilder()
        while (index < input.length) {
            when (val ch = input[index++]) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (index >= input.length) {
                        throw IllegalArgumentException("Unterminated escape sequence.")
                    }
                    when (val esc = input[index++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (index + 4 > input.length) {
                                throw IllegalArgumentException("Invalid unicode escape.")
                            }
                            val hex = input.substring(index, index + 4)
                            sb.append(hex.toInt(16).toChar())
                            index += 4
                        }
                        else -> throw IllegalArgumentException("Invalid escape '\\$esc'.")
                    }
                }
                else -> {
                    if (ch.code < 0x20) {
                        throw IllegalArgumentException("Unescaped control character in string.")
                    }
                    sb.append(ch)
                }
            }
        }
        throw IllegalArgumentException("Unterminated string literal.")
    }

    private fun parseNumber(): Any {
        val start = index
        if (input[index] == '-') index++
        if (index >= input.length || !input[index].isDigit()) {
            throw IllegalArgumentException("Invalid number at position $start.")
        }
        while (index < input.length && input[index].isDigit()) index++
        var isFloating = false
        if (index < input.length && input[index] == '.') {
            isFloating = true
            index++
            if (index >= input.length || !input[index].isDigit()) {
                throw IllegalArgumentException("Invalid fractional number at position $start.")
            }
            while (index < input.length && input[index].isDigit()) index++
        }
        if (index < input.length && (input[index] == 'e' || input[index] == 'E')) {
            isFloating = true
            index++
            if (index < input.length && (input[index] == '+' || input[index] == '-')) index++
            if (index >= input.length || !input[index].isDigit()) {
                throw IllegalArgumentException("Invalid exponent at position $start.")
            }
            while (index < input.length && input[index].isDigit()) index++
        }
        val token = input.substring(start, index)
        return if (isFloating) token.toDouble() else token.toLong()
    }

    private fun parseBoolean(): Boolean = when {
        input.startsWith("true", index) -> {
            index += 4
            true
        }
        input.startsWith("false", index) -> {
            index += 5
            false
        }
        else -> throw IllegalArgumentException("Invalid boolean at position $index.")
    }

    private fun parseNull(): Any? {
        if (input.startsWith("null", index)) {
            index += 4
            return null
        }
        throw IllegalArgumentException("Invalid null literal at position $index.")
    }

    private fun skipWhitespace() {
        while (index < input.length && input[index].isWhitespace()) {
            index++
        }
    }

    private fun peek(expected: Char): Boolean = index < input.length && input[index] == expected

    private fun expect(expected: Char) {
        if (index >= input.length || input[index] != expected) {
            throw IllegalArgumentException("Expected '$expected' at position $index.")
        }
        index++
    }
}
