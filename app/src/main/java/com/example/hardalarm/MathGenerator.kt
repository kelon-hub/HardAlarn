package com.example.hardalarm

object MathGenerator {

    data class Problem(
        val question: String,
        val options: List<String>,
        val correctIndex: Int
    )

    // Тема 1: Обратные тригонометрические функции
    private val topicInverse = listOf(
        Problem("arcsin(0) = ?", listOf("0", "π/2", "π", "-π/2"), 0),
        Problem("arcsin(1/2) = ?", listOf("π/6", "π/3", "π/4", "2π/3"), 0),
        Problem("arcsin(√2/2) = ?", listOf("π/4", "π/6", "π/3", "3π/4"), 0),
        Problem("arcsin(√3/2) = ?", listOf("π/3", "π/6", "π/4", "2π/3"), 0),
        Problem("arcsin(-1/2) = ?", listOf("-π/6", "π/6", "-π/3", "5π/6"), 0),
        Problem("arcsin(-√2/2) = ?", listOf("-π/4", "3π/4", "-π/3", "π/4"), 0),
        Problem("arcsin(-√3/2) = ?", listOf("-π/3", "2π/3", "-π/6", "4π/3"), 0),
        Problem("arcsin(sin 5π/6) = ?", listOf("π/6", "5π/6", "-π/6", "π/3"), 0),

        Problem("arccos(1) = ?", listOf("0", "π/2", "π", "-π/2"), 0),
        Problem("arccos(√3/2) = ?", listOf("π/6", "π/3", "π/4", "5π/6"), 0),
        Problem("arccos(√2/2) = ?", listOf("π/4", "π/6", "π/3", "3π/4"), 0),
        Problem("arccos(1/2) = ?", listOf("π/3", "π/6", "2π/3", "π/4"), 0),
        Problem("arccos(-1/2) = ?", listOf("2π/3", "-π/3", "5π/6", "π/3"), 0),
        Problem("arccos(-√2/2) = ?", listOf("3π/4", "-π/4", "π/4", "5π/4"), 0),
        Problem("arccos(-√3/2) = ?", listOf("5π/6", "-π/6", "2π/3", "π/6"), 0),
        Problem("arccos(cos 5π/4) = ?", listOf("3π/4", "5π/4", "-π/4", "π/4"), 0),

        Problem("arctg(1/√3) = ?", listOf("π/6", "π/3", "π/4", "2π/3"), 0),
        Problem("arctg(1) = ?", listOf("π/4", "π/2", "π/3", "0"), 0),
        Problem("arctg(√3) = ?", listOf("π/3", "π/6", "π/4", "2π/3"), 0),
        Problem("arctg(-1) = ?", listOf("-π/4", "3π/4", "-π/2", "π/4"), 0),
        Problem("arctg(-√3) = ?", listOf("-π/3", "2π/3", "-π/6", "5π/6"), 0),

        Problem("arcctg(√3) = ?", listOf("π/6", "π/3", "π/4", "5π/6"), 0),
        Problem("arcctg(1) = ?", listOf("π/4", "π/2", "3π/4", "0"), 0),
        Problem("arcctg(1/√3) = ?", listOf("π/3", "π/6", "2π/3", "π/4"), 0),
        Problem("arcctg(-1) = ?", listOf("3π/4", "-π/4", "π/4", "5π/4"), 0),
        Problem("arcctg(-√3) = ?", listOf("5π/6", "-π/6", "2π/3", "π/6"), 0)
    )

    // Тема 2: Простейшие тригонометрические уравнения (sin, cos, tg, ctg)
    private val topicEquations = listOf(
        Problem(
            "cos(x) = 1/3",
            listOf(
                "±arccos(1/3) + 2πk, k∈Z",
                "(-1)^k·arccos(1/3) + πk, k∈Z",
                "±arccos(1/3) + πk, k∈Z",
                "arccos(1/3) + 2πk, k∈Z"
            ),
            0
        ),
        Problem(
            "cos(x) = -1/4",
            listOf(
                "±(π - arccos(1/4)) + 2πk, k∈Z",
                "±arccos(1/4) + 2πk, k∈Z",
                "(-1)^(k+1)·arccos(1/4) + πk, k∈Z",
                "-arccos(1/4) + πk, k∈Z"
            ),
            0
        ),
        Problem(
            "cos(x) = 1/2",
            listOf(
                "±π/3 + 2πk, k∈Z",
                "±π/6 + 2πk, k∈Z",
                "(-1)^k·π/3 + πk, k∈Z",
                "±2π/3 + 2πk, k∈Z"
            ),
            0
        ),
        Problem(
            "cos(x) = 0",
            listOf(
                "π/2 + πk, k∈Z",
                "πk, k∈Z",
                "π/2 + 2πk, k∈Z",
                "2πk, k∈Z"
            ),
            0
        ),
        Problem(
            "sin(x) = 1/3",
            listOf(
                "(-1)^k·arcsin(1/3) + πk, k∈Z",
                "±arcsin(1/3) + 2πk, k∈Z",
                "(-1)^k·arcsin(1/3) + 2πk, k∈Z",
                "arcsin(1/3) + πk, k∈Z"
            ),
            0
        ),
        Problem(
            "sin(x) = -1/2",
            listOf(
                "(-1)^(k+1)·π/6 + πk, k∈Z",
                "(-1)^k·π/6 + πk, k∈Z",
                "±π/6 + 2πk, k∈Z",
                "-π/3 + πk, k∈Z"
            ),
            0
        ),
        Problem(
            "sin(x) = 1",
            listOf(
                "π/2 + 2πk, k∈Z",
                "π/2 + πk, k∈Z",
                "-π/2 + 2πk, k∈Z",
                "π + 2πk, k∈Z"
            ),
            0
        ),
        Problem(
            "tg(x) = 2",
            listOf(
                "arctg(2) + πk, k∈Z",
                "arctg(2) + 2πk, k∈Z",
                "±arctg(2) + πk, k∈Z",
                "(-1)^k·arctg(2) + πk, k∈Z"
            ),
            0
        ),
        Problem(
            "tg(x) = -√3",
            listOf(
                "-π/3 + πk, k∈Z",
                "2π/3 + πk, k∈Z",
                "-π/6 + πk, k∈Z",
                "-π/3 + 2πk, k∈Z"
            ),
            0
        ),
        Problem(
            "ctg(x) = 3",
            listOf(
                "arcctg(3) + πk, k∈Z",
                "arcctg(3) + 2πk, k∈Z",
                "±arcctg(3) + πk, k∈Z",
                "π - arcctg(3) + πk, k∈Z"
            ),
            0
        ),
        Problem(
            "ctg(x) = -1",
            listOf(
                "3π/4 + πk, k∈Z",
                "-π/4 + 2πk, k∈Z",
                "π/4 + πk, k∈Z",
                "3π/4 + 2πk, k∈Z"
            ),
            0
        )
    )
        // Тема 3: Формулы приведения
    private val topicReduction = listOf(
        Problem("cos(π - α) = ?", listOf("-cos α", "cos α", "-sin α", "sin α"), 0),
        Problem("cos(π + α) = ?", listOf("-cos α", "cos α", "sin α", "-sin α"), 0),
        Problem("cos(π/2 - α) = ?", listOf("sin α", "-sin α", "cos α", "-cos α"), 0),
        Problem("cos(π/2 + α) = ?", listOf("-sin α", "sin α", "-cos α", "cos α"), 0),
        Problem("cos(3π/2 - α) = ?", listOf("-sin α", "sin α", "-cos α", "cos α"), 0),
        Problem("cos(3π/2 + α) = ?", listOf("sin α", "-sin α", "cos α", "-cos α"), 0),
        Problem("cos(2π - α) = ?", listOf("cos α", "-cos α", "-sin α", "sin α"), 0),

        Problem("sin(π - α) = ?", listOf("sin α", "-sin α", "cos α", "-cos α"), 0),
        Problem("sin(π + α) = ?", listOf("-sin α", "sin α", "-cos α", "cos α"), 0),
        Problem("sin(π/2 - α) = ?", listOf("cos α", "-cos α", "sin α", "-sin α"), 0),
        Problem("sin(π/2 + α) = ?", listOf("cos α", "-cos α", "-sin α", "sin α"), 0),
        Problem("sin(3π/2 - α) = ?", listOf("-cos α", "cos α", "-sin α", "sin α"), 0),
        Problem("sin(3π/2 + α) = ?", listOf("-cos α", "cos α", "sin α", "-sin α"), 0),
        Problem("sin(2π - α) = ?", listOf("-sin α", "sin α", "-cos α", "cos α"), 0),

        Problem("tg(π - α) = ?", listOf("-tg α", "tg α", "-ctg α", "ctg α"), 0),
        Problem("tg(π + α) = ?", listOf("tg α", "-tg α", "ctg α", "-ctg α"), 0),
        Problem("tg(π/2 - α) = ?", listOf("ctg α", "-ctg α", "tg α", "-tg α"), 0),
        Problem("tg(π/2 + α) = ?", listOf("-ctg α", "ctg α", "-tg α", "tg α"), 0),
        Problem("tg(3π/2 + α) = ?", listOf("-ctg α", "ctg α", "tg α", "-tg α"), 0),

        Problem("ctg(π - α) = ?", listOf("-ctg α", "ctg α", "-tg α", "tg α"), 0),
        Problem("ctg(π + α) = ?", listOf("ctg α", "-ctg α", "tg α", "-tg α"), 0),
        Problem("ctg(π/2 - α) = ?", listOf("tg α", "-tg α", "ctg α", "-ctg α"), 0),
        Problem("ctg(3π/2 - α) = ?", listOf("tg α", "-tg α", "-ctg α", "ctg α"), 0)
    )

    fun generate(count: Int = 5): List<Problem> {
        val selected = mutableListOf<Problem>()
        // Берём минимум по одному примеру из каждой из трёх тем, а остальные добираем вперемешку
        selected.addAll(topicInverse.shuffled().take(2))
        selected.addAll(topicEquations.shuffled().take(2))
        selected.addAll(topicReduction.shuffled().take(1))

        val finalPool = if (count <= selected.size) {
            selected.shuffled().take(count)
        } else {
            val rest = (topicInverse + topicEquations + topicReduction).shuffled().take(count - selected.size)
            (selected + rest).shuffled()
        }

        return finalPool.map { item ->
            val correctAnswer = item.options[item.correctIndex]
            val shuffledOptions = item.options.shuffled()
            Problem(
                question = item.question,
                options = shuffledOptions,
                correctIndex = shuffledOptions.indexOf(correctAnswer)
            )
        }
    }
}
